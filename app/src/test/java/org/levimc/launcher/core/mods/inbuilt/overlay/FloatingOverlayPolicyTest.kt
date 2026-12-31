package org.levimc.launcher.core.mods.inbuilt.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingOverlayPolicyTest {

    @Test
    fun editHudPillNeverAppearsOutsideActiveGameplay() {
        // (running, editingHud, screenshotMode, inWorldGameplay, masterEnabled, hideLauncherOverlays, showEditPill, autoPauseOnly, isPaused)
        // Launcher / Minecraft main menu / world selection / loading screen (inWorldGameplay = false)
        assertFalse(
            FloatingOverlayPolicy.shouldShowEditHudPill(
                true, false, false, false, true, false, true, false, false
            )
        )
        // Paused screen also hides the floating Edit HUD pill
        assertFalse(
            FloatingOverlayPolicy.shouldShowEditHudPill(
                true, false, false, false, true, false, true, true, true
            )
        )
        // Active world gameplay allows it only when master + showEditPill are enabled
        assertTrue(
            FloatingOverlayPolicy.shouldShowEditHudPill(
                true, false, false, true, true, false, true, false, false
            )
        )
        // Turning master off or showEditPill off hides it even in-world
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
}
