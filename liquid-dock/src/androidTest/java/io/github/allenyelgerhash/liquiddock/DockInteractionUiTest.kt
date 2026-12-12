package io.github.allenyelgerhash.liquiddock

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import io.github.allenyelgerhash.liquiddock.internal.DockLensClarity
import io.github.allenyelgerhash.liquiddock.internal.DockLensWidthScale
import io.github.allenyelgerhash.liquiddock.internal.DockLensHeightScale
import io.github.allenyelgerhash.liquiddock.internal.DockLensPosition
import io.github.allenyelgerhash.liquiddock.internal.DockLensPressProgress
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import io.github.allenyelgerhash.liquiddock.LiquidDockTab
import io.github.allenyelgerhash.liquiddock.LiquidDock
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Isolated Dock only: the test host contains no app pages or confidential data. No capture APIs. */
class DockInteractionUiTest {
    @get:Rule val compose = createComposeRule()
    private val selected = mutableIntStateOf(2)
    private val visible = mutableStateOf(true)
    private val requests = mutableListOf<Int>()

    private fun showDock(
        modifier: Modifier = Modifier.fillMaxWidth(),
        hasAction: Boolean = false,
        onSelect: (Int) -> Unit = { requests += it; selected.intValue = it },
    ) {
        compose.setContent {
            MaterialTheme {
                val backdrop = rememberCanvasBackdrop { drawRect(androidx.compose.ui.graphics.Color.LightGray) }
                if (visible.value) LiquidDock(
                    backdrop = backdrop,
                    tabs = listOf("首页", "发现", "消息", "我").map { LiquidDockTab(it) },
                    selectedIndex = selected.intValue,
                    onSelect = onSelect,
                    modifier = modifier,
                    actionIcon = if (hasAction) Icons.Filled.Search else null,
                    actionLabel = "Search",
                    onAction = if (hasAction) ({}) else null,
                )
            }
        }
    }

    @Test fun narrowDockWithoutActionSettlesAtBothEndSlots() {
        showDock(Modifier.width(250.dp))
        compose.mainClock.autoAdvance = false
        val tabs = compose.onNodeWithTag("dock-tabs")
        for ((index, label) in listOf(0 to "首页", 3 to "我")) {
            compose.onNodeWithText(label).performTouchInput { click(center) }
            compose.mainClock.advanceTimeBy(2_000)
            compose.onNodeWithText(label).assertIsSelected()
            val state = tabs.fetchSemanticsNode().config
            assertEquals("End slot $index", index.toFloat(), state[DockLensPosition], 0f)
            assertEquals("Settled width", 1f, state[DockLensWidthScale], 0f)
            assertEquals("Settled height", 1f, state[DockLensHeightScale], 0f)
            assertEquals("Material released after settling", 0f, state[DockLensClarity], 0f)
        }
        compose.runOnIdle { assertEquals(listOf(0, 3), requests) }
    }

    @Test fun clickAndExternalSelectionStaySynchronizedWithoutEcho() {
        showDock()
        compose.onNodeWithText("我").performClick()
        compose.onNodeWithText("我").assertIsSelected()
        compose.onNodeWithText("我").performClick()
        compose.runOnIdle { assertEquals(listOf(3), requests); selected.intValue = 0 }
        compose.onNodeWithText("首页").assertIsSelected()
        compose.runOnIdle { assertEquals(listOf(3), requests) }
    }

    @Test fun rejectedTapAndDragReturnToOwnerAndLateAcceptanceStillWorks() {
        selected.intValue = 0
        showDock(onSelect = { requests += it })
        val tabs = compose.onNodeWithTag("dock-tabs")
        fun assertOwner(index: Int) {
            compose.waitForIdle()
            assertEquals(index.toFloat(), tabs.fetchSemanticsNode().config[DockLensPosition], 0.001f)
        }
        compose.onNodeWithText("我").performTouchInput { click(center) }
        compose.onNodeWithText("首页").assertIsSelected()
        assertOwner(0)
        tabs.performTouchInput {
            down(Offset(width * 0.16f, center.y))
            moveTo(Offset(width * 0.86f, center.y))
            up()
        }
        assertOwner(0)
        compose.runOnIdle { selected.intValue = 3 }
        assertOwner(3)
        compose.runOnIdle { assertEquals(listOf(3, 3), requests) }
    }

