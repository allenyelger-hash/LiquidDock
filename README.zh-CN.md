<h1 align="center">LiquidDock</h1>

<p align="center">
  为 Jetpack Compose 打造的液态玻璃底部导航栏
</p>

<p align="center">
  <a href="https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/demo.mp4">
    <img src="https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/demo.webp" width="660" alt="真机录屏中，玻璃透镜跟随手指滑过四个标签，背后的视频仍在播放">
  </a>
</p>

<p align="center">
  <a href="README.md">English</a> &nbsp;·&nbsp;
  <a href="https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/demo.mp4">真机录屏</a> &nbsp;·&nbsp;
  <a href="https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/liquiddock-sample-0.1.0.apk">下载示例 APK (v0.1.0)</a> &nbsp;·&nbsp;
  <a href="#接入项目">快速接入</a>
</p>

按住当前标签，深色胶囊会鼓起，变成一枚跟手移动的玻璃透镜。慢慢划过文字，留意字形和背后的视频是怎样分别弯折的。拖到另一个标签上稍作停留，松手前就能切换页面。

**支持 Android 8.0 及以上** · Android 13 起支持完整折射 · [各版本效果](docs/COMPATIBILITY.md)

## 接入项目

以下示例基于 `main` 分支。上方的 APK 是 [v0.1.0 发布版](https://github.com/allenyelger-hash/LiquidDock/releases/tag/v0.1.0)。要使用[新的底部间距 API 和四页面示例](CHANGELOG.md#unreleased)，请用当前源码构建。

**1. 克隆仓库**

在 Android 项目的上一级目录运行以下命令。示例使用 JDK 17、Android SDK 37 和 [Kotlin 2.4.20](gradle/libs.versions.toml)。

```sh
git clone https://github.com/allenyelger-hash/LiquidDock.git
```

**2. 引入源码**

在应用项目的 `settings.gradle.kts` 顶层添加一行。

```kotlin
includeBuild("../LiquidDock")
```

**3. 添加依赖**

在应用模块的 `build.gradle.kts` 中引入 LiquidDock 和示例用到的 Compose Foundation。Gradle 会直接编译本地源码。

```kotlin
dependencies {
    implementation("io.github.allenyelgerhash:liquid-dock:0.1.0")
    implementation("androidx.compose.foundation:foundation")
}
```

<details>
<summary>也可以通过本地 Maven 仓库接入</summary>

在 LiquidDock 根目录运行 `./gradlew :liquid-dock:publishToMavenLocal`。使用这种方式时，跳过第 2 步，在应用项目的 `settings.gradle.kts` 中为 LiquidDock 添加本地仓库。第 3 步的依赖保持不变。

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        mavenLocal {
            content { includeGroup("io.github.allenyelgerhash") }
        }
    }
}
```

更新 LiquidDock 源码后，重新运行发布命令即可。

</details>

## 让列表从玻璃下方滚过

复制下方的完整示例，在 `setContent` 中调用 `PaletteScreen()`。上下滚动，观察色带经过底栏边缘时的变化。横向拖动透镜，试试从「海蓝」切到「玫瑰」。

把 `layerBackdrop` 加在要采样的列表上，再把 `LiquidDock` 放在同一个容器里，叠在列表上方。这样透镜只会采到页面内容，不会把底栏本身也录进去。

```kotlin
LiquidDock(
    backdrop = backdrop,
    tabs = tabs,
    selectedIndex = selected,
    onSelect = { selected = it },
    modifier = Modifier.align(Alignment.BottomCenter)
        .fillMaxWidth().padding(bottom = DockBottomGap),
)
```

<details>
<summary><strong>展开完整 Compose 示例</strong></summary>

```kotlin
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.allenyelgerhash.liquiddock.*

