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
        return running
                && !editingHud
                && !screenshotMode
                && inWorldGameplay
                && masterEnabled
                && !hideLauncherOverlays
                && showEditPill
                && (!autoPauseOnly || isPaused);
    }

    public static boolean canOpenHudEditor(
            boolean isHudScreenOpen,
            boolean isPauseMenuOpen
    ) {
        return isHudScreenOpen || isPauseMenuOpen;
    }
}
