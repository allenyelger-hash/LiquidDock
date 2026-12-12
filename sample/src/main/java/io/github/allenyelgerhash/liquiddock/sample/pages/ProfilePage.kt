package io.github.allenyelgerhash.liquiddock.sample.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.allenyelgerhash.liquiddock.sample.feed.SyntheticScene
import io.github.allenyelgerhash.liquiddock.sample.media.FrameCache
import io.github.allenyelgerhash.liquiddock.sample.media.Post
import io.github.allenyelgerhash.liquiddock.sample.media.compactCount
import io.github.allenyelgerhash.liquiddock.sample.media.rememberFrame
import io.github.allenyelgerhash.liquiddock.sample.ui.Avatar
import io.github.allenyelgerhash.liquiddock.sample.ui.DockScrollSpace
import io.github.allenyelgerhash.liquiddock.sample.ui.DouyinIcons
import io.github.allenyelgerhash.liquiddock.sample.ui.Ink
import io.github.allenyelgerhash.liquiddock.sample.ui.MutedInk
import io.github.allenyelgerhash.liquiddock.sample.ui.Paper
import io.github.allenyelgerhash.liquiddock.sample.ui.Plum
import io.github.allenyelgerhash.liquiddock.sample.ui.RosePaper
import io.github.allenyelgerhash.liquiddock.sample.ui.Rule
import io.github.allenyelgerhash.liquiddock.sample.ui.StatusBarSpace

private const val ProfileName = "晚风留声"
private val profileFacts = listOf("1298" to "获赞", "47" to "互关", "71" to "关注", "91" to "粉丝")
private val tools = listOf(
    "我的订单" to DouyinIcons.Cart,
    "观看历史" to DouyinIcons.Clock,
    "我的钱包" to DouyinIcons.Wallet,
    "创作者中心" to DouyinIcons.Creator,
    "全部功能" to DouyinIcons.Grid,
)

@Composable
internal fun ProfilePage(posts: List<Post>, cache: FrameCache, clearance: Dp) {
    val works = remember(posts) { posts.asReversed() }
    val cover = works.firstOrNull { it.isVideo }?.assetPath
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().background(Paper),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                StatusBarSpace()
                Box(Modifier.fillMaxWidth()) {
                    ProfileCover(cover, cache)
                    ProfileDetails(Modifier.fillMaxWidth().padding(top = 210.dp))
                }
            }
        }
        items(works, key = { it.id }) { post -> WorkTile(post, cache) }
        item(span = { GridItemSpan(maxLineSpan) }) { DockScrollSpace(clearance) }
    }
}

@Composable
private fun ProfileCover(cover: String?, cache: FrameCache) {
    val frame by rememberFrame(cache, cover)
    Box(Modifier.fillMaxWidth().height(230.dp)) {
        val image = frame?.image
        if (image == null) SyntheticScene(2)
        else Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color(0x99191423), 0.38f to Color(0x36191423), 1f to Color(0xEC191423),
        )))

        Row(
            Modifier.fillMaxWidth().padding(start = 13.dp, end = 13.dp, top = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverPill(DouyinIcons.PersonAdd, "添加好友")
            Box(Modifier.weight(1f))
            CoverPill(DouyinIcons.Friends, "新访客 99+")
            CoverPill(Icons.Filled.Search, "搜索", iconOnly = true)
            CoverPill(Icons.Filled.Menu, "菜单", iconOnly = true)
        }

        Row(
            Modifier.align(Alignment.BottomStart).padding(start = 18.dp, end = 18.dp, bottom = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(15.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(80.dp)) {
                Avatar(ProfileName, cover, cache, Modifier.fillMaxSize().border(2.dp, Color.White, CircleShape))
                Box(
                    Modifier.align(Alignment.BottomEnd).size(24.dp).background(Color(0xFF198C63), CircleShape)
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(ProfileName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                Text("抖音号 · wanfeng1211", color = Color(0xFFF5E9EC), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun CoverPill(icon: ImageVector, label: String, iconOnly: Boolean = false) {
    Row(
        Modifier.height(34.dp).background(Color(0xD0392D40), CircleShape)
            .padding(horizontal = if (iconOnly) 8.dp else 9.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label.takeIf { iconOnly }, tint = Color.White, modifier = Modifier.size(16.dp))
        if (!iconOnly) Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun ProfileDetails(modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(Color.White)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 14.dp, top = 18.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for ((number, title) in profileFacts) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(number, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(title, color = MutedInk, fontSize = 11.sp)
                }
            }
            Text("编辑主页", Modifier.padding(start = 8.dp).background(RosePaper, RoundedCornerShape(9.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp), color = Plum, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Column(Modifier.padding(horizontal = 17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("收集散步时看见的光。", color = Ink, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (tag in listOf("随手拍", "城市散步")) {
                    Text(tag, Modifier.background(Paper, RoundedCornerShape(5.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp), color = MutedInk, fontSize = 11.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 9.dp, end = 9.dp, top = 17.dp, bottom = 15.dp)) {
            for ((name, icon) in tools) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, contentDescription = null, tint = Plum, modifier = Modifier.size(22.dp))
                    Text(name, color = Ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        HorizontalDivider(color = Rule, modifier = Modifier.padding(horizontal = 15.dp))
        WorkTabs()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(28.dp).background(RosePaper, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                Icon(DouyinIcons.Lock, contentDescription = null, tint = Plum, modifier = Modifier.size(16.dp))
            }
            Text("私密作品", Modifier.weight(1f), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Icon(DouyinIcons.Chevron, contentDescription = null, tint = MutedInk, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun WorkTabs() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        for (name in listOf("作品", "日常", "收藏", "喜欢", "足迹")) {
            val selected = name == "作品"
            Box(Modifier.weight(1f).height(43.dp), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, color = if (selected) Ink else MutedInk, fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                    if (selected) Icon(DouyinIcons.Down, contentDescription = null, tint = Ink, modifier = Modifier.size(13.dp))
                }
                if (selected) {
                    Box(Modifier.align(Alignment.BottomCenter).height(2.dp).width(28.dp).background(Plum, CircleShape))
                }
            }
        }
    }
    HorizontalDivider(color = Rule, modifier = Modifier.padding(horizontal = 15.dp))
}

@Composable
private fun WorkTile(post: Post, cache: FrameCache) {
    val frame by rememberFrame(cache, post.assetPath)
    Box(Modifier.fillMaxWidth().aspectRatio(0.72f)) {
        val image = frame?.image
        if (image == null) SyntheticScene(post.scene)
        else Image(image, contentDescription = post.author, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(44.dp)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xBE18121A)))))
        Row(Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(DouyinIcons.Play, contentDescription = "播放量", tint = Color.White, modifier = Modifier.size(14.dp))
            Text(compactCount(post.counts.views), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