    @Test fun remainingFingerOwnsTheFinalSlotAfterHandoff() {
        selected.intValue = 0
        showDock()
        val tabs = compose.onNodeWithTag("dock-tabs")
        for (moveAfterHandoff in listOf(false, true)) {
            tabs.performTouchInput {
                down(0, Offset(width * 0.16f, center.y))
                moveTo(0, Offset(width * 0.39f, center.y))
                down(1, Offset(width * 0.83f, center.y))
                up(0)
                if (moveAfterHandoff) moveTo(1, Offset(width * 0.86f, center.y))
                up(1)
            }
            compose.onNodeWithText("我").assertIsSelected()
            compose.runOnIdle { selected.intValue = 0 }
        }
        compose.runOnIdle { assertEquals(listOf(3, 3), requests) }
    }

    @Test fun constrainedBarMapsEachVisibleLabelToItsSlot() {
        showDock(Modifier.width(160.dp))
        for (label in listOf("首页", "发现", "消息", "我")) {
            compose.onNodeWithText(label).performTouchInput { click(center) }.assertIsSelected()
        }
        compose.runOnIdle { assertEquals(listOf(0, 1, 2, 3), requests) }
    }

    @Test fun constrainedBarLeavesRoomForTheCircularAction() {
        showDock(Modifier.width(250.dp), hasAction = true)
        val bounds = compose.onNodeWithContentDescription("Search").fetchSemanticsNode().boundsInRoot
        assertTrue(bounds.height > 0f)
        assertEquals(bounds.height, bounds.width, 1f)
        compose.onNodeWithText("我").performTouchInput { click(center) }.assertIsSelected()
    }

    @Test fun rapidSelectionAndNewPressKeepLatestSelection() {
        showDock()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("我").performClick()
        compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithText("首页").performClick()
        compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithText("发现").performClick()
        compose.onNodeWithText("发现").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("发现").assertIsSelected()
        assertTrue(compose.onNodeWithTag("dock-tabs").fetchSemanticsNode().config[DockLensPressProgress] > 0.99f)
        compose.onNodeWithText("发现").performTouchInput { cancel() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(listOf(3, 0, 1), requests) }
    }

    @Test fun externalNavigationDuringHoldWinsWithoutStaleCommit() {
        showDock()
        compose.onNodeWithText("消息").performTouchInput { down(center) }
        compose.runOnIdle { selected.intValue = 0 }
        compose.onNodeWithText("消息").performTouchInput {
            moveBy(Offset(width.toFloat(), 0f), delayMillis = 100)
            up()
        }
        compose.waitForIdle()
        compose.onNodeWithText("首页").assertIsSelected()
        compose.runOnIdle { assertEquals(emptyList<Int>(), requests) }
    }

    @Test fun pressGrowsGraduallyAndFastTravelRecoversWhileStillHeld() {
        showDock()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("消息").performTouchInput { down(center) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(48)
        compose.waitForIdle()
        val partial = compose.onNodeWithTag("dock-tabs").fetchSemanticsNode().config[DockLensHeightScale]
        compose.mainClock.advanceTimeBy(400)
        compose.waitForIdle()
        val held = compose.onNodeWithTag("dock-tabs").fetchSemanticsNode().config
        val heldHeight = held[DockLensHeightScale]
        val heldWidth = held[DockLensWidthScale]
        assertTrue(partial > 1f && partial < heldHeight)
        repeat(4) {
            compose.onNodeWithText("消息").performTouchInput { moveBy(Offset(-width / 3f, 0f), delayMillis = 16) }
            compose.waitForIdle()
            compose.mainClock.advanceTimeByFrame()
        }
        compose.mainClock.advanceTimeBy(32)
        compose.waitForIdle()
        val moving = compose.onNodeWithTag("dock-tabs").fetchSemanticsNode().config
        assertTrue(moving[DockLensWidthScale] > heldWidth)
        assertTrue(moving[DockLensHeightScale] < heldHeight)
        val movingHeight = moving[DockLensHeightScale]
        compose.mainClock.advanceTimeBy(1800)
        compose.waitForIdle()
        val stopped = compose.onNodeWithTag("dock-tabs").fetchSemanticsNode().config
        assertTrue(stopped[DockLensHeightScale] > movingHeight)
        assertEquals(heldWidth, stopped[DockLensWidthScale], 0.02f)
        compose.onNodeWithText("发现").assertIsSelected()
        compose.onNodeWithText("消息").performTouchInput { cancel() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(listOf(1), requests) }
    }

    @Test fun cancelledDragReturnsToSelectionWithoutNavigation() {
        showDock()
        compose.onNodeWithText("消息").performTouchInput {
            down(center)
            moveBy(Offset(-width.toFloat(), 0f), delayMillis = 100)
            cancel()
        }
        compose.waitForIdle()
        compose.onNodeWithText("消息").assertIsSelected()
        compose.runOnIdle { assertEquals(emptyList<Int>(), requests) }
    }

    @Test fun releaseDragSelectsOnceAndDisposalDoesNotCommit() {
        showDock()
        compose.onNodeWithText("消息").performTouchInput {
            down(center)
            moveBy(Offset(-width.toFloat(), 0f), delayMillis = 150)
            up()
        }
        compose.onNodeWithText("发现").assertIsSelected()
        compose.runOnIdle { assertEquals(listOf(1), requests) }
        compose.onNodeWithText("发现").performTouchInput { down(center) }
        compose.runOnIdle { visible.value = false }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(listOf(1), requests) }
    }

