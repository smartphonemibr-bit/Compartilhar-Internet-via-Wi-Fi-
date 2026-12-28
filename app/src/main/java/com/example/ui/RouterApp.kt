package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.EditNetworkDialog
import com.example.ui.components.QrCodeDialog
import com.example.ui.screens.AdvancedScreen
import com.example.ui.screens.ConnectionsScreen
import com.example.ui.screens.DashboardScreen

enum class RouterTab(val route: String) {
    HOME("painel"),
    CONNECTIONS("conexoes"),
    ADVANCED("avancado"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterApp(
    viewModel: RouterViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(RouterTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshPermissionsAndNetwork()
    }

    // Handle system back from secondary tabs to Home tab
    BackHandler(enabled = currentTab != RouterTab.HOME) {
        currentTab = RouterTab.HOME
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        RouterTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail {
                        RouterTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        RouterTab.HOME -> DashboardScreen(
                            uiState = uiState,
                            onRequestPermissions = {
                                permissionLauncher.launch(RouterViewModel.requiredRuntimePermissions())
                            },
                            onToggleRouter = viewModel::toggleRouter,
                            onOpenQr = { viewModel.setShowQrDialog(true) },
                            onOpenSystemHotspot = viewModel::openSystemHotspotSettings,
                            onOpenWifiSettings = viewModel::openWifiSettings,
                            onEditNetwork = { viewModel.setShowEditNetworkDialog(true) },
                            onNavigateToAdvanced = { currentTab = RouterTab.ADVANCED },
                            onCopied = viewModel::showMessage,
                        )
                        RouterTab.CONNECTIONS -> ConnectionsScreen(
                            uiState = uiState,
                        )
                        RouterTab.ADVANCED -> AdvancedScreen(
                            uiState = uiState,
                            onAutoRouterChange = viewModel::setAutoRouterEnabled,
                            onWifi6Change = viewModel::setWifi6Enabled,
                            onProtectedFramesChange = viewModel::setProtectedFramesEnabled,
                            onPowerSavingChange = viewModel::setPowerSavingEnabled,
                            onWifiSharingChange = viewModel::setWifiSharingEnabled,
                            onPrioritizeTrafficChange = viewModel::setPrioritizeTrafficEnabled,
                        )
                    }
                }
            }
        }
    }

    if (uiState.showQrDialog) {
        val displaySsid = uiState.runtime.activeSsid.ifBlank { uiState.config.directSsid }
        val displayPass = uiState.runtime.activePassphrase.ifBlank { uiState.config.passphrase }
        QrCodeDialog(
            ssid = displaySsid,
            passphrase = displayPass,
            gatewayIp = uiState.runtime.gatewayIp,
            proxyPort = uiState.config.proxyPort,
            onDismiss = { viewModel.setShowQrDialog(false) },
        )
    }

    if (uiState.showEditNetworkDialog) {
        EditNetworkDialog(
            initialSsid = uiState.config.ssid,
            initialPassphrase = uiState.config.passphrase,
            initialPort = uiState.config.proxyPort,
            onDismiss = { viewModel.setShowEditNetworkDialog(false) },
            onSave = viewModel::updateNetworkSettings,
        )
    }
}

@Composable
private fun TabIcon(tab: RouterTab, selected: Boolean) {
    val icon = when (tab) {
        RouterTab.HOME -> if (selected) Icons.Filled.Router else Icons.Outlined.Router
        RouterTab.CONNECTIONS -> if (selected) Icons.Filled.Devices else Icons.Outlined.Devices
        RouterTab.ADVANCED -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
    }
    Icon(imageVector = icon, contentDescription = tabLabel(tab))
}

@Composable
private fun tabLabel(tab: RouterTab): String = when (tab) {
    RouterTab.HOME -> stringResource(R.string.nav_home)
    RouterTab.CONNECTIONS -> stringResource(R.string.nav_devices)
    RouterTab.ADVANCED -> stringResource(R.string.nav_advanced)
}
