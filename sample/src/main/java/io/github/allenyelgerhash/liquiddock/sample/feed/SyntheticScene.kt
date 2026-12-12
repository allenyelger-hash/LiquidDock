package io.github.allenyelgerhash.liquiddock.sample.feed

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

private data class Scene(val top: Color, val ground: Color, val bands: List<Color>)

private val scenes = listOf(
    Scene(Color(0xFF101F32), Color(0xFF101113), listOf(Color(0xFF284750), Color(0xFF20313D), Color(0xFF333445))),
    Scene(Color(0xFF284A59), Color(0xFF142032), listOf(Color(0xFFCB7B52), Color(0xFF9E4865), Color(0xFF4F7694))),
    Scene(Color(0xFF201D33), Color(0xFF191120), listOf(Color(0xFF575398), Color(0xFF784A7C), Color(0xFFAA6D62))),
)

@Composable
internal fun SyntheticScene(index: Int) {
    val scene = scenes[index]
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