@Composable
fun PaletteScreen() {
    val tabs = remember { listOf("海蓝", "薄荷", "玫瑰", "琥珀").map { LiquidDockTab(it) } }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val hue = when (selected) {
        0 -> 215f
        1 -> 165f
        2 -> 340f
        else -> 40f
    }
    val backdrop = if (Build.VERSION.SDK_INT >= 31) rememberLayerBackdrop() else null
    val capture = if (backdrop == null) Modifier else Modifier.layerBackdrop(backdrop)

    BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().then(capture).background(Color(0xFF151825)),
            contentPadding = PaddingValues(bottom = dockClear(maxWidth, hasAction = false)),
        ) {
            items(24) { index ->
                val color = Color.hsv(hue, 0.72f, 1f - index * 0.035f)
                Spacer(Modifier.fillMaxWidth().height(88.dp).background(color))
            }
        }
        LiquidDock(
            backdrop = backdrop,
            tabs = tabs,
            selectedIndex = selected,
            onSelect = { selected = it },
            modifier = Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth().padding(bottom = DockBottomGap),
        )
    }
}
```

</details>

换成自己的页面时，让列表铺满整个容器，把 `dockClear` 留出的空间加到列表的 `contentPadding` 里。这样最后一项能滚到底栏上方，玻璃背后也始终有内容可采样。

| 想要的效果 | 接入方式 |
| --- | --- |
| 切换页面 | 由应用维护 `selectedIndex`。点击、拖到某一项停留 95 毫秒或松手时，底栏都可能通过 `onSelect` 请求切换。 |
| 标签和角标 | 推荐使用已校准的四个标签，三个和五个仍属实验布局。`LiquidDockTab("消息", badgeCount = 8)` 显示数字角标，传 0 隐藏，超过 99 显示 `99+`。 |
| 独立的圆形按钮 | 同时传入 `actionIcon` 和 `onAction`，用 `actionLabel` 提供无障碍名称。计算间距时设为 `hasAction = true`。 |
| 避免遮挡 | `dockOccupiedHeight` 包含透镜外沿和 `DockBottomGap`，`dockClear` 再多留 30 dp。系统导航栏的高度需要单独预留一次。 |
| 调整颜色与触感 | 用 `LiquidDockDefaults.colors()` 修改文字、角标和降级底色。设为 `hapticFeedbackEnabled = false` 可关闭触感反馈。 |

[查看公开 API](liquid-dock/src/main/java/io/github/allenyelgerhash/liquiddock/LiquidDock.kt) · [查看完整示例页面](sample/src/main/java/io/github/allenyelgerhash/liquiddock/sample/MainActivity.kt)

## 在手机上体验

连接设备，在 LiquidDock 根目录运行 `./gradlew :sample:installDebug`。Windows 下将 `./gradlew` 换成 `.\gradlew.bat`。打开示例应用，在「首页」和「朋友」分别滑动几页，再拖到「消息」和「我」，观察玻璃底栏切到浅色背景时的变化。

示例可离线运行，默认会生成演示画面。也可以[导入本地视频和图片](sample/CREDITS.md)，用自己的素材测试。

| Android 版本 | 提供页面背景后能看到的效果 |
| --- | --- |
| 13 及以上 · API 33+ | AGSL 着色器分别对页面和标签文字做实时折射。 |
| 12 / 12L · API 31–32 | 实时模糊、着色和高光，选中项显示为圆角胶囊。 |
| 8–11 · API 26–30 | 静态底色，保留点击和拖动交互。 |

**为什么只看到一层底色？** 先检查 `backdrop`。任何版本传入 `null` 都会使用静态底色。如果只有视频没有出现在玻璃里，可以参考[示例播放器布局](sample/src/main/res/layout/stage_video.xml)，用 `TextureView` 让视频画面参与采样。

## 实现原理

[渲染流程](docs/ARCHITECTURE.md) · [尺寸与比例](docs/GEOMETRY.md) · [手势和弹簧动画](docs/INTERACTION.md) · [光学模型](docs/OPTICS.md)

<details>
<summary>查看 Android 14 上的早期光学校准数据</summary>

![底栏边缘亮度、阴影衰减、色散与标签亮度](docs/media/optical-characterization.png)

这组受控渲染数据采集于最近一次透镜调校之前。图中可以看到边缘高光峰值的位置，以及透镜边缘红蓝通道的分离程度。

[测量方法](docs/CALIBRATION.md#controlled-render-measurements) · [原始数据](docs/evidence/optical-characterization.csv)

</details>

## 许可与致谢

采用 [Apache 2.0](LICENSE) 许可。项目基于 Kyant 的 Backdrop 和 Shapes，部分组件改编自 [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)。详见[归属声明](NOTICE)和[上游许可证](third_party/AndroidLiquidGlass-LICENSE.txt)。

真机预览使用单独集成了 LiquidDock 的 ComposeReels 录制。片中包含 *Big Buck Bunny* 片段，© 2008 Blender Foundation（[CC BY 3.0](https://creativecommons.org/licenses/by/3.0/)）。[录屏与素材署名](sample/CREDITS.md#readme-demo)
