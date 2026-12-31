package com.angelic.client.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.client.theme.*
import com.angelic.core.AngelicConfig
import com.angelic.core.DeviceAndGameStatus
import com.angelic.core.EngineSnapshot
import org.levimc.launcher.BuildConfig
import org.levimc.launcher.core.discord.DiscordPresence
import java.util.Locale

private data class SettingsCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private val SETTINGS_CATEGORIES = listOf(
    SettingsCategory("general", "General", "Client & startup", Icons.Rounded.Tune),
    SettingsCategory("performance", "Performance", "Low-end & blur tuning", Icons.Rounded.Speed),
    SettingsCategory("floating", "Floating Window", "Overlay visibility", Icons.Rounded.PictureInPictureAlt),
    SettingsCategory("hud", "HUD Editor", "Layouts & defaults", Icons.Rounded.GpsFixed),
    SettingsCategory("appearance", "Appearance", "Blur, bloom & theme", Icons.Rounded.Palette),
    SettingsCategory("animations", "Animations", "Motion & splash", Icons.Rounded.AutoFixHigh),
    SettingsCategory("advanced", "Advanced", "Game, backup & logs", Icons.Rounded.Build)
)

@Composable
fun SettingsScreen(
    snapshot: EngineSnapshot,
    device: DeviceAndGameStatus,
    isWide: Boolean,
    initialCategory: String = "general",
    onUpdateConfig: (AngelicConfig) -> Unit,
    onResetHud: () -> Unit,
    onLaunchMinecraft: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenInstances: () -> Unit,
    onOpenClassicSettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    onExportConfig: () -> Unit,
    onRestoreBackup: () -> Unit,
    onExportDiagnosticLog: () -> Unit,
    onResetAll: () -> Unit
) {
    val p = LocalAngelicPalette.current
    var selectedCategory by remember(initialCategory) {
        mutableStateOf(if (SETTINGS_CATEGORIES.any { it.id == initialCategory }) initialCategory else "general")
    }
    var portraitDetailOpen by remember { mutableStateOf(false) }
    val activeCat = SETTINGS_CATEGORIES.firstOrNull { it.id == selectedCategory } ?: SETTINGS_CATEGORIES.first()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useSplit = isWide && maxWidth >= 500.dp
        val leftWidth = when {
            maxWidth >= 780.dp -> 226.dp
            maxWidth >= 640.dp -> 192.dp
            else -> 158.dp
        }

        if (useSplit) {
            GlassPanel(
                cornerRadius = 20.dp,
                padding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(24.dp))
                        Column {
                            Text("Settings", color = p.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text("Every control persists to Rust config.", color = p.textSecondary, fontSize = 11.sp)
                        }
                    }
                    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Left scrollable category list (responsive width prevents right-pane clipping on LAVA phones!)
                        Column(
                            modifier = Modifier
                                .width(leftWidth)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            SETTINGS_CATEGORIES.forEach { cat ->
                                val isSelected = cat.id == selectedCategory
                                GlassRow(
                                    selected = isSelected,
                                    cornerRadius = 13.dp,
                                    padding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                                    onClick = { selectedCategory = cat.id }
                                ) {
                                    Icon(
                                        cat.icon,
                                        contentDescription = cat.title,
                                        tint = if (isSelected) Color.White else p.accentBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            cat.title,
                                            color = if (isSelected) Color.White else p.textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            cat.subtitle,
                                            color = if (isSelected) Color.White.copy(alpha = 0.78f) else p.textMuted,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Right scrollable options pane
                        GlassPanel(
                            cornerRadius = 16.dp,
                            padding = PaddingValues(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            SettingsDetailContent(
                                category = activeCat,
                                snapshot = snapshot,
                                device = device,
                                onUpdateConfig = onUpdateConfig,
                                onResetHud = onResetHud,
                                onLaunchMinecraft = onLaunchMinecraft,
                                onOpenAccounts = onOpenAccounts,
                                onOpenInstances = onOpenInstances,
                                onOpenClassicSettings = onOpenClassicSettings,
                                onCheckUpdates = onCheckUpdates,
                                onExportConfig = onExportConfig,
                                onRestoreBackup = onRestoreBackup,
                                onExportDiagnosticLog = onExportDiagnosticLog,
                                onResetAll = onResetAll
                            )
                        }
                    }
                }
            }
        } else {
            // Narrow / portrait adaptive single-panel drill-down
            GlassPanel(cornerRadius = 18.dp, padding = PaddingValues(12.dp), modifier = Modifier.fillMaxSize()) {
                if (!portraitDetailOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(22.dp))
                            Text("Settings", color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        SETTINGS_CATEGORIES.forEach { cat ->
                            GlassRow(
                                selected = cat.id == selectedCategory,
                                cornerRadius = 13.dp,
                                onClick = {
                                    selectedCategory = cat.id
                                    portraitDetailOpen = true
                                }
                            ) {
                                Icon(cat.icon, contentDescription = cat.title, tint = p.accentBright, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(cat.subtitle, color = p.textMuted, fontSize = 10.5.sp)
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.textSecondary)
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { portraitDetailOpen = false }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = p.accentBright)
                            Spacer(Modifier.width(6.dp))
                            Text("Back to Settings", color = p.accentBright, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        }
                        SettingsDetailContent(
                            category = activeCat,
                            snapshot = snapshot,
                            device = device,
                            onUpdateConfig = onUpdateConfig,
                            onResetHud = onResetHud,
                            onLaunchMinecraft = onLaunchMinecraft,
                            onOpenAccounts = onOpenAccounts,
                            onOpenInstances = onOpenInstances,
                            onOpenClassicSettings = onOpenClassicSettings,
                            onCheckUpdates = onCheckUpdates,
                            onExportConfig = onExportConfig,
                            onRestoreBackup = onRestoreBackup,
                            onExportDiagnosticLog = onExportDiagnosticLog,
                            onResetAll = onResetAll
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDetailContent(
    category: SettingsCategory,
    snapshot: EngineSnapshot,
    device: DeviceAndGameStatus,
    onUpdateConfig: (AngelicConfig) -> Unit,
    onResetHud: () -> Unit,
    onLaunchMinecraft: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenInstances: () -> Unit,
    onOpenClassicSettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    onExportConfig: () -> Unit,
    onRestoreBackup: () -> Unit,
    onExportDiagnosticLog: () -> Unit,
    onResetAll: () -> Unit
) {
    val p = LocalAngelicPalette.current
    val cfg = snapshot.config

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(category.icon, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(22.dp))
            Column {
                Text(category.title, color = p.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(category.subtitle, color = p.textMuted, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(1.dp))

        when (category.id) {
            "general" -> {
                ToggleSettingRow("Enable Client", "Master ANGELIC overlays & modules switch.", Icons.Rounded.Verified, cfg.general.clientEnabled) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(clientEnabled = it)))
                }
                ToggleSettingRow("Notification Toasts", "Show client toggle & status notices.", Icons.Rounded.Notifications, cfg.general.notificationToasts) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(notificationToasts = it)))
                }
                ToggleSettingRow("Start on Minecraft", "Attach ANGELIC overlays when launching the game.", Icons.AutoMirrored.Rounded.Launch, cfg.general.startOnMinecraft) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(startOnMinecraft = it)))
                }
                DropdownSettingRow(
                    title = "Language",
                    subtitle = "Saved preference for client strings.",
                    icon = Icons.Rounded.Language,
                    selectedKey = cfg.general.language,
                    options = listOf("en" to "English", "es" to "Español", "pt" to "Português", "de" to "Deutsch", "ja" to "日本語", "zh" to "中文")
                ) { onUpdateConfig(cfg.copy(general = cfg.general.copy(language = it))) }
                DropdownSettingRow(
                    title = "Startup Screen",
                    subtitle = "Tab opened after the startup animation.",
                    icon = Icons.Rounded.Home,
                    selectedKey = cfg.general.startupBehavior,
                    options = listOf("home" to "Home", "last_tab" to "Last Visited", "quick_launch" to "Quick Launch")
                ) { onUpdateConfig(cfg.copy(general = cfg.general.copy(startupBehavior = it))) }
                Spacer(Modifier.height(4.dp))
                Text(
                    "In-Game Appearance",
                    color = p.accentBright,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp
                )
                Text(
                    "All in-game ANGELIC branding overlays are off by default.",
                    color = p.textMuted,
                    fontSize = 10.5.sp
                )
                ToggleSettingRow(
                    "Show ANGELIC Watermark",
                    "Display the text-only ANGELIC watermark in-game.",
                    Icons.Rounded.AutoAwesome,
                    cfg.general.showWatermark
                ) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(showWatermark = it)))
                }
                ToggleSettingRow(
                    "Show ANGELIC Logo",
                    "Display the circular ANGELIC emblem overlay in-game.",
                    Icons.Rounded.Shield,
                    cfg.general.showLogoOverlay
                ) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(showLogoOverlay = it)))
                }
                ToggleSettingRow(
                    "Show Floating Branding Badge",
                    "Display the compact ANGELIC CLIENT branding badge in-game.",
                    Icons.Rounded.Label,
                    cfg.general.showBrandingBadge
                ) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(showBrandingBadge = it)))
                }
            }

            "performance" -> {
                ToggleSettingRow(
                    "Low Performance Mode",
                    "Disables blur, bloom, particles, and heavy animations for max stability on budget phones.",
                    Icons.Rounded.BatterySaver,
                    cfg.performance.lowPerformanceMode
                ) { low ->
                    onUpdateConfig(
                        cfg.copy(
                            performance = cfg.performance.copy(
                                lowPerformanceMode = low,
                                mode = if (low) "lightweight" else cfg.performance.mode,
                                backgroundParticles = if (low) false else true,
                                backgroundBlur = !low
                            ),
                            theme = cfg.theme.copy(
                                blurEnabled = !low,
                                bloomEnabled = !low
                            )
                        )
                    )
                }
                DropdownSettingRow(
                    title = "Performance Preset",
                    subtitle = "Quickly balance visual effects vs RAM.",
                    icon = Icons.Rounded.Speed,
                    selectedKey = cfg.performance.mode,
                    options = listOf("quality" to "Quality", "balanced" to "Balanced", "lightweight" to "Lightweight")
                ) { mode ->
                    val low = mode == "lightweight"
                    val count = when (mode) { "quality" -> 32; "balanced" -> 20; else -> 0 }
                    onUpdateConfig(
                        cfg.copy(
                            performance = cfg.performance.copy(
                                mode = mode,
                                lowPerformanceMode = low,
                                backgroundParticles = !low,
                                backgroundBlur = !low,
                                maxParticleCount = count
                            ),
                            theme = cfg.theme.copy(blurEnabled = !low, bloomEnabled = !low)
                        )
                    )
                }
                ToggleSettingRow("Diagnostics Summary", "Show real Rust RSS/load metrics in Home/About.", Icons.Rounded.Analytics, cfg.performance.diagnosticsOverlay) {
                    onUpdateConfig(cfg.copy(performance = cfg.performance.copy(diagnosticsOverlay = it)))
                }
                SliderSettingRow("Particle Density", "${cfg.performance.maxParticleCount} motes", cfg.performance.maxParticleCount.toFloat(), 0f..56f) { v ->
                    onUpdateConfig(cfg.copy(performance = cfg.performance.copy(maxParticleCount = v.toInt())))
                }
                InfoRow("Device RAM", "${device.systemRamAvailMb} MB free / ${device.systemRamTotalMb} MB total")
                InfoRow("Display Refresh", "${device.displayRefreshHz} Hz (API ${device.apiLevel})")
            }

            "floating" -> {
                val fw = cfg.floatingWindow
                ToggleSettingRow(
                    "Enable Floating Window",
                    "Master switch for the in-game floating button & menu.",
                    Icons.Rounded.PictureInPictureAlt,
                    fw.masterEnabled
                ) { onUpdateConfig(cfg.copy(floatingWindow = fw.copy(masterEnabled = it))) }
                ToggleSettingRow(
                    "Show Only When Paused",
                    "Auto-show floating button on Minecraft pause menu & hide during active play.",
                    Icons.Rounded.PauseCircle,
                    fw.autoPauseVisibility
                ) { onUpdateConfig(cfg.copy(floatingWindow = fw.copy(autoPauseVisibility = it), game = cfg.game.copy(pauseMenuOnlyModMenu = it))) }
                ToggleSettingRow(
                    "Hide Floating Window Now",
                    "Manual hide toggle. Respects automatic pause visibility.",
                    Icons.Rounded.VisibilityOff,
                    fw.manualHidden
                ) { onUpdateConfig(cfg.copy(floatingWindow = fw.copy(manualHidden = it))) }
                ToggleSettingRow(
                    "Show EDIT HUD Pill",
                    "Quick top-center pill inside Minecraft to enter Edit HUD mode.",
                    Icons.Rounded.Edit,
                    fw.showEditHudPill
                ) { onUpdateConfig(cfg.copy(floatingWindow = fw.copy(showEditHudPill = it))) }
                ToggleSettingRow(
                    "Compact Floating Menu",
                    "Use slim 1-column cards in the in-game overlay.",
                    Icons.Rounded.ViewAgenda,
                    fw.compactMenu
                ) { onUpdateConfig(cfg.copy(floatingWindow = fw.copy(compactMenu = it))) }
                SliderSettingRow("Floating Button Size", "${fw.buttonSizeDp} dp", fw.buttonSizeDp.toFloat(), 40f..72f) { v ->
                    onUpdateConfig(cfg.copy(floatingWindow = fw.copy(buttonSizeDp = v.toInt())))
                }
                SliderSettingRow("Floating Button Opacity", "${fw.buttonOpacity}%", fw.buttonOpacity.toFloat(), 25f..100f) { v ->
                    onUpdateConfig(cfg.copy(floatingWindow = fw.copy(buttonOpacity = v.toInt()), game = cfg.game.copy(modMenuButtonOpacity = v.toInt())))
                }
                SliderSettingRow("Floating Menu Opacity", "${fw.menuOpacity}%", fw.menuOpacity.toFloat(), 60f..100f) { v ->
                    onUpdateConfig(cfg.copy(floatingWindow = fw.copy(menuOpacity = v.toInt()), game = cfg.game.copy(modMenuOpacity = v.toInt())))
                }
                GlassRow(cornerRadius = 12.dp, onClick = {
                    onUpdateConfig(cfg.copy(floatingWindow = fw.copy(buttonXNorm = 0.025f, buttonYNorm = 0.24f, manualHidden = false)))
                }) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Floating Button Position & Unhide", color = p.textPrimary, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                }
                Text(
                    "Pause detection uses PreloaderInput.isPauseMenuOpen() / isShowingMenu() natively; no arbitrary timers.",
                    color = p.textMuted,
                    fontSize = 10.sp
                )
            }

            "hud" -> {
                InfoRow("Active HUD Layout", cfg.activeHudProfile)
                InfoRow("Saved Layouts", "${cfg.hudProfiles.size} layout(s)")
                InfoRow("Tracked Elements", "${cfg.hudLayout.size} overlay(s)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Launch to Edit HUD", true, onLaunchMinecraft)
                    GlassChip("Reset All Positions", false, onResetHud)
                }
                Text(
                    "Tip: Inside Minecraft, tap Edit HUD to drag elements, resize, change opacity/colors, Undo/Redo, Cancel, or Save.",
                    color = p.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            "appearance" -> {
                val th = cfg.theme
                DropdownSettingRow(
                    title = "Visual Theme",
                    subtitle = "Dark obsidian glass or bright frosted glass.",
                    icon = Icons.Rounded.DarkMode,
                    selectedKey = th.mode,
                    options = listOf("heavenly_dark_glass" to "Dark Glass", "light_glass" to "Light Glass")
                ) { onUpdateConfig(cfg.copy(theme = th.copy(mode = it))) }

                val accents = listOf("#9B5CFF" to "Violet", "#A78BFA" to "Lavender", "#C4B5FD" to "Halo", "#7DD3FC" to "Sky", "#F472B6" to "Rose", "#4ADE80" to "Emerald")
                GlassPanel(cornerRadius = 13.dp, padding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Accent Color", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            accents.forEach { (hex, label) ->
                                val selected = th.accentHex.equals(hex, true)
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                                    onUpdateConfig(cfg.copy(theme = th.copy(accentHex = hex)))
                                }) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(hex))
                                            .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else p.silverBorder, CircleShape)
                                    )
                                    Text(label, color = p.textMuted, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }
                ToggleSettingRow("Glass Blur", "Persistent subtle RenderEffect blur (frosted scrim fallback on API 28–30).", Icons.Rounded.BlurOn, th.blurEnabled) {
                    onUpdateConfig(cfg.copy(theme = th.copy(blurEnabled = it), performance = cfg.performance.copy(backgroundBlur = it)))
                }
                SliderSettingRow("Blur Intensity", "${(th.blurIntensity * 100).toInt()}%", th.blurIntensity, 0f..1f) { v ->
                    onUpdateConfig(cfg.copy(theme = th.copy(blurIntensity = v)))
                }
                ToggleSettingRow("Violet Bloom", "Controlled neon-violet glow behind active elements & backdrop.", Icons.Rounded.Flare, th.bloomEnabled) {
                    onUpdateConfig(cfg.copy(theme = th.copy(bloomEnabled = it)))
                }
                SliderSettingRow("Bloom Intensity", "${(th.bloomIntensity * 100).toInt()}%", th.bloomIntensity, 0f..1f) { v ->
                    onUpdateConfig(cfg.copy(theme = th.copy(bloomIntensity = v, glowIntensity = v)))
                }
                SliderSettingRow("Glass Transparency", "${((1f - th.panelOpacity) * 100).toInt()}% clear", th.panelOpacity, 0.42f..0.95f) { v ->
                    onUpdateConfig(cfg.copy(theme = th.copy(panelOpacity = v)))
                }
            }

            "animations" -> {
                ToggleSettingRow("UI Animations", "Enable smooth transitions, toggles & pulse effects.", Icons.Rounded.AutoFixHigh, cfg.performance.uiAnimationsEnabled) {
                    onUpdateConfig(cfg.copy(performance = cfg.performance.copy(uiAnimationsEnabled = it)))
                }
                ToggleSettingRow("Startup Animation", "Play the 6-stage ANGELIC opening sequence on launch.", Icons.Rounded.Animation, cfg.general.openingAnimationEnabled) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(openingAnimationEnabled = it)))
                }
                ToggleSettingRow("Reduced Motion", "Minimize spring, glow, and splash motion.", Icons.Rounded.AccessibilityNew, cfg.theme.reducedMotion) {
                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(reducedMotion = it)))
                }
                ToggleSettingRow("Background Feathers", "Soft drifting violet motes & feathers.", Icons.Rounded.Grain, cfg.performance.backgroundParticles) {
                    onUpdateConfig(cfg.copy(performance = cfg.performance.copy(backgroundParticles = it)))
                }
                SliderSettingRow("Animation Intensity", "${(cfg.theme.animationIntensity * 100).toInt()}%", cfg.theme.animationIntensity, 0f..1f) { v ->
                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(animationIntensity = v)))
                }
            }

            "advanced" -> {
                InfoRow("Detected Minecraft", if (device.mcInstalled) "${device.detectedMcVersion} (${if (device.mcFromPlayStore) "Google Play" else "Unverified"})" else "Not installed")
                InfoRow("App / Rust Core", "v${BuildConfig.VERSION_NAME} / v${snapshot.coreVersion}")
                InfoRow("Discord Rich Presence", if (DiscordPresence.isConfigured()) "Configured" else "Disabled (no SDK AAR)")
                InfoRow("Active Xbox Account", device.accountGamertag ?: "Offline (${device.accountCount} saved)")
                ToggleSettingRow("Version Isolation", "Separate worlds/settings per imported APK.", Icons.Rounded.FolderCopy, cfg.game.versionIsolation) {
                    onUpdateConfig(cfg.copy(game = cfg.game.copy(versionIsolation = it)))
                }
                ToggleSettingRow("Keep-Alive Service", "Foreground service while Minecraft is backgrounded.", Icons.Rounded.Shield, cfg.game.foregroundService) {
                    onUpdateConfig(cfg.copy(game = cfg.game.copy(foregroundService = it)))
                }
                ToggleSettingRow("Lower Touch Latency", "Request unbuffered touch input in game.", Icons.Rounded.TouchApp, cfg.game.lowerTouchLatency) {
                    onUpdateConfig(cfg.copy(game = cfg.game.copy(lowerTouchLatency = it)))
                }
                ToggleSettingRow("Hide HUD in Menus", "Auto-hide launcher overlays inside game menus.", Icons.Rounded.VisibilityOff, cfg.game.hideLauncherHudInMenus) {
                    onUpdateConfig(cfg.copy(game = cfg.game.copy(hideLauncherHudInMenus = it)))
                }
                ToggleSettingRow("Local Backup Snapshots", "Keep .bak JSON snapshot before saves.", Icons.Rounded.Backup, cfg.account.autoSyncLocalBackups) {
                    onUpdateConfig(cfg.copy(account = cfg.account.copy(autoSyncLocalBackups = it)))
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Versions", false, onOpenInstances)
                    GlassChip("Accounts", false, onOpenAccounts)
                    GlassChip("Save Log", false, onExportDiagnosticLog)
                    GlassChip("Engine Prefs", false, onOpenClassicSettings)
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Check Updates", true, onCheckUpdates)
                    GlassChip("Export Config", false, onExportConfig)
                    GlassChip("Restore Backup", false, onRestoreBackup)
                    GlassChip("Reset All", false, onResetAll)
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val p = LocalAngelicPalette.current
    GlassRow(cornerRadius = 13.dp, padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp), onClick = { onCheckedChange(!checked) }) {
        Icon(icon, contentDescription = title, tint = p.accentBright, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = p.textMuted, fontSize = 10.5.sp, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        AngelicToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DropdownSettingRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selectedKey: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    val p = LocalAngelicPalette.current
    val selectedLabel = options.firstOrNull { it.first == selectedKey }?.second ?: selectedKey
    GlassRow(cornerRadius = 13.dp, padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Icon(icon, contentDescription = title, tint = p.accentBright, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = p.textMuted, fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        AngelicDropdown(selectedLabel = selectedLabel, options = options, onSelect = onSelect)
    }
}

@Composable
private fun SliderSettingRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onFinished: (Float) -> Unit
) {
    val p = LocalAngelicPalette.current
    var localVal by remember(value) { mutableFloatStateOf(value.coerceIn(range.start, range.endInclusive)) }
    GlassPanel(cornerRadius = 13.dp, padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(valueLabel, color = p.accentBright, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            }
            AngelicSlider(
                value = localVal,
                onValueChange = { localVal = it },
                onValueChangeFinished = { onFinished(localVal) },
                valueRange = range
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val p = LocalAngelicPalette.current
    GlassRow(cornerRadius = 12.dp, padding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)) {
        Text(label, color = p.textSecondary, fontSize = 11.5.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(8.dp))
        Text(value, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
