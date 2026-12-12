package io.github.allenyelgerhash.liquiddock.sample.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.allenyelgerhash.liquiddock.sample.media.FrameCache
import io.github.allenyelgerhash.liquiddock.sample.media.Post
import io.github.allenyelgerhash.liquiddock.sample.media.compactCount
import io.github.allenyelgerhash.liquiddock.sample.ui.Avatar
import io.github.allenyelgerhash.liquiddock.sample.ui.DouyinIcons
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val overlayText = TextStyle(
    color = Color.White,
    shadow = Shadow(Color(0xDB18121A), Offset(0f, 2f), 5f),
)
private val warmWhite = Color(0xFFFFEDCE)

@Composable
internal fun FeedOverlay(
    post: Post,
    friends: Boolean,
    today: LocalDate,
    cache: FrameCache,
    spinning: Boolean,
    clearance: Dp,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 740.dp
        Box(Modifier.fillMaxWidth().height(136.dp).background(
            Brush.verticalGradient(listOf(Color(0xA317101B), Color.Transparent)),
        ))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(if (compact) 300.dp else 360.dp)
            .background(Brush.verticalGradient(
                0f to Color.Transparent, 0.5f to Color(0x6A1F1422), 1f to Color(0xDD160E19),
            )))

        val top = Modifier.fillMaxWidth().statusBarsPadding().height(54.dp).padding(horizontal = 16.dp)
        if (friends) {
            Row(top, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Avatar(post.author, post.assetPath.takeIf { post.isVideo }, cache,
                    Modifier.size(34.dp).border(1.dp, Color.White.copy(alpha = 0.9f), CircleShape))
                Icon(DouyinIcons.Friends, contentDescription = "好友", tint = Color.White, modifier = Modifier.size(25.dp))
            }
        } else {
            HomeChannels(top, small = maxWidth < 385.dp)
        }

        FeedCaption(
            post, friends, today, compact,
            Modifier.align(Alignment.BottomStart).fillMaxWidth().navigationBarsPadding()
                .padding(start = 16.dp, end = 82.dp, bottom = clearance),
        )
        ActionRail(
            post, cache, spinning, compact,
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding()
                .padding(end = 12.dp, bottom = clearance),
        )
    }
}

@Composable
private fun HomeChannels(modifier: Modifier, small: Boolean) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Menu, contentDescription = "频道", tint = Color.White, modifier = Modifier.size(21.dp))
        Row(
            Modifier.weight(1f).padding(horizontal = if (small) 3.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (name in listOf("直播", "团购", "同城", "关注", "商城", "推荐")) {
                val selected = name == "推荐"
                Box(Modifier.height(36.dp), contentAlignment = Alignment.Center) {
                    Text(name, style = overlayText, color = if (selected) Color.White else Color(0xFFE1D9E2),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = if (small) 12.sp else 14.sp, maxLines = 1, softWrap = false)
                    if (selected) {
                        Box(Modifier.align(Alignment.BottomCenter).width(17.dp).height(2.dp)
                            .background(warmWhite, CircleShape))
                    }
                }
            }
        }
        Icon(Icons.Filled.Search, contentDescription = "搜索", tint = Color.White, modifier = Modifier.size(23.dp))
    }
}

@Composable
private fun FeedCaption(post: Post, friends: Boolean, today: LocalDate, compact: Boolean, modifier: Modifier) {
    var expanded by rememberSaveable(post.id) { mutableStateOf(false) }
    var overflowing by remember(post.id) { mutableStateOf(false) }
    val elapsed = post.date?.let { ChronoUnit.DAYS.between(it, today).coerceAtLeast(0) }
    val byline = listOfNotNull(post.type.label, elapsed?.let { "${it}天前" }).joinToString(" · ")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (friends) {
            Text("互相关注",
                Modifier.background(warmWhite, RoundedCornerShape(5.dp)).padding(horizontal = 6.dp, vertical = 3.dp),
                color = Color(0xFF442F38), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold)
        }
        Text("@${post.author}", style = overlayText, fontWeight = FontWeight.Bold, fontSize = 17.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (friends && byline.isNotEmpty()) {
            Text(byline, style = overlayText, color = warmWhite, fontSize = 12.sp)
        }
        if (expanded) {
            Text(post.caption, Modifier.heightIn(max = if (compact) 90.dp else 144.dp).verticalScroll(rememberScrollState()),
                style = overlayText, fontSize = 14.sp, lineHeight = 20.sp)
        } else {
            Text(post.caption, style = overlayText, fontSize = 14.sp, lineHeight = 20.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, onTextLayout = { overflowing = it.hasVisualOverflow })
        }
        if (expanded || overflowing) {
            Text(if (expanded) "收起" else "展开",
                Modifier.clickable { expanded = !expanded }.padding(end = 12.dp, bottom = 3.dp),
                style = overlayText, color = warmWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ActionRail(post: Post, cache: FrameCache, spinning: Boolean, compact: Boolean, modifier: Modifier) {
    val video = post.assetPath.takeIf { post.isVideo }
    var liked by rememberSaveable(post.id) { mutableStateOf(false) }
    var saved by rememberSaveable(post.id) { mutableStateOf(false) }
    Column(modifier.width(56.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 13.dp)) {
        Box(Modifier.height(57.dp), contentAlignment = Alignment.TopCenter) {
            Avatar(post.author, video, cache, Modifier.size(45.dp).border(1.5.dp, Color.White, CircleShape))
            Box(
                Modifier.align(Alignment.BottomCenter).size(24.dp)
                    .background(Color(0xFFD9274B), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Add, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(17.dp))
            }
        }
        RailItem(Icons.Filled.Favorite, "点赞", post.counts.likes + if (liked) 1 else 0,
            if (liked) Color(0xFFFF5278) else Color.White) { liked = !liked }
        RailItem(DouyinIcons.Comment, "评论", post.counts.comments)
        RailItem(Icons.Filled.Star, "收藏", post.counts.saves + if (saved) 1 else 0,
            if (saved) Color(0xFFFFC776) else Color.White) { saved = !saved }
        RailItem(DouyinIcons.Share, "分享", post.counts.shares)
        RecordDisc(post, video, cache, spinning)
    }
}

@Composable
private fun RailItem(icon: ImageVector, label: String, count: Int, tint: Color = Color.White, onClick: (() -> Unit)? = null) {
    val action = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)
    Column(Modifier.fillMaxWidth().then(action), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(30.dp))
        Text(compactCount(count), style = overlayText, fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1)
    }
}

@Composable
private fun RecordDisc(post: Post, video: String?, cache: FrameCache, spinning: Boolean) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(spinning) {
        if (spinning) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                angle = (angle + (now - last) * 0.00000006f) % 360f
                last = now
            }
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(38.dp).graphicsLayer { rotationZ = angle }
                .background(Brush.sweepGradient(listOf(Color(0xFF201722), Color(0xFF9D768D), Color(0xFF201722))), CircleShape)
                .border(1.dp, Color(0xFFAD8AA0), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (video != null) Avatar(post.author, video, cache, Modifier.size(19.dp))
            else Icon(DouyinIcons.Disc, contentDescription = null, tint = warmWhite, modifier = Modifier.size(19.dp))
        }
        Text("拍同款", Modifier.offset(y = 1.dp), style = overlayText, color = warmWhite, fontSize = 10.sp, lineHeight = 14.sp)
    }
}
