package com.example.service

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pGroup
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.ConnectedPeer
import com.example.model.RouterConfig

class WifiDirectBridgeManager(context: Context) {
    private val appContext = context.applicationContext
    private val manager: WifiP2pManager? =
        appContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var channel: WifiP2pManager.Channel? = null
    private var receiverRegistered = false

    private var onGroupChangedCallback: ((String, String, List<ConnectedPeer>) -> Unit)? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION,
                WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION -> {
                    requestGroupSnapshot()
                }
            }
        }
    }

    fun initialize(onGroupUpdated: (String, String, List<ConnectedPeer>) -> Unit) {
        onGroupChangedCallback = onGroupUpdated
        if (channel == null && manager != null) {
            channel = manager.initialize(appContext, Looper.getMainLooper(), null)
        }
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            }
            ContextCompat.registerReceiver(
                appContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
    }

    @SuppressLint("MissingPermission")
    fun startGroup(
        config: RouterConfig,
        supports5GHz: Boolean,
        onStarted: (ssid: String, passphrase: String) -> Unit,
        onError: (String) -> Unit,
    ) {
        val p2p = manager
        val ch = channel
        if (p2p == null || ch == null) {
            onError("Wi-Fi Direct não disponível neste dispositivo.")
            return
        }

        // Remove any stale group before creating a fresh one with updated config
        p2p.removeGroup(ch, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                createConfiguredGroup(p2p, ch, config, supports5GHz, onStarted, onError)
            }

            override fun onFailure(reason: Int) {
                // Often means no group existed; proceed to createGroup
                createConfiguredGroup(p2p, ch, config, supports5GHz, onStarted, onError)
            }
        })
    }

    @SuppressLint("MissingPermission")
    private fun createConfiguredGroup(
        p2p: WifiP2pManager,
        ch: WifiP2pManager.Channel,
        config: RouterConfig,
        supports5GHz: Boolean,
        onStarted: (ssid: String, passphrase: String) -> Unit,
        onError: (String) -> Unit,
    ) {
        try {
            val listener = object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    requestGroupSnapshot(fallbackSsid = config.directSsid, fallbackPass = config.passphrase) { ssid, pass ->
                        onStarted(ssid, pass)
                    }
                }

                override fun onFailure(reason: Int) {
                    val reasonText = when (reason) {
                        WifiP2pManager.P2P_UNSUPPORTED -> "Wi-Fi Direct não suportado pelo hardware."
                        WifiP2pManager.BUSY -> "Controlador Wi-Fi ocupado. Tente novamente em instantes."
                        else -> "Falha ao criar grupo Wi-Fi Direct (código $reason). Verifique se o Wi-Fi está ligado."
                    }
                    onError(reasonText)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val band = if (config.wifi6Enabled && supports5GHz) {
                    WifiP2pConfig.GROUP_OWNER_BAND_5GHZ
                } else {
                    WifiP2pConfig.GROUP_OWNER_BAND_2GHZ
                }
                val p2pConfig = WifiP2pConfig.Builder()
                    .setNetworkName(config.directSsid)
                    .setPassphrase(config.passphrase)
                    .setGroupOperatingBand(band)
                    .build()
                p2p.createGroup(ch, p2pConfig, listener)
            } else {
                p2p.createGroup(ch, listener)
            }
        } catch (sec: SecurityException) {
            onError("Permissão de Wi-Fi próximo necessária para iniciar a ponte.")
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Erro inesperado ao configurar grupo Wi-Fi Direct.")
        }
    }

    @SuppressLint("MissingPermission")
    fun requestGroupSnapshot(
        fallbackSsid: String = "",
        fallbackPass: String = "",
        onResolved: ((String, String) -> Unit)? = null,
    ) {
        val p2p = manager ?: return
        val ch = channel ?: return
        try {
            p2p.requestGroupInfo(ch) { group: WifiP2pGroup? ->
                if (group != null) {
                    val ssid = group.networkName ?: fallbackSsid
                    val pass = group.passphrase ?: fallbackPass
                    val peers = group.clientList.orEmpty().map { dev ->
                        ConnectedPeer(
                            deviceName = dev.deviceName.ifBlank { "Dispositivo Wi-Fi" },
                            deviceAddress = dev.deviceAddress.orEmpty(),
                            statusLabel = mapDeviceStatus(dev.status),
                            isActiveClient = dev.status == WifiP2pDevice.CONNECTED,
                        )
                    }
                    onGroupChangedCallback?.invoke(ssid, pass, peers)
                    onResolved?.invoke(ssid, pass)
                } else if (fallbackSsid.isNotBlank()) {
                    onResolved?.invoke(fallbackSsid, fallbackPass)
                }
            }
        } catch (_: SecurityException) {
        }
    }

    @SuppressLint("MissingPermission")
    fun stopGroup() {
        val p2p = manager ?: return
        val ch = channel ?: return
        runCatching { p2p.removeGroup(ch, null) }
    }

    fun release() {
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(receiver) }
            receiverRegistered = false
        }
    }

    private fun mapDeviceStatus(status: Int): String = when (status) {
        WifiP2pDevice.CONNECTED -> "Conectado"
        WifiP2pDevice.INVITED -> "Convidado"
        WifiP2pDevice.AVAILABLE -> "Disponível"
        WifiP2pDevice.FAILED -> "Falhou"
        else -> "Desconectado"
    }
}
