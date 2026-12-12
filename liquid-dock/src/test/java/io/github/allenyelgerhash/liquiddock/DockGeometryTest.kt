package io.github.allenyelgerhash.liquiddock

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.allenyelgerhash.liquiddock.internal.DockMotion
import io.github.allenyelgerhash.liquiddock.internal.dockMotionDimensions
import io.github.allenyelgerhash.liquiddock.DockBottomGap
import io.github.allenyelgerhash.liquiddock.dockClear
import io.github.allenyelgerhash.liquiddock.dockGeometry
import io.github.allenyelgerhash.liquiddock.dockOccupiedHeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockGeometryTest {
    @Test fun allFourTargetsAndOpticalEdgesFitPhoneWidths() {
        for (width in intArrayOf(320, 360, 393, 411, 430, 448, 480, 600, 840, 1024)) {
            val g = dockGeometry(width.dp)
            val margin = (width - g.bodyWidth.value - g.actionGap.value - g.fabSize.value) / 2f
            val endExpansionShift = g.slotWidth(4).value * 1.5f * g.baseExpansionX
            assertTrue("four accessible targets at $width", g.slotWidth(4).value >= 48f)
            assertTrue("complete end lens with panel shift at $width", margin >= g.horizontalOverhang(4).value + g.maxPanelShift.value)
            assertTrue(
                "complete end lens with base expansion and panel shift at $width",
                margin + 0.001f >= g.horizontalOverhang(4).value + endExpansionShift + g.maxPanelShift.value,
            )
            assertTrue("resting capsule stays inside at $width", g.listInsetH.value >= g.slotWidth(4).value * (g.restWidthRatio - 1f) / 2)
            assertTrue(g.pressedPillHeight > g.height)
            assertTrue(g.maxPillWidth(4) > g.slotWidth(4))
            assertTrue(g.opticalInset.value >= (g.maxPillHeight.value - g.height.value) / 2f + 8f)
        }
    }

    @Test fun pageAvoidanceContainsAnimatedLensAndShadow() {
        for (width in intArrayOf(320, 411, 600, 1024)) {
            val g = dockGeometry(width.dp)
            assertTrue(dockOccupiedHeight(width.dp) > g.maxPillHeight)
            assertTrue(dockClear(width.dp) > dockOccupiedHeight(width.dp))
            assertEquals(g.height.value + g.opticalInset.value * 2 + DockBottomGap.value, dockOccupiedHeight(width.dp).value, 0.001f)
        }
        val narrowWithoutAction = dockGeometry(280.dp, hasAction = false)
        assertEquals(narrowWithoutAction.layoutHeight + DockBottomGap, dockOccupiedHeight(280.dp, hasAction = false))
        assertEquals(dockOccupiedHeight(280.dp, hasAction = false) + 30.dp, dockClear(280.dp, hasAction = false))
    }

    @Test fun fastTravelLengthensAndFlattensWithinCapturedEnvelope() {
        for (width in intArrayOf(320, 360, 393, 411, 430, 480, 600)) {
            val g = dockGeometry(width.dp)
            val dimensions = Density(3f).dockMotionDimensions(g, 4, hasAction = true)
            fun sweep(from: Float, to: Float): Float {
                val motion = DockMotion(dimensions, from)
                motion.lift()
                repeat(120) { motion.step(1f / 120f) }
                val held = motion.frame
                motion.drag(to, to)
                var widest = held.width.position
                var shortest = held.height.position
                repeat(60) {
                    val frame = motion.step(1f / 120f)
                    widest = maxOf(widest, frame.width.position)
                    shortest = minOf(shortest, frame.height.position)
                    assertTrue("Capture width at $width dp", frame.width.position <= dimensions.maxWidth)
                    assertTrue("Capture height at $width dp", frame.height.position <= dimensions.maxHeight)
                }
                assertTrue(widest > held.width.position)
                assertTrue(shortest < held.height.position)
                return widest
            }
            assertEquals(sweep(1f, 3f), sweep(2f, 0f), 0.001f)
        }
    }

    @Test fun videoAspectRatiosAndEndSlotFabTangencyStayLockedAcrossWidths() {
        for (width in intArrayOf(320, 360, 393, 411, 430, 448, 480, 600, 840, 1024)) {
            val g = dockGeometry(width.dp)
            val pillWidth = g.slotWidth(4).value * g.restWidthRatio
            val steadyLensWidth = g.slotWidth(4).value * g.pressedWidthRatio
            assertEquals("base bar aspect at $width", 4.5800f, g.bodyWidth.value / g.height.value, 0.01f)
            assertEquals("fab circle ratio at $width", 1.0000f, g.fabSize.value / g.height.value, 0.005f)
            assertEquals("action gap ratio at $width", 0.1860f, g.actionGap.value / g.height.value, 0.005f)
            assertEquals("resting dark pill aspect at $width", 1.5461f, pillWidth / g.pillHeight.value, 0.01f)
            val pillInsetX = (g.listInsetH.value + g.slotWidth(4).value * 0.5f) - pillWidth * 0.5f
            assertEquals("resting pill horizontal and vertical endcap inset are concentric at $width", g.pillInsetY.value, pillInsetX, 0.01f)
            assertEquals("resting pill inset ratio at $width", 0.0720f, g.pillInsetY.value / g.height.value, 0.002f)
            assertEquals("steady pressed bubble aspect at $width", 1.4150f, steadyLensWidth / g.pressedPillHeight.value, 0.01f)

            val unscaledSlot3FromRight = g.listInsetH.value + g.slotWidth(4).value * 0.5f
            val endExpShift = g.slotWidth(4).value * 1.5f * g.baseExpansionX
            val rightProtrusion = (steadyLensWidth / 2f - unscaledSlot3FromRight) + endExpShift
            val gapToFab = g.actionGap.value - rightProtrusion
            assertTrue("Slot-3 steady bubble kisses Fab without overlap at $width ($gapToFab dp)", gapToFab in 0.02f..0.5f)
            assertTrue("WebView capture strip contains dockClear at $width", dockClear(width.dp) <= 176.dp)
        }
        assertEquals(56.2f, dockGeometry(360.dp).height.value, 0.1f)
        assertEquals(61.3f, dockGeometry(393.dp).height.value, 0.1f)
        assertEquals(64.2f, dockGeometry(411.dp).height.value, 0.1f)
        val g430 = dockGeometry(430.dp)
        assertEquals(65.9f, g430.height.value, 0.1f)
        assertEquals(56.4f, g430.pillHeight.value, 0.15f)
        assertEquals(78.6f, g430.pressedPillHeight.value, 0.15f)
    }

    @Test fun wideScreensKeepCompactCenteredDock() {
        val g = dockGeometry(1024.dp)
        assertTrue(g.bodyWidth.value <= 380f)
        assertTrue(g.bodyWidth + g.actionGap + g.fabSize < g.stripWidth)
    }

    @Test fun narrowContainersScaleDownWithoutHorizontalOverflow() {
        for (width in intArrayOf(200, 240, 280, 300)) {
            val g = dockGeometry(width.dp)
            assertTrue("dock fits inside narrow $width dp strip", g.bodyWidth + g.actionGap + g.fabSize < width.dp)
        }
    }

    @Test fun omittingActionExpandsAvailableSideRoom() {
        val withAction = dockGeometry(393.dp, hasAction = true)
        val withoutAction = dockGeometry(393.dp, hasAction = false)
        assertEquals(withAction.bodyWidth.value, withoutAction.bodyWidth.value, 0.001f)
        assertTrue(withoutAction.maxVelocityStretch > withAction.maxVelocityStretch)
    }

    @Test fun publicDefaultsClearanceHelpersMatchInternalGeometry() {
        for (width in intArrayOf(320, 393, 480)) {
            assertEquals(dockOccupiedHeight(width.dp).value, LiquidDockDefaults.occupiedHeight(width.dp).value, 0.001f)
            assertEquals(dockClear(width.dp).value, LiquidDockDefaults.contentClearance(width.dp).value, 0.001f)
        }
    }
}
