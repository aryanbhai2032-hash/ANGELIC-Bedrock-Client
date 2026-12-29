package com.angelic.client.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.angelic.client.theme.*
import com.angelic.core.AngelicConfig
import com.angelic.core.DeviceAndGameStatus
import com.angelic.core.EngineSnapshot
import org.levimc.launcher.BuildConfig
import org.levimc.launcher.core.discord.DiscordPresence

private data class SettingsCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private val SETTINGS_CATEGORIES = listOf(
    SettingsCategory("general", "General", "Client behavior & interface", Icons.Rounded.Tune),
    SettingsCategory("performance", "Performance", "FPS, rendering & optimization", Icons.Rounded.Speed),
    SettingsCategory("game", "Game", "Minecraft specific tweaks", Icons.Rounded.SportsEsports),
    SettingsCategory("theme", "Theme", "Appearance, colors & animations", Icons.Rounded.Palette),
    SettingsCategory("account", "Account", "Profiles, sync & backup", Icons.Rounded.PersonOutline),
    SettingsCategory("about", "About", "Version, credits & updates", Icons.Rounded.Info)
)

/**
 * Matches ANGELIC_UI.png strictly:
 * - Wide / landscape: Two glass panels (Categories left, Selected Options right).
 * - Narrow / portrait: Responsive single-panel drill-down with back button.
 */
