package io.github.allenyelgerhash.liquiddock

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import io.github.allenyelgerhash.liquiddock.internal.DockLensPosition
import io.github.allenyelgerhash.liquiddock.internal.DockLensPressProgress
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DockReducedMotionTest {
    @get:Rule val compose = createComposeRule(effectContext = object : MotionDurationScale {
        override val scaleFactor = 0f
    })

    @Test fun disablingAnimationsSnapsLiftDragAndReleaseButKeepsTheDwellDelay() {
        val selected = mutableIntStateOf(0)
        compose.setContent {
            LiquidDock(null, List(4) { LiquidDockTab("Tab $it") }, selected.intValue,
                { selected.intValue = it }, Modifier.fillMaxWidth())
        }
        compose.mainClock.autoAdvance = false
        val tabs = compose.onNodeWithTag("dock-tabs")
        tabs.performTouchInput { down(Offset(width * 0.16f, center.y)) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(1f, tabs.fetchSemanticsNode().config[DockLensPressProgress], 0f)
        tabs.performTouchInput { moveTo(Offset(width * 0.80f, center.y)) }
        compose.mainClock.advanceTimeBy(48)
        assertEquals(0, selected.intValue)
        assertEquals(2.82f, tabs.fetchSemanticsNode().config[DockLensPosition], 0.06f)
        compose.mainClock.advanceTimeBy(100)
        assertEquals(3, selected.intValue)
        tabs.performTouchInput { up() }
        compose.mainClock.advanceTimeByFrame()
        val released = tabs.fetchSemanticsNode().config
        assertEquals(0f, released[DockLensPressProgress], 0f)
        assertEquals(3f, released[DockLensPosition], 0.001f)
    }
}
