package io.github.allenyelgerhash.liquiddock.sample

import android.graphics.Color.TRANSPARENT
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.allenyelgerhash.liquiddock.DockBottomGap
import io.github.allenyelgerhash.liquiddock.LiquidDock
import io.github.allenyelgerhash.liquiddock.LiquidDockTab
import io.github.allenyelgerhash.liquiddock.dockClear
import io.github.allenyelgerhash.liquiddock.sample.feed.FeedPager
import io.github.allenyelgerhash.liquiddock.sample.feed.FeedPlayback
import io.github.allenyelgerhash.liquiddock.sample.feed.StageVideoPlayer
import io.github.allenyelgerhash.liquiddock.sample.media.FrameCache
import io.github.allenyelgerhash.liquiddock.sample.media.Post
import io.github.allenyelgerhash.liquiddock.sample.media.loadPosts
import io.github.allenyelgerhash.liquiddock.sample.media.syntheticPosts
import io.github.allenyelgerhash.liquiddock.sample.pages.MessagesPage
import io.github.allenyelgerhash.liquiddock.sample.pages.ProfilePage
import io.github.allenyelgerhash.liquiddock.sample.ui.Paper
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(TRANSPARENT),
        )
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        setContent {
            MaterialTheme {
                RecordingStage { lightBackground ->
                    bars.isAppearanceLightStatusBars = lightBackground
                    bars.isAppearanceLightNavigationBars = lightBackground
                }
            }
        }
    }
}

private val tabs = listOf("首页", "朋友", "消息", "我").map { LiquidDockTab(it) }
private const val VideoStartDelayMillis = 140L
private const val PageWarmupDelayMillis = 900L

@Composable
private fun RecordingStage(updateSystemBars: (Boolean) -> Unit) {
    val context = LocalContext.current
    val assets = context.assets
    val cache = remember(assets) { FrameCache(assets) }
    val today = remember { LocalDate.now() }
    val fallback = remember(today) { syntheticPosts(today) }
    val library by produceState<List<Post>?>(null, assets) {
        value = withContext(Dispatchers.IO) { loadPosts(assets) }
    }
    val posts = remember(library, fallback) {
        library?.let { files -> if (files.any(Post::isVideo)) files else fallback + files }
    }
    val works = remember(library, fallback) {
        library.orEmpty().filter(Post::isVideo).ifEmpty { fallback }
    }
    val reversed = remember(posts) { posts?.asReversed() }
    val homePager = rememberPagerState { posts?.size ?: 0 }
    val friendsPager = rememberPagerState { reversed?.size ?: 0 }
    val homePlayback = remember { FeedPlayback() }
    val friendsPlayback = remember { FeedPlayback() }
    val stagePlayer = remember(context) { StageVideoPlayer(context) }
    val pageStates = rememberSaveableStateHolder()
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var preparedPages by remember { mutableIntStateOf(0) }
    val backdrop = if (Build.VERSION.SDK_INT >= 31) rememberLayerBackdrop() else null
    val lightPage = selected >= 2
    var videoReady by remember(selected) { mutableStateOf(false) }

    DisposableEffect(stagePlayer) {
        onDispose { stagePlayer.release() }
    }
    LaunchedEffect(lightPage) { updateSystemBars(lightPage) }
    LaunchedEffect(selected) {
        if (!lightPage) {
            // Tab content switches immediately. Start its decoder after the first dock frames.
            delay(VideoStartDelayMillis)
            videoReady = true
        }
    }
    LaunchedEffect(selected, posts != null) {
        if (posts != null) {
            for (index in 2..3) {
                val bit = 1 shl index
                if (index != selected && preparedPages and bit == 0) {
                    delay(PageWarmupDelayMillis)
                    preparedPages = preparedPages or bit
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val clearance = dockClear(maxWidth)
        val capture = if (backdrop == null) Modifier else Modifier.layerBackdrop(backdrop)
        Box(Modifier.fillMaxSize().then(capture).background(if (lightPage) Paper else Color.Black)) {
            val ready = posts
            if (ready != null) {
                RecordingPages(
                    pages = preparedPages or (1 shl selected),
                    selected = selected,
                ) { index ->
                    pageStates.SaveableStateProvider(index) {
                        val active = index == selected
                        val pageInsets = if (index >= 2) {
                            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        } else Modifier
                        Box(Modifier.fillMaxSize().then(pageInsets)) {
                            when (index) {
                                0 -> FeedPager(
                                    ready, homePager, homePlayback, stagePlayer, active, active && videoReady,
                                    cache, false, today, clearance,
                                )
                                1 -> FeedPager(
                                    reversed.orEmpty(), friendsPager, friendsPlayback, stagePlayer, active,
                                    active && videoReady, cache, true, today, clearance,
                                )
                                2 -> MessagesPage(library.orEmpty().ifEmpty { ready }, cache, clearance)
                                3 -> ProfilePage(works, cache, clearance)
                            }
                        }
                    }
                }
            }
            if (lightPage) {
                Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Paper))
            }
        }
        LiquidDock(
            backdrop = backdrop,
            tabs = tabs,
            selectedIndex = selected,
            onSelect = {
                preparedPages = preparedPages or (1 shl selected)
                selected = it
            },
            modifier = Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth().navigationBarsPadding().padding(bottom = DockBottomGap),
            actionIcon = Icons.Filled.Add,
            actionLabel = stringResource(R.string.capture_action),
            onAction = {},
        )
    }
}

@Composable
private fun RecordingPages(pages: Int, selected: Int, content: @Composable (Int) -> Unit) {
    val preparedTabs = remember(pages) { tabs.indices.filter { pages and (1 shl it) != 0 } }
    val currentTab = rememberUpdatedState(selected)
    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            preparedTabs.forEach { index ->
                key(index) {
                    Box(Modifier.graphicsLayer()) { content(index) }
                }
            }
        },
    ) { measurables, constraints ->
        val measured = measurables.map { it.measure(constraints) }
        // Unplaced pages keep their layout without drawing or receiving input.
        layout(constraints.maxWidth, constraints.maxHeight) {
            val index = preparedTabs.indexOf(currentTab.value)
            if (index >= 0) measured[index].place(0, 0)
        }
    }
}
