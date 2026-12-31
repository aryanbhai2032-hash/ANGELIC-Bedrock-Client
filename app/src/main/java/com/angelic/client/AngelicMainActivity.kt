package com.angelic.client

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.core.view.WindowCompat
import com.angelic.client.screens.*
import com.angelic.client.theme.*
import com.angelic.core.*
import kotlinx.coroutines.delay
import org.levimc.launcher.BuildConfig
import org.levimc.launcher.R
import org.levimc.launcher.core.minecraft.MinecraftLauncher
import org.levimc.launcher.core.versions.VersionManager
import org.levimc.launcher.ui.activities.*
import org.levimc.launcher.util.GithubReleaseUpdater
import org.levimc.launcher.util.PermissionsHandler

private data class NavItem(val id: String, val label: String, val icon: ImageVector)

private val NAV_ITEMS = listOf(
    NavItem("home", "Home", Icons.Rounded.Home),
    NavItem("modules", "Modules", Icons.Rounded.ViewInAr),
    NavItem("hud", "HUD Editor", Icons.Rounded.SettingsOverscan),
    NavItem("profiles", "Profiles", Icons.Rounded.Layers),
    NavItem("tools", "Tools", Icons.Rounded.Handyman),
    NavItem("settings", "Settings", Icons.Rounded.Settings),
    NavItem("about", "About", Icons.Rounded.Info)
)

class AngelicMainActivity : ComponentActivity() {

    private lateinit var permissionLauncher: ActivityResultLauncher<Intent>
    private lateinit var minecraftLauncher: MinecraftLauncher
    private val snapshotState = mutableStateOf(EngineSnapshot())
    private val deviceState = mutableStateOf<DeviceAndGameStatus?>(null)
    private val toastState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            AngelicCrashLogger.breadcrumb("AngelicMainActivity.onCreate start")
            try {
                WindowCompat.setDecorFitsSystemWindows(window, false)
            } catch (_: Throwable) {
            }

            permissionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                PermissionsHandler.getInstance().onActivityResult(result.resultCode, result.data)
            }
            PermissionsHandler.getInstance().setActivity(this, permissionLauncher)
            minecraftLauncher = MinecraftLauncher(this)

            val initial = AngelicBridge.ensureInitialized(applicationContext)
            val syncedInitial = try {
                AngelicSync.syncOnStartupOrLaunch(applicationContext, initial)
            } catch (t: Throwable) {
                AngelicCrashLogger.recordNonFatal(applicationContext, "AngelicSync.syncOnStartupOrLaunch", t)
                initial
            }
            snapshotState.value = syncedInitial
            deviceState.value = AngelicSync.readDeviceAndGameStatus(this)

            setContent {
                val snap by snapshotState
                val dev = deviceState.value ?: AngelicSync.readDeviceAndGameStatus(this)
                val toast by toastState

                LaunchedEffect(toast) {
                    if (toast != null) {
                        delay(2600)
                        toastState.value = null
                    }
                }

                AngelicTheme(
                    themeConfig = snap.config.theme,
                    animationsEnabled = snap.config.performance.uiAnimationsEnabled,
                    particlesEnabled = snap.config.performance.backgroundParticles,
                    maxParticles = snap.config.performance.maxParticleCount,
                    lowPerformanceMode = snap.config.performance.lowPerformanceMode
                ) {
                    AngelicShell(
                        snapshot = snap,
                        device = dev,
                        toastMessage = toast,
                        onLaunchMinecraft = { launchMinecraft() },
                        onUpdateConfig = { cfg ->
                            val prev = snapshotState.value.config
                            val res = AngelicBridge.saveConfig(cfg)
                            applyDispatch(res) { next ->
                                AngelicSync.syncConfigDeltaToLauncher(applicationContext, prev, next.config, forceOverwrite = false)
                            }
                        },
                        onToggleModule = { id, on ->
                            val res = AngelicBridge.toggleModule(id, on)
                            applyDispatch(res) {
                                AngelicSync.syncModuleToggleToLauncher(applicationContext, id, on)
                            }
                        },
                        onFavoriteModule = { id, fav ->
                            val res = AngelicBridge.setModuleFavorite(id, fav)
                            applyDispatch(res) {
                                AngelicSync.syncModuleFavoriteToLauncher(applicationContext, id, fav)
                            }
                        },
                        onSetModuleSetting = { id, key, type, value ->
                            val res = AngelicBridge.setModuleSetting(id, key, type, value)
                            applyDispatch(res) {
                                AngelicSync.syncModuleSettingToLauncher(applicationContext, id, key, value)
                            }
                        },
                        onResetModule = { id ->
                            val res = AngelicBridge.resetModule(id)
                            applyDispatch(res) { next ->
                                AngelicSync.syncSingleModuleToLauncher(
                                    applicationContext,
                                    id,
                                    next.modules.firstOrNull { it.definition.id == id }
                                )
                            }
                        },
                        onSaveHud = { layout, name ->
                            val prevHud = snapshotState.value.config.hudLayout
                            val res = AngelicBridge.saveHudLayout(layout, name)
                            applyDispatch(res) { next ->
                                AngelicSync.syncHudDeltaToLauncher(
                                    applicationContext,
                                    prevHud,
                                    next.config.hudLayout,
                                    forcePositions = !name.isNullOrBlank()
                                )
                            }
                        },
                        onResetHud = {
                            val res = AngelicBridge.resetHudLayout()
                            applyDispatch(res) { next ->
                                AngelicSync.clearAndResetHudDisplays(applicationContext, next.config.hudLayout)
                            }
                        },
                        onCreateProfile = { name, desc -> applyDispatch(AngelicBridge.createProfile(name, desc)) },
                        onRenameProfile = { id, name -> applyDispatch(AngelicBridge.renameProfile(id, name)) },
                        onDuplicateProfile = { id -> applyDispatch(AngelicBridge.duplicateProfile(id)) },
                        onDeleteProfile = { id ->
                            val prevActive = snapshotState.value.activeProfileId
                            val res = AngelicBridge.deleteProfile(id)
                            applyDispatch(res) { next ->
                                if (next.activeProfileId != prevActive) {
                                    AngelicSync.syncProfileModulesAndHudToLauncher(applicationContext, next)
                                }
                            }
                        },
                        onActivateProfile = { id ->
                            val res = AngelicBridge.activateProfile(id)
                            applyDispatch(res) { next ->
                                AngelicSync.syncProfileModulesAndHudToLauncher(applicationContext, next)
                            }
                        },
                        onSetDefaultProfile = { id -> applyDispatch(AngelicBridge.setDefaultProfile(id)) },
                        onExportProfile = { id -> handleExport(AngelicBridge.exportProfile(id), "ANGELIC Profile JSON") },
                        onImportProfile = { json -> applyDispatch(AngelicBridge.importProfile(json)) },
                        onExportConfig = { handleExport(AngelicBridge.exportConfig(), "ANGELIC Config JSON") },
                        onRestoreBackup = {
                            val prev = snapshotState.value.config
                            val res = AngelicBridge.restoreBackup()
                            applyDispatch(res) { next ->
                                AngelicSync.syncConfigDeltaToLauncher(applicationContext, prev, next.config, forceOverwrite = true)
                            }
                        },
                        onResetAll = {
                            val res = AngelicBridge.resetAll()
                            applyDispatch(res) { next ->
                                AngelicSync.resetLauncherFromSnapshot(applicationContext, next)
                            }
                        },
                        onExportDiagnosticLog = {
                            val saved = AngelicCrashLogger.exportDiagnosticLogNow(applicationContext)
                            showToast(if (saved != null) "Log saved: $saved" else "Failed to write diagnostic log")
                        },
                        onOpenInstances = { startActivity(Intent(this, InstancesActivity::class.java)) },
                        onOpenContent = { startActivity(Intent(this, ContentManagementActivity::class.java)) },
                        onOpenAccounts = { startActivity(Intent(this, AccountsActivity::class.java)) },
                        onOpenPackages = { startActivity(Intent(this, org.levimc.launcher.ui.packages.PackagesActivity::class.java)) },
                        onOpenModsManager = { startActivity(Intent(this, ModsFullscreenActivity::class.java)) },
                        onOpenClassicSettings = { startActivity(Intent(this, SettingsActivity::class.java)) },
                        onCheckUpdates = {
                            GithubReleaseUpdater(
                                this,
                                "aryanbhai2032-hash",
                                "ANGELIC-Bedrock-Client",
                                permissionLauncher
                            ).checkUpdateOnLaunch()
                            showToast("Checking GitHub releases for updates...")
                        }
                    )
                }
            }
            AngelicCrashLogger.breadcrumb("AngelicMainActivity.onCreate complete")
        } catch (t: Throwable) {
            AngelicCrashLogger.handleFatalAndShow(this, "AngelicMainActivity.onCreate", t)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            deviceState.value = AngelicSync.readDeviceAndGameStatus(this)
            val refreshed = AngelicSync.importLauncherStateToEngine(applicationContext, snapshotState.value)
            if (refreshed != null) {
                snapshotState.value = refreshed
            }
        } catch (t: Throwable) {
            AngelicCrashLogger.recordNonFatal(applicationContext, "AngelicMainActivity.onResume", t)
        }
    }

    private fun applyDispatch(result: DispatchResult, onSuccessSync: ((EngineSnapshot) -> Unit)? = null) {
        result.snapshot?.let { snap ->
            snapshotState.value = snap
            if (result.ok) {
                onSuccessSync?.invoke(snap)
            }
        }
        val notice = result.error ?: result.message
        if (!notice.isNullOrBlank()) {
            showToast(notice)
        }
    }

    private fun showToast(msg: String) {
        if (snapshotState.value.config.general.notificationToasts) {
            toastState.value = msg
        } else {
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleExport(result: DispatchResult, label: String) {
        if (!result.ok) {
            showToast(result.error ?: "Export failed")
            return
        }
        val json = AngelicBridge.extractExportJson(result)
        if (json.isNullOrBlank()) {
            showToast("Nothing to export")
            return
        }
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, json))
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, label)
            putExtra(Intent.EXTRA_TEXT, json)
        }
        showToast("$label copied to clipboard")
        startActivity(Intent.createChooser(share, "Share $label"))
    }

    private fun launchMinecraft() {
        val version = try {
            VersionManager.get(this).selectedVersion
                ?: VersionManager.get(this).installedVersions.firstOrNull()
        } catch (err: Throwable) {
            showToast("VersionManager error: ${err.message}")
            return
        }
        if (version == null) {
            showToast("No Minecraft installation found. Import or install Minecraft first.")
            startActivity(Intent(this, InstancesActivity::class.java))
            return
        }
        try {
            snapshotState.value = AngelicSync.syncOnStartupOrLaunch(applicationContext, snapshotState.value)
        } catch (t: Throwable) {
            AngelicCrashLogger.recordNonFatal(applicationContext, "AngelicSync.syncOnLaunch", t)
        }
        minecraftLauncher.launch(intent, version, object : MinecraftLauncher.LaunchCallback {
            override fun onLaunchStarted() {
                showToast("Launching Minecraft ${version.versionCode ?: ""}...")
            }

            override fun onLaunchFailed(e: Exception) {
                showToast(e.message ?: "Minecraft launch failed")
            }
        })
    }
}

