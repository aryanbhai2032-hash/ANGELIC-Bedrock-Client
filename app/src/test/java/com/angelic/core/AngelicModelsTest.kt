package com.angelic.core

import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class AngelicModelsTest {
    private val gson = Gson()

    @Test
    fun parsesEngineSnapshotJsonCorrectly() {
        val raw = """
            {
              "core_version": "0.1.0",
              "min_mc_version": "1.21.80",
              "active_modules_count": 2,
              "total_modules_count": 24,
              "active_profile_id": "default",
              "config": {
                "schema_version": 1,
                "active_profile_id": "default",
                "general": {
                  "client_enabled": true,
                  "show_watermark": true,
                  "notification_toasts": true,
                  "start_on_minecraft": true,
                  "language": "en",
                  "startup_behavior": "home",
                  "opening_animation_enabled": true
                },
                "theme": {
                  "mode": "heavenly_dark_glass",
                  "accent_hex": "#A78BFA",
                  "glow_intensity": 0.72,
                  "panel_opacity": 0.72,
                  "animation_intensity": 0.85,
                  "background_style": "angelic_moonlight"
                },
                "hud_layout": [
                  {
                    "id": "angelic_watermark",
                    "label": "ANGELIC Watermark",
                    "enabled": true,
                    "x": 0.03,
                    "y": 0.04,
                    "scale": 1.0,
                    "opacity": 0.92,
                    "text_size_sp": 13.0,
                    "color_hex": "#C4B5FD",
                    "bg_color_hex": "#0F1426",
                    "locked": false
                  }
                ]
              }
            }
        """.trimIndent()
        val snap = gson.fromJson(raw, EngineSnapshot::class.java)
        assertEquals("0.1.0", snap.coreVersion)
        assertEquals("1.21.80", snap.minMcVersion)
        assertEquals(2, snap.activeModulesCount)
        assertEquals("#A78BFA", snap.config.theme.accentHex)
        assertEquals("angelic_watermark", snap.config.hudLayout.first().id)
        assertTrue(snap.config.general.openingAnimationEnabled)
    }

    @Test
    fun categoryLabelsCoverAllNineCategories() {
        assertEquals(9, ModuleCategoryLabels.all.size)
        assertEquals("HUD", ModuleCategoryLabels.display("hud"))
        assertEquals("Combat", ModuleCategoryLabels.display("combat"))
        assertEquals("Misc", ModuleCategoryLabels.display("miscellaneous"))
    }

    @Test
    fun brandingOverlaysAndEditPillDefaultToFalse() {
        val general = GeneralConfig()
        assertFalse(general.showWatermark)
        assertFalse(general.showLogoOverlay)
        assertFalse(general.showBrandingBadge)
        assertTrue(general.brandingMigratedV211)
        assertFalse(FloatingWindowConfig().showEditHudPill)
    }

    @Test
    fun brandingFlagsDeserializeIndependently() {
        val raw = """
            {
              "client_enabled": true,
              "show_watermark": false,
              "show_logo_overlay": true,
              "show_branding_badge": false,
              "branding_migrated_v211": true
            }
        """.trimIndent()
        val parsed = gson.fromJson(raw, GeneralConfig::class.java)
        assertFalse(parsed.showWatermark)
        assertTrue(parsed.showLogoOverlay)
        assertFalse(parsed.showBrandingBadge)
        assertTrue(parsed.brandingMigratedV211)
    }

    @Test
    fun floatingWindowPreferencesArePreserved() {
        val fw = FloatingWindowConfig()
        assertTrue(fw.masterEnabled)
        assertFalse(fw.autoPauseVisibility)
        assertFalse(fw.manualHidden)
        assertEquals(0.025f, fw.buttonXNorm, 0.0001f)
        assertEquals(0.24f, fw.buttonYNorm, 0.0001f)
        assertEquals(88, fw.buttonOpacity)
        assertEquals(92, fw.menuOpacity)
        assertEquals(50, fw.buttonSizeDp)
        assertFalse(fw.compactMenu)
    }
}
