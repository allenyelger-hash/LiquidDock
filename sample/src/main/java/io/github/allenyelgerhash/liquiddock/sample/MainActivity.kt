package io.github.allenyelgerhash.liquiddock.sample

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.allenyelgerhash.liquiddock.LiquidDock
import io.github.allenyelgerhash.liquiddock.LiquidDockDefaults
import io.github.allenyelgerhash.liquiddock.LiquidDockTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent { MaterialTheme { RecordingStage() } }
    }
}

private val tabNames = listOf("首页", "发现", "消息", "我").map { LiquidDockTab(it) }

@Composable
private fun RecordingStage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val files by produceState(emptyList<String>(), context) {
        value = withContext(Dispatchers.IO) {
            context.assets.list("media").orEmpty().filter {
                it.substringAfterLast('.').lowercase() in setOf("mp4", "jpg", "jpeg", "png", "webp")
            }.sorted()
        }
    }
    val pager = rememberPagerState { scenes.size + files.size }
    val backdrop = if (Build.VERSION.SDK_INT >= 31) rememberLayerBackdrop() else null

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val dockBottomClearance = LiquidDockDefaults.contentClearance(maxWidth)
        Box(
            if (backdrop == null) Modifier.fillMaxSize()
            else Modifier.fillMaxSize().layerBackdrop(backdrop),
        ) {
            when (selected) {
                1 -> Discovery(files, dockBottomClearance) { page ->
                    selected = 0
                    scope.launch { pager.scrollToPage(page) }
                }
                2 -> Messages(dockBottomClearance)
                3 -> StageDetails()
                else -> VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                    val scene = scenes[page % scenes.size]
                    SyntheticScene(scene)
                    val asset = files.getOrNull(page - scenes.size)
                    if (asset != null) {
                        if (asset.endsWith(".mp4", ignoreCase = true)) {
                            Clip(asset, active = page == pager.settledPage)
                        } else {
                            Still(asset)
                        }
                    }
                }
            }
        }
        LiquidDock(
            backdrop = backdrop,
            tabs = tabNames,
            selectedIndex = selected,
            onSelect = { selected = it },
            modifier = Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp),
            actionIcon = Icons.Filled.Add,
            actionLabel = stringResource(R.string.next_scene),
            onAction = {
                selected = 0
                scope.launch { pager.animateScrollToPage((pager.currentPage + 1) % pager.pageCount) }
            },
        )
    }
}

private data class Scene(val top: Color, val ground: Color, val bands: List<Color>)

private val scenes = listOf(
    Scene(Color(0xFF101F32), Color(0xFF101113), listOf(Color(0xFF284750), Color(0xFF20313D), Color(0xFF333445))),
    Scene(Color(0xFF284A59), Color(0xFF142032), listOf(Color(0xFFCB7B52), Color(0xFF9E4865), Color(0xFF4F7694))),
    Scene(Color(0xFF201D33), Color(0xFF191120), listOf(Color(0xFF575398), Color(0xFF784A7C), Color(0xFFAA6D62))),
)

@Composable
private fun SyntheticScene(scene: Scene) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(scene.top, scene.ground)))
        scene.bands.forEachIndexed { index, color ->
            val edge = size.height * (0.60f + index * 0.11f)
            val wave = Path().apply {
                moveTo(0f, edge)
                cubicTo(size.width * 0.32f, edge - size.height * 0.19f,
                    size.width * 0.78f, edge + size.height * 0.19f, size.width, edge - size.height * 0.04f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(wave, Brush.linearGradient(
                listOf(color, scene.ground), Offset(size.width * 0.25f, edge), Offset(size.width, size.height),
            ))
        }
    }
}

