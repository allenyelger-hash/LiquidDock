package io.github.allenyelgerhash.liquiddock

import android.graphics.Bitmap
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.test.core.app.ActivityScenario
import io.github.allenyelgerhash.liquiddock.dockGeometry
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assume.assumeTrue
import org.junit.Assert.assertEquals
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.background
import com.kyant.shapes.Capsule
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.up
import io.github.allenyelgerhash.liquiddock.internal.DockSettledPage
import io.github.allenyelgerhash.liquiddock.internal.DockSelectedIndex
import io.github.allenyelgerhash.liquiddock.internal.DockLensClarity
import io.github.allenyelgerhash.liquiddock.internal.DockLensPressProgress
import io.github.allenyelgerhash.liquiddock.internal.DockLensPosition
import io.github.allenyelgerhash.liquiddock.internal.DockLensWidthScale
import io.github.allenyelgerhash.liquiddock.internal.DockLensHeightScale
import io.github.allenyelgerhash.liquiddock.internal.LiquidBottomTabs
import org.junit.Assert.assertTrue
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import io.github.allenyelgerhash.liquiddock.LiquidDockTab
import io.github.allenyelgerhash.liquiddock.LiquidDock
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import io.github.allenyelgerhash.liquiddock.internal.dockLens
import io.github.allenyelgerhash.liquiddock.internal.dockLabelLens
import java.io.File
import org.junit.Rule
import org.junit.Test

@Composable
private fun DockEvidenceScene(
    selected: MutableIntState, mode: MutableIntState, shift: MutableState<Float>,
    movingBackground: Boolean = false,
    position: (Rect, Float) -> Unit = { _, _ -> },
) {
            LaunchedEffect(movingBackground, mode.intValue) {
                if (movingBackground && mode.intValue == 2) {
                    val start = withFrameNanos { it }
                    while (true) shift.value = (withFrameNanos { it } - start) / 12_000_000f
                }
            }
            MaterialTheme {
                val density = LocalDensity.current.density
                val backdrop = rememberLayerBackdrop()
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().layerBackdrop(backdrop).drawBehind {
                        val bg = when (mode.intValue) {
                            0 -> Color(0xFFE9E7E2)
                            1 -> Color(0xFF171A20)
                            2 -> Color(0xFF64484F)
                            5 -> Color(0xFFECEAE4)
                            6 -> Color(0xFF6B4E57)
                            else -> Color(0xFF222222)
                        }
                        drawRect(bg)
                        if (mode.intValue in 0..2 || mode.intValue == 4) {
                        val colors = listOf(Color(0xFFDF9B47), Color(0xFF567C9C), Color(0xFF7B9C78), Color(0xFFB75C6B))
                        for (i in 0..8) {
                            val x = (i * size.width / 6 + shift.value) % (size.width * 1.4f)
                            drawCircle(colors[i % colors.size].copy(alpha = if (mode.intValue == 2) 0.9f else 0.35f),
                                radius = size.width * 0.2f, center = Offset(x, size.height * (0.55f + (i % 3) * 0.15f)))
                        }
                        for (i in 0..24) {
                            val y = size.height * 0.65f + i * 18.dp.toPx()
                            drawLine(if (mode.intValue == 1) Color.LightGray else Color(0xFF393A40),
                                Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        }
                        }
                    })
                    Text(if (mode.intValue == 4) "SYNTHETIC badge = 7 (test data)" else "SYNTHETIC background ${mode.intValue}",
                        color = if (mode.intValue == 0) Color.Black else Color.White,
                        modifier = Modifier.align(Alignment.Center))
                    LiquidDock(backdrop, listOf("首页", "发现", "消息", "我").mapIndexed { i, label ->
                        LiquidDockTab(label, if (mode.intValue == 4 && i == 2) 7 else 0)
                    },
                        selected.intValue, { selected.intValue = it },
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 64.dp).onGloballyPositioned { position(it.boundsInWindow(), density) },
                        actionIcon = Icons.Filled.Search, actionLabel = "搜索", onAction = {})
                }
            }

}

private fun requireDockEvidence() {
    assumeTrue("Requires explicit -e dockEvidence true", InstrumentationRegistry.getArguments().getString("dockEvidence") == "true")
}

private fun dockEvidenceDirectory(): File {
    val gradleOutput = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
    val parent = gradleOutput?.let(::File)
        ?: checkNotNull(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null))
    return File(parent, "dock-evidence").apply {
        check(mkdirs() || isDirectory) { "Cannot create optical evidence directory: $this" }
    }
}

/** Captures evidence from the standalone synthetic fixture. */
private fun committedDockScreenshot(): Bitmap {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val committed = java.util.concurrent.CountDownLatch(1)
    instrumentation.runOnMainSync {
        val activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).single()
        activity.window.decorView.apply {
            check(android.os.Build.VERSION.SDK_INT >= 29) { "Opt-in frame evidence requires API 29+" }
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                viewTreeObserver.registerFrameCommitCallback { committed.countDown() }
            }
            invalidate()
        }
    }
    assertTrue("Evidence requires a committed frame", committed.await(5, java.util.concurrent.TimeUnit.SECONDS))
    Thread.sleep(120)
    return checkNotNull(instrumentation.uiAutomation.takeScreenshot())
}

/** Captures evidence from the standalone synthetic fixture. */
class DockVisualEvidenceTest {
    @get:Rule val compose = createComposeRule()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val output by lazy { dockEvidenceDirectory() }

    private fun advance(milliseconds: Long) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(milliseconds)
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val image = committedDockScreenshot()
        File(output, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun record(name: String, seconds: Int): ParcelFileDescriptor =
        instrumentation.uiAutomation.executeShellCommand("screenrecord --size 720x1560 --bit-rate 6000000 --time-limit $seconds /sdcard/$name.mp4")

    private data class LensContourStats(
        val leftMin: Float,
        val rightMin: Float,
        val topMin: Float,
        val bottomMin: Float,
        val topOverhang: Float,
        val bottomOverhang: Float,
        val upperLeftExterior: Float,
        val upperRightExterior: Float,
        val lowerLeftExterior: Float,
        val lowerRightExterior: Float,
    )

    private fun pixelLuma(bitmap: Bitmap, x: Int, y: Int): Float {
        val px = bitmap.getPixel(x.coerceIn(0, bitmap.width - 1), y.coerceIn(0, bitmap.height - 1))
        return (0.2126f * android.graphics.Color.red(px) +
            0.7152f * android.graphics.Color.green(px) +
            0.0722f * android.graphics.Color.blue(px)) / 255f
    }

    /**
     * Measures the lifted capsule's 360° dark contour strictly inside its vertical layout box
     * `[lensTopPx, lensBottomPx)` (mirroring `LiquidBottomTabs` `fastRoundToInt` + `CenterStart`)
     * and across glyph-free upper/lower side bands, plus exterior base-bar luma just outside the arc.
     */
    private fun measureLensContour(
        bitmap: Bitmap,
        tabsBounds: Rect,
        cx: Float,
        cy: Float,
        hx: Float,
        hy: Float,
        hBase: Float,
    ): LensContourStats {
        val lensHeightPx = (hy * 2f).roundToInt()
        val lensTopPx = tabsBounds.top.roundToInt() + ((tabsBounds.height.roundToInt() - lensHeightPx) / 2f).roundToInt()
        val lensBottomPx = lensTopPx + lensHeightPx
        val crownX0 = (cx - 0.12f * hx).roundToInt().coerceIn(0, bitmap.width - 1)
        val crownX1 = (cx + 0.12f * hx).roundToInt().coerceIn(crownX0 + 1, bitmap.width)
        fun crownRowMean(y: Int): Float {
            var sum = 0f
            for (x in crownX0 until crownX1) sum += pixelLuma(bitmap, x, y)
            return sum / (crownX1 - crownX0)
        }
        val bandPx = (0.014f * hBase).roundToInt().coerceAtLeast(2)
        val ovhStart = (0.090f * hBase).roundToInt()
        val ovhEnd = (0.115f * hBase).roundToInt().coerceAtLeast(ovhStart + 1)
        val topMin = (lensTopPx until lensTopPx + bandPx).minOf { crownRowMean(it) }
        val bottomMin = (lensBottomPx - bandPx until lensBottomPx).minOf { crownRowMean(it) }
        val topOverhang = (lensTopPx + ovhStart until lensTopPx + ovhEnd).map { crownRowMean(it) }.average().toFloat()
        val bottomOverhang = (lensBottomPx - ovhEnd until lensBottomPx - ovhStart).map { crownRowMean(it) }.average().toFloat()

        val searchPad = (0.035f * hBase).roundToInt().coerceAtLeast(4)
        val extNear = (0.009f * hBase).roundToInt().coerceAtLeast(2)
        val extFar = (0.020f * hBase).roundToInt().coerceAtLeast(extNear + 1)
        fun median(values: List<Float>): Float {
            val sorted = values.sorted()
            val mid = sorted.size / 2
            return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) * 0.5f
        }
        fun scanBand(dyStartFrac: Float, dyEndFrac: Float): FloatArray {
            val y0 = (cy + dyStartFrac * hBase).roundToInt()
            val y1 = (cy + dyEndFrac * hBase).roundToInt().coerceAtLeast(y0 + 1)
            val leftMins = ArrayList<Float>(y1 - y0)
            val rightMins = ArrayList<Float>(y1 - y0)
            var leftExtSum = 0f
            var rightExtSum = 0f
            for (y in y0 until y1) {
                val dy = (y + 0.5f) - cy
                val rxEst = (hx - hy) + sqrt((hy * hy - dy * dy).coerceAtLeast(0f))
                val lc = (cx - rxEst).roundToInt()
                val rc = (cx + rxEst).roundToInt()
                val lStart = (lc - searchPad).coerceIn(0, bitmap.width - 1)
                val lEnd = (lc + searchPad).coerceIn(lStart, bitmap.width - 1)
                var lx = lStart
                var lBest = Float.POSITIVE_INFINITY
                for (x in lStart..lEnd) {
                    val v = pixelLuma(bitmap, x, y)
                    if (v < lBest) {
                        lBest = v
                        lx = x
                    }
                }
                val rStart = (rc - searchPad).coerceIn(0, bitmap.width - 1)
                val rEnd = (rc + searchPad).coerceIn(rStart, bitmap.width - 1)
                var rx = rStart
                var rBest = Float.POSITIVE_INFINITY
                for (x in rStart..rEnd) {
                    val v = pixelLuma(bitmap, x, y)
                    if (v < rBest) {
                        rBest = v
                        rx = x
                    }
                }
                leftMins += lBest
                rightMins += rBest
                var le = 0f
                var re = 0f
                for (d in extNear until extFar) {
                    le += pixelLuma(bitmap, lx - d, y)
                    re += pixelLuma(bitmap, rx + d, y)
                }
                val extCount = (extFar - extNear).toFloat()
                leftExtSum += le / extCount
                rightExtSum += re / extCount
            }
            val rows = (y1 - y0).toFloat()
            return floatArrayOf(median(leftMins), median(rightMins), leftExtSum / rows, rightExtSum / rows)
        }
        // Tab glyphs span dy/h in [-0.118, +0.144]; these bands stay cleanly clear of neighbor white strokes.
        val sideEq = scanBand(-0.21f, -0.15f)
        val upperExt = scanBand(-0.27f, -0.17f)
        val lowerExt = scanBand(0.17f, 0.27f)
        return LensContourStats(
            leftMin = sideEq[0],
            rightMin = sideEq[1],
            topMin = topMin,
            bottomMin = bottomMin,
            topOverhang = topOverhang,
            bottomOverhang = bottomOverhang,
            upperLeftExterior = upperExt[2],
            upperRightExterior = upperExt[3],
            lowerLeftExterior = lowerExt[2],
            lowerRightExterior = lowerExt[3],
        )
    }