    @Test fun highRateContinuousMoveAdvancesLensEveryFrameWithoutFreezing() {
        showDock()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("消息").performTouchInput { down(center) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(160)
        compose.waitForIdle()
        var prevPos = compose.onNodeWithTag("dock-tabs").fetchSemanticsNode().config[DockLensPosition]
        assertEquals(2f, prevPos, 0.02f)

        // Simulate 240Hz touch MOVE streaming (4 events per 16ms frame across 8 consecutive frames).
        repeat(8) { frame ->
            repeat(4) {
                compose.onNodeWithText("消息").performTouchInput {
                    moveBy(Offset(-width * 2f / 32f, 0f), delayMillis = 4)
                }
                compose.waitForIdle()
            }
            compose.mainClock.advanceTimeBy(16)
            compose.waitForIdle()
            val pos = compose.onNodeWithTag("dock-tabs").fetchSemanticsNode().config[DockLensPosition]
            assertTrue("Frame $frame must advance lens continuously ($pos < $prevPos)", pos < prevPos - 0.005f)
            prevPos = pos
        }

        compose.onNodeWithText("消息").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("首页").assertIsSelected()
    }

    @Test fun heldDragDwellSelectsLiveAndRapidSweepSkipsIntermediateTabs() {
        selected.intValue = 0
        showDock()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("首页").performTouchInput { down(center) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(32)
        compose.waitForIdle()

        // Rapid sweep (<95ms) across 发现 (slot 1) and 消息 (slot 2) into 我 (slot 3).
        compose.onNodeWithText("首页").performTouchInput { moveBy(Offset(width.toFloat(), 0f), delayMillis = 16) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(32)
        compose.waitForIdle()
        compose.onNodeWithText("首页").performTouchInput { moveBy(Offset(width.toFloat(), 0f), delayMillis = 16) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(32)
        compose.waitForIdle()
        compose.onNodeWithText("首页").performTouchInput { moveBy(Offset(width.toFloat(), 0f), delayMillis = 16) }
        compose.waitForIdle()
        assertEquals(emptyList<Int>(), requests)

        // Dwell >=95ms on 我 while still held -> live background switch to slot 3.
        compose.mainClock.advanceTimeBy(160)
        compose.waitForIdle()
        assertEquals(listOf(3), requests)
        compose.onNodeWithText("我").assertIsSelected()

        // Continue dragging back to 发现 (slot 1) and release (<95ms) -> commits final slot 1.
        compose.onNodeWithText("首页").performTouchInput {
            moveBy(Offset(-width * 2f, 0f), delayMillis = 16)
            up()
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("发现").assertIsSelected()
        compose.runOnIdle { assertEquals(listOf(3, 1), requests) }
    }
    @Test fun rtlTapAndDragReachLogicalSlotsWithThreeAndFiveTabs() {
        val count = mutableIntStateOf(3)
        selected.intValue = 0
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val backdrop = rememberCanvasBackdrop { drawRect(androidx.compose.ui.graphics.Color.DarkGray) }
                LiquidDock(backdrop, List(count.intValue) { LiquidDockTab("Tab ${it + 1}") },
                    selected.intValue, { requests += it; selected.intValue = it }, Modifier.fillMaxWidth())
            }
        }
        compose.onNodeWithText("Tab 3").performTouchInput { down(center); up() }
        compose.onNodeWithText("Tab 3").assertIsSelected()
        compose.runOnIdle { count.intValue = 5 }
        compose.onNodeWithText("Tab 3").performTouchInput {
            down(center)
            moveBy(Offset(-width.toFloat() * 2f, 0f), delayMillis = 150)
            up()
        }
        compose.onNodeWithText("Tab 5").assertIsSelected()
        compose.runOnIdle { assertEquals(listOf(2, 4), requests) }
    }

}
