package io.github.allenyelgerhash.liquiddock.sample.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

internal object DouyinIcons {
    val Comment = filled("评论",
        "M12 2.7C6.4 2.7 2 6.4 2 11.1c0 2.6 1.3 4.8 3.4 6.4l-.8 3.5 4.2-1.9c1 .3 2.1.5 3.2.5 5.6 0 10-3.8 10-8.5 0-4.7-4.4-8.4-10-8.4z" +
            "M7.4 9.8a1.3 1.3 0 1 0 0 2.6 1.3 1.3 0 1 0 0-2.6zM12 9.8a1.3 1.3 0 1 0 0 2.6 1.3 1.3 0 1 0 0-2.6zM16.6 9.8a1.3 1.3 0 1 0 0 2.6 1.3 1.3 0 1 0 0-2.6z",
        cutouts = true,
    )
    val Share = filled("分享", "M14 3l8 7-8 7v-4C8 13 4 15 2 20c0-8 4-12 12-13z")
    val Friends = outline("好友",
        "M10 11a3.4 3.4 0 1 0 0-6.8 3.4 3.4 0 1 0 0 6.8zM3 20v-1.5c0-2.2 2.1-4 4.7-4h4.6c2.6 0 4.7 1.8 4.7 4V20zM16 4.4a3.3 3.3 0 0 1 0 6.4M20.8 19.5v-1a4.4 4.4 0 0 0-2.2-3.8")
    val PersonAdd = outline("添加好友",
        "M10 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 1 0 0 7zM3 20v-1.5a4 4 0 0 1 4-4h6a4 4 0 0 1 4 4V20zM19 6v6m-3-3h6")
    val Shirt = outline("装扮", "M8.4 4 4 5.7 1.8 10.4 5 12l1.7-2v10h10.6V10l1.7 2 3.2-1.6L20 5.7 15.6 4a3.7 3.7 0 0 1-7.2 0z")
    val AddCircle = outline("更多消息", "M12 2.7a9.3 9.3 0 1 0 0 18.6 9.3 9.3 0 1 0 0-18.6zM8 12h8m-4-4v8")
    val Interaction = outline("互动消息", "M4 14l5-5 4 4 7-5", 2.8f)
    val Chevron = outline("详情", "m9 5 7 7-7 7")
    val Down = filled("展开", "M5 8h14l-7 8z")
    val Cart = outline("我的订单", "M2.5 4h3l2.2 11h11l2-8H6M9 20h.1m8 0h.1")
    val Clock = outline("观看历史", "M12 3a9 9 0 1 0 0 18 9 9 0 1 0 0-18zM12 7v5l3 2")
    val Wallet = outline("我的钱包", "M20 9V6H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v8H5a2 2 0 0 1-2-2V8M17 15h.1")
    val Creator = outline("创作者中心", "M8.5 16a6 6 0 1 1 7 0L15 18H9zM9.5 21h5")
    val Grid = outline("全部功能", "M3.5 3.5h6v6h-6zM14.5 3.5h6v6h-6zM3.5 14.5h6v6h-6zM14.5 14.5h6v6h-6z")
    val Lock = outline("私密作品", "M5 10h14v10H5zM8 10V7a4 4 0 0 1 8 0v3m-4 4v2")
    val Play = outline("播放量", "M7 4.5 20 12 7 19.5z")
    val Disc = outline("拍同款", "M14 15.5a2.5 2.5 0 1 1-2.5-2.5H14m0 2.5V5l4 2")
    val Flame = filled("火花", "M13 2c1 5 5 6 6 10 1.4 4.6-1.6 9-7 9s-8-3.8-7-8c.6-2.4 2.2-4 3.7-5.2-.2 2.2.6 3.4 1.3 3.7 1.3-2.5 2.4-5.6 3-9.5z")

    private fun outline(name: String, data: String, width: Float = 1.8f): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            addPath(PathParser().parsePathString(data).toNodes(), stroke = SolidColor(Color.Black),
                strokeLineWidth = width, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }.build()

    private fun filled(name: String, data: String, cutouts: Boolean = false): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            addPath(PathParser().parsePathString(data).toNodes(), fill = SolidColor(Color.Black),
                pathFillType = if (cutouts) androidx.compose.ui.graphics.PathFillType.EvenOdd
                else androidx.compose.ui.graphics.PathFillType.NonZero)
        }.build()
}
