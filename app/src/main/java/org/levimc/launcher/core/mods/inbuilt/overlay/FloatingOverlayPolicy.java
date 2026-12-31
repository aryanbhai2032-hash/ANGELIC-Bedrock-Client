package org.levimc.launcher.core.mods.inbuilt.overlay;

/**
 * Pure visibility rules separating:
 * - Floating Access Icon (reopen trigger; stays reachable whenever master floating overlay is enabled)
 * - Floating Menu Window (expandable panel; collapses when manualHidden is true)
 * - In-Game Edit HUD Pill (strictly limited to active in-world Minecraft gameplay)
 */
public final class FloatingOverlayPolicy {

    private FloatingOverlayPolicy() {
    }

    public static boolean shouldShowAccessIcon(
            boolean masterEnabled,
            boolean hideLauncherOverlays,
            boolean externalButtonHidden,
            boolean hudEditorMode,
            boolean autoPauseOnly,
            boolean isPaused
    ) {
        return masterEnabled
                && !hideLauncherOverlays
                && !externalButtonHidden
                && !hudEditorMode
                && (!autoPauseOnly || isPaused);
    }

    public static boolean shouldCloseFloatingMenu(
            boolean showAccessIcon,
            boolean manualHidden
    ) {
        return manualHidden || !showAccessIcon;
    }

    /**
     * When Module HUD Editor is active, ModMenuOverlay hosts the compact draggable
     * hud_editor_tools toolbar, so hiding the access icon during edit mode must NOT
     * close ModMenuOverlay.
     */
    public static boolean shouldCloseFloatingMenu(
            boolean showAccessIcon,
            boolean manualHidden,
            boolean editingModuleHud
    ) {
        if (editingModuleHud) {
            return false;
        }
        return shouldCloseFloatingMenu(showAccessIcon, manualHidden);
    }

    /**
     * v2.1.1: The automatic top-center Edit HUD pill is completely removed so no unwanted
     * editing button is ever injected onto gameplay, menu, or pause screens.
     * The HUD Editor is opened only explicitly through the ANGELIC interface.
     */
    public static boolean shouldShowEditHudPill(
            boolean running,
            boolean editingHud,
            boolean screenshotMode,
            boolean inWorldGameplay,
            boolean masterEnabled,
            boolean hideLauncherOverlays,
            boolean showEditPill,
            boolean autoPauseOnly,
            boolean isPaused
    ) {
        return false;
    }

    public static boolean canOpenHudEditor(
            boolean isHudScreenOpen,
            boolean isPauseMenuOpen
    ) {
        return isHudScreenOpen || isPauseMenuOpen;
    }

    /**
     * Module overlays (Auto Sprint, Cursor, Hotbar 1-9, FPS, CPS, etc.) must remain visible
     * and draggable during Module HUD Editor mode (even when Minecraft is paused), and stay
     * hidden only while the separate ANGELIC widget editor owns touch input.
     */
    public static boolean shouldShowLegacyModuleOverlay(
            boolean hudEditorMode,
            boolean angelicWidgetEditorActive,
            boolean hideLauncherOverlays,
            boolean showGameOverlays,
            boolean showEverywhere
    ) {
        if (angelicWidgetEditorActive) {
            return false;
        }
        if (hudEditorMode) {
            return true;
        }
        return !hideLauncherOverlays && (showGameOverlays || showEverywhere);
    }
}
