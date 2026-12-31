package com.angelic.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AngelicSyncPolicyTest {

    @Test
    fun startupSeedsOnlyOnGenuineFreshInstall() {
        assertEquals(
            AngelicSyncPolicy.StartupAction.SEED_FROM_ENGINE,
            AngelicSyncPolicy.decideStartupAction(false, false)
        )
        // Existing install upgrading from older version with prefs already saved
        assertEquals(
            AngelicSyncPolicy.StartupAction.IMPORT_FROM_LAUNCHER,
            AngelicSyncPolicy.decideStartupAction(false, true)
        )
        // Normal restarts after initial seed
        assertEquals(
            AngelicSyncPolicy.StartupAction.IMPORT_FROM_LAUNCHER,
            AngelicSyncPolicy.decideStartupAction(true, true)
        )
        assertEquals(
            AngelicSyncPolicy.StartupAction.IMPORT_FROM_LAUNCHER,
            AngelicSyncPolicy.decideStartupAction(true, false)
        )
    }

    @Test
    fun forceOverwriteOnlyOnExplicitResetOrRestoreActions() {
        assertTrue(AngelicSyncPolicy.shouldForceOverwriteOnAction("reset_all"))
        assertTrue(AngelicSyncPolicy.shouldForceOverwriteOnAction("import_config"))
        assertTrue(AngelicSyncPolicy.shouldForceOverwriteOnAction("restore_backup"))
        assertFalse(AngelicSyncPolicy.shouldForceOverwriteOnAction("set_config"))
        assertFalse(AngelicSyncPolicy.shouldForceOverwriteOnAction("toggle_module"))
        assertFalse(AngelicSyncPolicy.shouldForceOverwriteOnAction("save_hud_layout"))
    }

    @Test
    fun menuAppearanceUpdatesAreStrictlyPerKeyDelta() {
        // Unrelated launcher change (e.g. glass blur or watermark) must not touch menu prefs
        assertFalse(AngelicSyncPolicy.shouldPushMenuPaletteOrMode(false, "heavenly_dark_glass", "heavenly_dark_glass"))
        assertFalse(AngelicSyncPolicy.shouldPushMenuGlow(false, true, true, 0.72f, 0.72f))
        assertFalse(AngelicSyncPolicy.shouldPushMenuBorder(false, 0.78f, 0.78f))
        assertFalse(AngelicSyncPolicy.shouldPushMenuAnimSpeed(false, true, true, false, false, 0.85f, 0.85f))
        assertFalse(AngelicSyncPolicy.shouldPushMenuButtonSize(false, 50, 50))
        assertFalse(AngelicSyncPolicy.shouldPushMenuOrbGlow(false, true, true, true, true))

        // Changing button size touches ONLY button size, not palette/glow/border/anim/orbGlow
        assertTrue(AngelicSyncPolicy.shouldPushMenuButtonSize(false, 50, 62))
        assertFalse(AngelicSyncPolicy.shouldPushMenuPaletteOrMode(false, "heavenly_dark_glass", "heavenly_dark_glass"))
        assertFalse(AngelicSyncPolicy.shouldPushMenuGlow(false, true, true, 0.72f, 0.72f))

        // Force reset pushes all menu keys
        assertTrue(AngelicSyncPolicy.shouldPushMenuPaletteOrMode(true, "heavenly_dark_glass", "heavenly_dark_glass"))
        assertTrue(AngelicSyncPolicy.shouldPushMenuGlow(true, true, true, 0.72f, 0.72f))
        assertTrue(AngelicSyncPolicy.shouldPushMenuBorder(true, 0.78f, 0.78f))
        assertTrue(AngelicSyncPolicy.shouldPushMenuAnimSpeed(true, true, true, false, false, 0.85f, 0.85f))
        assertTrue(AngelicSyncPolicy.shouldPushMenuButtonSize(true, 50, 50))
        assertTrue(AngelicSyncPolicy.shouldPushMenuOrbGlow(true, true, true, true, true))
    }

    @Test
    fun inbuiltFavoriteKeyMatchesUnifiedModStableKey() {
        assertEquals("inbuilt:fps_display", AngelicSyncPolicy.inbuiltFavoriteKey("fps_display"))
        assertEquals("inbuilt:fps_display", AngelicSyncPolicy.inbuiltFavoriteKey("inbuilt:fps_display"))
        assertEquals("", AngelicSyncPolicy.inbuiltFavoriteKey(""))
        assertEquals("", AngelicSyncPolicy.inbuiltFavoriteKey(null))
    }

    @Test
    fun mapsInbuiltProviderSettingKeysToRustKeys() {
        assertEquals("zoom_level", AngelicSyncPolicy.mapInbuiltSettingKeyToEngine("zoom", "zoom_level"))
        assertEquals("transition_ms", AngelicSyncPolicy.mapInbuiltSettingKeyToEngine("zoom", "zoom_transition"))
        assertEquals("target_fps", AngelicSyncPolicy.mapInbuiltSettingKeyToEngine("fps_unlocker", "target_fps"))
        assertEquals("sensitivity", AngelicSyncPolicy.mapInbuiltSettingKeyToEngine("gyro", "gyro_sensitivity_multiplier"))
        assertEquals("deadzone", AngelicSyncPolicy.mapInbuiltSettingKeyToEngine("gyro", "gyro_deadzone"))
        assertEquals("sensitivity", AngelicSyncPolicy.mapInbuiltSettingKeyToEngine("virtual_cursor", "cursor_sensitivity"))
        assertEquals("opacity", AngelicSyncPolicy.mapInbuiltSettingKeyToEngine("fps_display", "overlay_opacity"))
        assertEquals("opacity", AngelicSyncPolicy.mapInbuiltSettingKeyToEngine("cps_display", "overlay_opacity"))
        assertNull(AngelicSyncPolicy.mapInbuiltSettingKeyToEngine("zoom", "overlay_lock"))
        assertNull(AngelicSyncPolicy.mapInbuiltSettingKeyToEngine("auto_sprint", "overlay_size"))
    }

    @Test
    fun widgetEditorDoesNotOverwriteUnchangedFpsOrCpsOverlays() {
        assertFalse(
            AngelicSyncPolicy.shouldSyncWidgetToInbuiltManager(
                true,
                true, true,
                0.12f, 0.12f,
                0.20f, 0.20f,
                0.85f, 0.85f
            )
        )
        assertFalse(
            AngelicSyncPolicy.shouldSyncWidgetToInbuiltManager(
                false,
                true, false,
                0.12f, 0.50f,
                0.20f, 0.50f,
                0.85f, 0.50f
            )
        )
        assertTrue(
            AngelicSyncPolicy.shouldSyncWidgetToInbuiltManager(
                true,
                true, true,
                0.12f, 0.45f,
                0.20f, 0.20f,
                0.85f, 0.85f
            )
        )
        assertTrue(
            AngelicSyncPolicy.shouldSyncWidgetToInbuiltManager(
                true,
                true, false,
                0.12f, 0.12f,
                0.20f, 0.20f,
                0.85f, 0.85f
            )
        )
    }

    @Test
    fun configDeltaSyncsOnlyChangedOrForcedFields() {
        assertFalse(AngelicSyncPolicy.shouldSyncConfigToInbuilt(false, false))
        assertTrue(AngelicSyncPolicy.shouldSyncConfigToInbuilt(false, true))
        assertTrue(AngelicSyncPolicy.shouldSyncConfigToInbuilt(true, false))
        assertTrue(AngelicSyncPolicy.shouldPreserveModuleEnabledOnMasterToggle(true, false))
        assertFalse(AngelicSyncPolicy.shouldPreserveModuleEnabledOnMasterToggle(true, true))
    }
}
