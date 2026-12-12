package io.github.allenyelgerhash.liquiddock.sample.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.allenyelgerhash.liquiddock.sample.media.FrameCache
import io.github.allenyelgerhash.liquiddock.sample.media.Post
import io.github.allenyelgerhash.liquiddock.sample.ui.Avatar
import io.github.allenyelgerhash.liquiddock.sample.ui.DockScrollSpace
import io.github.allenyelgerhash.liquiddock.sample.ui.DouyinIcons
import io.github.allenyelgerhash.liquiddock.sample.ui.Ink
import io.github.allenyelgerhash.liquiddock.sample.ui.MutedInk
import io.github.allenyelgerhash.liquiddock.sample.ui.Paper
import io.github.allenyelgerhash.liquiddock.sample.ui.Pink
import io.github.allenyelgerhash.liquiddock.sample.ui.Plum
import io.github.allenyelgerhash.liquiddock.sample.ui.RosePaper
import io.github.allenyelgerhash.liquiddock.sample.ui.Rule
import io.github.allenyelgerhash.liquiddock.sample.ui.StatusBarSpace

private data class Contact(val name: String, val video: String?)
private data class Preview(val message: String, val time: String, val spark: Int? = null, val unread: Boolean = false)

private val previews = listOf(
    Preview("发给你一条视频，看到就想起你了。", "09:42", spark = 76, unread = true),
    Preview("照片已经整理好了。", "09:18"),
    Preview("雨停了，沿河走吧。", "昨天", spark = 12),
    Preview("带上那本画册。", "昨天", unread = true),
    Preview("收到，下次一起去。", "周一"),
    Preview("下次试试另一个机位。", "周一", spark = 34),
    Preview("我把时间发到群里了。", "上周"),
    Preview("这一段光线刚好。", "上周"),
)

@Composable
internal fun MessagesPage(posts: List<Post>, cache: FrameCache, clearance: Dp) {
    val contacts = remember(posts) {
        val byAuthor = posts.asReversed().groupBy { it.author }
        val sources = byAuthor.map { (author, items) ->
            Contact(author, items.firstOrNull { it.isVideo }?.assetPath)
        }
        if (posts.any { it.assetPath != null }) sources
        else sources + listOf("许风", "顾远", "江舟", "何安", "叶青", "宋白").map { Contact(it, null) }
    }
    LazyColumn(Modifier.fillMaxSize().background(Paper)) {
        item {
            StatusBarSpace()
            MessagesHeader()
            Notice()
        }
        item {
            StoryRow(contacts, cache)
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(47.dp).background(Pink, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(DouyinIcons.Interaction, contentDescription = null, tint = Color.White,
                        modifier = Modifier.size(25.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("互动消息", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("有人收藏了你的视频", color = MutedInk, fontSize = 13.sp)
                }
                Icon(DouyinIcons.Chevron, contentDescription = null, tint = Plum, modifier = Modifier.size(15.dp))
            }
            HorizontalDivider(color = Rule, modifier = Modifier.padding(horizontal = 17.dp))
        }
        itemsIndexed(contacts, key = { _, contact -> contact.name }) { index, contact ->
            ChatRow(contact, previews[index % previews.size], cache)
        }
        item { DockScrollSpace(clearance) }
    }
}

@Composable
private fun MessagesHeader() {
    Box(Modifier.fillMaxWidth().height(57.dp).padding(horizontal = 17.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.align(Alignment.CenterStart), horizontalArrangement = Arrangement.spacedBy(17.dp)) {
            Icon(Icons.Filled.Menu, "菜单", Modifier.size(23.dp), tint = Ink)
            Icon(DouyinIcons.Shirt, "装扮", Modifier.size(23.dp), tint = Ink)
        }
        Text("消息", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(17.dp)) {
            Icon(Icons.Filled.Search, "搜索", Modifier.size(23.dp), tint = Ink)
            Icon(DouyinIcons.AddCircle, "更多消息", Modifier.size(23.dp), tint = Ink)
        }
    }
}

@Composable
private fun Notice() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 15.dp)
            .background(Color(0xFFF0EDEF), RoundedCornerShape(9.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(5.dp).background(Plum, CircleShape))
        Text("当前无法接收朋友的消息提醒", Modifier.weight(1f), color = MutedInk, fontSize = 12.sp)
        Text("打开提醒", color = Plum, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Icon(DouyinIcons.Chevron, contentDescription = null, tint = Plum, modifier = Modifier.size(11.dp))
    }
}

@Composable
private fun StoryRow(contacts: List<Contact>, cache: FrameCache) {
    val ring = Brush.sweepGradient(listOf(Plum, Color(0xFFCF6974), Color(0xFFEBAD75), Plum))
    LazyRow(contentPadding = PaddingValues(horizontal = 15.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(contacts, key = { it.name }) { contact ->
            Column(Modifier.size(width = 63.dp, height = 79.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Avatar(contact.name, contact.video, cache,
                    Modifier.size(55.dp).border(2.dp, ring, CircleShape).padding(4.dp))
                Text(contact.name, color = Ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ChatRow(contact: Contact, preview: Preview, cache: FrameCache) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(contact.name, contact.video, cache, Modifier.size(50.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(contact.name, Modifier.weight(1f, fill = false), color = Ink, fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                preview.spark?.let {
                    Row(Modifier.background(RosePaper, CircleShape).padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(DouyinIcons.Flame, contentDescription = "火花", tint = Color(0xFF9F4728),
                            modifier = Modifier.size(12.dp))
                        Text("$it", color = Color(0xFF853F2C), fontSize = 10.sp, lineHeight = 12.sp)
                    }
                }
            }
            Text(preview.message, color = MutedInk, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(preview.time, color = MutedInk, fontSize = 11.sp)
            if (preview.unread) Box(Modifier.size(7.dp).background(Pink, CircleShape))
        }
    }
}