    @Test fun selectedGlyphsStayBrightAcrossRiseAndMaterialHandoff() {
        requireDockEvidence()
        val selected = mutableIntStateOf(1)
        val mode = mutableIntStateOf(3)
        val shift = mutableStateOf(0f)
        compose.setContent { DockEvidenceScene(selected, mode, shift) }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val samples = mutableListOf("stage,composeClockMs,brightest12Mean,brightInkPixels")
        var restingInk = 0
        fun checkGlyphs(stage: String) {
            compose.waitForIdle()
            val nodeBounds = compose.onNodeWithText("发现").fetchSemanticsNode().boundsInWindow
            val full = committedDockScreenshot()
            val left = nodeBounds.left.toInt().coerceIn(0, full.width - 1)
            val top = nodeBounds.top.toInt().coerceIn(0, full.height - 1)
            val cropW = nodeBounds.width.toInt().coerceIn(1, full.width - left)
            val cropH = nodeBounds.height.toInt().coerceIn(1, full.height - top)
            val glyph = Bitmap.createBitmap(full, left, top, cropW, cropH)
            full.recycle()
            val luminances = (0 until glyph.height).flatMap { y ->
                (0 until glyph.width).map { x ->
                    val px = glyph.getPixel(x, y)
                    (android.graphics.Color.red(px) + android.graphics.Color.green(px) + android.graphics.Color.blue(px)) / (3f * 255f)
                }
            }.sortedDescending()
            val brightInk = luminances.count { it > 0.90f }
            if (stage == "rest") restingInk = brightInk
            samples += "$stage,${compose.mainClock.currentTime},${luminances.take(12).average()},$brightInk"
            File(output, "glyph-$stage.png").outputStream().use {
                glyph.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            glyph.recycle()
            // Check both brightness and the total bright area of the magnified glyphs.
            assertTrue("Selected glyph flash at $stage: ${luminances.take(12).average()}", luminances.take(12).average() > 0.90)
            assertTrue("Selected glyph doubled or lost bright strokes at $stage ($brightInk vs $restingInk)",
                brightInk in (0.75f * restingInk).toInt()..(1.57f * restingInk).toInt())
        }
        try {
            checkGlyphs("rest")
            compose.onNodeWithTag("dock-tabs").performTouchInput { down(Offset(width * 0.375f, height / 2f)) }
            repeat(18) { advance(16); checkGlyphs("rise-$it") }
            advance(700)
            compose.onNodeWithTag("dock-tabs").performTouchInput { up() }
            repeat(18) { advance(16); checkGlyphs("release-$it") }
        } finally {
            File(output, "glyph-luminance.csv").writeText(samples.joinToString("\n"))
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun brightSelectionFillStaysContinuousWhenLensUnmounts() {
        requireDockEvidence()
        val selected = mutableIntStateOf(1)
        val mode = mutableIntStateOf(5)
        val shift = mutableStateOf(0f)
        compose.setContent { DockEvidenceScene(selected, mode, shift) }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val tabs = compose.onNodeWithTag("dock-tabs")
        val bounds = tabs.fetchSemanticsNode().boundsInWindow
        val x = compose.onNodeWithText("发现").fetchSemanticsNode().boundsInWindow.center.x.roundToInt()
        val y = (bounds.center.y - bounds.height * 0.24f).roundToInt()
        val radius = (bounds.height * 0.025f).roundToInt()
        fun fillGray(): Double {
            val bitmap = committedDockScreenshot()
            try {
                var sum = 0.0
                for (row in y - radius..y + radius) {
                    for (col in x - radius..x + radius) sum += 255 * pixelLuma(bitmap, col, row)
                }
                val span = radius * 2 + 1
                return sum / (span * span)
            } finally {
                bitmap.recycle()
            }
        }
        val samples = mutableListOf("stage,clockMs,glassMix,fillGray")
        val rest = fillGray()
        samples += "rest,${compose.mainClock.currentTime},0,$rest"
        try {
            tabs.performTouchInput { down(Offset(x - bounds.left, center.y)) }
            advance(900)
            assertTrue(tabs.fetchSemanticsNode().config[DockLensClarity] > 0.99f)
            tabs.performTouchInput { up() }
            compose.mainClock.advanceTimeBy(304)
            var lastMounted: Double? = null
            var firstUnmounted: Double? = null
            for (frame in 0 until 14) {
                compose.mainClock.advanceTimeByFrame()
                compose.waitForIdle()
                val mix = tabs.fetchSemanticsNode().config[DockLensClarity]
                val gray = fillGray()
                samples += "release,${compose.mainClock.currentTime},$mix,$gray"
                if (mix > 0.001f) {
                    lastMounted = gray
                } else {
                    firstUnmounted = gray
                    break
                }
            }
            val before = checkNotNull(lastMounted) { "Must capture the mounted lens before handoff" }
            val after = checkNotNull(firstUnmounted) { "Must capture the first frame after handoff" }
            assertEquals("Selection fill at unmount vs its original resting value", rest, after, 2.0)
            assertEquals("Fill jumps at unmount ($before to $after)", before, after, 2.0)
        } finally {
            File(output, "bright-fill-handoff.csv").writeText(samples.joinToString("\n"))
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun syntheticBackgroundsAndFullLensMotion() {
        requireDockEvidence()
        val selected = mutableIntStateOf(0)
        val mode = mutableIntStateOf(0)
        val shift = mutableStateOf(0f)
        compose.setContent { DockEvidenceScene(selected, mode, shift) }
        compose.waitForIdle()
        compose.onNodeWithText("13", useUnmergedTree = true).assertDoesNotExist()
        compose.mainClock.autoAdvance = false
        val recording = record("liquiddock-synthetic", 60)
        try {
        for (background in 0..3) {
            compose.runOnIdle { mode.intValue = background; selected.intValue = 0 }
            advance(2000)
            capture("synthetic-$background-idle")
            compose.onNodeWithTag("dock-tabs").performTouchInput { down(Offset(width * 0.13f, height / 2f)) }
            advance(48)
            capture("synthetic-$background-press-growing")
            advance(172)
            assertTrue(compose.onNodeWithTag("dock-tabs").fetchSemanticsNode().config[DockLensPressProgress] > 0.9f)
            capture("synthetic-$background-pressed-left")
            Thread.sleep(400)
            for (step in 1..18) {
                compose.onNodeWithTag("dock-tabs").performTouchInput {
                    moveTo(Offset(width * (0.13f + step * 0.74f / 18f), height / 2f), delayMillis = 64)
                }
                compose.runOnIdle { shift.value += 7f }
                advance(64)
                Thread.sleep(45)
                if (step == 9) capture("synthetic-$background-crossing")
            }
            advance(220)
            capture("synthetic-$background-pressed-right")
            compose.onNodeWithTag("dock-tabs").performTouchInput { up() }
            advance(80)
            capture("synthetic-$background-release")
            advance(1600)
            capture("synthetic-$background-settled")
            Thread.sleep(450)
            // Fast reverse, cancel, then immediately retarget by an accessibility click (covered by UI tests too).
            compose.onNodeWithTag("dock-tabs").performTouchInput { down(Offset(width * 0.87f, height / 2f)) }
            advance(220)
            for (step in 1..4) {
                compose.onNodeWithTag("dock-tabs").performTouchInput {
                    moveTo(Offset(width * (0.87f - step * 0.74f / 4f), height / 2f), delayMillis = 16)
                }
                advance(16)
            }
            advance(32)
            capture("synthetic-$background-fast-reverse")
            advance(1000)
            capture("synthetic-$background-stopped-held")
            compose.onNodeWithTag("dock-tabs").performTouchInput { cancel() }
            advance(1800)
            if (background == 3) {
                val target = if (selected.intValue == 0) 3 else 0
                val fraction = if (target == 0) 0.13f else 0.87f
                val tabs = compose.onNodeWithTag("dock-tabs")
                tabs.performTouchInput { click(Offset(width * fraction, height / 2f)) }
                advance(80)
                val inFlight = tabs.fetchSemanticsNode().config
                assertEquals(target, selected.intValue)
                assertTrue("Tap must be travelling between end slots", inFlight[DockLensPosition] in 0.25f..2.75f)
                assertTrue("Tap must have started its width pulse", inFlight[DockLensWidthScale] > 1.04f)
                capture("synthetic-3-tap-flight")
                advance(320)
                capture("synthetic-3-tap-return")
                advance(1600)
                capture("synthetic-3-tap-settled")
            }
        }
        } finally {
            compose.mainClock.autoAdvance = true
            ParcelFileDescriptor.AutoCloseInputStream(recording).use { it.readBytes() }
        }
    }

    @Test fun m3ConcaveRailsAndConvexFoldWithOppositeChiralFringes() {
        assumeTrue(android.os.Build.VERSION.SDK_INT >= 33)
        val active = mutableStateOf(false)
        val squashed = mutableStateOf(false)
        val geometryHeight = AtomicReference<Float>()
        compose.setContent {
            val page = rememberLayerBackdrop()
            val labels = rememberLayerBackdrop()
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val g = dockGeometry(maxWidth)
                val h = with(LocalDensity.current) { g.height.toPx() }
                geometryHeight.set(h)
                Box(Modifier.fillMaxSize().layerBackdrop(page).drawBehind {
                    drawRect(Color(0xFF303030))
                    for (side in listOf(-1f, 1f)) {
                        val y = center.y + side * 0.48f * h
                        drawLine(Color.Gray, Offset(center.x - 0.5f * h, y),
                            Offset(center.x + 0.5f * h, y), 0.018f * h)
                    }
                })
                Box(Modifier.fillMaxSize()
                    .drawWithContent {
                        if (active.value) clipRect(right = 0f) {
                            this@drawWithContent.drawContent()
                        } else drawContent()
                    }
                    .layerBackdrop(labels).drawBehind {
                        for (side in listOf(-1f, 1f)) {
                            val x = center.x + side * 0.697f * h
                            drawLine(Color.White, Offset(x, center.y - 0.105f * h),
                                Offset(x, center.y + 0.105f * h), 0.024f * h)
                        }
                    })
                val shape = Capsule()
                // The synthetic rails sit at ±0.48H, so 1.02H yields a 0.03H overhang matching drag squash.
                val lensHeight = if (squashed.value) g.height * 1.02f else g.pressedPillHeight
                Box(Modifier.width(g.slotWidth(4) * g.pressedWidthRatio)
                    .height(lensHeight).testTag("m3-optics")) {
                    if (active.value) {
                        Box(Modifier.matchParentSize().drawPlainBackdrop(page, shape = { shape }, effects = {
                            dockLens(1f, h, Offset.Zero, Offset(2.29f * h, 0.52f * h))
                        }))
                        Box(Modifier.matchParentSize().drawPlainBackdrop(labels, shape = { shape }, effects = {
                            dockLabelLens(1f, h, -0.697f * h, 1.394f * h, 3)
                        }))
                    }
                }
            }
        }
        compose.waitForIdle()
        val bounds = compose.onNodeWithTag("m3-optics").fetchSemanticsNode().boundsInWindow
        val h = checkNotNull(geometryHeight.get())
        val cx = bounds.center.x
        val cy = bounds.center.y
        val baseline = committedDockScreenshot()
        compose.runOnIdle { active.value = true }
        compose.waitForIdle()
        val raised = committedDockScreenshot()
        val metrics = mutableListOf("side,railShiftH,inkOutwardShiftH,strokeWidthRatio,topRB,bottomRB")
        try {
            fun rail(bitmap: Bitmap, side: Int): Int = (0.39f.times(h).toInt()..0.51f.times(h).toInt())
                .maxBy { pixelLuma(bitmap, cx.toInt(), cy.roundToInt() + side * it) }

            for (side in listOf(-1, 1)) {
                val railShift = (rail(baseline, side) - rail(raised, side)) / h
                val distances = ((0.66f * h).toInt()..(0.84f * h).toInt())
                fun ink(bitmap: Bitmap) = distances.filter {
                    pixelLuma(bitmap, cx.roundToInt() + side * it, cy.roundToInt()) > 0.53f
                }
                val bare = ink(baseline)
                val bent = ink(raised)
                assertTrue("Both images must show the stroke", bare.isNotEmpty() && bent.isNotEmpty())
                val outward = (bent.average() - bare.average()) / h
                val widthRatio = bent.size.toFloat() / bare.size
                fun rb(ySide: Int): Float {
                    val ys = (0.065f * h).toInt()..(0.12f * h).toInt()
                    return bent.flatMap { x -> ys.map { y ->
                        val px = raised.getPixel(cx.roundToInt() + side * x, cy.roundToInt() + ySide * y)
                        (android.graphics.Color.red(px) - android.graphics.Color.blue(px)) / 255f
                    } }.maxBy { abs(it) }
                }
                val top = rb(-1)
                val bottom = rb(1)
                metrics += "$side,$railShift,$outward,$widthRatio,$top,$bottom"
                assertTrue("Concave rail must move inward ($railShift H)", railShift in 0.025f..0.10f)
                assertTrue("Convex stroke must move outward ($outward H)", outward > 0.022f)
                assertTrue("Fold must widen the stroke ($widthRatio)", widthRatio > 1.35f)
                assertTrue("Top fringe must reverse across the two side arcs ($side, $top)", top * side > 0.035f)
                assertTrue("Bottom fringe must have the opposite sign ($side, $bottom)", bottom * side < -0.035f)
            }
            compose.runOnIdle { squashed.value = true }
            compose.waitForIdle()
            val sqBounds = compose.onNodeWithTag("m3-optics").fetchSemanticsNode().boundsInWindow
            val sqShot = committedDockScreenshot()
            val sqCrop = Bitmap.createBitmap(sqShot, sqBounds.left.toInt(), sqBounds.top.toInt(), sqBounds.width.toInt(), sqBounds.height.toInt())
            try {
                File(output, "m3-squashed-bevel.png").outputStream().use { sqCrop.compress(Bitmap.CompressFormat.PNG, 100, it) }
                val topBand = (sqBounds.top.toInt() + 1)..(sqBounds.top.toInt() + (0.09f * h).roundToInt())
                val rbProfile = topBand.map { y ->
                    val px = sqShot.getPixel(cx.roundToInt(), y)
                    (android.graphics.Color.red(px) - android.graphics.Color.blue(px)) / 255f
                }
                val outerCyan = rbProfile.min()
                val innerAmber = rbProfile.max()
                metrics += "squashedTop,0,0,0,$outerCyan,$innerAmber"
                assertTrue("Squashed outer bevel must disperse cyan outward ($outerCyan)", outerCyan < -0.05f)
                assertTrue("Squashed outer bevel must disperse amber inward ($innerAmber)", innerAmber > 0.02f)
            } finally {
                sqCrop.recycle()
                sqShot.recycle()
            }
        } finally {
            val crop = Bitmap.createBitmap(raised, bounds.left.toInt(), bounds.top.toInt(), bounds.width.toInt(), bounds.height.toInt())
            File(output, "m3-fold-sweep.png").outputStream().use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
            File(output, "m3-fold-metrics.csv").writeText(metrics.joinToString("\n"))
            crop.recycle()
            baseline.recycle()
            raised.recycle()
        }
    }

    @Test fun m3MaterialTracksContinuousLumaAndKeepsNeutralOverhang() {
        assumeTrue(android.os.Build.VERSION.SDK_INT >= 33)
        val input = mutableStateOf(Color(0xFF222222))
        val geometryHeight = AtomicReference<Float>()
        compose.setContent {
            val page = rememberLayerBackdrop()
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val g = dockGeometry(maxWidth)
                val h = with(LocalDensity.current) { g.height.toPx() }
                geometryHeight.set(h)
                Box(Modifier.fillMaxSize().layerBackdrop(page).drawBehind { drawRect(input.value) })
                Box(Modifier.width(g.slotWidth(4) * g.pressedWidthRatio).height(g.pressedPillHeight)
                    .testTag("m3-material")
                    .drawPlainBackdrop(page, shape = { Capsule() }, effects = {
                        dockLens(1f, h, Offset.Zero, Offset(2.29f * h, 0.52f * h))
                    }))
            }
        }
        val bounds = compose.onNodeWithTag("m3-material").fetchSemanticsNode().boundsInWindow
        val x = bounds.center.x.roundToInt()
        val centerY = bounds.center.y.roundToInt()
        val overhangY = (bounds.center.y - 0.547f * geometryHeight.get()).roundToInt()
        val outsideY = bounds.top.toInt() - 5
        val metrics = mutableListOf("input,source,center,overhang,chromaSource,chromaCenter")
        val inputs = (32..224 step 16).map { it.toString() to Color(it, it, it) } +
            listOf("white" to Color.White, "blue" to Color(72, 123, 229))
        val centers = mutableListOf<Float>()
        try {
            for ((name, color) in inputs) {
                compose.runOnIdle { input.value = color }
                val shot = committedDockScreenshot()
                try {
                    val source = pixelLuma(shot, x, outsideY)
                    val center = pixelLuma(shot, x, centerY)
                    val overhang = pixelLuma(shot, x, overhangY)
                    val chromaSource = chroma(shot.getPixel(x, outsideY))
                    val chromaCenter = chroma(shot.getPixel(x, centerY))
                    metrics += "$name,$source,$center,$overhang,$chromaSource,$chromaCenter"
                    when (name) {
                        "32" -> {
                            assertTrue("Dark center should lift gently ($center vs $source)", (center - source) * 255f in 1f..3f)
                            assertTrue("Dark overhang should stay close to the page", abs(overhang - source) < 0.03f)
                        }
                        "white" -> assertTrue("White overhang should darken slightly", source - overhang in 0.025f..0.080f)
                        "blue" -> assertTrue("Chroma should survive the veil", chromaCenter / chromaSource in 0.85f..1.02f)
                    }
                    if (name != "blue") centers += center
                } finally {
                    shot.recycle()
                }
            }
            assertTrue("Luma response should rise continuously across the ramp: $centers",
                centers.zipWithNext().all { (a, b) -> b - a in 0.025f..0.14f })
        } finally {
            File(output, "m3-material-metrics.csv").writeText(metrics.joinToString("\n"))
        }
    }

    @Test fun heldAndDraggedLensKeepsDarkBaseTone() {
        assumeTrue(android.os.Build.VERSION.SDK_INT >= 33)
        val selected = mutableIntStateOf(1)
        val mode = mutableIntStateOf(3)
        val shift = mutableStateOf(0f)
        compose.setContent { DockEvidenceScene(selected, mode, shift) }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val tabs = compose.onNodeWithTag("dock-tabs")
        val bounds = tabs.fetchSemanticsNode().boundsInWindow
        val h = bounds.height
        val metrics = mutableListOf("stage,centerLuma,bareLuma,deltaSrgb")

        fun probe(stage: String, center: Float) {
            val shot = committedDockScreenshot()
            try {
                fun patch(x: Float): Float {
                    val left = (x - 0.18f * h).roundToInt()
                    val right = (x + 0.18f * h).roundToInt()
                    val top = (bounds.center.y + 0.22f * h).roundToInt()
                    val bottom = (bounds.center.y + 0.29f * h).roundToInt()
                    var sum = 0f
                    for (y in top until bottom) for (px in left until right) sum += pixelLuma(shot, px, y)
                    return sum / ((right - left) * (bottom - top))
                }
                val inside = patch(center)
                val outside = patch(bounds.left + 0.84f * bounds.width)
                val delta = (inside - outside) * 255f
                metrics += "$stage,$inside,$outside,$delta"
                assertTrue("Dark lens center must stay close to the pressed base at $stage ($delta sRGB)",
                    delta in -3f..5f)
                val top = (bounds.center.y - 0.80f * h).roundToInt()
                val crop = Bitmap.createBitmap(shot, 0, top, shot.width, (1.6f * h).roundToInt())
                File(output, "dark-interior-$stage.png").outputStream().use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
                crop.recycle()
            } finally {
                shot.recycle()
            }
        }

        try {
            tabs.performTouchInput { down(Offset(width * 0.375f, height / 2f)) }
            advance(400)
            probe("held", bounds.left + 0.375f * bounds.width)
            tabs.performTouchInput { moveTo(Offset(width * 0.59f, height / 2f), delayMillis = 64) }
            advance(400)
            probe("drag", bounds.left + 0.59f * bounds.width)
            tabs.performTouchInput { up() }
        } finally {
            File(output, "dark-interior-metrics.csv").writeText(metrics.joinToString("\n"))
            compose.mainClock.autoAdvance = true
        }
    }

    private fun chroma(pixel: Int): Float {
        val r = android.graphics.Color.red(pixel)
        val g = android.graphics.Color.green(pixel)
        val b = android.graphics.Color.blue(pixel)
        return (maxOf(r, g, b) - minOf(r, g, b)) / 255f
    }

    @Test fun changingFlatPagePaintUpdatesBaseAndActionBackdrop() {
        assumeTrue("RuntimeShader Dock verification on API 33+", android.os.Build.VERSION.SDK_INT >= 33)
        val selected = mutableIntStateOf(1)
        val neutralPage = mutableStateOf(true)
        val brightPanel = mutableStateOf(false)
        val neutralColor = Color(0xFF141416)
        val brightColor = Color(0xFFF5F5F4)

        compose.setContent {
            MaterialTheme {
                val backdrop = rememberLayerBackdrop()
                val showLight = !neutralPage.value || brightPanel.value
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.fillMaxSize().layerBackdrop(backdrop)
                            .background(if (showLight) brightColor else neutralColor),
                    )
                    LiquidDock(
                        backdrop = backdrop,
                        tabs = listOf("首页", "发现", "消息", "我").map { LiquidDockTab(it, 0) },
                        selectedIndex = selected.intValue,
                        onSelect = { selected.intValue = it },
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 64.dp),
                        actionIcon = Icons.Filled.Search,
                        actionLabel = "搜索",
                        onAction = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("13", useUnmergedTree = true).assertDoesNotExist()

        fun meanBoxLuma(bitmap: Bitmap, x0: Int, x1: Int, y0: Int, y1: Int): Float {
            val clX0 = x0.coerceIn(0, bitmap.width - 1)
            val clX1 = x1.coerceIn(clX0 + 1, bitmap.width)
            val clY0 = y0.coerceIn(0, bitmap.height - 1)
            val clY1 = y1.coerceIn(clY0 + 1, bitmap.height)
            var sum = 0f
            var count = 0
            for (y in clY0 until clY1) {
                for (x in clX0 until clX1) {
                    val px = bitmap.getPixel(x, y)
                    sum += (0.2126f * android.graphics.Color.red(px) +
                        0.7152f * android.graphics.Color.green(px) +
                        0.0722f * android.graphics.Color.blue(px)) / 255f
                    count++
                }
            }
            return sum / count.coerceAtLeast(1)
        }

        fun meanBaseMidpointLuma(bitmap: Bitmap, bounds: Rect): Float = meanBoxLuma(
            bitmap,
            (bounds.left + bounds.width * 0.485f).toInt(),
            (bounds.left + bounds.width * 0.515f).toInt(),
            (bounds.center.y - bounds.height * 0.14f).toInt(),
            (bounds.center.y + bounds.height * 0.14f).toInt(),
        )

        val tabsBounds = compose.onNodeWithTag("dock-tabs").fetchSemanticsNode().boundsInWindow
        val darkShot = committedDockScreenshot()
        val darkLuma = meanBaseMidpointLuma(darkShot, tabsBounds)
        darkShot.recycle()
        assertTrue("The neutral background must stay dark (luma=$darkLuma)", darkLuma < 0.25f)

        // Drag the action while checking that its sampled background remains dark.
        compose.onNodeWithContentDescription("搜索").performTouchInput {
            down(center)
            moveBy(Offset(-20f, -10f))
        }
        compose.waitForIdle()
        val searchBounds = compose.onNodeWithContentDescription("搜索").fetchSemanticsNode().boundsInWindow
        val fabShot = committedDockScreenshot()
        val fabEdgeLuma = meanBoxLuma(
            fabShot,
            (searchBounds.left - searchBounds.width * 0.35f).toInt(),
            (searchBounds.left - 4f).toInt(),
            (searchBounds.center.y - 4f).toInt(),
            (searchBounds.center.y + 4f).toInt(),
        )
        fabShot.recycle()
        assertTrue("Dragged LiquidButton edge must preserve neutral background (luma=$fabEdgeLuma)", fabEdgeLuma < 0.30f)
        compose.onNodeWithContentDescription("搜索").performTouchInput { up() }

        // Switch the page background and then repaint it with a bright panel.
        instrumentation.runOnMainSync { neutralPage.value = false }
        compose.waitForIdle()
        val inactiveShot = committedDockScreenshot()
        val inactiveLuma = meanBaseMidpointLuma(inactiveShot, tabsBounds)
        inactiveShot.recycle()
        assertTrue("A bright page must brighten the dock base (luma=$inactiveLuma > $darkLuma)", inactiveLuma > darkLuma + 0.30f)

        instrumentation.runOnMainSync {
            neutralPage.value = true
            brightPanel.value = true
        }
        compose.waitForIdle()
        val errorShot = committedDockScreenshot()
        val errorLuma = meanBaseMidpointLuma(errorShot, tabsBounds)
        errorShot.recycle()
        assertTrue("A bright panel must brighten the dock base (luma=$errorLuma > $darkLuma)", errorLuma > darkLuma + 0.30f)

    }

    @Test fun dockRimKeepsDarkSidesAndNarrowHighlights() {
        assumeTrue("RuntimeShader 3D glass & shadow evidence requires API 33+", android.os.Build.VERSION.SDK_INT >= 33)
        val selected = mutableIntStateOf(2)
        val mode = mutableIntStateOf(5)
        val shift = mutableStateOf(0f)
        val hostInfo = AtomicReference<Pair<Rect, Float>>()
        compose.setContent {
            DockEvidenceScene(selected, mode, shift) { rect, density -> hostInfo.set(rect to density) }
        }
        compose.waitForIdle()
        compose.onNodeWithText("13", useUnmergedTree = true).assertDoesNotExist()
        compose.mainClock.autoAdvance = false
        val metrics = mutableListOf("scene,metric,value")

        fun meanLuma(bitmap: Bitmap, x0f: Float, x1f: Float, y0f: Float, y1f: Float): Float {
            val x0 = x0f.toInt().coerceIn(0, bitmap.width - 1)
            val x1 = x1f.toInt().coerceIn(x0 + 1, bitmap.width)
            val y0 = y0f.toInt().coerceIn(0, bitmap.height - 1)
            val y1 = y1f.toInt().coerceIn(y0 + 1, bitmap.height)
            var sum = 0f
            var count = 0
            for (y in y0 until y1) {
                for (x in x0 until x1) {
                    val px = bitmap.getPixel(x, y)
                    sum += (0.2126f * android.graphics.Color.red(px) +
                        0.7152f * android.graphics.Color.green(px) +
                        0.0722f * android.graphics.Color.blue(px)) / 255f
                    count++
                }
            }
            return sum / count.coerceAtLeast(1)
        }

        fun maxLuma(bitmap: Bitmap, x0f: Float, x1f: Float, y0f: Float, y1f: Float): Float {
            val x0 = x0f.toInt().coerceIn(0, bitmap.width - 1)
            val x1 = x1f.toInt().coerceIn(x0 + 1, bitmap.width)
            val y0 = y0f.toInt().coerceIn(0, bitmap.height - 1)
            val y1 = y1f.toInt().coerceIn(y0 + 1, bitmap.height)
            var peak = 0f
            for (y in y0 until y1) {
                for (x in x0 until x1) {
                    val px = bitmap.getPixel(x, y)
                    val l = (0.2126f * android.graphics.Color.red(px) +
                        0.7152f * android.graphics.Color.green(px) +
                        0.0722f * android.graphics.Color.blue(px)) / 255f
                    if (l > peak) peak = l
                }
            }
            return peak
        }

        fun saveFullStripCrop(bitmap: Bitmap, tabsBounds: Rect, name: String) {
            val padY = (tabsBounds.height * 0.46f).toInt()
            val padLeft = (tabsBounds.height * 0.38f).toInt()
            val padRight = (tabsBounds.height * 1.58f).toInt()
            val left = (tabsBounds.left.toInt() - padLeft).coerceIn(0, bitmap.width - 1)
            val top = (tabsBounds.top.toInt() - padY).coerceIn(0, bitmap.height - 1)
            val right = (tabsBounds.right.toInt() + padRight).coerceIn(left + 1, bitmap.width)
            val bottom = (tabsBounds.bottom.toInt() + padY).coerceIn(top + 1, bitmap.height)
            val crop = Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top)
            File(output, "$name.png").outputStream().use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
            crop.recycle()
        }

        try {
            advance(800)
            val (_, density) = checkNotNull(hostInfo.get()) { "Dock host bounds unavailable" }
            val tabsBounds = compose.onNodeWithTag("dock-tabs").fetchSemanticsNode().boundsInWindow
            val fabBounds = compose.onNodeWithContentDescription("搜索").fetchSemanticsNode().boundsInWindow
            val homeBounds = compose.onNodeWithText("首页", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
            val h = tabsBounds.height
            val w = tabsBounds.width
            val cy = tabsBounds.center.y

            // (a) Plump ~4.58:1 base capsule aspect, 1:1 circular action button, and ~0.186 gap ratio:
            val baseAspect = w / h
            val fabRatio = fabBounds.width / h
            val fabAspect = fabBounds.width / fabBounds.height
            val gapRatio = (fabBounds.left - tabsBounds.right) / h
            val heightDp = h / density
            metrics += "geometry,baseAspect,$baseAspect"
            metrics += "geometry,fabRatio,$fabRatio"
            metrics += "geometry,gapRatio,$gapRatio"
            metrics += "geometry,heightDp,$heightDp"
            assertEquals("Plump Dock base aspect ratio", 4.58f, baseAspect, 0.05f)
            assertEquals("Circular button diameter / H_base", 1.00f, fabRatio, 0.03f)
            assertEquals("Circular button aspect", 1.00f, fabAspect, 0.03f)
            assertEquals("Action gap / H_base", 0.186f, gapRatio, 0.03f)
            assertTrue("Plump Dock height on phone viewport ($heightDp dp)", heightDp >= 50f)

            // (b) External 3-layer floating shadow across Uniform Light (5), Colorful (6), and Dark (3)
            //     with zero interior ClipOp.Difference shadow pollution:
            val shadowScenes = listOf(
                Triple("uniform-light", 5, floatArrayOf(0.085f, 0.028f, 0.022f)),
                Triple("uniform-colorful", 6, floatArrayOf(0.030f, 0.010f, 0.008f)),
                Triple("uniform-dark", 3, floatArrayOf(0.010f, 0.003f, 0.003f)),
            )
            var idleLightLensYShadow = 0f
            for ((label, sceneMode, thresholds) in shadowScenes) {
                compose.runOnIdle { mode.intValue = sceneMode; selected.intValue = 2 }
                advance(600)
                val shot = committedDockScreenshot()
                saveFullStripCrop(shot, tabsBounds, "plump-idle-$label")

                val bgLuma = meanLuma(shot, tabsBounds.left + 0.30f * w, tabsBounds.left + 0.70f * w, tabsBounds.top - 0.92f * h, tabsBounds.top - 0.72f * h)
                val bottomNear = meanLuma(shot, tabsBounds.left + 0.25f * w, tabsBounds.left + 0.75f * w, tabsBounds.bottom + 0.018f * h, tabsBounds.bottom + 0.065f * h)
                val bottomAmbient = meanLuma(shot, tabsBounds.left + 0.25f * w, tabsBounds.left + 0.75f * w, tabsBounds.bottom + 0.12f * h, tabsBounds.bottom + 0.20f * h)
                val leftCapShadow = meanLuma(shot, tabsBounds.left - 0.13f * h, tabsBounds.left - 0.025f * h, cy - 0.08f * h, cy + 0.20f * h)
                val fabRightShadow = meanLuma(shot, fabBounds.right + 0.025f * h, fabBounds.right + 0.13f * h, fabBounds.center.y - 0.08f * h, fabBounds.center.y + 0.20f * h)
                val interiorBare = meanLuma(shot, tabsBounds.left + 0.235f * w, tabsBounds.left + 0.265f * w, cy - 0.10f * h, cy + 0.10f * h)

                val dropNear = bgLuma - bottomNear
                val dropAmbient = bgLuma - bottomAmbient
                val dropLeftCap = bgLuma - leftCapShadow
                val dropFabRight = bgLuma - fabRightShadow
                metrics += "$label,bgLuma,$bgLuma"
                metrics += "$label,dropBottomNear,$dropNear"
                metrics += "$label,dropBottomAmbient,$dropAmbient"
                metrics += "$label,dropLeftEndcap,$dropLeftCap"
                metrics += "$label,dropFabRight,$dropFabRight"
                metrics += "$label,interiorBareLuma,$interiorBare"

                assertTrue("$label bottom contact/cushion shadow too weak ($dropNear)", dropNear > thresholds[0])
                assertTrue("$label bottom ambient elevation shadow too weak ($dropAmbient)", dropAmbient > thresholds[1])
                assertTrue("$label left semicircular endcap wrap shadow too weak ($dropLeftCap)", dropLeftCap > thresholds[2])
                assertTrue("$label circular FAB right wrap shadow too weak ($dropFabRight)", dropFabRight > thresholds[2])

                if (sceneMode == 5) {
                    assertTrue("Uniform light interior frosted glass must stay clean without shadow leak ($interiorBare)", interiorBare > 0.60f)
                    assertTrue("Light ambient shadow must stay subtle ($dropAmbient)", dropAmbient < 0.036f)
                    val lensBottomY = cy + 0.597f * h
                    idleLightLensYShadow = meanLuma(shot, tabsBounds.left + 0.56f * w, tabsBounds.left + 0.69f * w, lensBottomY + 0.02f * h, lensBottomY + 0.09f * h)
                }

                // A side silhouette needs a dark edge and a quiet interior. Check both
                // signs so removing all rim shading or restoring an inner halo fails.
                // Use integer inward offsets so right-edge sampling mirrors [0, innerOff)
                // symmetrically instead of skipping the outermost pixel via `.toInt()` truncation.
                fun checkSideRim(name: String, edgeX: Float, inward: Float, centerY: Float, interior: Float) {
                    val edgePx = edgeX.roundToInt()
                    val nearOff = (0.004f * h).toInt()
                    val innerOff = (0.016f * h).toInt().coerceAtLeast(nearOff + 1)
                    val farOff = (0.085f * h).toInt().coerceAtLeast(innerOff + 1)
                    val edgeStart = if (inward > 0f) edgePx + nearOff else edgePx - innerOff
                    val edgeEnd = if (inward > 0f) edgePx + innerOff else edgePx - nearOff
                    val haloStart = if (inward > 0f) edgePx + innerOff else edgePx - farOff
                    val haloEnd = if (inward > 0f) edgePx + farOff else edgePx - innerOff
                    val edge = meanLuma(shot, edgeStart.toFloat(), edgeEnd.toFloat(), centerY - 0.015f * h, centerY + 0.015f * h)
                    val peak = maxLuma(shot, haloStart.toFloat(), haloEnd.toFloat(), centerY - 0.08f * h, centerY + 0.08f * h)
                    val edgeDrop = interior - edge
                    val sideGain = peak - interior
                    metrics += "$label,${name}EdgeDrop,$edgeDrop"
                    metrics += "$label,${name}InnerGain,$sideGain"
                    assertTrue("$label $name needs a thin dark contour ($edgeDrop)", edgeDrop > 0.02f)
                    assertTrue("$label $name interior halo is too bright ($sideGain)", sideGain < 0.055f)
                }

                val fabInterior = meanLuma(shot, fabBounds.left + 0.15f * h, fabBounds.left + 0.22f * h, fabBounds.center.y - 0.07f * h, fabBounds.center.y + 0.07f * h)
                checkSideRim("leftEndcap", tabsBounds.left, 1f, cy, interiorBare)
                checkSideRim("rightEndcap", tabsBounds.right, -1f, cy, interiorBare)
                checkSideRim("searchLeft", fabBounds.left, 1f, fabBounds.center.y, fabInterior)
                checkSideRim("searchRight", fabBounds.right, -1f, fabBounds.center.y, fabInterior)

                val railLeft = tabsBounds.left + 0.22f * w
                val railRight = tabsBounds.left + 0.28f * w
                val topPeak = maxLuma(shot, railLeft, railRight, tabsBounds.top, tabsBounds.top + 0.027f * h)
                val bottomPeak = maxLuma(shot, railLeft, railRight, tabsBounds.bottom - 0.027f * h, tabsBounds.bottom)
                val topGain = topPeak - interiorBare
                val bottomGain = bottomPeak - interiorBare
                val innerGain = maxLuma(shot, railLeft, railRight, tabsBounds.top + 0.038f * h, tabsBounds.top + 0.075f * h) - interiorBare
                metrics += "$label,topRailPeak,$topPeak"
                metrics += "$label,bottomRailPeak,$bottomPeak"
                metrics += "$label,topRailGain,$topGain"
                metrics += "$label,bottomRailGain,$bottomGain"
                metrics += "$label,innerRailGain,$innerGain"
                assertTrue("$label needs upper and lower highlights ($topGain/$bottomGain)", minOf(topGain, bottomGain) > 0.065f)
                if (sceneMode == 5) {
                    assertTrue("Light base bar crest must stay luminous ($topPeak/$bottomPeak)", minOf(topPeak, bottomPeak) > 0.80f)
                } else if (sceneMode == 6) {
                    assertTrue("Mid colorful base bar crest must stay luminous ($topPeak/$bottomPeak)", minOf(topPeak, bottomPeak) > 0.54f)
                }
                assertTrue("$label top highlight should fall off before the interior ($innerGain)", innerGain < 0.05f)

                if (sceneMode == 3 || sceneMode == 5) {
                    // Bilinear samples avoid rounding away the oblique crest's subpixel shift.
                    fun sampleGray(point: Offset): Float {
                        val x = point.x - 0.5f
                        val y = point.y - 0.5f
                        val left = x.toInt()
                        val top = y.toInt()
                        fun row(row: Int): Float {
                            val a = pixelLuma(shot, left, row)
                            val b = pixelLuma(shot, left + 1, row)
                            return a + (b - a) * (x - left)
                        }
                        val a = row(top)
                        return a + (row(top + 1) - a) * (y - top)
                    }

                    val profileStep = 0.002f
                    fun circleProfile(angle: Int): List<Float> {
                        val directions = (-3..3).map { delta ->
                            val radians = Math.toRadians((angle + delta).toDouble())
                            Offset(sin(radians).toFloat(), -cos(radians).toFloat())
                        }
                        // Profile covers -1.2% to +5.0% of the circle height, inward positive.
                        return (-6..25).map { step ->
                            val radius = fabBounds.height * (0.5f - profileStep * step)
                            directions.map { sampleGray(fabBounds.center + it * radius) }.average().toFloat()
                        }
                    }

                    if (sceneMode == 5) {
                        // Interior rim band (+0.4% to +3.0% of circle height) stays cleanly inside the outer
                        // contour so smooth angular roll-off is measured without bright background contamination.
                        val lightPeak0 = circleProfile(0).subList(8, 22).max()
                        val lightPeak30 = circleProfile(30).subList(8, 22).max()
                        val lightPeak45 = circleProfile(45).subList(8, 22).max()
                        metrics += "$label,fabLightPeak0,$lightPeak0"
                        metrics += "$label,fabLightPeak30,$lightPeak30"
                        metrics += "$label,fabLightPeak45,$lightPeak45"
                        assertTrue("Light FAB rim must roll smoothly off crown ($lightPeak0 -> $lightPeak30)", lightPeak0 - lightPeak30 > 0.04f)
                        assertTrue("Light FAB rim must continue softening toward shoulder ($lightPeak30 -> $lightPeak45)", lightPeak30 - lightPeak45 > 0.04f)
                    }

                    if (sceneMode == 3) {
                        val upperBevelGain = meanLuma(shot, railLeft, railRight, tabsBounds.top + 0.047f * h, tabsBounds.top + 0.065f * h) - interiorBare
                        val lowerBevelGain = meanLuma(shot, railLeft, railRight, tabsBounds.bottom - 0.065f * h, tabsBounds.bottom - 0.047f * h) - interiorBare
                        metrics += "$label,upperBevelGain,$upperBevelGain"
                        metrics += "$label,lowerBevelGain,$lowerBevelGain"
                        assertTrue("Upper highlight needs a visible inner bevel ($upperBevelGain)", upperBevelGain > 0.022f)
                        assertTrue("Lower highlight needs a visible inner bevel ($lowerBevelGain)", lowerBevelGain > 0.012f)
                        assertTrue("Upper arc should catch more light ($upperBevelGain/$lowerBevelGain)", upperBevelGain > lowerBevelGain)

                        val crown = circleProfile(0)
                        val crownPeak = crown.indices.maxBy { crown[it] }
                        val shoulderGains = mutableMapOf<String, Float>()
                        for ((side, angle) in listOf("left" to -60, "right" to 60)) {
                            val shoulder = circleProfile(angle)
                            val shoulderPeak = shoulder.indices.maxBy { shoulder[it] }
                            val inwardShift = (shoulderPeak - crownPeak) * profileStep
                            val shoulderGain = shoulder[shoulderPeak] - fabInterior
                            val shoulderDrop = fabInterior - shoulder.take(shoulderPeak + 1).min()
                            shoulderGains[side] = shoulderGain
                            metrics += "$label,${side}ShoulderHighlightInwardShift,$inwardShift"
                            metrics += "$label,${side}ShoulderHighlightGain,$shoulderGain"
                            metrics += "$label,${side}ShoulderContourDrop,$shoulderDrop"
                            assertTrue("$side highlight should shift inward from the crown ($inwardShift)", inwardShift >= 0.004f)
                            assertTrue("$side oblique rim needs an inner highlight ($shoulderGain)", shoulderGain > 0.027f)
                            assertTrue("$side dark contour should remain outside the highlight ($shoulderDrop)", shoulderDrop > 0.034f)

                            // Measure the entire half-height span, including a separated bright fringe.
                            val halfHeight = fabInterior + shoulderGain * 0.5f
                            val firstBright = shoulder.indexOfFirst { it >= halfHeight }
                            val lastBright = shoulder.indexOfLast { it >= halfHeight }
                            val highlightWidth = (lastBright - firstBright + 1) * profileStep
                            metrics += "$label,${side}ShoulderHighlightWidth,$highlightWidth"
                            assertTrue("$side oblique highlight is too wide ($highlightWidth of circle height)", highlightWidth <= 0.016f)
                        }
                        val lrShoulderDiff = abs((shoulderGains["left"] ?: 0f) - (shoulderGains["right"] ?: 0f))
                        metrics += "$label,lrShoulderGainDiff,$lrShoulderDiff"
                        assertTrue("L/R FAB shoulders must stay symmetric ($lrShoulderDiff)", lrShoulderDiff < 0.015f)

                        var left = shot.width
                        var right = -1
                        var top = shot.height
                        var bottom = -1
                        var inkPixels = 0
                        for (y in homeBounds.top.toInt() until homeBounds.bottom.toInt()) {
                            for (x in homeBounds.left.toInt() until homeBounds.right.toInt()) {
                                if (android.graphics.Color.red(shot.getPixel(x, y)) >= 197) {
                                    left = minOf(left, x)
                                    right = maxOf(right, x)
                                    top = minOf(top, y)
                                    bottom = maxOf(bottom, y)
                                    inkPixels++
                                }
                            }
                        }
                        assertTrue("Home label must have visible glyphs", inkPixels > 0)
                        val glyphHeight = bottom - top + 1
                        val heightRatio = glyphHeight / h
                        val inkCoverage = inkPixels.toFloat() / ((right - left + 1) * glyphHeight)
                        metrics += "$label,homeGlyphHeightRatio,$heightRatio"
                        metrics += "$label,homeGlyphInkCoverage,$inkCoverage"
                        assertTrue("Home glyphs should occupy about 21% of the bar height ($heightRatio)", heightRatio in 0.209f..0.235f)
                        assertTrue("Home strokes should appear semibold on the dark backdrop ($inkCoverage)", inkCoverage > 0.35f)
                    }
                }
                shot.recycle()
            }

            // Pixel-measured resting dark selection pill concentric end-slot margin guard (slot 0 on uniform light):
            // Ensures clean APK packaging & rendered equality of horizontal/vertical endcap inset (~0.0720 * H_base).
            compose.runOnIdle { mode.intValue = 5; selected.intValue = 0 }
            advance(600)
            val slot0IdleShot = committedDockScreenshot()
            saveFullStripCrop(slot0IdleShot, tabsBounds, "plump-idle-slot0-light")
            val restBareRef = meanLuma(slot0IdleShot, tabsBounds.left + 0.70f * w, tabsBounds.left + 0.76f * w, cy - 0.12f * h, cy + 0.12f * h)
            val restPillRef = meanLuma(slot0IdleShot, tabsBounds.left + 0.14f * h, tabsBounds.left + 0.24f * h, cy - 0.10f * h, cy + 0.10f * h)
            val restMidLuma = (restBareRef + restPillRef) * 0.5f

            fun findSubpixelDrop(count: Int, stepStart: Int, sampleAt: (Int) -> Float): Float {
                var prev = sampleAt(stepStart)
                for (d in (stepStart + 1) until count) {
                    val cur = sampleAt(d)
                    if (cur <= restMidLuma && prev > cur) {
                        val frac = ((prev - restMidLuma) / (prev - cur)).coerceIn(0f, 1f)
                        return (d - 1) + frac
                    }
                    prev = cur
                }
                error("Resting dark pill boundary crossing not found (bare=$restBareRef, pill=$restPillRef)")
            }

            val maxRestScan = (0.20f * h).toInt()
            val gapLeftPx = findSubpixelDrop(maxRestScan, (0.025f * h).toInt()) { dx ->
                meanLuma(slot0IdleShot, (tabsBounds.left.roundToInt() + dx).toFloat(), (tabsBounds.left.roundToInt() + dx + 1).toFloat(), cy - 0.08f * h, cy + 0.08f * h)
            }
            val crownX0 = tabsBounds.left + 0.62f * h
            val crownX1 = tabsBounds.left + 0.84f * h
            val gapTopPx = findSubpixelDrop(maxRestScan, (0.028f * h).toInt()) { dy ->
                meanLuma(slot0IdleShot, crownX0, crownX1, (tabsBounds.top.roundToInt() + dy).toFloat(), (tabsBounds.top.roundToInt() + dy + 1).toFloat())
            }
            val gapBotPx = findSubpixelDrop(maxRestScan, (0.028f * h).toInt()) { dy ->
                val y = tabsBounds.bottom.roundToInt() - 1 - dy
                meanLuma(slot0IdleShot, crownX0, crownX1, y.toFloat(), (y + 1).toFloat())
            }
            val gapLeftRatio = gapLeftPx / h
            val gapTopRatio = gapTopPx / h
            val gapBotRatio = gapBotPx / h
            val concentricDiff = abs(gapLeftRatio - gapTopRatio)
            metrics += "uniform-light,slot0RestGapLeftRatio,$gapLeftRatio"
            metrics += "uniform-light,slot0RestGapTopRatio,$gapTopRatio"
            metrics += "uniform-light,slot0RestGapBotRatio,$gapBotRatio"
            metrics += "uniform-light,slot0RestConcentricDiff,$concentricDiff"
            assertTrue("Slot 0 resting pill left endcap margin must match concentric target ~0.072H ($gapLeftRatio)", gapLeftRatio in 0.062f..0.082f)
            assertTrue("Slot 0 resting pill top margin must match ~0.072H ($gapTopRatio)", gapTopRatio in 0.062f..0.082f)
            assertTrue("Slot 0 resting pill bottom margin must match ~0.072H ($gapBotRatio)", gapBotRatio in 0.062f..0.082f)
            assertTrue("Slot 0 resting pill endcap & vertical margins must stay concentric ($gapLeftRatio vs $gapTopRatio)", concentricDiff < 0.012f)
            assertTrue("Slot 0 resting pill top/bottom margins must stay symmetric ($gapTopRatio vs $gapBotRatio)", abs(gapTopRatio - gapBotRatio) < 0.008f)
            slot0IdleShot.recycle()

            // Lifted droplet 2-layer shadow boost on Slot 2 (uniform light) + Slot 3 right-endcap overhang crops:
            compose.runOnIdle { mode.intValue = 5; selected.intValue = 2 }
            advance(600)
            compose.onNodeWithTag("dock-tabs").performTouchInput { down(Offset(width * 0.625f, height / 2f)) }
            advance(350)
            val pressedLightShot = committedDockScreenshot()
            saveFullStripCrop(pressedLightShot, tabsBounds, "plump-pressed-slot2-light")
            val pressedNode = compose.onNodeWithTag("dock-tabs").fetchSemanticsNode()
            val (hostRect, hostDensity) = checkNotNull(hostInfo.get()) { "Dock host bounds unavailable" }
            val lightGeometry = dockGeometry((hostRect.width / hostDensity).dp)
            val pressedP = pressedNode.config[DockLensPressProgress].coerceAtLeast(0f)
            val pressedSx = 1f + lightGeometry.baseExpansionX * pressedP
            val slotW = lightGeometry.slotWidth(4).value * hostDensity
            val insetPx = lightGeometry.listInsetH.value * hostDensity
            val unscaledLensCx = insetPx + (pressedNode.config[DockLensPosition] + 0.5f) * slotW
            val lightLensCx = tabsBounds.left + w * 0.5f + (unscaledLensCx - w * 0.5f) * pressedSx
            val lightLensHx = slotW * lightGeometry.restWidthRatio * pressedNode.config[DockLensWidthScale] * 0.5f
            val lightLensHy = lightGeometry.pillHeight.value * hostDensity * pressedNode.config[DockLensHeightScale] * 0.5f
            val lightCenter = meanLuma(pressedLightShot, lightLensCx - 0.22f * lightLensHx, lightLensCx + 0.22f * lightLensHx, cy - 0.28f * h, cy - 0.19f * h)
            val lightLeftIn = meanLuma(pressedLightShot, lightLensCx - 0.82f * lightLensHx, lightLensCx - 0.70f * lightLensHx, cy - 0.08f * h, cy + 0.08f * h)
            val lightRightIn = meanLuma(pressedLightShot, lightLensCx + 0.70f * lightLensHx, lightLensCx + 0.82f * lightLensHx, cy - 0.08f * h, cy + 0.08f * h)
            val lightBare = meanLuma(pressedLightShot, tabsBounds.left + 0.22f * w, tabsBounds.left + 0.30f * w, cy - 0.28f * h, cy - 0.19f * h)
            metrics += "uniform-light,pressedCenterLuma,$lightCenter"
            metrics += "uniform-light,pressedLeftInLuma,$lightLeftIn"
            metrics += "uniform-light,pressedRightInLuma,$lightRightIn"
            metrics += "uniform-light,pressedBareLuma,$lightBare"
            assertTrue("M3 light veil must stay close to the pressed base ($lightCenter vs $lightBare)",
                lightCenter - lightBare in -0.02f..0.055f)
            assertTrue("M3 light interior must remain symmetric ($lightLeftIn/$lightRightIn)", abs(lightLeftIn - lightRightIn) < 0.08f)
            // Pressed light bare base-bar Fresnel crest clarity (strictly inside the expanded capsule):
            val pressedSy = 1f + lightGeometry.baseExpansionY * pressedP
            val pressedBaseTop = ceil(cy - 0.5f * h * pressedSy).toInt()
            val pressedBaseBot = floor(cy + 0.5f * h * pressedSy).toInt()
            val nearField = meanLuma(pressedLightShot, tabsBounds.left + 0.22f * w, tabsBounds.left + 0.30f * w,
                cy - 0.39f * h, cy - 0.32f * h)
            val pressedRailBand = (0.027f * h).roundToInt().coerceAtLeast(3)
            val pressedTopPeak = maxLuma(pressedLightShot, tabsBounds.left + 0.22f * w, tabsBounds.left + 0.30f * w, pressedBaseTop.toFloat(), (pressedBaseTop + pressedRailBand).toFloat())
            val pressedBotPeak = maxLuma(pressedLightShot, tabsBounds.left + 0.22f * w, tabsBounds.left + 0.30f * w, (pressedBaseBot - pressedRailBand).toFloat(), pressedBaseBot.toFloat())
            metrics += "uniform-light,pressedTopRailPeak,$pressedTopPeak"
            metrics += "uniform-light,pressedBottomRailPeak,$pressedBotPeak"
            assertTrue("Pressed light top crest must stand clearly above bare glass (peak=$pressedTopPeak, bare=$lightBare)", pressedTopPeak > nearField + 0.08f)
            assertTrue("Pressed light bottom crest must stand clearly above bare glass (peak=$pressedBotPeak, bare=$lightBare)", pressedBotPeak > nearField + 0.07f)
            // 360° contour symmetry & clean upper-arc exterior (no dirty black lens shadow above center text):
            val lightContour = measureLensContour(pressedLightShot, tabsBounds, lightLensCx, cy, lightLensHx, lightLensHy, h)
            val lightTopDip = lightContour.topOverhang - lightContour.topMin
            val lightBottomDip = lightContour.bottomOverhang - lightContour.bottomMin
            val lightLrDiff = abs(lightContour.leftMin - lightContour.rightMin)
            val lightTbDiff = abs(lightContour.topMin - lightContour.bottomMin)
            val upperLeftShadowDrop = lightBare - lightContour.upperLeftExterior
            val upperRightShadowDrop = lightBare - lightContour.upperRightExterior
            val lowerLeftShadowDrop = lightBare - lightContour.lowerLeftExterior
            val lowerRightShadowDrop = lightBare - lightContour.lowerRightExterior
            metrics += "uniform-light,pressedContourLeftMin,${lightContour.leftMin}"
            metrics += "uniform-light,pressedContourRightMin,${lightContour.rightMin}"
            metrics += "uniform-light,pressedContourTopMin,${lightContour.topMin}"
            metrics += "uniform-light,pressedContourBottomMin,${lightContour.bottomMin}"
            metrics += "uniform-light,pressedContourTopDip,$lightTopDip"
            metrics += "uniform-light,pressedContourBottomDip,$lightBottomDip"
            metrics += "uniform-light,pressedUpperArcLeftShadowDrop,$upperLeftShadowDrop"
            metrics += "uniform-light,pressedUpperArcRightShadowDrop,$upperRightShadowDrop"
            metrics += "uniform-light,pressedLowerArcLeftShadowDrop,$lowerLeftShadowDrop"
            metrics += "uniform-light,pressedLowerArcRightShadowDrop,$lowerRightShadowDrop"
            assertTrue("Light lens left contour must dip below interior (leftMin=${lightContour.leftMin}, leftIn=$lightLeftIn)", lightLeftIn - lightContour.leftMin > 0.06f)
            assertTrue("Light lens right contour must dip below interior (rightMin=${lightContour.rightMin}, rightIn=$lightRightIn)", lightRightIn - lightContour.rightMin > 0.06f)
            assertTrue("Light lens L/R equator contour minima must stay symmetric (left=${lightContour.leftMin}, right=${lightContour.rightMin}, diff=$lightLrDiff)", lightLrDiff <= 0.04f)
            assertTrue("Light lens top outer contour must dip below overhang (topMin=${lightContour.topMin}, ovh=${lightContour.topOverhang}, dip=$lightTopDip)", lightTopDip > 0.04f)
            assertTrue("Light lens bottom outer contour must dip below overhang without clipping (bottomMin=${lightContour.bottomMin}, ovh=${lightContour.bottomOverhang}, dip=$lightBottomDip)", lightBottomDip > 0.04f)
            assertTrue("Light lens T/B outer contour minima must stay symmetric (top=${lightContour.topMin}, bottom=${lightContour.bottomMin}, diff=$lightTbDiff)", lightTbDiff <= 0.04f)
            assertTrue("Light lens upper-left exterior base bar must stay free of heavy shadow (drop=$upperLeftShadowDrop)", upperLeftShadowDrop < 0.025f)
            assertTrue("Light lens upper-right exterior base bar must stay free of heavy shadow (drop=$upperRightShadowDrop)", upperRightShadowDrop < 0.025f)
            assertTrue("Cast shadow should favor the lower arcs",
                minOf(lowerLeftShadowDrop - upperLeftShadowDrop, lowerRightShadowDrop - upperRightShadowDrop) > 0.02f)
            val lensBottomY = cy + 0.597f * h
            val pressedLightLensYShadow = meanLuma(pressedLightShot, tabsBounds.left + 0.56f * w, tabsBounds.left + 0.69f * w, lensBottomY + 0.02f * h, lensBottomY + 0.09f * h)
            val dropletShadowBoost = idleLightLensYShadow - pressedLightLensYShadow
            metrics += "uniform-light,dropletCastShadowBoost,$dropletShadowBoost"
            assertTrue("Lifted droplet shadow should be visible and restrained ($dropletShadowBoost)", dropletShadowBoost in 0.018f..0.065f)
            pressedLightShot.recycle()
            compose.onNodeWithTag("dock-tabs").performTouchInput { up() }
            advance(900)

            // Slot 0 & Slot 3 endcap overhang on patterned light (0) & colorful (2):
            for ((slotIdx, pressFrac, slotTag) in listOf(
                Triple(0, 0.125f, "slot0"),
                Triple(3, 0.875f, "slot3"),
            )) {
                for ((tag, sceneMode) in listOf("light" to 0, "colorful" to 2)) {
                    compose.runOnIdle { mode.intValue = sceneMode; selected.intValue = slotIdx }
                    advance(600)
                    compose.onNodeWithTag("dock-tabs").performTouchInput { down(Offset(width * pressFrac, height / 2f)) }
                    advance(350)
                    val endShot = committedDockScreenshot()
                    saveFullStripCrop(endShot, tabsBounds, "plump-$slotTag-overhang-$tag")
                    endShot.recycle()
                    compose.onNodeWithTag("dock-tabs").performTouchInput { up() }
                    advance(900)
                }
            }
        } finally {
            File(output, "plump-3d-metrics.csv").writeText(metrics.joinToString("\n"))
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun endSlotOverhangKeepsBaseEndcapSeparatedFromBubbleRim() {
        assumeTrue("RuntimeShader optical refraction requires API 33+", android.os.Build.VERSION.SDK_INT >= 33)
        val selected = mutableIntStateOf(0)
        val hostWidth = AtomicReference<Float>()
        val hostDensity = AtomicReference<Float>()
        compose.setContent {
            val backdrop = rememberLayerBackdrop()
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val density = LocalDensity.current.density
                val geometry = dockGeometry(maxWidth)
                hostWidth.set(maxWidth.value)
                hostDensity.set(density)
                Box(Modifier.fillMaxSize().layerBackdrop(backdrop).background(Color.Black))
                LiquidDock(
                    backdrop = backdrop,
                    tabs = listOf("首页", "发现", "消息", "我").mapIndexed { index, label ->
                        LiquidDockTab(label, if (index == 3) 5 else 0)
                    },
                    selectedIndex = selected.intValue,
                    onSelect = { selected.intValue = it },
                    modifier = Modifier.fillMaxWidth(),
                    actionIcon = Icons.Filled.Search,
                    actionLabel = "搜索",
                    onAction = {},
                )
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val metrics = mutableListOf("slot,bgLuma,overhangLuma,innerDockLuma,separation,overhangSpanRB")
        try {
            val tabs = compose.onNodeWithTag("dock-tabs")
            val tabsBounds = tabs.fetchSemanticsNode().boundsInWindow
            val h = tabsBounds.height
            val cy = tabsBounds.center.y
            val density = checkNotNull(hostDensity.get())
            val geometry = dockGeometry(checkNotNull(hostWidth.get()).dp)

            fun sampleStats(bitmap: Bitmap, x0f: Float, x1f: Float, y0f: Float, y1f: Float): FloatArray {
                val x0 = x0f.toInt().coerceIn(0, bitmap.width - 1)
                val x1 = x1f.toInt().coerceIn(x0 + 1, bitmap.width)
                val y0 = y0f.toInt().coerceIn(0, bitmap.height - 1)
                val y1 = y1f.toInt().coerceIn(y0 + 1, bitmap.height)
                var sumLuma = 0f
                var minRB = Float.POSITIVE_INFINITY
                var maxRB = Float.NEGATIVE_INFINITY
                var count = 0
                for (y in y0 until y1) {
                    for (x in x0 until x1) {
                        val px = bitmap.getPixel(x, y)
                        val r = android.graphics.Color.red(px) / 255f
                        val g = android.graphics.Color.green(px) / 255f
                        val b = android.graphics.Color.blue(px) / 255f
                        sumLuma += 0.2126f * r + 0.7152f * g + 0.0722f * b
                        val rb = r - b
                        if (rb < minRB) minRB = rb
                        if (rb > maxRB) maxRB = rb
                        count++
                    }
                }
                return floatArrayOf(sumLuma / count.coerceAtLeast(1), maxRB - minRB)
            }

            for ((slotIdx, pressFrac, inwardSign) in listOf(
                Triple(0, 0.125f, 1f),
                Triple(3, 0.875f, -1f),
            )) {
                compose.runOnIdle { selected.intValue = slotIdx }
                advance(600)
                tabs.performTouchInput { down(Offset(width * pressFrac, height / 2f)) }
                try {
                    advance(350)
                    val node = tabs.fetchSemanticsNode()
                    val p = node.config[DockLensPressProgress].coerceAtLeast(0f)
                    assertTrue("Expected a fully lifted lens on slot $slotIdx ($p)", p > 0.92f)
                    val sx = 1f + geometry.baseExpansionX * p
                    val insetPx = geometry.listInsetH.value * density
                    val slotW = geometry.slotWidth(4).value * density
                    val unscaledCx = insetPx + (node.config[DockLensPosition] + 0.5f) * slotW
                    val lensCx = tabsBounds.left + tabsBounds.width * 0.5f +
                        (unscaledCx - tabsBounds.width * 0.5f) * sx
                    val lensHalfW = slotW * geometry.restWidthRatio * node.config[DockLensWidthScale] * 0.5f
                    val outerEdgeX = lensCx - inwardSign * lensHalfW

                    val shot = committedDockScreenshot()
                    try {
                        val padY = (h * 0.46f).toInt()
                        val padLeft = (h * 0.38f).toInt()
                        val padRight = (h * 1.58f).toInt()
                        val cropLeft = (tabsBounds.left.toInt() - padLeft).coerceIn(0, shot.width - 1)
                        val cropTop = (tabsBounds.top.toInt() - padY).coerceIn(0, shot.height - 1)
                        val cropRight = (tabsBounds.right.toInt() + padRight).coerceIn(cropLeft + 1, shot.width)
                        val cropBottom = (tabsBounds.bottom.toInt() + padY).coerceIn(cropTop + 1, shot.height)
                        val crop = Bitmap.createBitmap(shot, cropLeft, cropTop, cropRight - cropLeft, cropBottom - cropTop)
                        File(output, "end-slot$slotIdx-overhang-black.png").outputStream().use {
                            crop.compress(Bitmap.CompressFormat.PNG, 100, it)
                        }
                        crop.recycle()

                        val bg = sampleStats(shot, tabsBounds.left + 0.35f * tabsBounds.width,
                            tabsBounds.left + 0.65f * tabsBounds.width, tabsBounds.top - 0.90f * h, tabsBounds.top - 0.65f * h)
                        val gapNear = outerEdgeX + inwardSign * 0.025f * h
                        val gapFar = outerEdgeX + inwardSign * 0.070f * h
                        val overhang = sampleStats(shot, minOf(gapNear, gapFar), maxOf(gapNear, gapFar),
                            cy - 0.11f * h, cy + 0.11f * h)
                        val dockNear = outerEdgeX + inwardSign * 0.17f * h
                        val dockFar = outerEdgeX + inwardSign * 0.25f * h
                        val innerDock = sampleStats(shot, minOf(dockNear, dockFar), maxOf(dockNear, dockFar),
                            cy - 0.11f * h, cy + 0.11f * h)
                        val separation = innerDock[0] - overhang[0]
                        metrics += "slot$slotIdx,${bg[0]},${overhang[0]},${innerDock[0]},$separation,${overhang[1]}"

                        assertTrue(
                            "Slot $slotIdx overhang gap must stay clear background instead of sticking to base (overhang=${overhang[0]}, bg=${bg[0]})",
                            overhang[0] < bg[0] + 0.048f,
                        )
                        assertTrue(
                            "Slot $slotIdx base endcap must sit cleanly inward from bubble rim (separation=$separation, overhang=${overhang[0]}, innerDock=${innerDock[0]})",
                            separation > 0.06f,
                        )
                        assertTrue(
                            "Slot $slotIdx overhang gap must remain free of lateral rainbow smear (spanRB=${overhang[1]})",
                            overhang[1] < 0.048f,
                        )
                    } finally {
                        shot.recycle()
                    }
                } finally {
                    tabs.performTouchInput { up() }
                }
                advance(900)
            }
        } finally {
            File(output, "end-slot-separation-metrics.csv").writeText(metrics.joinToString("\n"))
            compose.mainClock.autoAdvance = true
        }
    }

}

/** Dedicated activity scenario reads Dock markers strictly on main thread without TestMonotonicFrameClock races. */
class DockLiveEvidenceTest {
    @Test fun realTimeMotionOnProductionComponent() {
        requireDockEvidence()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val ui = instrumentation.uiAutomation
        val selected = mutableIntStateOf(0)
        val mode = mutableIntStateOf(3)
        val shift = mutableStateOf(0f)
        val bounds = AtomicReference<Pair<Rect, Float>>()
        val output = dockEvidenceDirectory()
        val timeline = File(output, "live-input.jsonl").bufferedWriter()
        val origin = SystemClock.uptimeMillis()
        fun log(data: String) { synchronized(timeline) { timeline.write("{\"uptimeMs\":${SystemClock.uptimeMillis()},\"elapsedMs\":${SystemClock.uptimeMillis()-origin},$data}\n"); timeline.flush() } }
        var downTime = 0L
        var x = 0f
        var y = 0f
        fun event(action: Int, px: Float, py: Float) {
            val time = SystemClock.uptimeMillis()
            if (action == MotionEvent.ACTION_DOWN) downTime = time
            x = px; y = py
            val e = MotionEvent.obtain(downTime, time, action, px, py, 0).apply { source = InputDevice.SOURCE_TOUCHSCREEN }
            check(ui.injectInputEvent(e, false))
            log("\"action\":$action,\"eventTimeMs\":$time,\"x\":$px,\"y\":$py")
            e.recycle()
        }
        fun capture(name: String) {
            val bitmap = checkNotNull(ui.takeScreenshot())
            File(output, "live-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            log("\"capture\":\"live-$name.png\"")
        }
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent { DockEvidenceScene(selected, mode, shift, movingBackground = true) { rect, density -> bounds.set(rect to density) } }
            }
            val waitStart = SystemClock.uptimeMillis()
            while (bounds.get() == null && SystemClock.uptimeMillis() - waitStart < 10000) SystemClock.sleep(20)
            val (rect, density) = checkNotNull(bounds.get())
            val geometry = dockGeometry((rect.width / density).dp)
            val bodyStart = rect.left + (rect.width - (geometry.bodyWidth + geometry.actionGap + geometry.fabSize).value * density) / 2f
            val first = bodyStart + (geometry.listInsetH + geometry.slotWidth(4) / 2).value * density
            val last = first + geometry.slotWidth(4).value * density * 3f
            val cy = rect.center.y
            instrumentation.waitForIdleSync()
            SystemClock.sleep(2000)
            val recording = ui.executeShellCommand("screenrecord --size 720x1560 --bit-rate 6000000 --time-limit 75 /sdcard/dock-live-production.mp4")
            log("\"recordRequested\":\"dock-live-production.mp4\",\"bodyStart\":$bodyStart,\"first\":$first,\"last\":$last,\"cy\":$cy,\"density\":$density")
            var mover: Thread? = null
            try {
                for (background in listOf(3, 0, 1, 2, 4)) {
                    instrumentation.runOnMainSync { mode.intValue = background; selected.intValue = 0 }
                    log("\"background\":$background")
                    SystemClock.sleep(900)
                    capture("$background-idle")
                    event(MotionEvent.ACTION_DOWN, first, cy)
                    // No screenshot IPC stalls during rise or travel: retain real intermediate frames.
                    SystemClock.sleep(350)
                    capture("$background-held-left")
                    for (step in 1..36) {
                        event(MotionEvent.ACTION_MOVE, first + (last - first) * step / 36f, cy)
                        SystemClock.sleep(30)
                        if (step == 12) {
                            SystemClock.sleep(350)
                            capture("$background-held-middle")
                            if (background == 3) {
                                val image = checkNotNull(ui.takeScreenshot())
                                val cx = (first + (last - first) / 3f).toInt()
                                val py = cy.toInt()
                                // Regression for the capsule's zero-length shoulder normal:
                                // a uniform dark scene must not acquire a black horizontal tear.
                                val pixels = (cx - (15f * density).toInt()..cx + (15f * density).toInt())
                                    .map { image.getPixel(it, py) }
                                assertTrue("Optical centre must remain finite", pixels.all { android.graphics.Color.red(it) > 12 })
                                assertTrue("Probe crosses real tab text", pixels.any { android.graphics.Color.red(it) > 200 })
                                image.recycle()
                            }
                        }
                    }
                    SystemClock.sleep(250)
                    capture("$background-held-right")
                    event(MotionEvent.ACTION_UP, last, cy)
                    SystemClock.sleep(1000)
                    instrumentation.runOnMainSync { assertEquals(3, selected.intValue) }
                    capture("$background-settled-right")
                    event(MotionEvent.ACTION_DOWN, last, cy)
                    SystemClock.sleep(300)
                    mover = thread(name = "dock-evidence-input") {
                        for (step in 1..18) {
                            event(MotionEvent.ACTION_MOVE, last + (first - last) * step / 18f, cy)
                            SystemClock.sleep(10)
                        }
                    }
                    mover?.join()
                    SystemClock.sleep(500)
                    capture("$background-stopped-held")
                    event(MotionEvent.ACTION_UP, first, cy)
                    SystemClock.sleep(1000)
                    instrumentation.runOnMainSync { assertEquals(0, selected.intValue) }
                    capture("$background-restored")
                    event(MotionEvent.ACTION_DOWN, last, cy)
                    SystemClock.sleep(40)
                    event(MotionEvent.ACTION_UP, last, cy)
                    SystemClock.sleep(80)
                    capture("$background-tap-flight")
                    SystemClock.sleep(400)
                    capture("$background-tap-return")
                    SystemClock.sleep(600)
                    instrumentation.runOnMainSync { assertEquals(3, selected.intValue) }
                    capture("$background-tap-settled")
                    event(MotionEvent.ACTION_DOWN, first, cy)
                    SystemClock.sleep(55)
                    event(MotionEvent.ACTION_MOVE, (first+last)/2, cy)
                    SystemClock.sleep(55)
                    event(MotionEvent.ACTION_CANCEL, (first+last)/2, cy)
                    SystemClock.sleep(500)
                    instrumentation.runOnMainSync { assertEquals(3, selected.intValue) }
                }
            } finally {
                mover?.join()
                event(MotionEvent.ACTION_CANCEL, x, y)
                // The fixture remains on screen until the recorder has stopped, including failure.
                ParcelFileDescriptor.AutoCloseInputStream(recording).use { it.readBytes() }
                log("\"recordCompleted\":true")
                timeline.close()
            }
        }
    }
}
