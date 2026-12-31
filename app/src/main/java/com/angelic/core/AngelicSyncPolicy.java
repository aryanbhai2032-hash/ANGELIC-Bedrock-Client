package com.angelic.core;

/**
 * Pure-JVM policy decisions for bidirectional state sync between ANGELIC's Rust engine
 * (angelic_config.json / angelic_profiles.json) and LeviLauncher's SharedPreferences
 * (inbuilt_mods_prefs / mod_menu_wind_appearance).
 */
public final class AngelicSyncPolicy {

    public enum StartupAction {
        /** Genuine fresh install with no existing launcher prefs: seed once from Rust defaults. */
        SEED_FROM_ENGINE,
        /** Existing install or upgrade: preserve launcher prefs and pull changes into Rust. */
        IMPORT_FROM_LAUNCHER
    }

    private AngelicSyncPolicy() {
    }

    public static StartupAction decideStartupAction(boolean initialSeedDone, boolean hasExistingLauncherPrefs) {
        if (!initialSeedDone && !hasExistingLauncherPrefs) {
            return StartupAction.SEED_FROM_ENGINE;
        }
        return StartupAction.IMPORT_FROM_LAUNCHER;
    }

    public static boolean shouldForceOverwriteOnAction(String actionName) {
        return "reset_all".equals(actionName)
                || "import_config".equals(actionName)
                || "restore_backup".equals(actionName);
    }

    public static boolean shouldForceModulesOnAction(String actionName) {
        return "reset_all".equals(actionName) || "activate_profile".equals(actionName);
    }

    public static boolean shouldPushMenuPaletteOrMode(boolean forceReset, String prevMode, String nextMode) {
        return forceReset || !equalsNullable(prevMode, nextMode);
    }

    public static boolean shouldPushMenuGlow(
            boolean forceReset,
            boolean prevBloomEnabled,
            boolean nextBloomEnabled,
            float prevBloomIntensity,
            float nextBloomIntensity
    ) {
        return forceReset
                || prevBloomEnabled != nextBloomEnabled
                || Float.compare(prevBloomIntensity, nextBloomIntensity) != 0;
    }

    public static boolean shouldPushMenuBorder(
            boolean forceReset,
            float prevBorderIntensity,
            float nextBorderIntensity
    ) {
        return forceReset || Float.compare(prevBorderIntensity, nextBorderIntensity) != 0;
    }

    public static boolean shouldPushMenuAnimSpeed(
            boolean forceReset,
            boolean prevAnimEnabled,
            boolean nextAnimEnabled,
            boolean prevReducedMotion,
            boolean nextReducedMotion,
            float prevAnimIntensity,
            float nextAnimIntensity
    ) {
        return forceReset
                || prevAnimEnabled != nextAnimEnabled
                || prevReducedMotion != nextReducedMotion
                || Float.compare(prevAnimIntensity, nextAnimIntensity) != 0;
    }

    public static boolean shouldPushMenuButtonSize(boolean forceReset, int prevSizeDp, int nextSizeDp) {
        return forceReset || prevSizeDp != nextSizeDp;
    }

    public static boolean shouldPushMenuOrbGlow(
            boolean forceReset,
            boolean prevBloomEnabled,
            boolean nextBloomEnabled,
            boolean prevOrbGlow,
            boolean nextOrbGlow
    ) {
        return forceReset || prevBloomEnabled != nextBloomEnabled || prevOrbGlow != nextOrbGlow;
    }

    /**
     * UnifiedMod.getStableKey() prefixes inbuilt module keys with "inbuilt:".
     * Always store/read inbuilt favorites under this key so launcher and in-game overlay match.
     */
    public static String inbuiltFavoriteKey(String nativeModId) {
        if (nativeModId == null || nativeModId.isEmpty()) {
            return "";
        }
        return nativeModId.startsWith("inbuilt:") ? nativeModId : "inbuilt:" + nativeModId;
    }

    /**
     * Maps InbuiltModuleProvider config entry keys to Rust angelic-modules setting keys.
     * Returns null for settings that are only stored locally in inbuilt_mods_prefs.
     */
    public static String mapInbuiltSettingKeyToEngine(String nativeModId, String inbuiltConfigKey) {
        if (nativeModId == null || inbuiltConfigKey == null) {
            return null;
        }
        switch (nativeModId) {
            case "zoom":
                if ("zoom_level".equals(inbuiltConfigKey)) return "zoom_level";
                if ("zoom_transition".equals(inbuiltConfigKey)) return "transition_ms";
                return null;
            case "fps_unlocker":
                return "target_fps".equals(inbuiltConfigKey) ? "target_fps" : null;
            case "gyro":
                if ("gyro_sensitivity_multiplier".equals(inbuiltConfigKey)) return "sensitivity";
                if ("gyro_deadzone".equals(inbuiltConfigKey)) return "deadzone";
                return null;
            case "virtual_cursor":
                return "cursor_sensitivity".equals(inbuiltConfigKey) ? "sensitivity" : null;
            case "fps_display":
            case "cps_display":
                return "overlay_opacity".equals(inbuiltConfigKey) ? "opacity" : null;
            default:
                return null;
        }
    }

    public static boolean shouldSyncWidgetToInbuiltManager(
            boolean hasBeforeSnapshot,
            boolean prevEnabled,
            boolean nextEnabled,
            float prevX,
            float nextX,
            float prevY,
            float nextY,
            float prevOpacity,
            float nextOpacity
    ) {
        if (!hasBeforeSnapshot) {
            return false;
        }
        return prevEnabled != nextEnabled
                || Math.abs(prevX - nextX) > 0.001f
                || Math.abs(prevY - nextY) > 0.001f
                || Math.abs(prevOpacity - nextOpacity) > 0.005f;
    }

    public static boolean shouldPreserveModuleEnabledOnMasterToggle(boolean prevClientEnabled, boolean nextClientEnabled) {
        return prevClientEnabled != nextClientEnabled;
    }

    public static boolean shouldSyncConfigToInbuilt(boolean forceOverwrite, boolean fieldChanged) {
        return forceOverwrite || fieldChanged;
    }

    private static boolean equalsNullable(Object a, Object b) {
        return a == b || (a != null && a.equals(b));
    }
}
