# LiquidDock

[![Android CI](https://github.com/allenyelger-hash/LiquidDock/actions/workflows/ci.yml/badge.svg)](https://github.com/allenyelger-hash/LiquidDock/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![API](https://img.shields.io/badge/API-26%2B-brightgreen.svg)](docs/COMPATIBILITY.md)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg)](https://developer.android.com/compose)

[English](README.md) · [Releases 与示例 APK](https://github.com/allenyelger-hash/LiquidDock/releases)

LiquidDock 是一个 Jetpack Compose 底部导航栏。凸起的玻璃透镜会跟随手指拖动，借助 AGSL `RuntimeShader` 分别对页面内容和标签文字产生折射，松手后收拢成亮度自适应的深色选中胶囊。四个文字标签经过比例校准，支持数字角标、触感反馈和独立的圆形操作按钮。

## 真机演示

[![LiquidDock 真机动态预览](https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/demo.webp)](https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/demo.mp4)

演示将 LiquidDock 集成到本地 ComposeReels 示例中，用 Android 真机在 60 Hz 模式下录制（点击预览可观看完整 MP4）。画面展示了视频播放、发现页、浅色消息列表和个人主页，以及底栏的切换与拖动。如果想免编译直接在手机上体验，可前往 [Releases](https://github.com/allenyelger-hash/LiquidDock/releases/tag/v0.1.0) 下载预构建的 `liquiddock-sample-0.1.0.apk`。[影片片段署名和示例改编说明](sample/CREDITS.md)

## 光学实测

![四幅测量图，依次展示底座纵向亮度剖面、阴影衰减、透镜色散和文字亮度时序](docs/media/optical-characterization.png)

受控 Android 渲染中，亮底、彩底和暗底的底座上下缘均能测出高光峰值。持按时，透镜肩部的红蓝通道差范围比中心更宽。选中标签最亮 12 个像素的平均亮度在 37 个采样时刻均为 1.000。[测量方法及采样数据](docs/CALIBRATION.md#controlled-render-measurements)

## 接入 Compose 项目

本项目使用 JDK 17 和 Android SDK 37 构建。

### 方式一：发布到本地 Maven

```bash
./gradlew :liquid-dock:publishToMavenLocal
```

在你的项目 `settings.gradle.kts` 中加入 `mavenLocal()`，并在模块 `build.gradle.kts` 中添加依赖：

```kotlin
dependencies {
    implementation("io.github.allenyelgerhash:liquid-dock:0.1.0")
}
```

### 方式二：Gradle 组合构建

将 LiquidDock 仓库克隆到你的项目旁边，在 `settings.gradle.kts` 中添加：

```kotlin
includeBuild("../LiquidDock") {
    dependencySubstitution {
        substitute(module("io.github.allenyelgerhash:liquid-dock"))
            .using(project(":liquid-dock"))
    }
}
```

## 最小用法

```kotlin
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.allenyelgerhash.liquiddock.DockBottomGap
import io.github.allenyelgerhash.liquiddock.LiquidDock
import io.github.allenyelgerhash.liquiddock.LiquidDockTab
import io.github.allenyelgerhash.liquiddock.dockClear

@Composable
fun DockScreen() {
    val tabs = listOf("首页", "发现", "消息", "我").map { LiquidDockTab(it) }
    var selected by remember { mutableIntStateOf(0) }
    val backdrop = if (Build.VERSION.SDK_INT >= 31) rememberLayerBackdrop() else null

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val bottomClearance = dockClear(maxWidth, hasAction = false)
        val capture = if (backdrop == null) Modifier else Modifier.layerBackdrop(backdrop)
        Box(
            Modifier
                .fillMaxSize()
                .then(capture)
                .padding(PaddingValues(bottom = bottomClearance)),
            contentAlignment = Alignment.Center,
        ) {
            Text(tabs[selected].label)
        }
        LiquidDock(
            backdrop = backdrop,
            tabs = tabs,
            selectedIndex = selected,
            onSelect = { selected = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = DockBottomGap),
        )
    }
}
```

给底栏后方的页面内容加上 `layerBackdrop`，让玻璃材质能采样页面；`backdrop` 传入 `null` 时使用静态底色。`badgeCount > 0` 时显示数字角标（超过 99 显示 `99+`）。同时传入 `actionIcon` 和 `onAction` 可显示圆形按钮，并用 `actionLabel` 为按钮提供无障碍名称。可通过 `LiquidDockDefaults.colors()` 自定义前景、角标和降级底色。三槽和五槽为实验布局，比例尚未校准。

底栏与系统导航栏之间建议留出 `DockBottomGap`。`dockOccupiedHeight(stripWidth, hasAction)` 包含这段间距和透镜外沿，`dockClear(stripWidth, hasAction)` 额外预留 30 dp 给滚动内容。没有圆形按钮时传入 `hasAction = false`，以适配窄屏。

## 兼容性

| Android | 材质效果 |
| --- | --- |
| API 33 及以上 | 实时底座与透镜效果，标签文字独立折射 |
| API 31–32 | 实时模糊、中性色调与高光，选中胶囊由绘制实现 |
| API 26–30 | 静态深色底色，保留相同的选中反馈和手势交互 |

连接设备后运行 `./gradlew :sample:installDebug`，然后打开示例应用。录屏舞台包含「首页 / 朋友 / 消息 / 我」四页，支持双视频流竖滑、消息和作品格滚动，也可导入本地短片和图片。[示例素材说明](sample/CREDITS.md)

## 设计文档

- [渲染架构](docs/ARCHITECTURE.md)
- [几何与比例](docs/GEOMETRY.md)
- [光学效果](docs/OPTICS.md)
- [手势与交互](docs/INTERACTION.md)
- [效果校准](docs/CALIBRATION.md)
- [兼容性细节](docs/COMPATIBILITY.md)

## 许可证与致谢

LiquidDock 采用 Apache-2.0 许可证，基于 Kyant 的 Backdrop 和 Shapes，并改编了 AndroidLiquidGlass 的部分组件。本项目实现了归一化几何体系、三套光学着色器的校准、色散、菲涅耳高光与暗边曲线、双层录制、阴影缓存和交互时序。示例 APK 随附上游许可证。[项目许可证](LICENSE) · [上游归属与本项目贡献](NOTICE) · [随附的上游许可证](third_party/AndroidLiquidGlass-LICENSE.txt)

LiquidDock 与上游项目及任何第三方 App 均无隶属或背书关系。
