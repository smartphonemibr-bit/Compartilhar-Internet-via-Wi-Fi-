package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HighlightOff
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.HardwareCapabilities
import com.example.ui.RouterUiState
import com.example.ui.components.AdvancedFeatureToggleCard

@Composable
fun AdvancedScreen(
    uiState: RouterUiState,
    onAutoRouterChange: (Boolean) -> Unit,
    onWifi6Change: (Boolean) -> Unit,
    onProtectedFramesChange: (Boolean) -> Unit,
    onPowerSavingChange: (Boolean) -> Unit,
    onWifiSharingChange: (Boolean) -> Unit,
    onPrioritizeTrafficChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = uiState.config
    val hw = uiState.hardware

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "advanced_header") {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.advanced_section_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = "Ajuste compatibilidade, segurança, economia de energia e prioridade de rede.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Roteador automático (governs the auto-enable lock rule for Compartilhamento de Wi-Fi)
        item(key = "auto_router") {
            AdvancedFeatureToggleCard(
                icon = Icons.Default.AutoMode,
                title = stringResource(R.string.feature_auto_router_title),
                description = stringResource(R.string.feature_auto_router_desc),
                checked = config.autoRouterEnabled,
                badgeText = if (config.autoRouterEnabled) "Ativo • Inicia ponte ao conectar Wi-Fi" else null,
                testTag = "switch_auto_router",
                onCheckedChange = onAutoRouterChange,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }

        // 1. Aceitar o padrão Wi-Fi 6
        item(key = "wifi_6") {
            AdvancedFeatureToggleCard(
                icon = Icons.Default.Wifi,
                title = stringResource(R.string.feature_wifi6_title),
                description = stringResource(R.string.feature_wifi6_desc),
                checked = config.wifi6Enabled,
                badgeText = if (hw.supportsWifi6) {
                    "Hardware compatível com Wi-Fi 6 (802.11ax)"
                } else {
                    "Hardware operando até ${if (hw.supports5GHz) "5 GHz (802.11ac)" else "2.4 GHz"}"
                },
                badgeIsWarning = !hw.supportsWifi6 && config.wifi6Enabled,
                testTag = "switch_wifi6",
                onCheckedChange = onWifi6Change,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }

        // 2. Quadros de gerenciamento protegido
        item(key = "protected_frames") {
            AdvancedFeatureToggleCard(
                icon = Icons.Default.Security,
                title = stringResource(R.string.feature_pmf_title),
                description = stringResource(R.string.feature_pmf_desc),
                checked = config.protectedFramesEnabled,
                badgeText = if (config.protectedFramesEnabled) "802.11w PMF Ativado" else "Modo Compatibilidade Legado",
                testTag = "switch_protected_frames",
                onCheckedChange = onProtectedFramesChange,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }

        // 3. Modo economia de energia
        item(key = "power_saving") {
            AdvancedFeatureToggleCard(
                icon = Icons.Default.BatterySaver,
                title = stringResource(R.string.feature_power_saving_title),
                description = stringResource(R.string.feature_power_saving_desc),
                checked = config.powerSavingEnabled,
                badgeText = if (config.powerSavingEnabled) {
                    "Análise reduzida • Pode limitar jogos e streaming"
                } else {
                    null
                },
                badgeIsWarning = config.powerSavingEnabled,
                testTag = "switch_power_saving",
                onCheckedChange = onPowerSavingChange,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }

        // 4. Compartilhamento de Wi-Fi
        item(key = "wifi_sharing") {
            AdvancedFeatureToggleCard(
                icon = Icons.Default.WifiTethering,
                title = stringResource(R.string.feature_wifi_sharing_title),
                description = stringResource(R.string.feature_wifi_sharing_desc),
                checked = config.wifiSharingEnabled,
                enabled = !config.autoRouterEnabled,
                badgeText = if (config.autoRouterEnabled) {
                    stringResource(R.string.feature_wifi_sharing_locked_note)
                } else if (config.wifiSharingEnabled) {
                    "Roteando Wi-Fi + Dados Móveis"
                } else {
                    "Roteando apenas Dados Móveis"
                },
                testTag = "switch_wifi_sharing",
                onCheckedChange = onWifiSharingChange,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }

        // 5. Priorizar tráfego
        item(key = "prioritize_traffic") {
            AdvancedFeatureToggleCard(
                icon = Icons.Default.Speed,
                title = stringResource(R.string.feature_prioritize_traffic_title),
                description = stringResource(R.string.feature_prioritize_traffic_desc),
                checked = config.prioritizeTrafficEnabled,
                badgeText = if (config.prioritizeTrafficEnabled) {
                    "QoS IPTOS_LOWDELAY + TCP_NODELAY ativo"
                } else {
                    null
                },
                testTag = "switch_prioritize_traffic",
                onCheckedChange = onPrioritizeTrafficChange,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }

        item(key = "hardware_diagnostics") {
            HardwareDiagnosticsCard(
                hardware = hw,
                modifier = Modifier.widthIn(max = 680.dp),
            )
        }
    }
}

@Composable
private fun HardwareDiagnosticsCard(
    hardware: HardwareCapabilities,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.hardware_diagnostics_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            CapabilityRow("Padrão Wi-Fi 6 (802.11ax)", hardware.supportsWifi6)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CapabilityRow("Banda de 5 GHz", hardware.supports5GHz)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CapabilityRow("Banda de 6 GHz (Wi-Fi 6E)", hardware.supports6GHz)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CapabilityRow("Wi-Fi Direct (Ponte P2P)", hardware.supportsWifiDirect)
        }
    }
}

@Composable
private fun CapabilityRow(label: String, supported: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (supported) Icons.Default.CheckCircle else Icons.Default.HighlightOff,
                contentDescription = null,
                tint = if (supported) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (supported) "Suportado" else "Indisponível",
                style = MaterialTheme.typography.labelMedium,
                color = if (supported) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
