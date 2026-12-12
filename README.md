<h1 align="center">LiquidDock</h1>

<p align="center">
  Liquid glass bottom navigation for Jetpack Compose
</p>

<p align="center">
  <a href="https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/demo.mp4">
    <img src="https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/demo.webp" width="660" alt="A glass lens sliding across four tabs over live video on an Android phone">
  </a>
</p>

<p align="center">
  <a href="README.zh-CN.md">简体中文</a> &nbsp;·&nbsp;
  <a href="https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/demo.mp4">Watch demo</a> &nbsp;·&nbsp;
  <a href="https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/liquiddock-sample-0.1.0.apk">Sample APK (v0.1.0)</a> &nbsp;·&nbsp;
  <a href="#installation">Quick start</a>
</p>

Press the selected tab and it lifts into a lens. Drag slowly across a word to see the letters bend independently of the video underneath. Pause over another tab to switch pages before you lift your finger.

**Android 8.0+** · Full refraction on Android 13+ · [Rendering by Android version](docs/COMPATIBILITY.md)

## Installation

This guide uses the current `main` branch. The APK above is the [v0.1.0 release](https://github.com/allenyelger-hash/LiquidDock/releases/tag/v0.1.0). The [new spacing helpers and four-page sample](CHANGELOG.md#unreleased) are available from source.

**1. Clone LiquidDock** next to your app's project directory. The example uses JDK 17, Android SDK 37 and [Kotlin 2.4.20](gradle/libs.versions.toml).

```sh
git clone https://github.com/allenyelger-hash/LiquidDock.git
```

**2. Link the checkout** at the top level of your app's `settings.gradle.kts`.

```kotlin
includeBuild("../LiquidDock")
```

**3. Add the dependency** to your app module's `build.gradle.kts`. Gradle resolves the library from the checkout. The example also uses Compose Foundation.

```kotlin
dependencies {
    implementation("io.github.allenyelgerhash:liquid-dock:0.1.0")
    implementation("androidx.compose.foundation:foundation")
}
```

<details>
<summary>Use Maven Local instead of a composite build</summary>

Run `./gradlew :liquid-dock:publishToMavenLocal` from the LiquidDock root. In your app's `settings.gradle.kts`, skip `includeBuild` and add the filtered local repository to your existing repositories. Keep the same module dependencies.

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

Publish again after pulling changes to LiquidDock.

</details>

## A dock over a scrolling list

Copy the full example below and call `PaletteScreen()` from `setContent`. Scroll to watch the color bands pass under the glass, then drag across the tabs to switch palettes.

The list supplies the pixels. Attach `layerBackdrop` to the list and draw `LiquidDock` as its sibling. This keeps the dock out of its own capture.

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
<summary><strong>Show the complete Compose example</strong></summary>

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
    val tabs = remember { listOf("Ocean", "Mint", "Rose", "Gold").map { LiquidDockTab(it) } }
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

**Replacing the list with your own screen?** Keep the page full size and put `dockClear` in the list's `contentPadding`. The last item can scroll clear of the lens while the page still fills the area behind it.

| To change | How |
| --- | --- |
| Current page | Your app owns `selectedIndex`. A tap, a 95 ms pause during a drag, or release can request a change through `onSelect`. |
| Tabs and counts | Four tabs are calibrated. Three and five are experimental. `LiquidDockTab("Inbox", badgeCount = 8)` shows a count. Zero hides it, and counts above 99 display as `99+`. |
| Separate action | Pass `actionIcon`, `onAction` and an accessible `actionLabel`. Set `hasAction = true` in the spacing helpers. |
| Spacing | `dockOccupiedHeight` includes the raised lens and `DockBottomGap`. `dockClear` adds 30 dp. Apply the system navigation bar inset once, separately. |
| Appearance and touch | Override label, badge and fallback colors with `LiquidDockDefaults.colors()`. Set `hapticFeedbackEnabled = false` to disable haptics. |

[Public API](liquid-dock/src/main/java/io/github/allenyelgerhash/liquiddock/LiquidDock.kt) · [Full sample screen](sample/src/main/java/io/github/allenyelgerhash/liquiddock/sample/MainActivity.kt)

## Try it on a device

From the LiquidDock root, run `./gradlew :sample:installDebug` with a device connected. On Windows, use `.\gradlew.bat` in place of `./gradlew`. Open the sample, scroll through Home and Friends, then drag over to Messages and Profile to see the dock adapt to a light background.

The sample works offline and generates its own scenes. [Add local clips or images](sample/CREDITS.md) to test your own footage.

| Android | With a live backdrop |
| --- | --- |
| 13+ · API 33+ | AGSL shaders refract the page and labels separately. |
| 12 / 12L · API 31–32 | Live blur, tint and highlights with a drawn selection pill. |
| 8–11 · API 26–30 | Static tint with the same tap and drag gestures. |

**Only seeing a tint?** A null `backdrop` gives a static surface on every version. If only the video is missing, check the player surface. The [sample player](sample/src/main/res/layout/stage_video.xml) uses a `TextureView` so the captured layer includes the video.

## Under the glass

[Rendering pipeline](docs/ARCHITECTURE.md) · [Geometry](docs/GEOMETRY.md) · [Gestures and springs](docs/INTERACTION.md) · [Optics](docs/OPTICS.md)

<details>
<summary>Earlier calibration measurements on Android 14</summary>

![Rim brightness, shadow falloff, color separation and label brightness](docs/media/optical-characterization.png)

These controlled renders predate the latest lens tuning. The plots show where the highlight peaks and how much the red and blue channels separate near the edges.

[Measurement method](docs/CALIBRATION.md#controlled-render-measurements) · [Raw samples](docs/evidence/optical-characterization.csv)

</details>

## License and credits

[Apache 2.0](LICENSE). Built on Kyant’s Backdrop and Shapes, with components adapted from [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass). See [NOTICE](NOTICE) and the [upstream license](third_party/AndroidLiquidGlass-LICENSE.txt).

The preview was recorded in a separate ComposeReels integration and includes *Big Buck Bunny* © 2008 Blender Foundation ([CC BY 3.0](https://creativecommons.org/licenses/by/3.0/)). [Recording credits](sample/CREDITS.md#readme-demo)
