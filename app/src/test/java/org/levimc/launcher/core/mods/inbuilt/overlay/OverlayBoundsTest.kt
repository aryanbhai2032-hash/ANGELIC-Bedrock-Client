package org.levimc.launcher.core.mods.inbuilt.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayBoundsTest {

    @Test
    fun allowsFreeEdgeToEdgePlacementWithoutInsetBarriers() {
        val screenW = 2400
        val screenH = 1080
        val btnW = 140
        val btnH = 140

        // Top-left physical corner (formerly blocked by displayCutout.left and systemBars.top)
        val topLeft = OverlayBounds.clampWithinBounds(0, 0, btnW, btnH, screenW, screenH)
        assertEquals(0, topLeft.x)
        assertEquals(0, topLeft.y)

        // Bottom-right physical corner (formerly blocked by systemBars.right and bottom)
        val bottomRight = OverlayBounds.clampWithinBounds(screenW - btnW, screenH - btnH, btnW, btnH, screenW, screenH)
        assertEquals(screenW - btnW, bottomRight.x)
        assertEquals(screenH - btnH, bottomRight.y)
    }

    @Test
    fun stillKeepsOverlayInsideRealScreenEdges() {
        val screenW = 2400
        val screenH = 1080
        val btnW = 140
        val btnH = 140

        val neg = OverlayBounds.clampWithinBounds(-120, -80, btnW, btnH, screenW, screenH)
        assertEquals(0, neg.x)
        assertEquals(0, neg.y)

        val over = OverlayBounds.clampWithinBounds(3000, 2000, btnW, btnH, screenW, screenH)
        assertEquals(screenW - btnW, over.x)
        assertEquals(screenH - btnH, over.y)
    }

    @Test
    fun handlesOversizedOrZeroParentGracefully() {
        val pos = OverlayBounds.clampWithinBounds(50, 50, 500, 500, 300, 300)
        assertEquals(0, pos.x)
        assertEquals(0, pos.y)

        val zero = OverlayBounds.clampWithinBounds(20, 30, 0, 0, 0, 0)
        assertEquals(0, zero.x)
        assertEquals(0, zero.y)
    }
}
