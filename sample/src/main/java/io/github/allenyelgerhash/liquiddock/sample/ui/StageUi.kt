package io.github.allenyelgerhash.liquiddock.sample.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.allenyelgerhash.liquiddock.sample.media.FrameCache
import io.github.allenyelgerhash.liquiddock.sample.media.rememberFrame

internal val Paper = Color(0xFFF9F7F5)
internal val Ink = Color(0xFF26212A)
internal val MutedInk = Color(0xFF695E6C)
internal val Rule = Color(0xFFECE6E8)
internal val Plum = Color(0xFF754969)
internal val Pink = Color(0xFFDC3B65)
internal val RosePaper = Color(0xFFF2E7ED)

private val avatarColors = listOf(
    Color(0xFF71445B), Color(0xFF405E71), Color(0xFF486757),
    Color(0xFF795738), Color(0xFF4B4D7D), Color(0xFF845044),
)

@Composable
internal fun Avatar(name: String, video: String?, cache: FrameCache, modifier: Modifier = Modifier) {
    val frame by rememberFrame(cache, video)
    val avatarColor = avatarColors[Math.floorMod(name.hashCode(), avatarColors.size)]
    Box(modifier.clip(CircleShape).background(avatarColor), contentAlignment = Alignment.Center) {
        val image = frame?.avatar ?: frame?.image
        if (image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
        } else {
            Text(name.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

@Composable
internal fun StatusBarSpace() {
    Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
}

@Composable
internal fun DockScrollSpace(clearance: Dp) {
    Spacer(Modifier.navigationBarsPadding().height(clearance))
}
