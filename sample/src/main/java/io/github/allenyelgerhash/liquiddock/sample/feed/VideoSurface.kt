package io.github.allenyelgerhash.liquiddock.sample.feed

import android.content.Context
import android.net.Uri
import android.os.Build
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import io.github.allenyelgerhash.liquiddock.sample.R
import io.github.allenyelgerhash.liquiddock.sample.media.MediaFrame
import io.github.allenyelgerhash.liquiddock.sample.media.Post

internal class StageVideoPlayer(context: Context) {
    private data class Target(val feed: FeedPlayback, val id: String)

    private val engine = lazy {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .build()
        }
    }
    val player: ExoPlayer get() = engine.value
    private var target: Target? = null

    fun load(feed: FeedPlayback, id: String, path: String) {
        val next = Target(feed, id)
        if (target != next) {
            player.pause()
            savePosition()
            val uri = Uri.Builder().scheme("asset").path("/$path").build()
            player.setMediaItem(MediaItem.fromUri(uri), feed.positions[id] ?: 0L)
            target = next
        }
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
    }

    fun pause(feed: FeedPlayback, id: String) {
        if (target == Target(feed, id)) {
            player.pause()
            savePosition()
        }
    }

    fun release() {
        if (engine.isInitialized()) player.release()
    }

    private fun savePosition() {
        val loaded = target ?: return
        if (player.playerError == null) loaded.feed.positions[loaded.id] = player.currentPosition
    }
}

@OptIn(UnstableApi::class)
@Composable
internal fun VideoSurface(
    post: Post,
    assetPath: String,
    frame: MediaFrame?,
    playback: FeedPlayback,
    stagePlayer: StageVideoPlayer,
    play: Boolean,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var firstFrame by remember(assetPath) { mutableStateOf(false) }
    var landscapeVideo by remember(assetPath) { mutableStateOf<Boolean?>(null) }
    var attachedPlayer by remember(assetPath) { mutableStateOf<ExoPlayer?>(null) }
    val landscape = landscapeVideo ?: frame?.landscape ?: false

    DisposableEffect(stagePlayer, playback, post.id) {
        val player = stagePlayer.player
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrame = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    landscapeVideo = videoSize.width * videoSize.pixelWidthHeightRatio > videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                firstFrame = false
            }
        }
        player.addListener(listener)
        stagePlayer.load(playback, post.id, assetPath)
        attachedPlayer = player
        onDispose {
            stagePlayer.pause(playback, post.id)
            player.removeListener(listener)
        }
    }
    DisposableEffect(stagePlayer, lifecycle, play) {
        val player = stagePlayer.player
        fun updatePlayback() {
            player.playWhenReady = play && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        val observer = LifecycleEventObserver { _, _ -> updatePlayback() }
        lifecycle.addObserver(observer)
        updatePlayback()
        onDispose { lifecycle.removeObserver(observer) }
    }

    Box(Modifier.fillMaxSize()) {
        val image = frame?.image
        if (landscape && image != null) {
            LandscapePreview(image, showStill = !firstFrame)
        } else if (!firstFrame && image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
        } else if (!firstFrame || landscape) {
            SyntheticScene(post.scene)
        }
        AndroidView(
            factory = {
                (LayoutInflater.from(it).inflate(R.layout.stage_video, FrameLayout(it), false) as PlayerView).apply {
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                }
            },
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (firstFrame) 1f else 0f },
            onReset = null,
            update = {
                it.resizeMode = if (landscape) AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                else AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                if (it.player !== attachedPlayer) it.player = attachedPlayer
            },
            onRelease = { it.player = null },
        )
    }
}

@Composable
internal fun LandscapePreview(frame: ImageBitmap, showStill: Boolean = true) {
    val blurred = if (Build.VERSION.SDK_INT >= 31) Modifier.blur(32.dp) else Modifier
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(frame, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().then(blurred))
        val shading = if (Build.VERSION.SDK_INT >= 31) 0.35f else 0.68f
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = shading)))
        if (showStill) {
            Image(frame, contentDescription = null, contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth())
        }
    }
}
