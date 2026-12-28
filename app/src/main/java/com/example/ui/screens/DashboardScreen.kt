package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.RouterUiState
import com.example.ui.components.NetworkCredentialsCard
import com.example.ui.components.PermissionBannerCard
import com.example.ui.components.QuickAdvancedSummaryCard
import com.example.ui.components.RouterPowerHeroCard
import com.example.ui.components.UpstreamSourceCard

@Composable
fun DashboardScreen(
    uiState: RouterUiState,
    onRequestPermissions: () -> Unit,
    onToggleRouter: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenSystemHotspot: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onEditNetwork: () -> Unit,
    onNavigateToAdvanced: () -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!uiState.hasWifiPermission) {
            item(key = "permission_banner") {
                PermissionBannerCard(
                    onGrantClick = onRequestPermissions,
                    modifier = Modifier.widthIn(max = 680.dp),
                )
            }
        }

        item(key = "hero_card") {
            RouterPowerHeroCard(
                runtime = uiState.runtime,
                config = uiState.config,
                onToggleRouter = onToggleRouter,
                onOpenQr = onOpenQr,
                onOpenSystemHotspot = onOpenSystemHotspot,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }

        item(key = "upstream_card") {
            UpstreamSourceCard(
                upstream = uiState.upstream,
                config = uiState.config,
                onOpenWifiSettings = onOpenWifiSettings,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }

        item(key = "credentials_card") {
            NetworkCredentialsCard(
                config = uiState.config,
                runtime = uiState.runtime,
                onEditClick = onEditNetwork,
                onCopied = onCopied,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }

        item(key = "quick_advanced_card") {
            QuickAdvancedSummaryCard(
                config = uiState.config,
                onNavigateToAdvanced = onNavigateToAdvanced,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }
    }
}
