package io.github.allenyelgerhash.liquiddock.sample.feed

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.allenyelgerhash.liquiddock.sample.media.FrameCache
import io.github.allenyelgerhash.liquiddock.sample.media.Post
import io.github.allenyelgerhash.liquiddock.sample.media.rememberFrame
import io.github.allenyelgerhash.liquiddock.sample.ui.DouyinIcons
import java.time.LocalDate

internal class FeedPlayback {
    val positions = mutableMapOf<String, Long>()
    private val pausedPosts = mutableStateMapOf<String, Boolean>()

    fun isPaused(id: String): Boolean = pausedPosts[id] == true

    fun toggle(id: String) {
        if (isPaused(id)) pausedPosts.remove(id) else pausedPosts[id] = true
    }
}

@Composable
internal fun FeedPager(
    posts: List<Post>,
    pager: PagerState,
    playback: FeedPlayback,
    stagePlayer: StageVideoPlayer,
    visible: Boolean,
    videoReady: Boolean,
    cache: FrameCache,
    friends: Boolean,
    today: LocalDate,
    clearance: Dp,
) {
    VerticalPager(state = pager, key = { posts[it].id }, modifier = Modifier.fillMaxSize()) { index ->
        val post = posts[index]
        val frame by rememberFrame(cache, post.assetPath)
        val settled = pager.settledPage == index
        val active = visible && settled && !pager.isScrollInProgress
        val paused = playback.isPaused(post.id)
        val canPause = post.isVideo || post.assetPath == null
        val surface = if (canPause) {
            Modifier.clickable(
                interactionSource = null,
                indication = null,
                onClickLabel = if (paused) "继续播放" else "暂停播放",
                role = Role.Button,
                onClick = { if (active) playback.toggle(post.id) },
            )
        } else Modifier
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().then(surface), contentAlignment = Alignment.Center) {
                val image = frame?.image
                if (videoReady && settled && post.isVideo && post.assetPath != null) {
                    VideoSurface(post, post.assetPath, frame, playback, stagePlayer, play = active && !paused)
                } else if (image != null) {
                    if (post.isVideo && frame?.landscape == true) {
                        LandscapePreview(image)
                    } else {
                        Image(image, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize())
                    }
                } else {
                    SyntheticScene(post.scene)
                }
                if (paused) {
                    Icon(DouyinIcons.Play, contentDescription = "已暂停", tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(62.dp))
                }
            }
            FeedOverlay(post, friends, today, cache, active && !paused, clearance)
        }
    }
}
