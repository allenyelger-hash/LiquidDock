# LiquidDock

[简体中文](README.zh-CN.md)

LiquidDock is a Jetpack Compose bottom navigation bar with a raised glass lens that follows a finger, refracts page content and labels separately, and settles into a dark selection capsule. Four text tabs form the calibrated layout, with optional count badges and a separate circular action.

## Reference and demo

| Reference | LiquidDock |
| --- | --- |
| [![Reference motion preview](docs/media/reference.gif)](docs/media/reference.mp4) | [![LiquidDock hardware motion preview](docs/media/demo.webp)](docs/media/demo.mp4) |

参考：iOS 第三方 App 液态玻璃底栏录屏，仅用于效果对比，版权归原权利人。

Recorded on a physical Android device in 60 Hz mode with LiquidDock integrated into a local ComposeReels demo. The MP4 preserves the captured frames and their timing. The recording shows live video, a discovery page, a light message list, and a profile page. Film excerpts and adaptation details are listed in the [media credits](sample/CREDITS.md).

## Optical measurements

![Four plots of glass-base luma, shadow falloff, lens color separation, and label brightness](docs/media/optical-characterization.png)

On controlled Android renders, the top and bottom highlight peaks are visible across light, colored, and dark backgrounds. The held lens shows a wider red–blue range at its shoulders than at its center. The mean of the 12 brightest pixels in the selected label stayed at 1.000 in all 37 sampled states. [Measurement method and data](docs/CALIBRATION.md#controlled-render-measurements)

## Add to a Compose project

Use JDK 17 and Android SDK 37. Check out LiquidDock alongside your project, then add an included build to your `settings.gradle.kts`.

```kotlin
includeBuild("../LiquidDock") {
    dependencySubstitution {
        substitute(module("io.github.allenyelgerhash:liquid-dock"))
            .using(project(":liquid-dock"))
    }
}
```

In your app's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("io.github.allenyelgerhash:liquid-dock:0.1.0")
}
```

The coordinate above is resolved from the local checkout.

## Minimal usage

```kotlin
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.allenyelgerhash.liquiddock.LiquidDock
import io.github.allenyelgerhash.liquiddock.LiquidDockTab

@Composable
fun DockScreen() {
    val tabs = listOf("Home", "Explore", "Inbox", "Me").map { LiquidDockTab(it) }
    var selected by remember { mutableIntStateOf(0) }
    val backdrop = if (Build.VERSION.SDK_INT >= 31) rememberLayerBackdrop() else null

    Box(Modifier.fillMaxSize()) {
        val capture = if (backdrop == null) Modifier else Modifier.layerBackdrop(backdrop)
        Box(Modifier.fillMaxSize().then(capture), contentAlignment = Alignment.Center) {
            Text(tabs[selected].label)
        }
        LiquidDock(
            backdrop = backdrop,
            tabs = tabs,
            selectedIndex = selected,
            onSelect = { selected = it },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding(),
        )
    }
}
```

Capture the page under the dock. Passing `null` produces a tinted surface. Tabs show a badge when `badgeCount > 0` and display `99+` beyond 99. Supply both `actionIcon` and `onAction` to show the circular action, and give it an accessible `actionLabel`. `LiquidDockDefaults.colors()` customizes the badge and fallback colors. Three and five slots are experimental and their proportions are uncalibrated.

## Compatibility

| Android | Material |
| --- | --- |
| API 33+ | Live base, lens and independent label refraction |
| API 31–32 | Live blur, neutral tint, highlight and drawn selection capsule |
| API 26–30 | Static dark tint and the same selection and gesture behavior |

Run `./gradlew :sample:installDebug` to open the stage on a connected device. It includes a vertical dark/color feed, a light message list, and optional [local clips and images](sample/CREDITS.md).

- [Architecture](docs/ARCHITECTURE.md)
- [Geometry](docs/GEOMETRY.md)
- [Optics](docs/OPTICS.md)
- [Interaction](docs/INTERACTION.md)
- [Calibration](docs/CALIBRATION.md)
- [Compatibility](docs/COMPATIBILITY.md)

## License and attribution

LiquidDock is licensed under [Apache-2.0](LICENSE). It builds on Kyant’s Backdrop and Shapes and adapts components from AndroidLiquidGlass. LiquidDock contributes the normalized geometry, the calibration of its three optical shaders, the dispersion, Fresnel and dark-rim curves, the two-layer recording pipeline, the shadow caches, and the interaction timing. The [NOTICE](NOTICE) identifies upstream and local contributions. The sample APK includes the [upstream license](third_party/AndroidLiquidGlass-LICENSE.txt).

LiquidDock is unaffiliated with and has no endorsement from the upstream project or any third-party app.
