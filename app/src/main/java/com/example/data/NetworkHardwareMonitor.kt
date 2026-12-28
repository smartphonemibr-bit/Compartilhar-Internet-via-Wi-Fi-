package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.example.model.HardwareCapabilities
import com.example.model.UpstreamStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.Inet4Address
import java.net.NetworkInterface

class NetworkHardwareMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val _hardwareCapabilities = MutableStateFlow(readHardwareCapabilities())
    val hardwareCapabilities: StateFlow<HardwareCapabilities> = _hardwareCapabilities.asStateFlow()

    private val _upstreamStatus = MutableStateFlow(UpstreamStatus())
    val upstreamStatus: StateFlow<UpstreamStatus> = _upstreamStatus.asStateFlow()

    @Volatile
    var activeWifiNetwork: Network? = null
        private set

    @Volatile
    var activeCellularNetwork: Network? = null
        private set

    private var registered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshNetworks()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            refreshNetworks()
        }

        override fun onLost(network: Network) {
            if (network == activeWifiNetwork) activeWifiNetwork = null
            if (network == activeCellularNetwork) activeCellularNetwork = null
            refreshNetworks()
        }
    }

    fun startMonitoring() {
        if (!registered) {
            try {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                connectivityManager.registerNetworkCallback(request, networkCallback)
                registered = true
            } catch (_: SecurityException) {
            }
        }
        refreshAll()
    }

    fun stopMonitoring() {
        if (registered) {
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback)
            } catch (_: Exception) {
            }
            registered = false
        }
    }

    fun refreshAll() {
        _hardwareCapabilities.value = readHardwareCapabilities()
        refreshNetworks()
    }

    fun resolveUpstreamNetwork(preferWifi: Boolean): Pair<Network?, String> {
        val wifi = activeWifiNetwork
        val cell = activeCellularNetwork
        return if (preferWifi) {
            when {
                wifi != null -> wifi to "Wi-Fi Compartilhado"
                cell != null -> cell to "Dados Móveis (Backup)"
                else -> connectivityManager.activeNetwork to "Rede Padrão"
            }
        } else {
            when {
                cell != null -> cell to "Dados Móveis"
                else -> null to "Dados Móveis Indisponíveis"
            }
        }
    }

    private fun readHardwareCapabilities(): HardwareCapabilities {
        val supportsWifi6 = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { wifiManager.isWifiStandardSupported(ScanResult.WIFI_STANDARD_11AX) }
                .getOrDefault(false)
        } else {
            false
        }
        val supports5GHz = runCatching { wifiManager.is5GHzBandSupported }.getOrDefault(false)
        val supports6GHz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { wifiManager.is6GHzBandSupported }.getOrDefault(false)
        } else {
            false
        }
        val supportsDirect = appContext.packageManager.hasSystemFeature(
            PackageManager.FEATURE_WIFI_DIRECT
        )
        val wifiEnabled = runCatching { wifiManager.isWifiEnabled }.getOrDefault(false)

        return HardwareCapabilities(
            supportsWifi6 = supportsWifi6,
            supports5GHz = supports5GHz,
            supports6GHz = supports6GHz,
            supportsWifiDirect = supportsDirect,
            isWifiEnabled = wifiEnabled,
        )
    }

    @Suppress("DEPRECATION")
    private fun refreshNetworks() {
        var wifiNet: Network? = null
        var cellNet: Network? = null
        var wifiCaps: NetworkCapabilities? = null

        val allNetworks = runCatching { connectivityManager.allNetworks }.getOrDefault(emptyArray())
        for (net in allNetworks) {
            val caps = connectivityManager.getNetworkCapabilities(net) ?: continue
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            if (!hasInternet) continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && wifiNet == null) {
                wifiNet = net
                wifiCaps = caps
            }
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) && cellNet == null) {
                cellNet = net
            }
        }

        // Also check activeNetwork as fallback
        val activeNet = connectivityManager.activeNetwork
        val activeCaps = activeNet?.let { connectivityManager.getNetworkCapabilities(it) }
        if (wifiNet == null && activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
            wifiNet = activeNet
            wifiCaps = activeCaps
        }
        if (cellNet == null && activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) {
            cellNet = activeNet
        }

        activeWifiNetwork = wifiNet
        activeCellularNetwork = cellNet

        var ssid: String? = null
        var freq = 0
        var linkSpeed = 0

        if (wifiNet != null) {
            val transportInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                wifiCaps?.transportInfo as? WifiInfo
            } else {
                null
            }
            val info = transportInfo ?: runCatching { wifiManager.connectionInfo }.getOrNull()
            if (info != null) {
                val rawSsid = info.ssid?.removePrefix("\"")?.removeSuffix("\"")
                ssid = if (rawSsid.isNullOrBlank() || rawSsid == "<unknown ssid>") {
                    "Rede Wi-Fi Conectada"
                } else {
                    rawSsid
                }
                freq = info.frequency
                linkSpeed = info.linkSpeed.coerceAtLeast(0)
            }
        }

        _hardwareCapabilities.value = readHardwareCapabilities()
        _upstreamStatus.value = UpstreamStatus(
            wifiConnected = wifiNet != null,
            wifiSsid = ssid,
            wifiFrequencyMhz = freq,
            wifiLinkSpeedMbps = linkSpeed,
            cellularConnected = cellNet != null,
            cellularLabel = if (cellNet != null) "Dados Móveis Ativos" else "Dados Móveis Inativos",
            localIpAddress = resolveLocalIpv4Address(),
        )
    }

    private fun resolveLocalIpv4Address(): String {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            interfaces
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .firstOrNull { !it.isLoopbackAddress }
                ?.hostAddress ?: "0.0.0.0"
        }.getOrDefault("0.0.0.0")
    }
}
