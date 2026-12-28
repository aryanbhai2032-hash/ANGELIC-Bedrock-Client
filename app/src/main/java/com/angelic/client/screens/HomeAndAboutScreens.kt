package com.angelic.client.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.client.theme.*
import com.angelic.core.DeviceAndGameStatus
import com.angelic.core.EngineSnapshot
import org.levimc.launcher.BuildConfig
import org.levimc.launcher.R

@Composable
fun HomeScreen(
    snapshot: EngineSnapshot,
    device: DeviceAndGameStatus,
    onLaunchMinecraft: () -> Unit,
    onNavigate: (String) -> Unit,
    onToggleClient: (Boolean) -> Unit,
    onToggleWatermark: (Boolean) -> Unit,
    onActivateProfile: (String) -> Unit,
    onOpenInstances: () -> Unit,
    onOpenContent: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenPackages: () -> Unit,
    onOpenClassicLauncher: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val p = LocalAngelicPalette.current
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header matching ANGELIC_UI.png top crest
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Image(
                    painter = painterResource(R.drawable.angelic_wordmark),
                    contentDescription = "ANGELIC",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(64.dp)
                        .widthIn(max = 260.dp)
                )
                Text(
                    text = "Minecraft Bedrock Client  •  v${BuildConfig.VERSION_NAME}",
                    color = p.textSecondary,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            AngelicStatusBadge(
                label = if (snapshot.config.general.clientEnabled) "CLIENT ACTIVE" else "CLIENT PAUSED",
                color = if (snapshot.config.general.clientEnabled) p.success else p.warning
            )
        }

        // Recovery notices (if Rust repaired corrupt config/profile)
        if (snapshot.notices.isNotEmpty()) {
            GlassPanel(cornerRadius = 14.dp, padding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    snapshot.notices.forEach { msg ->
                        Text("Notice: $msg", color = p.warning, fontSize = 11.sp)
                    }
                }
            }
        }

        // Main Status + Launch Hero Card
        GlassPanel(active = true, cornerRadius = 22.dp, padding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.angelic_logo),
                        contentDescription = "ANGELIC Logo",
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, p.silverBorder, RoundedCornerShape(16.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = device.selectedInstanceName,
                            color = p.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                !device.mcInstalled -> "Minecraft not detected on device"
                                device.mcFromPlayStore -> "Verified Google Play install  •  ${device.detectedMcVersion}"
                                else -> "Installed (${device.detectedMcVersion})  •  Not from Play Store"
                            },
                            color = when {
                                !device.mcInstalled -> p.danger
                                device.mcFromPlayStore -> p.success
                                else -> p.warning
                            },
                            fontSize = 12.sp
                        )
                        Text(
                            text = if (device.accountGamertag != null) {
                                "Xbox Account: ${device.accountGamertag}"
                            } else {
                                "Offline ready  •  No Xbox account linked"
                            },
                            color = p.textMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlowingLaunchButton(
                        text = if (device.mcInstalled) "LAUNCH MINECRAFT" else "INSTALL / IMPORT",
                        subtext = if (device.selectedVersion != null) {
                            "${device.selectedVersion.versionCode ?: device.detectedMcVersion}  •  ${snapshot.activeModulesCount} modules active"
                        } else if (device.mcInstalled) {
                            "Ready via LeviLauncher runtime"
                        } else {
                            "Open Version Manager"
                        },
                        enabled = true,
                        onClick = {
                            if (device.mcInstalled || device.selectedVersion != null) {
                                onLaunchMinecraft()
                            } else {
                                onOpenInstances()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    GlassRow(
                        onClick = onOpenInstances,
                        modifier = Modifier.width(56.dp),
                        cornerRadius = 16.dp
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Layers, contentDescription = "Instances", tint = p.accentBright)
                        }
                    }
                }
            }
        }

        // Real Metrics Row
        val memUsedMb = (device.systemRamTotalMb - device.systemRamAvailMb).coerceAtLeast(0L)
        val memPct = if (device.systemRamTotalMb > 0) (memUsedMb * 100 / device.systemRamTotalMb) else 0
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatGlassTile(
                label = "Active Modules",
                value = "${snapshot.activeModulesCount} / ${snapshot.totalModulesCount}",
                icon = Icons.Rounded.Extension,
                modifier = Modifier.weight(1f)
            )
            StatGlassTile(
                label = "Device RAM",
                value = "$memPct% used",
                sub = "${device.systemRamAvailMb} MB free",
                icon = Icons.Rounded.Memory,
                modifier = Modifier.weight(1f)
            )
            StatGlassTile(
                label = "Display",
                value = "${device.displayRefreshHz} Hz",
                sub = "API ${device.apiLevel}",
                icon = Icons.Rounded.Speed,
                modifier = Modifier.weight(1f)
            )
        }

        // Quick Settings + Recent Profiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassPanel(modifier = Modifier.weight(1f), cornerRadius = 18.dp, padding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quick Controls", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Enable Client", color = p.textPrimary, fontSize = 13.sp)
                            Text("Master overlay switch", color = p.textMuted, fontSize = 11.sp)
                        }
                        AngelicToggle(checked = snapshot.config.general.clientEnabled, onCheckedChange = onToggleClient)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Watermark", color = p.textPrimary, fontSize = 13.sp)
                            Text("In-game crest badge", color = p.textMuted, fontSize = 11.sp)
                        }
                        AngelicToggle(checked = snapshot.config.general.showWatermark, onCheckedChange = onToggleWatermark)
                    }
                }
            }

            GlassPanel(modifier = Modifier.weight(1f), cornerRadius = 18.dp, padding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Profiles", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            "Manage",
                            color = p.accentBright,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable { onNavigate("profiles") }
                        )
                    }
                    snapshot.profiles.take(3).forEach { prof ->
                        val active = prof.id == snapshot.activeProfileId
                        GlassRow(
                            selected = active,
                            cornerRadius = 11.dp,
                            onClick = { onActivateProfile(prof.id) }
                        ) {
                            Icon(
                                if (active) Icons.Rounded.CheckCircle else Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = if (active) p.accentBright else p.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                prof.name,
                                color = p.textPrimary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Preserved LeviLauncher Power Tools
        GlassPanel(cornerRadius = 18.dp, padding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Launcher Tools", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionButton("Versions", Icons.Rounded.Layers, onOpenInstances, Modifier.weight(1f))
                    QuickActionButton("Worlds & Packs", Icons.Rounded.Public, onOpenContent, Modifier.weight(1f))
                    QuickActionButton("Packages", Icons.Rounded.Inventory2, onOpenPackages, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionButton("Accounts", Icons.Rounded.ManageAccounts, onOpenAccounts, Modifier.weight(1f))
                    QuickActionButton("Updates", Icons.Rounded.SystemUpdate, onCheckUpdates, Modifier.weight(1f))
                    QuickActionButton("Classic UI", Icons.Rounded.Dashboard, onOpenClassicLauncher, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatGlassTile(
    label: String,
    value: String,
    icon: ImageVector,
    sub: String? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    GlassPanel(modifier = modifier, cornerRadius = 16.dp, padding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(16.dp))
                Text(label, color = p.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(value, color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            if (sub != null) {
                Text(sub, color = p.textSecondary, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    GlassRow(modifier = modifier, cornerRadius = 12.dp, onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = p.accentBright, modifier = Modifier.size(20.dp))
            Text(label, color = p.textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun AboutScreen(
    snapshot: EngineSnapshot,
    device: DeviceAndGameStatus,
    onCheckUpdates: () -> Unit,
    onExportConfig: () -> Unit,
    onRestoreBackup: () -> Unit,
    onExportDiagnosticLog: () -> Unit
) {
    val p = LocalAngelicPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassPanel(active = true, cornerRadius = 22.dp, padding = PaddingValues(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Image(
                    painter = painterResource(R.drawable.angelic_logo),
                    contentDescription = "ANGELIC Logo",
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.2.dp, p.activeBorder, RoundedCornerShape(18.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ANGELIC", color = p.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                    Text("Minecraft Bedrock Client & Launcher", color = p.accentBright, fontSize = 13.sp)
                    Text(
                        "App v${BuildConfig.VERSION_NAME}  •  Rust Core v${snapshot.coreVersion}  •  Min MC ${snapshot.minMcVersion}",
                        color = p.textSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        "Device: ${device.deviceModel} (Android ${device.androidVersion}, API ${device.apiLevel})",
                        color = p.textMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        GlassPanel(cornerRadius = 18.dp, padding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Maintenance & Diagnostics", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionButton("Check Updates", Icons.Rounded.SystemUpdate, onCheckUpdates, Modifier.weight(1f))
                    QuickActionButton("Save Log", Icons.Rounded.BugReport, onExportDiagnosticLog, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionButton("Export Config", Icons.Rounded.Upload, onExportConfig, Modifier.weight(1f))
                    QuickActionButton("Restore Backup", Icons.Rounded.Restore, onRestoreBackup, Modifier.weight(1f))
                }
                Text(
                    "Crash & diagnostic logs save automatically to Downloads/ANGELIC_Logs/.",
                    color = p.accentBright,
                    fontSize = 11.sp
                )
                val perf = snapshot.performance
                Text(
                    "Rust telemetry — Session: ${perf.sessionUptimeSecs}s  •  " +
                        "RSS: ${perf.processRssMb?.let { "%.1f MB".format(it) } ?: "N/A"}  •  " +
                        "Load: ${perf.loadAvg1m?.let { "%.2f".format(it) } ?: "N/A"}",
                    color = p.textMuted,
                    fontSize = 11.sp
                )
            }
        }

        GlassPanel(cornerRadius = 18.dp, padding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Credits & Open-Source Licenses", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                CreditLine("Base Launcher", "LiteLDev/LeviLauncher-Android (Apache-2.0) — LeviMC & contributors")
                CreditLine("Touch Controls", ":pojav_controls (LGPL-3.0-or-later) — PojavLauncher port")
                CreditLine("World Tools", "GlacieTeam NBT & BinaryStream (MPL-2.0, source bundled in assets/worldtools/mpl-source.zip), LevelDB, Snappy, Zstd (BSD-3-Clause)")
                CreditLine("HTTP / Auth", "Microsoft libHttpClient (MIT), RaphiMC MinecraftAuth")
                CreditLine("UI Inspiration", "Heavenly Dark Glass design system; WindUIBE presets (MIT), levimc-kit sprites (MIT)")
                Spacer(Modifier.height(4.dp))
                Text(
                    "Disclaimer: ANGELIC is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft. " +
                        "Requires a legitimate copy of Minecraft Bedrock Edition from Google Play.",
                    color = p.textMuted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun CreditLine(title: String, detail: String) {
    val p = LocalAngelicPalette.current
    Column {
        Text(title, color = p.accentBright, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(detail, color = p.textSecondary, fontSize = 11.sp, lineHeight = 15.sp)
    }
}