@Composable
private fun AngelicShell(
    snapshot: EngineSnapshot,
    device: DeviceAndGameStatus,
    toastMessage: String?,
    onLaunchMinecraft: () -> Unit,
    onUpdateConfig: (AngelicConfig) -> Unit,
    onToggleModule: (String, Boolean) -> Unit,
    onFavoriteModule: (String, Boolean) -> Unit,
    onSetModuleSetting: (String, String, String, Any) -> Unit,
    onResetModule: (String) -> Unit,
    onSaveHud: (List<HudElementLayout>, String?) -> Unit,
    onResetHud: () -> Unit,
    onCreateProfile: (String, String) -> Unit,
    onRenameProfile: (String, String) -> Unit,
    onDuplicateProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onActivateProfile: (String) -> Unit,
    onSetDefaultProfile: (String) -> Unit,
    onExportProfile: (String) -> Unit,
    onImportProfile: (String) -> Unit,
    onExportConfig: () -> Unit,
    onRestoreBackup: () -> Unit,
    onResetAll: () -> Unit,
    onExportDiagnosticLog: () -> Unit,
    onOpenInstances: () -> Unit,
    onOpenContent: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenPackages: () -> Unit,
    onOpenModsManager: () -> Unit,
    onOpenClassicSettings: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val p = LocalAngelicPalette.current
    var currentTab by remember { mutableStateOf("home") }
    var settingsCategory by remember { mutableStateOf("general") }

    // Persistent composited backdrop (RenderEffect blur, violet bloom, particles) stays mounted
    // OUTSIDE screen transitions so switching tabs, dialogs, or pressing Back never resets blur!
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        AngelicPersistentBackdrop()

        val isWide = maxWidth >= 560.dp
        val railWidth = when {
            maxWidth >= 960.dp -> 198.dp
            maxWidth >= 760.dp -> 178.dp
            else -> 150.dp
        }

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Glass Sidebar matching v2.1.0 reference image
                Box(
                    modifier = Modifier
                        .width(railWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    p.bgCharcoal.copy(alpha = (p.glassPanel.alpha + 0.10f).coerceAtMost(0.92f)),
                                    p.bgDeep.copy(alpha = (p.glassPanel.alpha + 0.06f).coerceAtMost(0.88f))
                                )
                            )
                        )
                        .border(0.9.dp, p.purpleBorder, RoundedCornerShape(22.dp))
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Image(
                                painter = painterResource(R.drawable.angelic_emblem),
                                contentDescription = "ANGELIC Logo",
                                modifier = Modifier.size(56.dp),
                                contentScale = ContentScale.Fit
                            )
                            Text(
                                "ANGELIC",
                                color = p.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.6.sp
                            )
                            Text(
                                "Minecraft Bedrock Client",
                                color = p.textMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))

                            NAV_ITEMS.forEach { item ->
                                val selected = currentTab == item.id
                                GlassRow(
                                    selected = selected,
                                    cornerRadius = 13.dp,
                                    padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    onClick = { currentTab = item.id }
                                ) {
                                    Icon(
                                        item.icon,
                                        contentDescription = item.label,
                                        tint = if (selected) Color.White else p.textSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        item.label,
                                        color = if (selected) Color.White else p.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Bottom version + real client status badge matching reference screenshot
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.glassRow)
                                .border(0.8.dp, p.silverBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = p.accentBright,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    "v${BuildConfig.VERSION_NAME}",
                                    color = p.textPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val active = snapshot.config.general.clientEnabled
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (active) p.success else p.warning)
                                )
                                Text(
                                    if (active) "Online" else "Paused",
                                    color = p.textSecondary,
                                    fontSize = 9.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Main Content Area
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    ScreenHost(
                        tab = currentTab,
                        settingsCategory = settingsCategory,
                        isWide = true,
                        snapshot = snapshot,
                        device = device,
                        onNavigate = { currentTab = it },
                        onNavigateToSettings = { cat ->
                            settingsCategory = cat
                            currentTab = "settings"
                        },
                        onLaunchMinecraft = onLaunchMinecraft,
                        onUpdateConfig = onUpdateConfig,
                        onToggleModule = onToggleModule,
                        onFavoriteModule = onFavoriteModule,
                        onSetModuleSetting = onSetModuleSetting,
                        onResetModule = onResetModule,
                        onSaveHud = onSaveHud,
                        onResetHud = onResetHud,
                        onCreateProfile = onCreateProfile,
                        onRenameProfile = onRenameProfile,
                        onDuplicateProfile = onDuplicateProfile,
                        onDeleteProfile = onDeleteProfile,
                        onActivateProfile = onActivateProfile,
                        onSetDefaultProfile = onSetDefaultProfile,
                        onExportProfile = onExportProfile,
                        onImportProfile = onImportProfile,
                        onExportConfig = onExportConfig,
                        onRestoreBackup = onRestoreBackup,
                        onResetAll = onResetAll,
                        onExportDiagnosticLog = onExportDiagnosticLog,
                        onOpenInstances = onOpenInstances,
                        onOpenContent = onOpenContent,
                        onOpenAccounts = onOpenAccounts,
                        onOpenPackages = onOpenPackages,
                        onOpenModsManager = onOpenModsManager,
                        onOpenClassicSettings = onOpenClassicSettings,
                        onCheckUpdates = onCheckUpdates
                    )
                }
            }
        } else {
            // Adaptive Portrait / Narrow Multi-Window Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    ScreenHost(
                        tab = currentTab,
                        settingsCategory = settingsCategory,
                        isWide = false,
                        snapshot = snapshot,
                        device = device,
                        onNavigate = { currentTab = it },
                        onNavigateToSettings = { cat ->
                            settingsCategory = cat
                            currentTab = "settings"
                        },
                        onLaunchMinecraft = onLaunchMinecraft,
                        onUpdateConfig = onUpdateConfig,
                        onToggleModule = onToggleModule,
                        onFavoriteModule = onFavoriteModule,
                        onSetModuleSetting = onSetModuleSetting,
                        onResetModule = onResetModule,
                        onSaveHud = onSaveHud,
                        onResetHud = onResetHud,
                        onCreateProfile = onCreateProfile,
                        onRenameProfile = onRenameProfile,
                        onDuplicateProfile = onDuplicateProfile,
                        onDeleteProfile = onDeleteProfile,
                        onActivateProfile = onActivateProfile,
                        onSetDefaultProfile = onSetDefaultProfile,
                        onExportProfile = onExportProfile,
                        onImportProfile = onImportProfile,
                        onExportConfig = onExportConfig,
                        onRestoreBackup = onRestoreBackup,
                        onResetAll = onResetAll,
                        onExportDiagnosticLog = onExportDiagnosticLog,
                        onOpenInstances = onOpenInstances,
                        onOpenContent = onOpenContent,
                        onOpenAccounts = onOpenAccounts,
                        onOpenPackages = onOpenPackages,
                        onOpenModsManager = onOpenModsManager,
                        onOpenClassicSettings = onOpenClassicSettings,
                        onCheckUpdates = onCheckUpdates
                    )
                }

                // Scrollable Glass Bottom Navigation Bar (zero clipped labels!)
                GlassPanel(
                    cornerRadius = 18.dp,
                    padding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentTab == item.id
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 52.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (selected) p.accent.copy(alpha = 0.34f) else Color.Transparent)
                                    .clickable { currentTab = item.id }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = item.label,
                                    tint = if (selected) Color.White else p.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    item.label.substringBefore(" "),
                                    color = if (selected) p.textPrimary else p.textMuted,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 10.dp)
        ) {
            GlassPanel(active = true, cornerRadius = 50.dp, padding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)) {
                Text(toastMessage.orEmpty(), color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ScreenHost(
    tab: String,
    settingsCategory: String,
    isWide: Boolean,
    snapshot: EngineSnapshot,
    device: DeviceAndGameStatus,
    onNavigate: (String) -> Unit,
    onNavigateToSettings: (String) -> Unit,
    onLaunchMinecraft: () -> Unit,
    onUpdateConfig: (AngelicConfig) -> Unit,
    onToggleModule: (String, Boolean) -> Unit,
    onFavoriteModule: (String, Boolean) -> Unit,
    onSetModuleSetting: (String, String, String, Any) -> Unit,
    onResetModule: (String) -> Unit,
    onSaveHud: (List<HudElementLayout>, String?) -> Unit,
    onResetHud: () -> Unit,
    onCreateProfile: (String, String) -> Unit,
    onRenameProfile: (String, String) -> Unit,
    onDuplicateProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onActivateProfile: (String) -> Unit,
    onSetDefaultProfile: (String) -> Unit,
    onExportProfile: (String) -> Unit,
    onImportProfile: (String) -> Unit,
    onExportConfig: () -> Unit,
    onRestoreBackup: () -> Unit,
    onResetAll: () -> Unit,
    onExportDiagnosticLog: () -> Unit,
    onOpenInstances: () -> Unit,
    onOpenContent: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenPackages: () -> Unit,
    onOpenModsManager: () -> Unit,
    onOpenClassicSettings: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val animMs = if (snapshot.config.theme.reducedMotion || snapshot.config.performance.lowPerformanceMode) 0 else 180
    Crossfade(
        targetState = tab,
        animationSpec = tween(animMs),
        label = "screenHost"
    ) { active ->
        when (active) {
            "home" -> HomeScreen(
                snapshot = snapshot,
                device = device,
                onLaunchMinecraft = onLaunchMinecraft,
                onNavigate = onNavigate,
                onNavigateToSettingsCategory = onNavigateToSettings,
                onToggleThemeMode = {
                    val next = if (snapshot.config.theme.mode == "light_glass") "heavenly_dark_glass" else "light_glass"
                    onUpdateConfig(snapshot.config.copy(theme = snapshot.config.theme.copy(mode = next)))
                },
                onOpenInstances = onOpenInstances,
                onOpenTools = { onNavigate("tools") },
                onCheckUpdates = onCheckUpdates,
                onExportDiagnosticLog = onExportDiagnosticLog
            )
            "modules" -> ModulesScreen(
                snapshot = snapshot,
                onToggleModule = onToggleModule,
                onFavoriteModule = onFavoriteModule,
                onSetSetting = onSetModuleSetting,
                onResetModule = onResetModule,
                onOpenContent = onOpenContent,
                onOpenModsManager = onOpenModsManager
            )
            "hud" -> HudEditorScreen(
                snapshot = snapshot,
                onSaveLayout = onSaveHud,
                onResetLayout = onResetHud,
                onLaunchMinecraft = onLaunchMinecraft
            )
            "profiles" -> ProfilesScreen(
                snapshot = snapshot,
                onCreate = onCreateProfile,
                onRename = onRenameProfile,
                onDuplicate = onDuplicateProfile,
                onDelete = onDeleteProfile,
                onActivate = onActivateProfile,
                onSetDefault = onSetDefaultProfile,
                onExport = onExportProfile,
                onImportJson = onImportProfile,
                onRestoreBackup = onRestoreBackup
            )
            "tools" -> LauncherToolsScreen(
                device = device,
                onOpenInstances = onOpenInstances,
                onOpenContent = onOpenContent,
                onOpenPackages = onOpenPackages,
                onOpenAccounts = onOpenAccounts,
                onOpenModsManager = onOpenModsManager,
                onOpenClassicSettings = onOpenClassicSettings,
                onCheckUpdates = onCheckUpdates,
                onExportDiagnosticLog = onExportDiagnosticLog
            )
            "settings" -> SettingsScreen(
                snapshot = snapshot,
                device = device,
                isWide = isWide,
                initialCategory = settingsCategory,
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
            "about" -> AboutScreen(
                snapshot = snapshot,
                device = device,
                onCheckUpdates = onCheckUpdates,
                onExportConfig = onExportConfig,
                onRestoreBackup = onRestoreBackup,
                onExportDiagnosticLog = onExportDiagnosticLog
            )
        }
    }
}
