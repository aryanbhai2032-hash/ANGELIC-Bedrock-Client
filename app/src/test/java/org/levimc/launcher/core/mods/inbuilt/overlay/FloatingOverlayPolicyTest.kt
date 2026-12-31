package org.levimc.launcher.core.mods.inbuilt.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingOverlayPolicyTest {

    @Test
    fun editHudPillIsAlwaysDisabledInV211() {
        // (running, editingHud, screenshotMode, inWorldGameplay, masterEnabled, hideLauncherOverlays, showEditPill, autoPauseOnly, isPaused)
        // Minecraft closed (running = false)
        assertFalse(
            FloatingOverlayPolicy.shouldShowEditHudPill(
                false, false, false, false, true, false, true, false, false
            )
        )
        // Launcher / Minecraft main menu / world selection / loading screen
        assertFalse(
            FloatingOverlayPolicy.shouldShowEditHudPill(
                true, false, false, false, true, false, true, false, false
            )
        )
        // Paused screen
        assertFalse(
            FloatingOverlayPolicy.shouldShowEditHudPill(
                true, false, false, false, true, false, true, true, true
            )
        )
        // Active world gameplay — still never injected automatically
        assertFalse(
            FloatingOverlayPolicy.shouldShowEditHudPill(
                true, false, false, true, true, false, true, false, false
            )
        )
        // Master off or pill pref off
        assertFalse(
            FloatingOverlayPolicy.shouldShowEditHudPill(
                true, false, false, true, false, false, true, false, false
            )
        )
        assertFalse(
            FloatingOverlayPolicy.shouldShowEditHudPill(
                true, false, false, true, true, false, false, false, false
            )
        )
    }

    @Test
    fun hudEditorCannotOpenOutsideWorld() {
        assertFalse(FloatingOverlayPolicy.canOpenHudEditor(false, false))
        assertTrue(FloatingOverlayPolicy.canOpenHudEditor(true, false))
        assertTrue(FloatingOverlayPolicy.canOpenHudEditor(false, true))
    }

    @Test
    fun floatingAccessIconRemainsAccessibleWhenMenuIsManuallyHidden() {
        // (masterEnabled, hideLauncherOverlays, externalButtonHidden, hudEditorMode, autoPauseOnly, isPaused)
        val showIcon = FloatingOverlayPolicy.shouldShowAccessIcon(
            true, false, false, false, false, false
        )
        assertTrue(showIcon)
        // Menu closes when manualHidden is true, while access icon stays visible
        assertTrue(FloatingOverlayPolicy.shouldCloseFloatingMenu(showIcon, true))
        assertFalse(FloatingOverlayPolicy.shouldCloseFloatingMenu(showIcon, false))
    }

    @Test
    fun floatingAccessIconRespectsMasterToggleAndAutoPause() {
        // Master OFF disables access icon even when paused
        assertFalse(FloatingOverlayPolicy.shouldShowAccessIcon(false, false, false, false, false, true))
        // Auto-pause ON hides icon during active play and shows icon when paused
        assertFalse(FloatingOverlayPolicy.shouldShowAccessIcon(true, false, false, false, true, false))
        assertTrue(FloatingOverlayPolicy.shouldShowAccessIcon(true, false, false, false, true, true))
        // HUD Editor mode temporarily hides icon
        assertFalse(FloatingOverlayPolicy.shouldShowAccessIcon(true, false, false, true, false, false))
    }

    @Test
    fun moduleOverlaysVisibleDuringModuleHudEditorEvenWhenPaused() {
        // (hudEditorMode, angelicWidgetEditorActive, hideLauncherOverlays, showGameOverlays, showEverywhere)
        // Editing modules while Minecraft is paused: MUST stay visible and draggable!
        assertTrue(FloatingOverlayPolicy.shouldShowLegacyModuleOverlay(true, false, false, false, false))
        assertTrue(FloatingOverlayPolicy.shouldShowLegacyModuleOverlay(true, false, true, false, false))
        // While separate ANGELIC widget editor owns touch input: legacy module overlays hide
        assertFalse(FloatingOverlayPolicy.shouldShowLegacyModuleOverlay(true, true, false, true, true))
        // Normal gameplay / paused states
        assertTrue(FloatingOverlayPolicy.shouldShowLegacyModuleOverlay(false, false, false, true, false))
        assertFalse(FloatingOverlayPolicy.shouldShowLegacyModuleOverlay(false, false, false, false, false))
        assertTrue(FloatingOverlayPolicy.shouldShowLegacyModuleOverlay(false, false, false, false, true))
        assertFalse(FloatingOverlayPolicy.shouldShowLegacyModuleOverlay(false, false, true, true, false))
    }

    @Test
    fun floatingMenuWindowStaysOpenWhileHostingModuleHudEditor() {
        // While editing module HUD, showAccessIcon is false, but ModMenuOverlay hosts hud_editor_tools
        assertFalse(FloatingOverlayPolicy.shouldCloseFloatingMenu(false, false, true))
        assertFalse(FloatingOverlayPolicy.shouldCloseFloatingMenu(false, true, true))
        // Outside module HUD editor, losing the access icon or manual hide closes the menu
        assertTrue(FloatingOverlayPolicy.shouldCloseFloatingMenu(false, false, false))
        assertTrue(FloatingOverlayPolicy.shouldCloseFloatingMenu(true, true, false))
        assertFalse(FloatingOverlayPolicy.shouldCloseFloatingMenu(true, false, false))
    }
}
