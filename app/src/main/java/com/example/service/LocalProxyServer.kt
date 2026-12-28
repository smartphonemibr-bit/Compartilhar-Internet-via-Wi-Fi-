package com.example.service

import android.net.Network
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class LocalProxyServer(
    private val upstreamProvider: () -> Network?,
    private val prioritizeTrafficProvider: () -> Boolean,
    private val powerSavingProvider: () -> Boolean,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    val bytesUp = AtomicLong(0L)
    val bytesDown = AtomicLong(0L)
    val activeConnections = AtomicInteger(0)

    @Volatile
    var isRunning: Boolean = false
        private set

    fun start(port: Int) {
        stop()
        val server = ServerSocket()
        server.reuseAddress = true
        server.bind(InetSocketAddress(port))
        serverSocket = server
        isRunning = true

        acceptJob = scope.launch {
            while (isActive && !server.isClosed) {
                try {
                    val client = server.accept()
                    launch { handleClient(client) }
                } catch (_: SocketException) {
                    break
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stop() {
        isRunning = false
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private suspend fun handleClient(clientSocket: Socket) {
        activeConnections.incrementAndGet()
        var remoteSocket: Socket? = null
        try {
            configureSocket(clientSocket)
            val input = BufferedInputStream(clientSocket.getInputStream())
            val clientOut = clientSocket.getOutputStream()

            val headerBytes = readHttpHeader(input) ?: return
            val headerText = headerBytes.toString(Charsets.ISO_8859_1)
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 3) return

            val method = parts[0].uppercase()
            val target = parts[1]

            if (method == "CONNECT") {
                val hostPort = target.split(":")
                val host = hostPort[0]
                val port = hostPort.getOrNull(1)?.toIntOrNull() ?: 443
                remoteSocket = openUpstreamSocket(host, port)
                clientOut.write("HTTP/1.1 200 Connection Established\r\nProxy-Agent: RoteadorWiFi/1.0\r\n\r\n".toByteArray())
                clientOut.flush()

                relayBidirectional(
                    clientIn = input,
                    clientOut = clientOut,
                    remoteIn = remoteSocket.getInputStream(),
                    remoteOut = remoteSocket.getOutputStream(),
                )
            } else {
                val (host, port, rewrittenHeader) = parseHttpForward(lines, target) ?: return
                remoteSocket = openUpstreamSocket(host, port)
                val remoteOut = remoteSocket.getOutputStream()
                remoteOut.write(rewrittenHeader)
                remoteOut.flush()

                relayBidirectional(
                    clientIn = input,
                    clientOut = clientOut,
                    remoteIn = remoteSocket.getInputStream(),
                    remoteOut = remoteOut,
                )
            }
        } catch (_: Exception) {
        } finally {
            activeConnections.decrementAndGet()
            runCatching { remoteSocket?.close() }
            runCatching { clientSocket.close() }
        }
    }

    private fun openUpstreamSocket(host: String, port: Int): Socket {
        val socket = Socket()
        configureSocket(socket)
        upstreamProvider()?.let { network ->
            runCatching { network.bindSocket(socket) }
        }
        val timeoutMs = if (powerSavingProvider()) 8_000 else 15_000
        socket.connect(InetSocketAddress(host, port), timeoutMs)
        return socket
    }

    private fun configureSocket(socket: Socket) {
        val prioritize = prioritizeTrafficProvider()
        val powerSave = powerSavingProvider()
        runCatching {
            socket.tcpNoDelay = prioritize
            if (prioritize) {
                // IPTOS_LOWDELAY (0x10) for real-time gaming & video calls
                socket.trafficClass = 0x10
            }
            socket.soTimeout = if (powerSave) 25_000 else 60_000
        }
    }

    private fun readHttpHeader(input: BufferedInputStream): ByteArray? {
        val buffer = ArrayList<Byte>(512)
        var matched = 0
        while (buffer.size < 16_384) {
            val b = input.read()
            if (b == -1) return null
            buffer.add(b.toByte())
            matched = when {
                (matched == 0 || matched == 2) && b == '\r'.code -> matched + 1
                matched == 1 && b == '\n'.code -> 2
                matched == 3 && b == '\n'.code -> 4
                b == '\r'.code -> 1
                else -> 0
            }
            if (matched == 4) break
        }
        return buffer.toByteArray()
    }

    private fun parseHttpForward(
        lines: List<String>,
        rawTarget: String,
    ): Triple<String, Int, ByteArray>? {
        val hostHeader = lines.firstOrNull { it.startsWith("Host:", ignoreCase = true) }
            ?.substringAfter(":")?.trim()

        var host = hostHeader?.substringBefore(":") ?: ""
        var port = hostHeader?.substringAfter(":", "")?.toIntOrNull() ?: 80
        var path = rawTarget

        if (rawTarget.startsWith("http://", ignoreCase = true)) {
            val withoutScheme = rawTarget.removePrefix("http://").removePrefix("HTTP://")
            val slashIdx = withoutScheme.indexOf('/')
            val authority = if (slashIdx >= 0) withoutScheme.substring(0, slashIdx) else withoutScheme
            path = if (slashIdx >= 0) withoutScheme.substring(slashIdx) else "/"
            host = authority.substringBefore(":")
            port = authority.substringAfter(":", "").toIntOrNull() ?: 80
        }

        if (host.isBlank()) return null

        val firstParts = lines.first().split(" ")
        val rewrittenFirstLine = "${firstParts[0]} $path ${firstParts.getOrElse(2) { "HTTP/1.1" }}"
        val filteredLines = lines.drop(1)
            .filterNot { it.startsWith("Proxy-Connection:", ignoreCase = true) }
        val rebuilt = buildString {
            append(rewrittenFirstLine).append("\r\n")
            filteredLines.forEach { append(it).append("\r\n") }
        }
        return Triple(host, port, rebuilt.toByteArray(Charsets.ISO_8859_1))
    }

    private fun relayBidirectional(
        clientIn: InputStream,
        clientOut: OutputStream,
        remoteIn: InputStream,
        remoteOut: OutputStream,
    ) {
        val bufferSize = if (powerSavingProvider()) 8_192 else 32_768
        val upJob = scope.launch {
            copyStream(clientIn, remoteOut, bufferSize, isUpload = true)
            runCatching { remoteOut.flush() }
        }
        copyStream(remoteIn, clientOut, bufferSize, isUpload = false)
        runCatching { clientOut.flush() }
        upJob.cancel()
    }

    private fun copyStream(
        input: InputStream,
        output: OutputStream,
        bufferSize: Int,
        isUpload: Boolean,
    ) {
        val buf = ByteArray(bufferSize)
        try {
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                output.write(buf, 0, read)
                output.flush()
                if (isUpload) {
                    bytesUp.addAndGet(read.toLong())
                } else {
                    bytesDown.addAndGet(read.toLong())
                }
            }
        } catch (_: Exception) {
        }
    }
}
