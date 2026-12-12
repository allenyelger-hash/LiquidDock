package io.github.allenyelgerhash.liquiddock.sample.media

import android.content.res.AssetManager
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlin.random.Random

private val mediaExtensions = setOf("mp4", "jpg", "jpeg", "png", "webp")
private val filenamePattern = Regex("""^(\d{4}-\d{2}-\d{2}) [\d.]+-(视频|图集|实况)-([^-]+)-(.+)$""")
private val topicPattern = Regex("""#\S+""")

internal enum class PostType(val label: String?) {
    Video(null), Album("图文"), Live("实况"),
}

internal data class Post(
    val id: String,
    val assetPath: String?,
    val date: LocalDate?,
    val type: PostType,
    val author: String,
    val caption: String,
    val scene: Int,
) {
    val isVideo = assetPath?.endsWith(".mp4", ignoreCase = true) == true
    val topics = topicPattern.findAll(caption).map { it.value }.toList()
    val counts = Random(id.hashCode()).run {
        PostCounts(
            likes = nextInt(1_000, 180_000),
            comments = nextInt(28, 12_000),
            saves = nextInt(90, 32_000),
            shares = nextInt(12, 48_000),
            views = nextInt(140, 150_000),
        )
    }
}

internal data class PostCounts(
    val likes: Int,
    val comments: Int,
    val saves: Int,
    val shares: Int,
    val views: Int,
)

internal fun compactCount(value: Int): String =
    if (value < 10_000) value.toString() else String.format(Locale.ROOT, "%.1f万", value / 10_000.0)

internal fun loadPosts(assets: AssetManager): List<Post> =
    assets.list("media").orEmpty().asSequence()
        .filter { it.substringAfterLast('.', "").lowercase(Locale.ROOT) in mediaExtensions }
        .sorted()
        .mapIndexed(::parsePost)
        .toList()

private fun parsePost(index: Int, filename: String): Post {
    val match = filenamePattern.matchEntire(filename.substringBeforeLast('.'))
    val date = match?.groupValues?.get(1)?.let {
        try {
            LocalDate.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }
    val type = when (match?.groupValues?.get(2)) {
        "图集" -> PostType.Album
        "实况" -> PostType.Live
        else -> PostType.Video
    }
    return Post(
        id = filename,
        assetPath = "media/$filename",
        date = date,
        type = type,
        author = match?.groupValues?.get(3) ?: "抖音用户",
        caption = match?.groupValues?.get(4) ?: filename,
        scene = index % 3,
    )
}

internal fun syntheticPosts(today: LocalDate): List<Post> = listOf(
    Post("blue", null, today, PostType.Video, "林晴",
        "雨停的时候，河面把天光留了一会儿。\n沿着堤岸慢慢走，等窗里的灯一盏一盏亮起来。 #下班散步", 0),
    Post("dusk", null, today.minusDays(2), PostType.Album, "周也",
        "又在傍晚绕了远路。把路上看见的橘色，都存到这一页。 #城市日落", 1),
    Post("glow", null, today.minusDays(4), PostType.Live, "陈默",
        "车窗外的云刚好经过，拍完才发现忘记开声音。 #今天的天空", 2),
)
