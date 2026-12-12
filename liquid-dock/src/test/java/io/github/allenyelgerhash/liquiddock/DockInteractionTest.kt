@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
package io.github.allenyelgerhash.liquiddock

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.allenyelgerhash.liquiddock.internal.DockMotion
import io.github.allenyelgerhash.liquiddock.internal.DockMotionDimensions
import io.github.allenyelgerhash.liquiddock.internal.SpringState
import io.github.allenyelgerhash.liquiddock.internal.capsuleArea
import io.github.allenyelgerhash.liquiddock.internal.createDockDragAnimation
import io.github.allenyelgerhash.liquiddock.internal.dockTargetIndex
import io.github.allenyelgerhash.liquiddock.internal.stepSpringExact
import kotlin.math.abs
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockInteractionTest {
    @Test
    fun dragTargetsRoundAndClampAtBothEnds() {
        assertEquals(0, dockTargetIndex(-2f, 4))
        assertEquals(0, dockTargetIndex(0.49f, 4))
        assertEquals(1, dockTargetIndex(0.51f, 4))
        assertEquals(2, dockTargetIndex(1.8f, 4))
        assertEquals(3, dockTargetIndex(20f, 4))
    }

    @Test
    fun rapidRetargetThenNewPressCannotBeShrunkByOldRelease() = runTest {
        val clock = object : MonotonicFrameClock {
            override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
                delay(16)
                return onFrame(testScheduler.currentTime * 1_000_000)
            }
        }
        val owner = Job(coroutineContext[Job])
        val scope = CoroutineScope(coroutineContext + owner + clock)
        val animation = animation(scope)
        animation.animateToValue(3f)
        advanceTimeBy(48)
        animation.animateToValue(1f)
        advanceTimeBy(48)
        animation.lift(animation.targetValue)
        advanceTimeBy(1400)
        runCurrent()
        assertEquals(1f, animation.targetValue, 0.001f)
        assertEquals(1f, animation.value, 0.01f)
        assertTrue(animation.frame.base.position > 0.99f)
        assertTrue(animation.frame.glassMix > 0.99f)
        animation.release(animation.targetValue)
        advanceTimeBy(2000)
        runCurrent()
        assertEquals(0f, animation.frame.base.position, 0.001f)
        assertEquals(0f, animation.frame.glassMix, 0.001f)
        assertEquals(1f, animation.frame.width.position / production.restWidth, 0.001f)
        assertEquals(1f, animation.frame.height.position / production.restHeight, 0.001f)
        scope.cancel()
    }

    @Test
    fun disposalCancelsAnimationsWaitingForFrames() = runTest {
        val clock = object : MonotonicFrameClock {
            override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
                delay(16)
                return onFrame(testScheduler.currentTime * 1_000_000)
            }
        }
        val owner = Job(coroutineContext[Job])
        val scope = CoroutineScope(coroutineContext + owner + clock)
        val animation = animation(scope)
        animation.animateToValue(3f)
        advanceTimeBy(32)
        scope.cancel()
        runCurrent()
        assertTrue(owner.isCancelled)
        assertFalse(owner.children.any())
        val stoppedValue = animation.value
        advanceTimeBy(2000)
        assertEquals(stoppedValue, animation.value, 0f)
    }

    @Test
    fun cancelledTravelReturnsAndRepeatedTargetsLeaveNoReleaseJobs() = runTest {
        val clock = object : MonotonicFrameClock {
            override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
                delay(16)
                return onFrame(testScheduler.currentTime * 1_000_000)
            }
        }
        val owner = Job(coroutineContext[Job])
        val scope = CoroutineScope(coroutineContext + owner + clock)
        val animation = animation(scope)
        animation.lift(animation.targetValue)
        animation.drag(3f, 3f)
        advanceTimeBy(96)
        // ACTION_CANCEL asks for the current business selection, never commits the dragged target.
        animation.release(0f)
        advanceTimeBy(2400)
        runCurrent()
        assertEquals(0f, animation.value, 0.001f)
        assertEquals(0f, animation.frame.base.position, 0.001f)
        repeat(5) {
            animation.animateToValue(2f)
            advanceTimeBy(32)
        }
        advanceTimeBy(2400)
        runCurrent()
        assertEquals(2f, animation.value, 0.001f)
        assertEquals(0f, animation.frame.base.position, 0.001f)
        assertEquals(1f, animation.frame.width.position / production.restWidth, 0.001f)
        assertEquals(1f, animation.frame.height.position / production.restHeight, 0.001f)
        assertFalse(owner.children.any())
        scope.cancel()
    }

    private fun dimensions(width: Float? = null, tabs: Int = 4): DockMotionDimensions {
        val g = dockGeometry(430.dp)
        val slot = width ?: g.slotWidth(tabs).value
        val scale = slot / g.slotWidth(tabs).value
        val h = g.height.value * scale
        return DockMotionDimensions(
            h, slot, slot * g.restWidthRatio, g.pillHeight.value * scale, slot * g.pressedWidthRatio,
            g.pressedPillHeight.value * scale, g.maxPillWidth(tabs).value * scale, g.maxPillHeight.value * scale,
            (tabs - 1) * slot, g.maxPanelShift.value * scale, (tabs - 1) * slot / 2 + h * 1.05f,
            g.baseExpansionX,
        )
    }

    private val production = dimensions()

    @Test
    fun frameClockRespectsSlowAndFastAnimationScales() = runTest {
        for (scale in listOf(2f, 0.25f)) {
            val durationScale = object : MotionDurationScale { override val scaleFactor = scale }
            val owner = Job(coroutineContext[Job])
            val scope = CoroutineScope(coroutineContext + owner + frameClock { testScheduler.currentTime } + durationScale)
            val animation = animation(scope)
            animation.lift(0f)
            advanceTimeBy(48)
            runCurrent()
            val expected = DockMotion(production, 0f)
            expected.lift()
            // The first frame timestamps the start. Two intervals of 16 ms follow.
            repeat(8) { expected.step(0.004f / scale) }
            assertEquals(expected.frame.height.position, animation.frame.height.position, 0.001f)
            assertEquals(expected.frame.glassMix, animation.frame.glassMix, 0.0001f)
            scope.cancel()
        }
    }

    private fun animation(scope: CoroutineScope) = createDockDragAnimation(
        scope, 4, production, { 0 }, {}, 0f, 4f * production.slotWidth,
    ).first

    @Test
    fun exactSpringIsInvariantAt60To144HzAndUnevenFrameTimes() {
        fun simulate(times: List<Float>, damping: Float): SpringState =
            times.fold(SpringState(-2f, 3f)) { state, dt ->
                stepSpringExact(state.position, state.velocity, 4f, 20.74f, damping, dt)
            }
        val rates = listOf(60, 90, 120, 144).map { hz -> List(hz / 3) { 1f / hz } }
        val uneven = List(10) { listOf(1f / 150, 1f / 100, 1f / 60) }.flatten()
        for (zeta in listOf(0.22f, 0.648f, 0.998f, 1f, 1.172f, 1.555f)) {
            val baseline = simulate(rates.first(), zeta)
            for (frames in rates.drop(1) + listOf(uneven)) {
                val sample = simulate(frames, zeta)
                assertEquals(baseline.position, sample.position, 1e-4f)
                assertEquals(baseline.velocity, sample.velocity, 1e-4f)
            }
        }
    }

    @Test
    fun holdLiftAndReleaseFollowAsymmetricGeometryAndCriticallyDampedMaterial() {
        val d = production
        val motion = DockMotion(d, 1f)
        motion.lift()
        repeat(10) { motion.step(0.01f) }
        val liftHalf = stepSpringExact(0f, 0f, 1f, 22.0f, 1f, 0.05f)
        val expectedLift = stepSpringExact(liftHalf.position, liftHalf.velocity, 1f, 22.0f, 1f, 0.05f).position
        assertEquals(expectedLift, motion.frame.glassMix, 1e-5f)
        repeat(100) {
            assertTrue(motion.step(0.01f).height.position <= d.holdHeight + 0.001f)
        }
        motion.release(1f)
        val releaseHalf = stepSpringExact(1f, 0f, 0f, 26.0f, 1f, 0.05f)
        val expectedRelease = stepSpringExact(releaseHalf.position, releaseHalf.velocity, 0f, 26.0f, 1f, 0.05f).position
        var minimum = d.holdHeight
        repeat(100) { i ->
            val frame = motion.step(0.01f)
            if (i == 9) assertEquals(expectedRelease, frame.glassMix, 0.001f)
            if (frame.height.position > d.baseHeight) assertTrue(frame.glassMix > 0.001f)
            minimum = minOf(minimum, frame.height.position)
        }
        assertTrue(minimum < d.restHeight * 0.995f)
        assertEquals(d.restHeight, motion.frame.height.position, 0.001f)
        assertEquals(0f, motion.frame.glassMix, 0.001f)
    }

    @Test
    fun midSlotReleaseHoldsGlassAndSizeUntilApproachingTargetSlot() {
        val d = production
        val inPlace = DockMotion(d, 1f)
        val midSlot = DockMotion(d, 1f)
        inPlace.lift()
        midSlot.lift()
        repeat(100) {
            inPlace.step(0.01f)
            midSlot.step(0.01f)
        }
        midSlot.drag(1.45f, 1.45f)
        repeat(60) { midSlot.step(0.01f) }
        inPlace.release(1f)
        midSlot.release(1f)
        repeat(10) {
            inPlace.step(0.01f)
            midSlot.step(0.01f)
        }
        assertTrue(midSlot.frame.glassMix > 0.9f)
        assertTrue(midSlot.frame.glassMix > inPlace.frame.glassMix + 0.5f)
        assertTrue(midSlot.frame.width.position > inPlace.frame.width.position)
        assertTrue(midSlot.frame.height.position > inPlace.frame.height.position)
        assertTrue(midSlot.frame.base.position > inPlace.frame.base.position)
        assertFalse(midSlot.frame.isSettled)
        repeat(150) { midSlot.step(0.01f) }
        assertEquals(d.slotWidth, midSlot.frame.center.position, 0.001f * d.baseHeight)
        assertEquals(d.restWidth, midSlot.frame.width.position, 0.001f * d.baseHeight)
        assertEquals(d.restHeight, midSlot.frame.height.position, 0.001f * d.baseHeight)
        assertEquals(0f, midSlot.frame.base.position, 0.001f)
        assertEquals(0f, midSlot.frame.glassMix, 0.001f)
        assertFalse(midSlot.needsFrame)
        assertTrue(midSlot.frame.isSettled)
    }

    @Test
    fun briskFlickAcrossTargetSlotDecaysReleaseGlassMonotonically() {
        val d = production
        for ((endSlot, dragSteps, releaseSlot) in listOf(
            Triple(1.45f, 12, 1f),
            Triple(2.2f, 16, 2f),
        )) {
            val motion = DockMotion(d, 0f)
            motion.lift()
            repeat(120) { motion.step(1f / 120f) }
            for (step in 1..dragSteps) {
                val slot = endSlot * step / dragSteps
                motion.drag(slot, slot)
                motion.step(1f / 120f)
            }
            motion.release(releaseSlot)
            var minGlass = motion.frame.glassMix
            repeat(240) {
                val frame = motion.step(1f / 120f)
                assertTrue(
                    "glassMix rebounded during flick release to $releaseSlot: ${frame.glassMix} > $minGlass",
                    frame.glassMix <= minGlass + 1e-4f,
                )
                minGlass = minOf(minGlass, frame.glassMix)
            }
            assertEquals(0f, motion.frame.glassMix, 0.001f)
            assertFalse(motion.needsFrame)
            assertTrue(motion.frame.isSettled)
        }
    }

    @Test
    fun threeTabEndSlotReleaseReturnsToSettledFrame() {
        val d = dimensions(tabs = 3)
        for (endSlot in listOf(0f, 2f)) {
            val motion = DockMotion(d, endSlot)
            assertTrue(motion.frame.isSettled)
            motion.lift()
            motion.step(1f / 60f)
            assertFalse(motion.frame.isSettled)
            repeat(60) { motion.step(1f / 60f) }
            val outward = if (endSlot == 0f) -2f else 4f
            motion.drag(endSlot, outward)
            repeat(30) { motion.step(1f / 60f) }
            motion.release(endSlot)
            repeat(180) { motion.step(1f / 60f) }
            assertFalse(motion.needsFrame)
            assertTrue(motion.frame.isSettled)
            assertEquals(0f, motion.frame.glassMix, 0f)
        }
        val snapped = DockMotion(d, 0f)
        snapped.lift()
        snapped.step(1f / 60f)
        snapped.release(0f)
        assertTrue(snapped.snapToTarget().isSettled)
    }

    @Test
    fun dragConservesCapsuleAreaAndRingsAfterAnAbruptStop() {
        for (tabs in 3..5) {
            val d = dimensions(tabs = tabs)
            val motion = DockMotion(d, 0f)
            motion.lift()
            repeat(120) { motion.step(1f / 120f) }
            val before = motion.frame
            motion.drag(0f, 0f)
            val first = motion.step(1e-5f)
            assertEquals(before.width.position, first.width.position, 0.005f)
            assertEquals(before.height.position, first.height.position, 0.005f)
            val areas = mutableListOf<Float>()
            var stretchedHeight = d.holdHeight
            repeat(30) {
                val slot = it / 18f
                motion.drag(slot, slot)
                val frame = motion.step(1f / 120f)
                stretchedHeight = minOf(stretchedHeight, frame.height.position)
                areas += capsuleArea(frame.width.position, frame.height.position)
            }
            var peak = stretchedHeight
            repeat(180) {
                val frame = if (motion.needsFrame) motion.step(1f / 120f) else motion.frame
                areas += capsuleArea(frame.width.position, frame.height.position)
                peak = maxOf(peak, frame.height.position)
            }
            val mean = areas.average()
            val cv = sqrt(areas.map { (it - mean) * (it - mean) }.average()) / mean
            assertTrue("Area CV for $tabs tabs was $cv", cv < 0.02)
            assertTrue(stretchedHeight < d.holdHeight)
            assertTrue(peak > d.holdHeight * 1.004f)
            assertEquals(d.holdHeight, motion.frame.height.position, d.baseHeight * 0.012f)
        }
    }

    @Test
    fun tapLeadsThenWidthUndershootsWithOppositeHeightRebound() {
        val d = production
        val motion = DockMotion(d, 0f)
        motion.tap(3f)
        repeat(10) { motion.step(0.008f) }
        val f = motion.frame
        val targetEdge = 3f * d.slotWidth + 0.5f * d.restWidth
        val half = stepSpringExact(0.5f * d.restWidth, 0f, targetEdge, 17.10f, 0.739f, 0.04f)
        val lead = stepSpringExact(half.position, half.velocity, targetEdge, 17.10f, 0.739f, 0.04f)
        assertEquals(lead.position, f.center.position + 0.5f * f.width.position, 0.001f)
        assertTrue(f.center.position > d.slotWidth * 0.4f)
        assertTrue(f.width.position > d.restWidth && f.glassMix > 0.5f)
        var rebound = false
        repeat(110) {
            val sample = motion.step(0.008f)
            if (sample.width.position < d.restWidth * 0.99f && sample.height.position > d.restHeight * 1.01f) rebound = true
        }
        assertTrue(rebound)
        assertEquals(3f * d.slotWidth, motion.frame.center.position, 0.10f)
    }

    @Test
    fun reversingTapAndCatchingReleasePreserveTheStateAndFirstDerivative() {
        val motion = DockMotion(production, 1f)
        motion.tap(3f)
        repeat(10) { motion.step(0.008f) }

        fun checkInterrupt(transition: () -> Unit) {
            val before = motion.frame
            transition()
            assertEquals(before, motion.frame)
            val dt = 0.00001f
            val after = motion.step(dt)
            for ((prev, next) in listOf(before.center to after.center, before.width to after.width,
                before.height to after.height)
            ) {
                assertEquals(prev.velocity, next.velocity, 2f)
                assertEquals(prev.position + prev.velocity * dt, next.position, 0.00015f)
            }
            for ((prev, next) in listOf(before.base to after.base, before.glass to after.glass)) {
                assertEquals(prev.velocity, next.velocity, 0.02f)
                assertEquals(prev.position + prev.velocity * dt, next.position, 0.00015f)
            }
        }
        checkInterrupt { motion.tap(0f) }
        motion.release(1f)
        repeat(10) { motion.step(0.008f) }
        checkInterrupt { motion.lift() }
    }

    @Test
    fun rubberBandAndRoundedLensRemainInsideCaptureAndFabClearance() {
        for (tabs in 3..5) {
            val d = dimensions(tabs = tabs)
            for (slot in listOf(0f, (tabs - 1).toFloat())) {
                val sign = if (slot == 0f) -1f else 1f
                val motion = DockMotion(d, slot)
                motion.lift()
                repeat(60) { motion.step(1f / 60f) }
                motion.drag(slot, slot + sign * 500f)
                repeat(200) {
                    val f = motion.step(1f / 120f)
                    val cx = (f.center.position - d.lastCenter / 2f) *
                        (1f + d.expansionX * f.base.position) + f.panel.position
                    assertTrue(abs(cx) + f.width.position / 2f <= d.outerRoom)
                    assertTrue(f.width.position < d.maxWidth)
                    assertTrue(f.height.position in (0.93f * d.restHeight)..d.maxHeight)
                    assertTrue(abs(f.panel.position) <= d.maxPanelShift)
                }
                assertTrue(abs(d.rubberBand(sign * 100000f)) < 0.55f * d.baseHeight)
                if (tabs >= 4) assertTrue(sign * (motion.frame.center.position - slot * d.slotWidth) > 0f)
                // Three tabs have wider capsules. The wall may keep their center inside the end slot.
            }
        }
    }

    @Test
    fun streamingHighFrequencyMoveUpdatesAdvanceEverySingleFrameWithoutStarvation() = runTest {
        val owner = Job(coroutineContext[Job])
        val scope = CoroutineScope(coroutineContext + owner + frameClock { testScheduler.currentTime })
        val d = dimensions(width = 100f)
        val (animation, _) = createDockDragAnimation(scope, 4, d, { 0 }, {}, 0f, 400f)
        var xPx = 50f
        animation.handleDragStart(Offset(xPx, 31f))
        advanceTimeBy(16)
        runCurrent()
        var prevValue = animation.value

        // 240Hz touch MOVE stream: 4 updates every 16ms frame across 10 consecutive VSYNC frames.
        repeat(10) { frame ->
            repeat(4) {
                xPx += 7.5f
                animation.handleDrag(Offset(xPx, 31f))
                runCurrent()
                advanceTimeBy(4)
                runCurrent()
            }
            assertTrue(
                "Frame $frame must advance animation.value (${animation.value} > $prevValue)",
                animation.value > prevValue + 0.005f,
            )
            assertTrue("Frame $frame must maintain active velocity (${animation.frame.center.velocity / 100f})", animation.frame.center.velocity / 100f > 0.5f)
            prevValue = animation.value
        }

        // Held finger pauses at 3.0f: value converges and filtered velocity returns to zero.
        advanceTimeBy(1000)
        runCurrent()
        assertEquals(3f, animation.value, 0.01f)
        assertEquals(0f, animation.frame.center.velocity / 100f, 0.02f)
        prevValue = animation.value

        // 120Hz reverse MOVE stream: 2 updates every 16ms frame across 8 consecutive VSYNC frames.
        repeat(8) { frame ->
            repeat(2) {
                xPx -= 15f
                animation.handleDrag(Offset(xPx, 31f))
                runCurrent()
                advanceTimeBy(8)
                runCurrent()
            }
            assertTrue(
                "Reverse frame $frame must advance animation.value (${animation.value} < $prevValue)",
                animation.value < prevValue - 0.005f,
            )
            prevValue = animation.value
        }

        // Held finger stops moving again: velocity recovers to 0 while held, then release settles cleanly.
        advanceTimeBy(1000)
        runCurrent()
        assertEquals(0f, animation.frame.center.velocity / 100f, 0.02f)

        animation.handleDragEnd()
        advanceTimeBy(2000)
        runCurrent()
        assertEquals(0f, animation.frame.base.position, 0.001f)
        assertFalse(owner.children.any())
        scope.cancel()
    }

    @Test
    fun offCenterPressOnCurrentTabStaysCenteredThenTracksContinuousSlotOnDrag() = runTest {
        val owner = Job(coroutineContext[Job])
        val scope = CoroutineScope(coroutineContext + owner + frameClock { testScheduler.currentTime })
        var selected = 2
        val requests = mutableListOf<Int>()
        val (animation, _) = createDockDragAnimation(
            scope = scope,
            tabsCount = 4,
            dimensions = dimensions(width = 100f),
            selectedTabIndex = { selected },
            onTabSelected = { requests += it; selected = it },
            insetPx = 20f,
            bodyWidthPx = 440f,
        )

        // Press slightly off-center inside slot 2 (continuousSlot = 2.32f -> nearest slot 2 == selected).
        val startX = 20f + (2.32f + 0.5f) * 100f
        animation.handleDragStart(Offset(startX, 31f))
        assertEquals(2f, animation.targetValue, 0.0001f)
        advanceTimeBy(160)
        runCurrent()
        assertEquals(2f, animation.value, 0.001f)
        assertTrue(requests.isEmpty())

        // Once horizontal drag begins, target tracks continuous finger slot without integer rounding.
        animation.handleDrag(Offset(startX - 107f, 31f))
        assertEquals(1.25f, animation.targetValue, 0.001f)
        advanceTimeBy(32)
        runCurrent()
        assertTrue(animation.value in 1.25f..1.99f)

        animation.handleDragCancel()
        advanceTimeBy(2000)
        runCurrent()
        assertEquals(2f, animation.value, 0.001f)
        assertTrue(requests.isEmpty())
        assertFalse(owner.children.any())
        scope.cancel()
    }

    @Test
    fun heldDwellSwitchesLiveWhileRapidSweepSkipsIntermediateSlots() = runTest {
        val owner = Job(coroutineContext[Job])
        val scope = CoroutineScope(coroutineContext + owner + frameClock { testScheduler.currentTime })
        var selected = 0
        val requests = mutableListOf<Int>()
        var onObserved: (Int) -> Unit = {}
        val (animation, notifyObserved) = createDockDragAnimation(
            scope = scope,
            tabsCount = 4,
            dimensions = dimensions(width = 100f),
            selectedTabIndex = { selected },
            onTabSelected = { requests += it; selected = it; onObserved(it) },
            insetPx = 20f,
            bodyWidthPx = 440f,
        )
        onObserved = notifyObserved

        var x = 70f // center of slot 0
        animation.handleDragStart(Offset(x, 31f))

        // Sweep across slot 1 (48ms < 95ms) and slot 2 (48ms < 95ms) into slot 3.
        x += 100f
        animation.handleDrag(Offset(x, 31f))
        advanceTimeBy(48); runCurrent()

        x += 100f
        animation.handleDrag(Offset(x, 31f))
        advanceTimeBy(48); runCurrent()

        x += 100f
        animation.handleDrag(Offset(x, 31f))
        assertTrue("Rapid sweep (<95ms) must not dispatch intermediate tabs", requests.isEmpty())

        // Dwell in slot 3 for >= 95ms while still held: dispatches slot 3 live!
        advanceTimeBy(144); runCurrent()
        assertEquals(listOf(3), requests)
        assertTrue(animation.isPressed)

        // Keep dragging back to slot 1 and release quickly (<95ms): commits final slot 1 once.
        x -= 200f
        animation.handleDrag(Offset(x, 31f))
        advanceTimeBy(32); runCurrent()
        animation.handleDragEnd()
        advanceTimeBy(2000); runCurrent()
        assertEquals(listOf(3, 1), requests)
        assertEquals(1f, animation.value, 0.001f)
        assertFalse(owner.children.any())
        scope.cancel()
    }

    @Test
    fun externalNavigationOverridesHeldDwellAndCancelDropsPendingDwell() = runTest {
        val owner = Job(coroutineContext[Job])
        val scope = CoroutineScope(coroutineContext + owner + frameClock { testScheduler.currentTime })
        var selected = 2
        val requests = mutableListOf<Int>()
        var onObserved: (Int) -> Unit = {}
        val (animation, notifyObserved) = createDockDragAnimation(
            scope = scope,
            tabsCount = 4,
            dimensions = dimensions(width = 100f),
            selectedTabIndex = { selected },
            onTabSelected = { requests += it; selected = it; onObserved(it) },
            insetPx = 20f,
            bodyWidthPx = 440f,
        )
        onObserved = notifyObserved

        // Hold on slot 2, drag to slot 1 and dwell -> live dispatches 1.
        animation.handleDragStart(Offset(270f, 31f))
        animation.handleDrag(Offset(170f, 31f))
        advanceTimeBy(144); runCurrent()
        assertEquals(listOf(1), requests)

        // External navigation occurs mid-hold (selected becomes 0 outside gesture).
        selected = 0
        notifyObserved(0)

        // Further dragging and dwelling on slot 3 + releasing must NOT override external selection 0.
        animation.handleDrag(Offset(370f, 31f))
        advanceTimeBy(160); runCurrent()
        animation.handleDragEnd()
        advanceTimeBy(2000); runCurrent()
        assertEquals(listOf(1), requests)
        assertEquals(0, selected)
        assertEquals(0f, animation.value, 0.001f)

        // Starting a new drag and cancelling before 95ms drops pending dwell without navigation.
        animation.handleDragStart(Offset(70f, 31f))
        animation.handleDrag(Offset(270f, 31f))
        advanceTimeBy(48); runCurrent()
        animation.handleDragCancel()
        advanceTimeBy(2000); runCurrent()
        assertEquals(listOf(1), requests)
        assertEquals(0f, animation.value, 0.001f)

        // Stationary press on another tab (>95ms without horizontal drag) must NOT live-switch;
        // subsequent short move (<95ms) + cancel leaves selection untouched.
        animation.handleDragStart(Offset(370f, 31f))
        advanceTimeBy(160); runCurrent()
        assertEquals("Stationary press without horizontal drag must not arm live dwell", listOf(1), requests)
        animation.handleDrag(Offset(270f, 31f))
        advanceTimeBy(80); runCurrent()
        animation.handleDragCancel()
        advanceTimeBy(2000); runCurrent()
        assertEquals(listOf(1), requests)
        assertEquals(0, selected)
        assertEquals(0f, animation.value, 0.001f)
        assertFalse(owner.children.any())
        scope.cancel()
    }

    @Test
    fun hostRejectedSelectionReconcilesCapsuleBackToOwnedIndex() = runTest {
        val owner = Job(coroutineContext[Job])
        val scope = CoroutineScope(coroutineContext + owner + frameClock { testScheduler.currentTime })
        val selected = 0
        val requests = mutableListOf<Int>()
        val (animation, notifyObserved) = createDockDragAnimation(
            scope = scope,
            tabsCount = 4,
            dimensions = dimensions(width = 100f),
            selectedTabIndex = { selected },
            // Host intentionally rejects selection (e.g., auth gate keeps selected = 0).
            onTabSelected = { requests += it },
            insetPx = 20f,
            bodyWidthPx = 440f,
        )

        animation.handleDragStart(Offset(370f, 31f))
        advanceTimeBy(32); runCurrent()
        animation.handleDragEnd()
        notifyObserved(selected)
        advanceTimeBy(2000); runCurrent()

        assertEquals(listOf(3), requests)
        assertEquals(0, selected)
        assertEquals(0f, animation.value, 0.001f)
        assertTrue(animation.frame.isSettled)
        assertFalse(owner.children.any())
        scope.cancel()
    }

    private fun frameClock(now: () -> Long) = object : MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            delay(16)
            return onFrame(now() * 1_000_000)
        }
    }
}
