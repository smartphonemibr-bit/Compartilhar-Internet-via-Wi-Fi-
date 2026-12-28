package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.NetworkHardwareMonitor
import com.example.data.RouterPreferencesRepository
import com.example.model.ConnectedPeer
import com.example.model.RouterConfig
import com.example.model.RouterRuntimeState
import com.example.model.RouterStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object WifiShareBridgeBus {
    private val _runtimeState = MutableStateFlow(RouterRuntimeState())
    val runtimeState: StateFlow<RouterRuntimeState> = _runtimeState.asStateFlow()

    fun update(transform: (RouterRuntimeState) -> RouterRuntimeState) {
        _runtimeState.update(transform)
    }

    fun reset() {
        _runtimeState.value = RouterRuntimeState()
    }
}

class WifiShareService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var preferencesRepo: RouterPreferencesRepository
    private lateinit var networkMonitor: NetworkHardwareMonitor
    private lateinit var wifiDirectBridge: WifiDirectBridgeManager
    private lateinit var proxyServer: LocalProxyServer
    private var wifiLock: WifiManager.WifiLock? = null

    private var telemetryJob: Job? = null
    private var configObserverJob: Job? = null

    @Volatile
    private var currentConfig = RouterConfig()

    override fun onCreate() {
        super.onCreate()
        preferencesRepo = RouterPreferencesRepository(applicationContext)
        networkMonitor = NetworkHardwareMonitor(applicationContext).apply { startMonitoring() }
        wifiDirectBridge = WifiDirectBridgeManager(applicationContext)
        wifiDirectBridge.initialize { ssid, pass, peers ->
            WifiShareBridgeBus.update { state ->
                state.copy(
                    activeSsid = ssid.ifBlank { state.activeSsid },
                    activePassphrase = pass.ifBlank { state.activePassphrase },
                    connectedPeers = peers,
                )
            }
        }
        proxyServer = LocalProxyServer(
            upstreamProvider = {
                val (net, sourceLabel) = networkMonitor.resolveUpstreamNetwork(
                    preferWifi = currentConfig.wifiSharingEnabled
                )
                WifiShareBridgeBus.update { it.copy(activeRoutingSource = sourceLabel) }
                net
            },
            prioritizeTrafficProvider = { currentConfig.prioritizeTrafficEnabled },
            powerSavingProvider = { currentConfig.powerSavingEnabled },
        )
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSharing()
                return START_NOT_STICKY
            }
            ACTION_START, null -> {
                startForegroundCompat(buildNotification(getString(R.string.status_starting)))
                startSharing()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        telemetryJob?.cancel()
        configObserverJob?.cancel()
        releaseWifiLock()
        proxyServer.release()
        wifiDirectBridge.release()
        networkMonitor.stopMonitoring()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startSharing() {
        serviceScope.launch {
            preferencesRepo.ensurePassphraseInitialized()
            currentConfig = preferencesRepo.configFlow.first()
            val hw = networkMonitor.hardwareCapabilities.value

            WifiShareBridgeBus.update {
                it.copy(
                    status = RouterStatus.STARTING,
                    errorMessage = null,
                    proxyPort = currentConfig.proxyPort,
                    effectiveBandLabel = computeBandLabel(currentConfig, hw.supportsWifi6, hw.supports5GHz),
                    effectiveSecurityLabel = computeSecurityLabel(currentConfig),
                    effectiveQosLabel = computeQosLabel(currentConfig),
                )
            }

            applyWifiLock(currentConfig)

            try {
                proxyServer.start(currentConfig.proxyPort)
            } catch (e: Exception) {
                WifiShareBridgeBus.update {
                    it.copy(
                        status = RouterStatus.ERROR,
                        errorMessage = "Porta ${currentConfig.proxyPort} indisponível: ${e.localizedMessage}",
                    )
                }
                stopSelf()
                return@launch
            }

            wifiDirectBridge.startGroup(
                config = currentConfig,
                supports5GHz = hw.supports5GHz,
                onStarted = { resolvedSsid, resolvedPass ->
                    val (_, sourceLabel) = networkMonitor.resolveUpstreamNetwork(currentConfig.wifiSharingEnabled)
                    WifiShareBridgeBus.update {
                        it.copy(
                            status = RouterStatus.ACTIVE,
                            errorMessage = null,
                            activeSsid = resolvedSsid.ifBlank { currentConfig.directSsid },
                            activePassphrase = resolvedPass.ifBlank { currentConfig.passphrase },
                            proxyPort = currentConfig.proxyPort,
                            activeRoutingSource = sourceLabel,
                        )
                    }
                    updateNotification(
                        "${getString(R.string.notification_title_active)} • ${resolvedSsid.ifBlank { currentConfig.directSsid }}"
                    )
                    observeConfigChanges()
                    startTelemetryLoop()
                },
                onError = { errorMsg ->
                    proxyServer.stop()
                    releaseWifiLock()
                    WifiShareBridgeBus.update {
                        it.copy(
                            status = RouterStatus.ERROR,
                            errorMessage = errorMsg,
                        )
                    }
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                },
            )
        }
    }

    private fun observeConfigChanges() {
        configObserverJob?.cancel()
        configObserverJob = serviceScope.launch {
            preferencesRepo.configFlow.collect { updated ->
                val previous = currentConfig
                currentConfig = updated
                val hw = networkMonitor.hardwareCapabilities.value
                if (previous.prioritizeTrafficEnabled != updated.prioritizeTrafficEnabled ||
                    previous.powerSavingEnabled != updated.powerSavingEnabled
                ) {
                    applyWifiLock(updated)
                }
                val (_, sourceLabel) = networkMonitor.resolveUpstreamNetwork(updated.wifiSharingEnabled)
                WifiShareBridgeBus.update {
                    it.copy(
                        effectiveBandLabel = computeBandLabel(updated, hw.supportsWifi6, hw.supports5GHz),
                        effectiveSecurityLabel = computeSecurityLabel(updated),
                        effectiveQosLabel = computeQosLabel(updated),
                        activeRoutingSource = sourceLabel,
                    )
                }
            }
        }
    }

    private fun startTelemetryLoop() {
        telemetryJob?.cancel()
        telemetryJob = serviceScope.launch {
            var lastTotalBytes = 0L
            var elapsedSeconds = 0L
            val history = ArrayDeque<Float>(24)

            while (isActive) {
                val intervalMs = if (currentConfig.powerSavingEnabled) 2000L else 1000L
                delay(intervalMs)
                elapsedSeconds += intervalMs / 1000L

                val down = proxyServer.bytesDown.get()
                val up = proxyServer.bytesUp.get()
                val total = down + up
                val deltaBytes = (total - lastTotalBytes).coerceAtLeast(0L)
                lastTotalBytes = total

                val mbps = (deltaBytes * 8f) / (intervalMs / 1000f) / 1_000_000f
                if (history.size >= 20) history.removeFirst()
                history.addLast(mbps)

                wifiDirectBridge.requestGroupSnapshot()

                val (_, sourceLabel) = networkMonitor.resolveUpstreamNetwork(currentConfig.wifiSharingEnabled)
                WifiShareBridgeBus.update {
                    it.copy(
                        bytesDown = down,
                        bytesUp = up,
                        currentSpeedMbps = mbps,
                        activeProxyConnections = proxyServer.activeConnections.get(),
                        throughputHistoryMbps = history.toList(),
                        uptimeSeconds = elapsedSeconds,
                        activeRoutingSource = sourceLabel,
                    )
                }
            }
        }
    }

    private fun stopSharing() {
        telemetryJob?.cancel()
        configObserverJob?.cancel()
        releaseWifiLock()
        proxyServer.stop()
        wifiDirectBridge.stopGroup()
        WifiShareBridgeBus.reset()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @Suppress("DEPRECATION")
    private fun applyWifiLock(config: RouterConfig) {
        releaseWifiLock()
        if (config.powerSavingEnabled) {
            // In power saving mode, avoid holding high-power Wi-Fi locks
            return
        }
        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val lockMode = if (config.prioritizeTrafficEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            WifiManager.WIFI_MODE_FULL_LOW_LATENCY
        } else {
            WifiManager.WIFI_MODE_FULL_HIGH_PERF
        }
        runCatching {
            wifiLock = wifiManager.createWifiLock(lockMode, "RoteadorWiFi:BridgeLock").apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun releaseWifiLock() {
        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        }
        wifiLock = null
    }

    private fun computeBandLabel(config: RouterConfig, supportsWifi6: Boolean, supports5GHz: Boolean): String {
        return when {
            config.wifi6Enabled && supportsWifi6 && supports5GHz -> "Wi-Fi 6 (5 GHz)"
            config.wifi6Enabled && supports5GHz -> "5 GHz (802.11ac)"
            else -> "2.4 GHz (Compatível)"
        }
    }

    private fun computeSecurityLabel(config: RouterConfig): String {
        return if (config.protectedFramesEnabled) {
            "WPA2/WPA3 • PMF Ativo"
        } else {
            "WPA2-PSK Padrão"
        }
    }

    private fun computeQosLabel(config: RouterConfig): String {
        return when {
            config.powerSavingEnabled -> "Economia de Bateria"
            config.prioritizeTrafficEnabled -> "Baixa Latência (QoS)"
            else -> "Balanceado"
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(contentText: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(contentText))
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, WifiShareService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_router)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(contentText)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.notification_action_stop), stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "wifi_share_channel"
        private const val NOTIFICATION_ID = 4201
        const val ACTION_START = "com.example.action.START_WIFI_SHARE"
        const val ACTION_STOP = "com.example.action.STOP_WIFI_SHARE"

        fun start(context: Context) {
            val intent = Intent(context, WifiShareService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WifiShareService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
