package com.angelic.client.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.angelic.client.theme.*
import com.angelic.core.DeviceAndGameStatus
import com.angelic.core.EngineSnapshot
import org.json.JSONObject
import org.levimc.launcher.BuildConfig
import org.levimc.launcher.R
import java.util.Locale

@Composable
fun HomeScreen(
    snapshot: EngineSnapshot,
    device: DeviceAndGameStatus,
    onLaunchMinecraft: () -> Unit,
    onNavigate: (String) -> Unit,
    onNavigateToSettingsCategory: (String) -> Unit,
    onToggleThemeMode: () -> Unit,
    onOpenInstances: () -> Unit,
    onOpenTools: () -> Unit,
    onCheckUpdates: () -> Unit,
    onExportDiagnosticLog: () -> Unit
) {
    val p = LocalAngelicPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var showChangelog by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    val isReady = device.mcInstalled || device.selectedVersion != null
    val statusColor = when {
        !device.mcInstalled && device.selectedVersion == null -> p.danger
        device.mcFromPlayStore || device.selectedVersion != null -> p.success
        else -> p.warning
    }
    val statusTitle = when {
        !device.mcInstalled && device.selectedVersion == null -> "Not installed"
        device.mcFromPlayStore || device.selectedVersion != null -> "Ready to play"
        else -> "Unverified copy"
    }
    val statusSubtitle = when {
        device.selectedVersion != null -> "MC ${device.selectedVersion.versionCode ?: device.detectedMcVersion}  •  ${snapshot.activeModulesCount} active"
        device.mcInstalled -> "MC ${device.detectedMcVersion}  •  Everything is set!"
        else -> "Tap Quick Launch to import or install"
    }
    val activeProfileName = snapshot.profiles.firstOrNull { it.id == snapshot.activeProfileId }?.name ?: "Default"

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availableWidth = maxWidth
        val compact = availableWidth < 560.dp
        val medium = availableWidth in 560.dp..760.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
        ) {
            // 1. Celestial Hero Banner matching reference screenshot
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 142.dp else if (medium) 156.dp else 174.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(0.9.dp, p.purpleBorder, RoundedCornerShape(20.dp))
                    .background(Color(0xFF070511))
            ) {
                Image(
                    painter = painterResource(R.drawable.angelic_hero_banner),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.CenterEnd,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (p.isDark) 0.96f else 0.78f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color(0xE8070512),
                                0.42f to Color(0xB8080515),
                                0.75f to Color(0x28080515),
                                1.0f to Color.Transparent
                            )
                        )
                )

                // Top-right compact utility pills (Theme toggle, Updates, Save Log)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroIconPill(
                        icon = if (p.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle theme",
                        onClick = onToggleThemeMode
                    )
                    HeroIconPill(
                        icon = Icons.Rounded.SystemUpdate,
                        contentDescription = "Check updates",
                        onClick = onCheckUpdates
                    )
                    HeroIconPill(
                        icon = Icons.Rounded.BugReport,
                        contentDescription = "Save crash log",
                        onClick = onExportDiagnosticLog
                    )
                }

                // Greeting + Crown + Subtitle
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .widthIn(max = if (compact) 250.dp else 360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Welcome back,",
                        color = Color(0xFFD5CEEB),
                        fontSize = if (compact) 13.sp else 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = device.accountGamertag ?: "Angel",
                            color = Color.White,
                            fontSize = if (compact) 24.sp else 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = p.accentBright,
                            modifier = Modifier.size(if (compact) 22.dp else 26.dp)
                        )
                    }
                    Text(
                        text = "Play. Customize. Dominate.",
                        color = Color(0xFFA9A0CC),
                        fontSize = if (compact) 11.sp else 12.sp,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Profile: $activeProfileName  •  ${device.displayRefreshHz} Hz",
                        color = p.accentBright.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2. Primary Row: Quick Launch + Client Status
            if (compact) {
                QuickLaunchCard(
                    snapshot = snapshot,
                    device = device,
                    isReady = isReady,
                    onLaunch = { if (isReady) onLaunchMinecraft() else onOpenInstances() },
                    onOpenInstances = onOpenInstances,
                    modifier = Modifier.fillMaxWidth()
                )
                ClientStatusCard(
                    statusTitle = statusTitle,
                    statusSubtitle = statusSubtitle,
                    statusColor = statusColor,
                    isOk = isReady,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickLaunchCard(
                        snapshot = snapshot,
                        device = device,
                        isReady = isReady,
                        onLaunch = { if (isReady) onLaunchMinecraft() else onOpenInstances() },
                        onOpenInstances = onOpenInstances,
                        modifier = Modifier.weight(1.48f)
                    )
                    ClientStatusCard(
                        statusTitle = statusTitle,
                        statusSubtitle = statusSubtitle,
                        statusColor = statusColor,
                        isOk = isReady,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Features Shortcut Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(16.dp))
                Text("Features", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text(
                    "Launcher Tools →",
                    color = p.accentBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable { onOpenTools() }
                )
            }

            val featureCards = listOf(
                Triple("Modules", "${snapshot.activeModulesCount}/${snapshot.totalModulesCount} enabled", Icons.Rounded.Extension) to { onNavigate("modules") },
                Triple("HUD Editor", "Customize in-world", Icons.Rounded.Monitor) to { onNavigate("hud") },
                Triple("Themes", "Blur, bloom & color", Icons.Rounded.Palette) to { onNavigateToSettingsCategory("appearance") },
                Triple("Profiles", "${snapshot.profiles.size} saved", Icons.Rounded.PersonOutline) to { onNavigate("profiles") }
            )
            val featureCols = if (availableWidth >= 600.dp) 4 else 2
            featureCards.chunked(featureCols).forEach { chunk ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    chunk.forEach { (meta, action) ->
                        FeatureShortcutCard(
                            title = meta.first,
                            subtitle = meta.second,
                            icon = meta.third,
                            onClick = action,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(featureCols - chunk.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            // 4. Bottom Update Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(0.9.dp, p.purpleBorder, RoundedCornerShape(16.dp))
                    .background(p.glassPanel)
            ) {
                Image(
                    painter = painterResource(R.drawable.angelic_hero_banner),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(140.dp)
                        .matchParentSize()
                        .alpha(0.32f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                0f to Color.Transparent,
                                0.35f to p.glassPanel.copy(alpha = 0.85f),
                                1f to p.glassPanel.copy(alpha = 0.72f)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = p.accentBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "ANGELIC v${BuildConfig.VERSION_NAME} Update",
                            color = p.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Persistent glass blur, repaired HUD editor, floating controls & new UI.",
                            color = p.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.horizontalGradient(listOf(p.accent, p.accentDeep)))
                            .border(0.9.dp, p.activeBorder.copy(alpha = 0.65f), RoundedCornerShape(11.dp))
                            .clickable { showChangelog = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "View Changelog →",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showChangelog) {
        ChangelogDialog(
            context = context,
            onDismiss = { showChangelog = false }
        )
    }
}

@Composable
private fun QuickLaunchCard(
    snapshot: EngineSnapshot,
    device: DeviceAndGameStatus,
    isReady: Boolean,
    onLaunch: () -> Unit,
    onOpenInstances: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    GlassPanel(
        active = true,
        cornerRadius = 18.dp,
        padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.angelic_grass_orb),
                contentDescription = "Minecraft Block",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(66.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column {
                    Text(
                        "Quick Launch",
                        color = p.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        if (device.mcInstalled || device.selectedVersion != null) {
                            "Start Minecraft with ANGELIC"
                        } else {
                            "Import or install Minecraft first"
                        },
                        color = p.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlowingLaunchButton(
                        text = if (isReady) "▸  Launch Game" else "Import Game",
                        enabled = true,
                        onClick = onLaunch,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.glassRow)
                            .border(0.9.dp, p.purpleBorder, RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenInstances),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Select Minecraft version",
                            tint = p.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientStatusCard(
    statusTitle: String,
    statusSubtitle: String,
    statusColor: Color,
    isOk: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    GlassPanel(
        cornerRadius = 18.dp,
        padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.BarChart, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(18.dp))
                    Text("Client Status", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            statusTitle,
                            color = p.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        statusSubtitle,
                        color = p.textMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .then(
                        if (p.bloomEnabled) {
                            Modifier.shadow(
                                elevation = (12f * p.bloomIntensity).dp,
                                shape = CircleShape,
                                ambientColor = statusColor,
                                spotColor = statusColor
                            )
                        } else Modifier
                    )
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.12f))
                    .border(2.dp, statusColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isOk) Icons.Rounded.Check else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun FeatureShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAngelicPalette.current
    GlassPanel(
        cornerRadius = 15.dp,
        padding = PaddingValues(12.dp),
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = title, tint = p.accentBright, modifier = Modifier.size(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, color = p.textMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(p.glassRow)
                        .border(0.8.dp, p.silverBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun HeroIconPill(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val p = LocalAngelicPalette.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xAA0C091A))
            .border(0.8.dp, p.purpleBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color(0xFFE9DDFF), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ChangelogDialog(
    context: android.content.Context,
    onDismiss: () -> Unit
) {
    val p = LocalAngelicPalette.current
    val sections = remember {
        try {
            val raw = context.assets.open("launcher/changelog.json").bufferedReader().use { it.readText() }
            val json = JSONObject(raw)
            val arr = json.optJSONArray("sections")
            buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val s = arr.getJSONObject(i)
                        val title = s.optString("title")
                        val itemsArr = s.optJSONArray("items")
                        val items = buildList {
                            if (itemsArr != null) {
                                for (j in 0 until itemsArr.length()) {
                                    add(itemsArr.getJSONObject(j).optString("text"))
                                }
                            }
                        }
                        add(title to items)
                    }
                }
            }
        } catch (_: Throwable) {
            listOf("ANGELIC v${BuildConfig.VERSION_NAME}" to listOf("Unable to load changelog asset."))
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(
            active = true,
            cornerRadius = 20.dp,
            padding = PaddingValues(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Changelog", color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    GlassChip("Close", true, onDismiss)
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    sections.forEach { (title, items) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(title, color = p.accentBright, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            items.forEach { line ->
                                Text("• $line", color = p.textSecondary, fontSize = 11.5.sp, lineHeight = 15.sp)
                            }
                        }
                    }
                }
            }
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
    val context = androidx.compose.ui.platform.LocalContext.current
    var showChangelog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassPanel(active = true, cornerRadius = 20.dp, padding = PaddingValues(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Image(
                    painter = painterResource(R.drawable.angelic_logo),
                    contentDescription = "ANGELIC Logo",
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.2.dp, p.activeBorder, RoundedCornerShape(18.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("ANGELIC", color = p.textPrimary, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                    Text("Minecraft Bedrock Client & Launcher", color = p.accentBright, fontSize = 12.5.sp)
                    Text(
                        "App v${BuildConfig.VERSION_NAME}  •  Rust Core v${snapshot.coreVersion}  •  Min MC ${snapshot.minMcVersion}",
                        color = p.textSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        "Device: ${device.deviceModel} (Android ${device.androidVersion}, API ${device.apiLevel})",
                        color = p.textMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        GlassPanel(cornerRadius = 18.dp, padding = PaddingValues(15.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Maintenance & Diagnostics", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionButton("Check Updates", Icons.Rounded.SystemUpdate, onCheckUpdates, Modifier.weight(1f))
                    QuickActionButton("Changelog", Icons.Rounded.History, { showChangelog = true }, Modifier.weight(1f))
                    QuickActionButton("Save Log", Icons.Rounded.BugReport, onExportDiagnosticLog, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionButton("Export Config", Icons.Rounded.Upload, onExportConfig, Modifier.weight(1f))
                    QuickActionButton("Restore Backup", Icons.Rounded.Restore, onRestoreBackup, Modifier.weight(1f))
                }
                val perf = snapshot.performance
                Text(
                    "Rust telemetry — Session: ${perf.sessionUptimeSecs}s  •  " +
                        "RSS: ${perf.processRssMb?.let { String.format(Locale.US, "%.1f MB", it) } ?: "N/A"}  •  " +
                        "Load: ${perf.loadAvg1m?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"}  •  " +
                        "RAM Free: ${device.systemRamAvailMb} MB",
                    color = p.textMuted,
                    fontSize = 11.sp
                )
            }
        }

        GlassPanel(cornerRadius = 18.dp, padding = PaddingValues(15.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Credits & Open-Source Licenses", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                CreditLine("Base Launcher", "LiteLDev/LeviLauncher-Android (Apache-2.0) — LeviMC & contributors")
                CreditLine("Touch Controls", ":pojav_controls (LGPL-3.0-or-later) — PojavLauncher port")
                CreditLine("World Tools", "GlacieTeam NBT & BinaryStream (MPL-2.0), LevelDB, Snappy, Zstd (BSD-3-Clause)")
                CreditLine("HTTP / Auth", "Microsoft libHttpClient (MIT), RaphiMC MinecraftAuth")
                CreditLine("Design Inspiration", "Flarial & Atlas feature concepts (zero proprietary code or assets copied)")
                Spacer(Modifier.height(2.dp))
                Text(
                    "ANGELIC is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft. " +
                        "Requires a legitimate copy of Minecraft Bedrock Edition from Google Play.",
                    color = p.textMuted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }

    if (showChangelog) {
        ChangelogDialog(context = context, onDismiss = { showChangelog = false })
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
            Icon(icon, contentDescription = label, tint = p.accentBright, modifier = Modifier.size(19.dp))
            Text(label, color = p.textPrimary, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
