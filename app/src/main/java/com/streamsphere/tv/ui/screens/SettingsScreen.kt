package com.streamsphere.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamsphere.tv.MainUiState
import com.streamsphere.tv.model.AppSettings
import com.streamsphere.tv.model.DataSourceMode
import com.streamsphere.tv.ui.components.AppButton
import com.streamsphere.tv.ui.components.AppFilterChip
import com.streamsphere.tv.ui.theme.TvColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSyncIptvOrg: () -> Unit,
    onSyncServer: (String) -> Unit,
    onResetBundled: () -> Unit,
    onClearRecents: () -> Unit,
) {
    val settings = uiState.settings
    var serverInput by remember(settings.serverUrl) { mutableStateOf(settings.serverUrl) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TvColors.Background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Settings & Data Source",
                color = TvColors.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            val meta = uiState.catalog?.meta
            Text(
                text = "Catalog: ${meta?.totalChannels ?: 0} channels · Active: ${meta?.activeChannels ?: "Not checked"}",
                color = TvColors.TextSecondary,
                fontSize = 13.sp,
            )
        }

        if (uiState.isSyncing && uiState.syncStatus != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(TvColors.AccentSoft)
                        .border(BorderStroke(1.dp, TvColors.Accent), RoundedCornerShape(12.dp))
                        .padding(16.dp),
                ) {
                    Text(
                        text = uiState.syncStatus,
                        color = TvColors.AccentSoftText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Section 1: Standalone iptv-org Direct Sync
        item {
            SettingsCard(
                title = "Direct Playlist Sync (Standalone Mode)",
                subtitle = "Pulls latest channels & metadata directly from iptv-org GitHub on your device — no external backend server required.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppButton(
                        onClick = {
                            onUpdateSettings { it.copy(dataSourceMode = DataSourceMode.DIRECT_IPTV_ORG) }
                            onSyncIptvOrg()
                        },
                        enabled = !uiState.isSyncing,
                        containerColor = TvColors.Accent,
                        focusedContainerColor = TvColors.AccentBright,
                        contentColor = Color.White,
                        focusedContentColor = Color.White,
                        borderColor = TvColors.Accent,
                    ) {
                        Text(
                            text = if (uiState.isSyncing) "Syncing…" else "Sync Latest from iptv-org",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Section 2: Optional StreamSphere Server Integration
        item {
            SettingsCard(
                title = "Optional StreamSphere Backend Server",
                subtitle = "Connect to your self-hosted StreamSphere IPTV server (e.g. http://192.168.1.50:8080) to pull pre-checked catalogs or use its /api/proxy stream fallback.",
            ) {
                OutlinedTextField(
                    value = serverInput,
                    onValueChange = { serverInput = it },
                    placeholder = { Text("http://192.168.1.50:8080", color = TvColors.TextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TvColors.TextPrimary,
                        unfocusedTextColor = TvColors.TextPrimary,
                        focusedBorderColor = TvColors.Accent,
                        unfocusedBorderColor = TvColors.BorderStrong,
                        focusedContainerColor = TvColors.SurfaceElevated,
                        unfocusedContainerColor = TvColors.SurfaceElevated,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppButton(
                        onClick = { onSyncServer(serverInput) },
                        enabled = !uiState.isSyncing,
                        containerColor = TvColors.SurfaceElevated,
                        focusedContainerColor = TvColors.Accent,
                        contentColor = TvColors.TextPrimary,
                        focusedContentColor = Color.White,
                    ) {
                        Text("Save & Sync from Server")
                    }

                    SettingsToggleChip(
                        label = "Proxy Fallback on Error",
                        selected = settings.useProxyOnError,
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    serverUrl = serverInput.trim(),
                                    useProxyOnError = !it.useProxyOnError,
                                )
                            }
                        },
                    )

                    SettingsToggleChip(
                        label = "Always Use Server Proxy",
                        selected = settings.alwaysUseProxy,
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    serverUrl = serverInput.trim(),
                                    alwaysUseProxy = !it.alwaysUseProxy,
                                )
                            }
                        },
                    )
                }
            }
        }

        // Section 3: Default Filter Preferences
        item {
            SettingsCard(
                title = "Default Browse Filters",
                subtitle = "Controls which channels appear by default on startup.",
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsToggleChip(
                        label = "Hide Geo-blocked",
                        selected = settings.defaultHideGeo,
                        onClick = { onUpdateSettings { it.copy(defaultHideGeo = !it.defaultHideGeo) } },
                    )
                    SettingsToggleChip(
                        label = "Active Only",
                        selected = settings.defaultActiveOnly,
                        onClick = { onUpdateSettings { it.copy(defaultActiveOnly = !it.defaultActiveOnly) } },
                    )
                    SettingsToggleChip(
                        label = "HD+ (720p+) Only",
                        selected = settings.defaultHdOnly,
                        onClick = { onUpdateSettings { it.copy(defaultHdOnly = !it.defaultHdOnly) } },
                    )
                }
            }
        }

        // Section 4: Maintenance
        item {
            SettingsCard(
                title = "Maintenance",
                subtitle = "Reset locally cached catalog back to the built-in snapshot or clear watch history.",
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppButton(
                        onClick = onResetBundled,
                        enabled = !uiState.isSyncing,
                        containerColor = TvColors.SurfaceElevated,
                        focusedContainerColor = TvColors.Accent,
                        contentColor = TvColors.TextPrimary,
                        focusedContentColor = Color.White,
                    ) {
                        Text("Restore Bundled Catalog")
                    }
                    Spacer(Modifier.width(4.dp))
                    AppButton(
                        onClick = onClearRecents,
                        containerColor = TvColors.SurfaceElevated,
                        focusedContainerColor = TvColors.OfflineRed,
                        contentColor = TvColors.TextPrimary,
                        focusedContentColor = Color.White,
                    ) {
                        Text("Clear Watch History")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TvColors.Surface)
            .border(BorderStroke(1.dp, TvColors.BorderSubtle), RoundedCornerShape(16.dp))
            .padding(18.dp),
    ) {
        Text(
            text = title,
            color = TvColors.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            color = TvColors.TextSecondary,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun SettingsToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    AppFilterChip(
        selected = selected,
        onClick = onClick,
        containerColor = TvColors.SurfaceElevated,
    ) {
        Text(if (selected) "✓ $label" else label, fontSize = 13.sp)
    }
}