@Composable
private fun Still(asset: String) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, asset) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("media/$asset").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    bitmap?.let {
        Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun Clip(asset: String, active: Boolean) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var previewReady by remember(asset) { mutableStateOf(false) }
    val player = remember(context, asset) {
        val uri = Uri.Builder().scheme("asset").path("/media/$asset").build()
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            setMediaItem(MediaItem.fromUri(uri))
        }
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                previewReady = true
            }

            override fun onPlayerError(error: PlaybackException) {
                previewReady = false
            }
        }
        player.addListener(listener)
        player.prepare()
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    DisposableEffect(player, lifecycle, active) {
        fun updatePlayback() {
            player.playWhenReady = active && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        val observer = LifecycleEventObserver { _, _ -> updatePlayback() }
        lifecycle.addObserver(observer)
        updatePlayback()
        onDispose { lifecycle.removeObserver(observer) }
    }
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                LayoutInflater.from(it).inflate(R.layout.stage_video, null) as PlayerView
            },
            modifier = Modifier.fillMaxSize(),
            onReset = null,
            update = { it.player = player },
            onRelease = { it.player = null },
        )
        if (!previewReady) SyntheticScene(scenes[0])
    }
}

@Composable
private fun Discovery(assets: List<String>, bottomClearance: androidx.compose.ui.unit.Dp, onOpen: (Int) -> Unit) {
    val labels = listOf("深蓝", "暮色", "余晖") + assets.map { it.substringBeforeLast('.') }
    LazyColumn(
        Modifier.fillMaxSize().background(Color(0xFF233331)).windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 32.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("发现", color = Color.White, style = MaterialTheme.typography.headlineLarge)
        }
        items(labels.size) { index ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(index) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.width(92.dp).height(56.dp)) {
                    SyntheticScene(scenes[index % scenes.size])
                }
                Text(labels[index], color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private data class Message(val name: String, val text: String, val time: String, val swatch: Color)

private val messages = listOf(
    Message("林晴", "晚点在工作室见。", "09:42", Color(0xFFDEC5A2)),
    Message("周也", "照片已经整理好了。", "09:18", Color(0xFFC1D0C3)),
    Message("陈默", "雨停了，沿河走吧。", "昨天", Color(0xFFA8BEC6)),
    Message("许风", "带上那本画册。", "昨天", Color(0xFFD2BEC8)),
    Message("顾远", "收到，谢谢。", "周一", Color(0xFFC2C7DF)),
    Message("江舟", "下次试试另一个机位。", "周一", Color(0xFFE1C5B5)),
    Message("何安", "我把时间发到群里了。", "上周", Color(0xFFBBCBD8)),
    Message("叶青", "这一段光线刚好。", "上周", Color(0xFFCAD3AC)),
)

@Composable
private fun Messages(bottomClearance: androidx.compose.ui.unit.Dp) {
    val paper = Color(0xFFF3F0E7)
    val ink = Color(0xFF232A29)
    LazyColumn(
        Modifier.fillMaxSize().background(paper).windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(
            start = 24.dp, end = 24.dp, top = 32.dp, bottom = bottomClearance,
        ),
    ) {
        item {
            Text("消息", Modifier.padding(bottom = 20.dp), color = ink, style = MaterialTheme.typography.headlineLarge)
        }
        items(messages.size) { index ->
            val message = messages[index]
            Row(
                Modifier.fillMaxWidth().padding(vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(40.dp).background(message.swatch, CircleShape), contentAlignment = Alignment.Center) {
                    Text(message.name.take(1), color = ink)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(message.name, color = ink, fontWeight = FontWeight.SemiBold)
                    Text(message.text, color = Color(0xFF535D59), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(message.time, color = Color(0xFF535D59), style = MaterialTheme.typography.labelMedium)
            }
            HorizontalDivider(color = Color(0xFFDCDACF))
        }
    }
}

@Composable
private fun StageDetails() {
    Box(Modifier.fillMaxSize()) {
        SyntheticScene(scenes[2])
        Column(
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("LiquidDock", color = Color.White, style = MaterialTheme.typography.headlineLarge)
            Text("按住底栏标签，横向拖动查看折射。", color = Color(0xFFEBE5FA))
        }
    }
}
