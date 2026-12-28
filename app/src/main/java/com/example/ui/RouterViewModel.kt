package com.example.ui

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NetworkHardwareMonitor
import com.example.data.RouterPreferencesRepository
import com.example.model.HardwareCapabilities
import com.example.model.RouterConfig
import com.example.model.RouterRuntimeState
import com.example.model.RouterStatus
import com.example.model.UpstreamStatus
import com.example.service.WifiShareBridgeBus
import com.example.service.WifiShareService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RouterUiState(
    val config: RouterConfig = RouterConfig(),
    val hardware: HardwareCapabilities = HardwareCapabilities(),
    val upstream: UpstreamStatus = UpstreamStatus(),
    val runtime: RouterRuntimeState = RouterRuntimeState(),
    val hasWifiPermission: Boolean = false,
    val showQrDialog: Boolean = false,
    val showEditNetworkDialog: Boolean = false,
    val snackbarMessage: String? = null,
)

class RouterViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferencesRepo = RouterPreferencesRepository(appContext)
    private val networkMonitor = NetworkHardwareMonitor(appContext)

    private val hasWifiPermissionFlow = MutableStateFlow(checkWifiPermission(appContext))
    private val showQrDialogFlow = MutableStateFlow(false)
    private val showEditNetworkDialogFlow = MutableStateFlow(false)
    private val snackbarMessageFlow = MutableStateFlow<String?>(null)

    private var userManuallyStopped = false

    val uiState: StateFlow<RouterUiState> = combine(
        preferencesRepo.configFlow,
        networkMonitor.hardwareCapabilities,
        networkMonitor.upstreamStatus,
        WifiShareBridgeBus.runtimeState,
        combine(
            hasWifiPermissionFlow,
            showQrDialogFlow,
            showEditNetworkDialogFlow,
            snackbarMessageFlow,
        ) { hasPerm, showQr, showEdit, snackbar ->
            UiOverlayState(hasPerm, showQr, showEdit, snackbar)
        },
    ) { config, hw, upstream, runtime, overlay ->
        RouterUiState(
            config = config,
            hardware = hw,
            upstream = upstream,
            runtime = runtime,
            hasWifiPermission = overlay.hasPerm,
            showQrDialog = overlay.showQr,
            showEditNetworkDialog = overlay.showEdit,
            snackbarMessage = overlay.snackbar,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RouterUiState(hasWifiPermission = checkWifiPermission(appContext)),
    )

    init {
        networkMonitor.startMonitoring()
        viewModelScope.launch {
            preferencesRepo.ensurePassphraseInitialized()
        }
        viewModelScope.launch {
            combine(
                preferencesRepo.configFlow,
                networkMonitor.upstreamStatus,
                hasWifiPermissionFlow,
                WifiShareBridgeBus.runtimeState,
            ) { config, upstream, hasPerm, runtime ->
                AutoStartTrigger(config, upstream, hasPerm, runtime.status)
            }.collect { trigger ->
                if (trigger.config.autoRouterEnabled &&
                    trigger.hasPerm &&
                    trigger.upstream.wifiConnected &&
                    trigger.status == RouterStatus.INACTIVE &&
                    !userManuallyStopped
                ) {
                    WifiShareService.start(appContext)
                }
            }
        }
    }

    override fun onCleared() {
        networkMonitor.stopMonitoring()
        super.onCleared()
    }

    fun refreshPermissionsAndNetwork() {
        hasWifiPermissionFlow.value = checkWifiPermission(appContext)
        networkMonitor.refreshAll()
    }

    fun toggleRouter() {
        val currentStatus = WifiShareBridgeBus.runtimeState.value.status
        if (currentStatus == RouterStatus.ACTIVE || currentStatus == RouterStatus.STARTING) {
            userManuallyStopped = true
            WifiShareService.stop(appContext)
        } else {
            if (!checkWifiPermission(appContext)) {
                snackbarMessageFlow.value =
                    "Conceda a permissão de dispositivos Wi-Fi próximos para iniciar a ponte."
                return
            }
            userManuallyStopped = false
            WifiShareService.start(appContext)
        }
    }

    fun openSystemHotspotSettings() {
        val tetherIntent = Intent().apply {
            setClassName(
                "com.android.settings",
                "com.android.settings.TetherSettings",
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            appContext.startActivity(tetherIntent)
            true
        }.getOrDefault(false)

        if (!launched) {
            val fallback = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { appContext.startActivity(fallback) }
        }
    }

    fun openWifiSettings() {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }
    }

    fun setAutoRouterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setAutoRouterEnabled(enabled)
            if (enabled) {
                userManuallyStopped = false
                snackbarMessageFlow.value =
                    "Roteador automático ativado. O Compartilhamento de Wi-Fi foi ativado automaticamente."
            }
        }
    }

    fun setWifi6Enabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setWifi6Enabled(enabled)
            notifyRestartIfActive()
        }
    }

    fun setProtectedFramesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setProtectedFramesEnabled(enabled)
            notifyRestartIfActive()
        }
    }

    fun setPowerSavingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setPowerSavingEnabled(enabled)
        }
    }

    fun setWifiSharingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (uiState.value.config.autoRouterEnabled && !enabled) {
                snackbarMessageFlow.value =
                    "O Compartilhamento de Wi-Fi permanece ativo enquanto o Roteador automático estiver ativado."
                return@launch
            }
            preferencesRepo.setWifiSharingEnabled(enabled)
        }
    }

    fun setPrioritizeTrafficEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setPrioritizeTrafficEnabled(enabled)
        }
    }

    fun updateNetworkSettings(ssid: String, passphrase: String, proxyPort: Int) {
        viewModelScope.launch {
            preferencesRepo.updateNetworkSettings(ssid, passphrase, proxyPort)
            showEditNetworkDialogFlow.value = false
            if (WifiShareBridgeBus.runtimeState.value.status == RouterStatus.ACTIVE) {
                WifiShareService.stop(appContext)
                WifiShareService.start(appContext)
            }
            snackbarMessageFlow.value = "Configurações de rede atualizadas."
        }
    }

    fun setShowQrDialog(show: Boolean) {
        showQrDialogFlow.value = show
    }

    fun setShowEditNetworkDialog(show: Boolean) {
        showEditNetworkDialogFlow.value = show
    }

    fun showMessage(msg: String) {
        snackbarMessageFlow.value = msg
    }

    fun clearSnackbar() {
        snackbarMessageFlow.value = null
    }

    private fun notifyRestartIfActive() {
        if (WifiShareBridgeBus.runtimeState.value.status == RouterStatus.ACTIVE) {
            WifiShareService.stop(appContext)
            WifiShareService.start(appContext)
        }
    }

    private data class UiOverlayState(
        val hasPerm: Boolean,
        val showQr: Boolean,
        val showEdit: Boolean,
        val snackbar: String?,
    )

    private data class AutoStartTrigger(
        val config: RouterConfig,
        val upstream: UpstreamStatus,
        val hasPerm: Boolean,
        val status: RouterStatus,
    )

    companion object {
        fun requiredRuntimePermissions(): Array<String> {
            val perms = mutableListOf<String>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.NEARBY_WIFI_DEVICES)
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                perms.add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            return perms.toTypedArray()
        }

        fun checkWifiPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.NEARBY_WIFI_DEVICES,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
    }
}
