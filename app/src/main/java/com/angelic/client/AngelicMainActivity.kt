package com.angelic.client

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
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
    NavItem("hud", "HUD Editor", Icons.Rounded.GpsFixed),
    NavItem("profiles", "Profiles", Icons.Rounded.Layers),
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

            AngelicCrashLogger.breadcrumb("AngelicMainActivity: AngelicBridge.ensureInitialized")
            val initial = AngelicBridge.ensureInitialized(applicationContext)
            try {
                AngelicSync.syncSnapshotToLauncher(applicationContext, initial)
            } catch (t: Throwable) {
                AngelicCrashLogger.recordNonFatal(applicationContext, "AngelicSync.syncSnapshotToLauncher", t)
            }
            snapshotState.value = initial
            deviceState.value = AngelicSync.readDeviceAndGameStatus(this)

            AngelicCrashLogger.breadcrumb("AngelicMainActivity: setContent")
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
                    maxParticles = snap.config.performance.maxParticleCount
                ) {
                    AngelicShell(
                        snapshot = snap,
                        device = dev,
                        toastMessage = toast,
                        onLaunchMinecraft = { launchMinecraft() },
                        onUpdateConfig = { cfg -> applyDispatch(AngelicBridge.saveConfig(cfg)) },
                        onToggleModule = { id, on -> applyDispatch(AngelicBridge.toggleModule(id, on)) },
                        onFavoriteModule = { id, fav -> applyDispatch(AngelicBridge.setModuleFavorite(id, fav)) },
                        onSetModuleSetting = { id, key, type, value ->
                            applyDispatch(AngelicBridge.setModuleSetting(id, key, type, value))
                        },
                        onResetModule = { id -> applyDispatch(AngelicBridge.resetModule(id)) },
                        onSaveHud = { layout, name -> applyDispatch(AngelicBridge.saveHudLayout(layout, name)) },
                        onResetHud = { applyDispatch(AngelicBridge.resetHudLayout()) },
                        onCreateProfile = { name, desc -> applyDispatch(AngelicBridge.createProfile(name, desc)) },
                        onRenameProfile = { id, name -> applyDispatch(AngelicBridge.renameProfile(id, name)) },
                        onDuplicateProfile = { id -> applyDispatch(AngelicBridge.duplicateProfile(id)) },
                        onDeleteProfile = { id -> applyDispatch(AngelicBridge.deleteProfile(id)) },
                        onActivateProfile = { id -> applyDispatch(AngelicBridge.activateProfile(id)) },
                        onSetDefaultProfile = { id -> applyDispatch(AngelicBridge.setDefaultProfile(id)) },
                        onExportProfile = { id -> handleExport(AngelicBridge.exportProfile(id), "ANGELIC Profile JSON") },
                        onImportProfile = { json -> applyDispatch(AngelicBridge.importProfile(json)) },
                        onExportConfig = { handleExport(AngelicBridge.exportConfig(), "ANGELIC Config JSON") },
                        onRestoreBackup = { applyDispatch(AngelicBridge.restoreBackup()) },
                        onResetAll = { applyDispatch(AngelicBridge.resetAll()) },
                        onExportDiagnosticLog = {
                            val saved = AngelicCrashLogger.exportDiagnosticLogNow(applicationContext)
                            showToast(
                                if (saved != null) "Log saved: $saved"
                                else "Failed to write diagnostic log"
                            )
                        },
                        onOpenInstances = { startActivity(Intent(this, InstancesActivity::class.java)) },
                        onOpenContent = { startActivity(Intent(this, ContentManagementActivity::class.java)) },
                        onOpenAccounts = { startActivity(Intent(this, AccountsActivity::class.java)) },
                        onOpenPackages = { startActivity(Intent(this, org.levimc.launcher.ui.packages.PackagesActivity::class.java)) },
                        onOpenModsManager = { startActivity(Intent(this, ModsFullscreenActivity::class.java)) },
                        onOpenClassicSettings = { startActivity(Intent(this, SettingsActivity::class.java)) },
                        onOpenClassicLauncher = { startActivity(Intent(this, MainActivity::class.java)) },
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
            AngelicBridge.getSnapshot()?.let { snapshotState.value = it }
        } catch (t: Throwable) {
            AngelicCrashLogger.recordNonFatal(applicationContext, "AngelicMainActivity.onResume", t)
        }
    }

    private fun applyDispatch(result: DispatchResult) {
        result.snapshot?.let { snap ->
            snapshotState.value = snap
            AngelicSync.syncSnapshotToLauncher(applicationContext, snap)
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
        AngelicSync.syncSnapshotToLauncher(applicationContext, snapshotState.value)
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
    onOpenClassicLauncher: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val p = LocalAngelicPalette.current
    var currentTab by remember { mutableStateOf("home") }
    val blurBg = snapshot.config.performance.backgroundBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgDeep)
    ) {
        val isWide = maxWidth >= 600.dp

        // Wallpaper matching ANGELIC_UI.png
        Image(
            painter = painterResource(R.drawable.angelic_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(if (blurBg) Modifier.blur(4.dp) else Modifier)
                .alpha(if (p.isDark) 0.90f else 0.22f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (p.isDark) {
                        Brush.verticalGradient(listOf(Color(0x66060916), Color(0x8804060E), Color(0xAA050712)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xCCF2F4FC), Color(0xDDE8EBF7)))
                    }
                )
        )

        FeatherParticleField(
            count = p.maxParticles,
            enabled = p.particlesEnabled,
            tint = if (p.isDark) Color(0xFFE9E3FF) else p.accent
        )

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left Glass Navigation Rail matching ANGELIC_UI.png
                GlassPanel(
                    cornerRadius = 24.dp,
                    padding = PaddingValues(12.dp),
                    modifier = Modifier
                        .width(190.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                painter = painterResource(R.drawable.angelic_cosmic_orb_tight),
                                contentDescription = "ANGELIC Cosmic Orb",
                                modifier = Modifier.size(62.dp),
                                contentScale = ContentScale.Fit
                            )
                            Text("ANGELIC", color = p.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                            Text("Bedrock • Cosmic Bloom", color = p.accentBright, fontSize = 10.sp, letterSpacing = 0.6.sp)
                            Spacer(Modifier.height(6.dp))

                            NAV_ITEMS.forEach { item ->
                                val selected = currentTab == item.id
                                GlassRow(
                                    selected = selected,
                                    cornerRadius = 14.dp,
                                    onClick = { currentTab = item.id }
                                ) {
                                    Icon(
                                        item.icon,
                                        contentDescription = item.label,
                                        tint = if (selected) p.accentBright else p.textPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        item.label,
                                        color = if (selected) p.textPrimary else p.textSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(p.glassRow)
                                .border(0.8.dp, p.silverBorder, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "v${BuildConfig.VERSION_NAME} • Cosmic Bloom",
                                color = p.accentBright,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // Active Workspace Content
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    ScreenHost(
                        tab = currentTab,
                        isWide = true,
                        snapshot = snapshot,
                        device = device,
                        onNavigate = { currentTab = it },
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
                        onOpenClassicLauncher = onOpenClassicLauncher,
                        onCheckUpdates = onCheckUpdates
                    )
                }
            }
        } else {
            // Portrait Phone Responsive Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    ScreenHost(
                        tab = currentTab,
                        isWide = false,
                        snapshot = snapshot,
                        device = device,
                        onNavigate = { currentTab = it },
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
                        onOpenClassicLauncher = onOpenClassicLauncher,
                        onCheckUpdates = onCheckUpdates
                    )
                }

                // Floating Glass Bottom Navigation
                GlassPanel(
                    cornerRadius = 20.dp,
                    padding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentTab == item.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) p.accent.copy(alpha = 0.24f) else Color.Transparent)
                                    .clickable { currentTab = item.id }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = item.label,
                                    tint = if (selected) p.accentBright else p.textMuted,
                                    modifier = Modifier.size(20.dp)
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

        // Animated Dark-Glass Notification Toast
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 12.dp)
        ) {
            GlassPanel(active = true, cornerRadius = 50.dp, padding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
                Text(toastMessage.orEmpty(), color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ScreenHost(
    tab: String,
    isWide: Boolean,
    snapshot: EngineSnapshot,
    device: DeviceAndGameStatus,
    onNavigate: (String) -> Unit,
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
    onOpenClassicLauncher: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    Crossfade(targetState = tab, label = "screenHost") { active ->
        when (active) {
            "home" -> HomeScreen(
                snapshot = snapshot,
                device = device,
                onLaunchMinecraft = onLaunchMinecraft,
                onNavigate = onNavigate,
                onToggleClient = { onUpdateConfig(snapshot.config.copy(general = snapshot.config.general.copy(clientEnabled = it))) },
                onToggleWatermark = { onUpdateConfig(snapshot.config.copy(general = snapshot.config.general.copy(showWatermark = it))) },
                onActivateProfile = onActivateProfile,
                onOpenInstances = onOpenInstances,
                onOpenContent = onOpenContent,
                onOpenAccounts = onOpenAccounts,
                onOpenPackages = onOpenPackages,
                onOpenModsManager = onOpenModsManager,
                onCheckUpdates = onCheckUpdates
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
            "settings" -> SettingsScreen(
                snapshot = snapshot,
                device = device,
                isWide = isWide,
                onUpdateConfig = onUpdateConfig,
                onOpenAccounts = onOpenAccounts,
                onOpenInstances = onOpenInstances,
                onOpenClassicSettings = onOpenClassicSettings,
                onCheckUpdates = onCheckUpdates,
                onExportConfig = onExportConfig,
                onRestoreBackup = onRestoreBackup,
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
