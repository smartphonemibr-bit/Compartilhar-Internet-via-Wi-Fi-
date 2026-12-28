package com.example.model

enum class RouterStatus {
    INACTIVE,
    STARTING,
    ACTIVE,
    ERROR,
}

data class RouterConfig(
    val ssid: String = "RoteadorBridge",
    val passphrase: String = "",
    val proxyPort: Int = 8282,
    val autoRouterEnabled: Boolean = false,
    val wifi6Enabled: Boolean = true,
    val protectedFramesEnabled: Boolean = true,
    val powerSavingEnabled: Boolean = false,
    val wifiSharingEnabled: Boolean = true,
    val prioritizeTrafficEnabled: Boolean = true,
) {
    /**
     * Android Wi-Fi Direct requires Group Owner network names to start with "DIRECT-xy-".
     */
    val directSsid: String
        get() {
            val sanitized = ssid.trim().replace(Regex("[^A-Za-z0-9_-]"), "")
                .ifEmpty { "Bridge" }
            val prefixed = if (sanitized.startsWith("DIRECT-")) sanitized else "DIRECT-RW-$sanitized"
            return prefixed.take(32)
        }
}

data class HardwareCapabilities(
    val supportsWifi6: Boolean = false,
    val supports5GHz: Boolean = false,
    val supports6GHz: Boolean = false,
    val supportsWifiDirect: Boolean = true,
    val isWifiEnabled: Boolean = false,
)

data class UpstreamStatus(
    val wifiConnected: Boolean = false,
    val wifiSsid: String? = null,
    val wifiFrequencyMhz: Int = 0,
    val wifiLinkSpeedMbps: Int = 0,
    val cellularConnected: Boolean = false,
    val cellularLabel: String = "Dados Móveis",
    val localIpAddress: String = "0.0.0.0",
) {
    val hasAnyInternet: Boolean
        get() = wifiConnected || cellularConnected
}

data class ConnectedPeer(
    val deviceName: String,
    val deviceAddress: String,
    val statusLabel: String,
    val isActiveClient: Boolean = true,
)

data class RouterRuntimeState(
    val status: RouterStatus = RouterStatus.INACTIVE,
    val errorMessage: String? = null,
    val activeSsid: String = "",
    val activePassphrase: String = "",
    val gatewayIp: String = "192.168.49.1",
    val proxyPort: Int = 8282,
    val bytesDown: Long = 0L,
    val bytesUp: Long = 0L,
    val currentSpeedMbps: Float = 0f,
    val activeProxyConnections: Int = 0,
    val throughputHistoryMbps: List<Float> = emptyList(),
    val connectedPeers: List<ConnectedPeer> = emptyList(),
    val effectiveBandLabel: String = "2.4 GHz / 5 GHz",
    val effectiveSecurityLabel: String = "WPA2/WPA3 (PMF)",
    val effectiveQosLabel: String = "Baixa Latência",
    val activeRoutingSource: String = "Aguardando",
    val uptimeSeconds: Long = 0L,
)