@Composable
fun SettingsScreen(
    snapshot: EngineSnapshot,
    device: DeviceAndGameStatus,
    isWide: Boolean,
    onUpdateConfig: (AngelicConfig) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenInstances: () -> Unit,
    onOpenClassicSettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    onExportConfig: () -> Unit,
    onRestoreBackup: () -> Unit,
    onResetAll: () -> Unit
) {
    val p = LocalAngelicPalette.current
    var selectedCategory by remember { mutableStateOf("general") }
    var portraitDetailOpen by remember { mutableStateOf(false) }
    val activeCat = SETTINGS_CATEGORIES.firstOrNull { it.id == selectedCategory } ?: SETTINGS_CATEGORIES.first()

    if (isWide) {
        // Two-panel desktop-style glass shell mirroring ANGELIC_UI.png
        GlassPanel(
            cornerRadius = 24.dp,
            padding = PaddingValues(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(30.dp))
                    Column {
                        Text("Settings", color = p.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Configure ANGELIC to your preference.", color = p.textSecondary, fontSize = 12.sp)
                    }
                }
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Left category list
                    Column(
                        modifier = Modifier
                            .width(240.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        SETTINGS_CATEGORIES.forEach { cat ->
                            val isSelected = cat.id == selectedCategory
                            GlassRow(
                                selected = isSelected,
                                cornerRadius = 15.dp,
                                onClick = { selectedCategory = cat.id }
                            ) {
                                Icon(
                                    cat.icon,
                                    contentDescription = cat.title,
                                    tint = if (isSelected) p.accentBright else p.textPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.title, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text(cat.subtitle, color = p.textMuted, fontSize = 10.sp, maxLines = 1)
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Right active options panel
                    GlassPanel(
                        cornerRadius = 18.dp,
                        padding = PaddingValues(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        SettingsDetailContent(
                            category = activeCat,
                            snapshot = snapshot,
                            device = device,
                            onUpdateConfig = onUpdateConfig,
                            onOpenAccounts = onOpenAccounts,
                            onOpenInstances = onOpenInstances,
                            onOpenClassicSettings = onOpenClassicSettings,
                            onCheckUpdates = onCheckUpdates,
                            onExportConfig = onExportConfig,
                            onRestoreBackup = onRestoreBackup,
                            onResetAll = onResetAll
                        )
                    }
                }
            }
        }
    } else {
        // Portrait single-panel responsive layout
        GlassPanel(
            cornerRadius = 20.dp,
            padding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (!portraitDetailOpen) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(26.dp))
                        Column {
                            Text("Settings", color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Configure ANGELIC to your preference.", color = p.textSecondary, fontSize = 11.sp)
                        }
                    }
                    SETTINGS_CATEGORIES.forEach { cat ->
                        GlassRow(
                            selected = cat.id == selectedCategory,
                            cornerRadius = 14.dp,
                            onClick = {
                                selectedCategory = cat.id
                                portraitDetailOpen = true
                            }
                        ) {
                            Icon(cat.icon, contentDescription = cat.title, tint = p.accentBright, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.title, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(cat.subtitle, color = p.textMuted, fontSize = 11.sp)
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.textSecondary)
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { portraitDetailOpen = false }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = p.accentBright)
                        Spacer(Modifier.width(6.dp))
                        Text("Back to Settings", color = p.accentBright, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    SettingsDetailContent(
                        category = activeCat,
                        snapshot = snapshot,
                        device = device,
                        onUpdateConfig = onUpdateConfig,
                        onOpenAccounts = onOpenAccounts,
                        onOpenInstances = onOpenInstances,
                        onOpenClassicSettings = onOpenClassicSettings,
                        onCheckUpdates = onCheckUpdates,
                        onExportConfig = onExportConfig,
                        onRestoreBackup = onRestoreBackup,
                        onResetAll = onResetAll
                    )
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
    onOpenAccounts: () -> Unit,
    onOpenInstances: () -> Unit,
    onOpenClassicSettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    onExportConfig: () -> Unit,
    onRestoreBackup: () -> Unit,
    onResetAll: () -> Unit
) {
    val p = LocalAngelicPalette.current
    val cfg = snapshot.config

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(category.icon, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(26.dp))
            Column {
                Text(category.title, color = p.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(category.subtitle, color = p.textMuted, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(2.dp))

        when (category.id) {
            "general" -> {
                ToggleSettingRow("Enable Client", "Turn ANGELIC features on or off.", Icons.Rounded.Verified, cfg.general.clientEnabled) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(clientEnabled = it)))
                }
                ToggleSettingRow("Show Watermark", "Display ANGELIC watermark in-game.", Icons.Rounded.AutoAwesome, cfg.general.showWatermark) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(showWatermark = it)))
                }
                ToggleSettingRow("Notification Toasts", "Show client notifications (e.g. module toggle).", Icons.Rounded.Notifications, cfg.general.notificationToasts) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(notificationToasts = it)))
                }
                ToggleSettingRow("Start on Minecraft", "Auto-enable client overlays when launching Minecraft.", Icons.AutoMirrored.Rounded.Launch, cfg.general.startOnMinecraft) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(startOnMinecraft = it)))
                }
                ToggleSettingRow("Opening Animation", "Play the winged ANGELIC intro on startup.", Icons.Rounded.Animation, cfg.general.openingAnimationEnabled) {
                    onUpdateConfig(cfg.copy(general = cfg.general.copy(openingAnimationEnabled = it)))
                }
                DropdownSettingRow(
                    title = "Language",
                    subtitle = "Change the client language.",
                    icon = Icons.Rounded.Language,
                    selectedKey = cfg.general.language,
                    options = listOf("en" to "English", "es" to "Español", "pt" to "Português", "de" to "Deutsch", "ja" to "日本語", "zh" to "中文")
                ) { onUpdateConfig(cfg.copy(general = cfg.general.copy(language = it))) }
                DropdownSettingRow(
                    title = "Startup Screen",
                    subtitle = "Choose which page opens after splash.",
                    icon = Icons.Rounded.Home,
                    selectedKey = cfg.general.startupBehavior,
                    options = listOf("home" to "Home", "last_tab" to "Last Visited", "quick_launch" to "Quick Launch")
                ) { onUpdateConfig(cfg.copy(general = cfg.general.copy(startupBehavior = it))) }
            }

            "performance" -> {
                DropdownSettingRow(
                    title = "Performance Mode",
                    subtitle = "Adjust visual effects for lower-end devices.",
                    icon = Icons.Rounded.Speed,
                    selectedKey = cfg.performance.mode,
                    options = listOf("quality" to "Quality", "balanced" to "Balanced", "lightweight" to "Lightweight")
                ) { mode ->
                    val autoParticles = mode != "lightweight"
                    val autoBlur = mode == "quality"
                    val count = when (mode) { "quality" -> 36; "balanced" -> 22; else -> 0 }
                    onUpdateConfig(
                        cfg.copy(
                            performance = cfg.performance.copy(
                                mode = mode,
                                backgroundParticles = autoParticles,
                                backgroundBlur = autoBlur,
                                maxParticleCount = count
                            )
                        )
                    )
                }
                ToggleSettingRow("UI Animations", "Smooth transitions and glowing pulse.", Icons.Rounded.AutoFixHigh, cfg.performance.uiAnimationsEnabled) {
                    onUpdateConfig(cfg.copy(performance = cfg.performance.copy(uiAnimationsEnabled = it)))
                }
                ToggleSettingRow("Background Effects", "Floating feathers and moonlight dust.", Icons.Rounded.Grain, cfg.performance.backgroundParticles) {
                    onUpdateConfig(cfg.copy(performance = cfg.performance.copy(backgroundParticles = it)))
                }
                ToggleSettingRow("Background Blur (API 31+)", "Hardware glass blur on supported Android.", Icons.Rounded.BlurOn, cfg.performance.backgroundBlur) {
                    onUpdateConfig(cfg.copy(performance = cfg.performance.copy(backgroundBlur = it)))
                }
                SliderSettingRow("Particle Density", "${cfg.performance.maxParticleCount} particles", cfg.performance.maxParticleCount.toFloat(), 0f..56f) { v ->
                    onUpdateConfig(cfg.copy(performance = cfg.performance.copy(maxParticleCount = v.toInt())))
                }
                ToggleSettingRow("Diagnostics Overlay", "Show Rust RSS/load summary in header.", Icons.Rounded.Analytics, cfg.performance.diagnosticsOverlay) {
                    onUpdateConfig(cfg.copy(performance = cfg.performance.copy(diagnosticsOverlay = it)))
                }
            }

            "game" -> {
                InfoRow("Detected Minecraft", if (device.mcInstalled) "${device.detectedMcVersion} (${if (device.mcFromPlayStore) "Google Play" else "Unverified"})" else "Not installed")
                ToggleSettingRow("Version Isolation", "Keep separate worlds/settings per imported version.", Icons.Rounded.FolderCopy, cfg.game.versionIsolation) {
                    onUpdateConfig(cfg.copy(game = cfg.game.copy(versionIsolation = it)))
                }
                ToggleSettingRow("Keep Alive Service", "Use foreground service while game is backgrounded.", Icons.Rounded.Shield, cfg.game.foregroundService) {
                    onUpdateConfig(cfg.copy(game = cfg.game.copy(foregroundService = it)))
                }
                ToggleSettingRow("Lower Touch Latency", "Request reduced input buffering in game.", Icons.Rounded.TouchApp, cfg.game.lowerTouchLatency) {
                    onUpdateConfig(cfg.copy(game = cfg.game.copy(lowerTouchLatency = it)))
                }
                ToggleSettingRow("Pause-Menu Only Mod Menu", "Only open mod menu while game is paused.", Icons.Rounded.PauseCircle, cfg.game.pauseMenuOnlyModMenu) {
                    onUpdateConfig(cfg.copy(game = cfg.game.copy(pauseMenuOnlyModMenu = it)))
                }
                ToggleSettingRow("Hide HUD in Menus", "Auto-hide launcher overlays in game menus.", Icons.Rounded.VisibilityOff, cfg.game.hideLauncherHudInMenus) {
                    onUpdateConfig(cfg.copy(game = cfg.game.copy(hideLauncherHudInMenus = it)))
                }
                SliderSettingRow("Mod Menu Opacity", "${cfg.game.modMenuOpacity}%", cfg.game.modMenuOpacity.toFloat(), 70f..100f) { v ->
                    onUpdateConfig(cfg.copy(game = cfg.game.copy(modMenuOpacity = v.toInt())))
                }
                GlassRow(onClick = onOpenInstances, cornerRadius = 13.dp) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = p.accentBright)
                    Spacer(Modifier.width(10.dp))
                    Text("Manage Minecraft Versions & APKs", color = p.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.textSecondary)
                }
                GlassRow(onClick = onOpenClassicSettings, cornerRadius = 13.dp) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = p.accentBright)
                    Spacer(Modifier.width(10.dp))
                    Text("Advanced LeviLauncher Settings", color = p.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.textSecondary)
                }
            }

            "theme" -> {
                DropdownSettingRow(
                    title = "Theme Preset",
                    subtitle = "Cosmic Bloom is the default v2.0.0 theme.",
                    icon = Icons.Rounded.Palette,
                    selectedKey = cfg.theme.mode,
                    options = listOf(
                        "cosmic_bloom" to "Cosmic Bloom (Default)",
                        "midnight_purple" to "Midnight Purple",
                        "electric_blue" to "Electric Blue",
                        "magenta_eclipse" to "Magenta Eclipse",
                        "original_angelic" to "Original ANGELIC",
                        "light_glass" to "Light Glass"
                    )
                ) { preset ->
                    val defaultAccent = when (preset) {
                        "midnight_purple" -> "#9E5CFF"
                        "electric_blue" -> "#287BFF"
                        "magenta_eclipse" -> "#E044FF"
                        "original_angelic" -> "#A78BFA"
                        else -> "#803BFF"
                    }
                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(mode = preset, accentHex = defaultAccent)))
                }

                val accents = listOf(
                    "#803BFF" to "Cosmic",
                    "#B58AFF" to "Lavender",
                    "#287BFF" to "Electric",
                    "#E044FF" to "Magenta",
                    "#6EE7B7" to "Mint",
                    "#FCD34D" to "Crown"
                )
                GlassPanel(cornerRadius = 14.dp, padding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Accent Color", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            accents.forEach { (hex, label) ->
                                val selected = cfg.theme.accentHex.equals(hex, true)
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(accentHex = hex)))
                                }) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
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
                SliderSettingRow("Glow Intensity", "${(cfg.theme.glowIntensity * 100).toInt()}%", cfg.theme.glowIntensity, 0f..1f) { v ->
                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(glowIntensity = v)))
                }
                SliderSettingRow("Glass Opacity", "${(cfg.theme.panelOpacity * 100).toInt()}%", cfg.theme.panelOpacity, 0.4f..0.96f) { v ->
                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(panelOpacity = v)))
                }
                SliderSettingRow("Border Intensity", "${(cfg.theme.borderIntensity * 100).toInt()}%", cfg.theme.borderIntensity, 0f..1f) { v ->
                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(borderIntensity = v)))
                }
                SliderSettingRow("Animation Speed", "${(cfg.theme.animationIntensity * 100).toInt()}%", cfg.theme.animationIntensity, 0f..1f) { v ->
                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(animationIntensity = v)))
                }
                SliderSettingRow("Floating Orb Size", "${cfg.theme.orbSizeDp} dp", cfg.theme.orbSizeDp.toFloat(), 32f..84f) { v ->
                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(orbSizeDp = v.toInt())))
                }
                SliderSettingRow("Floating Orb Opacity", "${cfg.theme.orbOpacity}%", cfg.theme.orbOpacity.toFloat(), 25f..100f) { v ->
                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(orbOpacity = v.toInt())))
                }
                ToggleSettingRow("Floating Orb Glow", "Enable breathing halo around the cosmic orb.", Icons.Rounded.AutoAwesome, cfg.theme.orbGlow) {
                    onUpdateConfig(cfg.copy(theme = cfg.theme.copy(orbGlow = it)))
                }
            }

            "account" -> {
                InfoRow("Active Xbox Account", device.accountGamertag ?: "Not signed in (${device.accountCount} saved)")
                InfoRow("Discord Rich Presence", if (DiscordPresence.isConfigured()) "Configured" else "Unavailable (SDK AAR not bundled)")
                ToggleSettingRow("Launcher-Managed Login", "Use saved Microsoft credentials when launching.", Icons.Rounded.Key, cfg.account.launcherManagedMcLogin) {
                    onUpdateConfig(cfg.copy(account = cfg.account.copy(launcherManagedMcLogin = it)))
                }
                ToggleSettingRow("Local Backup Snapshots", "Save previous JSON config before updates.", Icons.Rounded.Backup, cfg.account.autoSyncLocalBackups) {
                    onUpdateConfig(cfg.copy(account = cfg.account.copy(autoSyncLocalBackups = it)))
                }
                GlassRow(onClick = onOpenAccounts, cornerRadius = 13.dp) {
                    Icon(Icons.Rounded.ManageAccounts, contentDescription = null, tint = p.accentBright)
                    Spacer(Modifier.width(10.dp))
                    Text("Open Xbox / Microsoft Accounts", color = p.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Export Config", false, onExportConfig)
                    GlassChip("Restore Backup", false, onRestoreBackup)
                }
            }

            "about" -> {
                InfoRow("ANGELIC Version", "v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
                InfoRow("Rust Core Version", "v${snapshot.coreVersion}")
                InfoRow("Min Minecraft Version", snapshot.minMcVersion)
                InfoRow("Base Project", "LiteLDev/LeviLauncher-Android (Apache-2.0)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip("Check Updates", true, onCheckUpdates)
                    GlassChip("Reset All Settings", false, onResetAll)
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
    GlassRow(cornerRadius = 14.dp, onClick = { onCheckedChange(!checked) }) {
        Icon(icon, contentDescription = title, tint = p.textPrimary, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = p.textMuted, fontSize = 11.sp, lineHeight = 14.sp)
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
    GlassRow(cornerRadius = 14.dp) {
        Icon(icon, contentDescription = title, tint = p.textPrimary, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = p.textMuted, fontSize = 11.sp)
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
    GlassPanel(cornerRadius = 14.dp, padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(valueLabel, color = p.accentBright, fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
    GlassRow(cornerRadius = 13.dp) {
        Text(label, color = p.textSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
