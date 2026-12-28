package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.RouterConfig
import com.example.model.RouterRuntimeState
import com.example.model.RouterStatus
import com.example.model.UpstreamStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Locale

fun copyTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.getDefault(), "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.getDefault(), "%.2f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.getDefault(), "%.2f GB", gb)
}

fun formatUptime(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    }
}

@Composable
fun PermissionBannerCard(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    text = stringResource(R.string.permission_banner_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            Text(
                text = stringResource(R.string.permission_banner_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f),
            )
            Button(
                onClick = onGrantClick,
                modifier = Modifier.testTag("grant_wifi_permission_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
            ) {
                Text(stringResource(R.string.permission_grant_button))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RouterPowerHeroCard(
    runtime: RouterRuntimeState,
    config: RouterConfig,
    onToggleRouter: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenSystemHotspot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isActive = runtime.status == RouterStatus.ACTIVE
    val isStarting = runtime.status == RouterStatus.STARTING
    val isError = runtime.status == RouterStatus.ERROR

    val accentColor by animateColorAsState(
        targetValue = when {
            isActive -> MaterialTheme.colorScheme.secondary
            isStarting -> MaterialTheme.colorScheme.primary
            isError -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = spring(),
        label = "HeroAccentColor",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "PulseTransition")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "PulseRing",
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_router_hero_1798491244987)
    } else {
        null
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) accentColor.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle hero artwork backdrop
            AsyncImage(
                model = R.drawable.img_router_hero_1798491244987,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                alpha = if (isActive) 0.34f else 0.16f,
                modifier = Modifier
                    .matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusBadgePill(status = runtime.status, accentColor = accentColor)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (runtime.status) {
                                RouterStatus.ACTIVE -> stringResource(R.string.status_active)
                                RouterStatus.STARTING -> stringResource(R.string.status_starting)
                                RouterStatus.ERROR -> stringResource(R.string.status_error)
                                RouterStatus.INACTIVE -> stringResource(R.string.status_inactive)
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isActive) {
                                "${runtime.activeRoutingSource} • ${formatUptime(runtime.uptimeSeconds)}"
                            } else {
                                stringResource(R.string.hero_subtitle)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Tactile Power Button with animated radar pulse
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(84.dp),
                    ) {
                        if (isActive || isStarting) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val radius = (size.minDimension / 2f) * (0.72f + 0.28f * pulseFraction)
                                drawCircle(
                                    color = accentColor.copy(alpha = (1f - pulseFraction) * 0.45f),
                                    radius = radius,
                                    style = Stroke(width = 3.dp.toPx()),
                                )
                            }
                        }
                        Surface(
                            onClick = onToggleRouter,
                            shape = CircleShape,
                            color = if (isActive) accentColor else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (isActive) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            tonalElevation = 6.dp,
                            modifier = Modifier
                                .size(68.dp)
                                .testTag("toggle_router_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isStarting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 3.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PowerSettingsNew,
                                        contentDescription = if (isActive) {
                                            stringResource(R.string.action_turn_off)
                                        } else {
                                            stringResource(R.string.action_turn_on)
                                        },
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isError && !runtime.errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = runtime.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                // Active configuration telemetry chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TelemetryChip(
                        icon = Icons.Default.Wifi,
                        label = if (config.wifi6Enabled) "Wi-Fi 6 / 5 GHz" else "2.4 GHz Padrão",
                    )
                    TelemetryChip(
                        icon = Icons.Default.Shield,
                        label = if (config.protectedFramesEnabled) "PMF Ativo" else "WPA2-PSK",
                    )
                    TelemetryChip(
                        icon = if (config.powerSavingEnabled) Icons.Default.BatteryChargingFull else Icons.Default.Speed,
                        label = when {
                            config.powerSavingEnabled -> "Economia"
                            config.prioritizeTrafficEnabled -> "QoS Tempo Real"
                            else -> "Balanceado"
                        },
                    )
                }

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onOpenQr,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("show_qr_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_show_qr),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenSystemHotspot,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("system_hotspot_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiTethering,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_open_system_hotspot),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadgePill(
    status: RouterStatus,
    accentColor: Color,
) {
    val label = when (status) {
        RouterStatus.ACTIVE -> "ONLINE"
        RouterStatus.STARTING -> "CONECTANDO"
        RouterStatus.ERROR -> "ATENÇÃO"
        RouterStatus.INACTIVE -> "PRONTO"
    }
    Surface(
        color = accentColor.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
            )
        }
    }
}

@Composable
private fun TelemetryChip(
    icon: ImageVector,
    label: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun UpstreamSourceCard(
    upstream: UpstreamStatus,
    config: RouterConfig,
    onOpenWifiSettings: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.upstream_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (config.wifiSharingEnabled) {
                            stringResource(R.string.upstream_mode_wifi_and_mobile)
                        } else {
                            stringResource(R.string.upstream_mode_mobile_only)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                TextButton(
                    onClick = onOpenWifiSettings,
                    modifier = Modifier.testTag("open_wifi_settings_button"),
                ) {
                    Text("Ajustes Wi-Fi")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                UpstreamTile(
                    icon = Icons.Default.Wifi,
                    title = stringResource(R.string.upstream_wifi),
                    subtitle = if (upstream.wifiConnected) {
                        val band = if (upstream.wifiFrequencyMhz >= 4900) "5 GHz" else "2.4 GHz"
                        "${upstream.wifiSsid ?: "Wi-Fi"} • $band (${upstream.wifiLinkSpeedMbps} Mbps)"
                    } else {
                        "Desconectado"
                    },
                    isHighlighted = upstream.wifiConnected && config.wifiSharingEnabled,
                    modifier = Modifier.weight(1f),
                )
                UpstreamTile(
                    icon = Icons.Default.CellTower,
                    title = stringResource(R.string.upstream_cellular),
                    subtitle = if (upstream.cellularConnected) "Conectado" else "Indisponível",
                    isHighlighted = upstream.cellularConnected &&
                        (!config.wifiSharingEnabled || !upstream.wifiConnected),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun UpstreamTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isHighlighted) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val bgColor = if (isHighlighted) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isHighlighted) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun NetworkCredentialsCard(
    config: RouterConfig,
    runtime: RouterRuntimeState,
    onEditClick: () -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val displaySsid = runtime.activeSsid.ifBlank { config.directSsid }
    val displayPass = runtime.activePassphrase.ifBlank { config.passphrase }
    var showPass by remember { mutableStateOf(false) }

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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Router,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.network_credentials_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_network_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.action_edit_network),
                    )
                }
            }

            CredentialRow(
                label = stringResource(R.string.label_ssid),
                value = displaySsid,
                onCopy = {
                    copyTextToClipboard(context, "SSID", displaySsid)
                    onCopied("SSID copiado")
                },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_password),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (showPass) displayPass else "•".repeat(displayPass.length.coerceAtLeast(8)),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
                IconButton(
                    onClick = { showPass = !showPass },
                    modifier = Modifier.testTag("toggle_password_visibility_button"),
                ) {
                    Icon(
                        imageVector = if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Alternar visibilidade da senha",
                    )
                }
                IconButton(
                    onClick = {
                        copyTextToClipboard(context, "Senha", displayPass)
                        onCopied("Senha copiada")
                    },
                    modifier = Modifier.testTag("copy_password_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copiar senha",
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CredentialRow(
                    label = stringResource(R.string.label_proxy_host),
                    value = runtime.gatewayIp,
                    onCopy = {
                        copyTextToClipboard(context, "Proxy IP", runtime.gatewayIp)
                        onCopied("Endereço Proxy copiado")
                    },
                    modifier = Modifier.weight(1.4f),
                )
                CredentialRow(
                    label = stringResource(R.string.label_proxy_port),
                    value = config.proxyPort.toString(),
                    onCopy = {
                        copyTextToClipboard(context, "Porta", config.proxyPort.toString())
                        onCopied("Porta copiada")
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CredentialRow(
    label: String,
    value: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onCopy) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copiar $label",
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun AdvancedFeatureToggleCard(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean = true,
    badgeText: String? = null,
    badgeIsWarning: Boolean = false,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (checked) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (checked) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!badgeText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (badgeIsWarning) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (!enabled) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (badgeIsWarning) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                            )
                        }
                    }
                }
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

@Composable
fun QuickAdvancedSummaryCard(
    config: RouterConfig,
    onNavigateToAdvanced: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCount = listOf(
        config.wifi6Enabled,
        config.protectedFramesEnabled,
        config.powerSavingEnabled,
        config.wifiSharingEnabled,
        config.prioritizeTrafficEnabled,
    ).count { it }

    Card(
        onClick = onNavigateToAdvanced,
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_advanced_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SettingsEthernet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.advanced_section_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "$activeCount de 5 recursos ativos • Wi-Fi 6, PMF, QoS e Economia",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Abrir Recursos Avançados",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun ThroughputChartCard(
    runtime: RouterRuntimeState,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Tráfego em Tempo Real",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Conexões proxy ativas: ${runtime.activeProxyConnections}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = String.format(Locale.getDefault(), "%.2f Mbps", runtime.currentSpeedMbps),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // Real Canvas Throughput Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, gridColor, MaterialTheme.shapes.small)
                    .padding(10.dp),
            ) {
                val points = runtime.throughputHistoryMbps
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Horizontal grid lines
                    val stepY = size.height / 3f
                    for (i in 1..2) {
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, stepY * i),
                            end = Offset(size.width, stepY * i),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    if (points.size >= 2) {
                        val maxVal = (points.maxOrNull() ?: 1f).coerceAtLeast(0.5f)
                        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

                        val linePath = Path()
                        val fillPath = Path()

                        points.forEachIndexed { index, value ->
                            val x = index * stepX
                            val y = size.height - ((value / maxVal) * size.height * 0.85f) - 4f
                            if (index == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, size.height)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                            if (index == points.lastIndex) {
                                fillPath.lineTo(x, size.height)
                                fillPath.close()
                            }
                        }

                        drawPath(path = fillPath, color = fillColor)
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatTile(
                    label = "Recebido (Down)",
                    value = formatBytes(runtime.bytesDown),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Enviado (Up)",
                    value = formatBytes(runtime.bytesUp),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
            )
        }
    }
}

@Composable
fun QrCodeDialog(
    ssid: String,
    passphrase: String,
    gatewayIp: String,
    proxyPort: Int,
    onDismiss: () -> Unit,
) {
    val wifiPayload = remember(ssid, passphrase) {
        "WIFI:T:WPA;S:${ssid.replace(";", "\\;")};P:${passphrase.replace(";", "\\;")};;"
    }
    val qrMatrix = remember(wifiPayload) {
        runCatching {
            QRCodeWriter().encode(wifiPayload, BarcodeFormat.QR_CODE, 0, 0)
        }.getOrNull()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_qr_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (qrMatrix != null) {
                    Surface(
                        color = Color.White,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.size(210.dp),
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                        ) {
                            val w = qrMatrix.width
                            val h = qrMatrix.height
                            val cellW = size.width / w
                            val cellH = size.height / h
                            for (y in 0 until h) {
                                for (x in 0 until w) {
                                    if (qrMatrix.get(x, y)) {
                                        drawRect(
                                            color = Color.Black,
                                            topLeft = Offset(x * cellW, y * cellH),
                                            size = Size(cellW + 0.5f, cellH + 0.5f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "SSID: $ssid",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                )
                Text(
                    text = "Proxy Manual: $gatewayIp:$proxyPort",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_close))
            }
        },
    )
}

@Composable
fun EditNetworkDialog(
    initialSsid: String,
    initialPassphrase: String,
    initialPort: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, Int) -> Unit,
) {
    var ssid by remember { mutableStateOf(initialSsid) }
    var passphrase by remember { mutableStateOf(initialPassphrase) }
    var portText by remember { mutableStateOf(initialPort.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val invalidSsid = stringResource(R.string.error_ssid_invalid)
    val invalidPass = stringResource(R.string.error_password_invalid)
    val invalidPort = stringResource(R.string.error_port_invalid)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_edit_network_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ssid,
                    onValueChange = {
                        ssid = it
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.label_ssid)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_ssid_input"),
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = {
                        passphrase = it
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.label_password)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_password_input"),
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = {
                        portText = it.filter { ch -> ch.isDigit() }
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.label_proxy_port)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_port_input"),
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanSsid = ssid.trim()
                    val parsedPort = portText.toIntOrNull()
                    when {
                        cleanSsid.length !in 3..32 -> errorMsg = invalidSsid
                        passphrase.length < 8 -> errorMsg = invalidPass
                        parsedPort == null || parsedPort !in 1024..65535 -> errorMsg = invalidPort
                        else -> onSave(cleanSsid, passphrase, parsedPort)
                    }
                },
                modifier = Modifier.testTag("save_network_button"),
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        },
    )
}
