# LiquidDock

[![Android CI](https://github.com/allenyelger-hash/LiquidDock/actions/workflows/ci.yml/badge.svg)](https://github.com/allenyelger-hash/LiquidDock/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![API](https://img.shields.io/badge/API-26%2B-brightgreen.svg)](docs/COMPATIBILITY.md)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4.svg)](https://developer.android.com/compose)

[简体中文](README.zh-CN.md) · [Releases & Sample APK](https://github.com/allenyelger-hash/LiquidDock/releases)

LiquidDock is a Jetpack Compose bottom navigation bar with a raised glass lens that follows a finger, refracts page content and labels separately via AGSL `RuntimeShader`, and settles into a luminance-adaptive selection capsule. Four text tabs form the calibrated layout, with optional count badges, haptic feedback, and a separate circular action button.

## Demo

[![LiquidDock hardware motion preview](https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/demo.webp)](https://github.com/allenyelger-hash/LiquidDock/releases/download/v0.1.0/demo.mp4)

Recorded on a physical Android device in 60 Hz mode with LiquidDock integrated into a local ComposeReels demo (click the preview to view the full MP4). The recording shows live video, a discovery page, a light message list, and a profile page. Want to try it on your device without building? Download the prebuilt `liquiddock-sample-0.1.0.apk` from [Releases](https://github.com/allenyelger-hash/LiquidDock/releases/tag/v0.1.0). Film excerpts and adaptation details are listed in the [media credits](sample/CREDITS.md).

## Optical measurements

![Four plots of glass-base luma, shadow falloff, lens color separation, and label brightness](docs/media/optical-characterization.png)

On controlled Android renders, the top and bottom highlight peaks are visible across light, colored, and dark backgrounds. The held lens shows a wider red–blue range at its shoulders than at its center. The mean of the 12 brightest pixels in the selected label stayed at 1.000 in all 37 sampled states. [Measurement method and data](docs/CALIBRATION.md#controlled-render-measurements)

## Add to a Compose project

LiquidDock builds with JDK 17 and Android SDK 37.

### Option 1: Publish to local Maven

```bash
./gradlew :liquid-dock:publishToMavenLocal
```

Then add `mavenLocal()` to your `settings.gradle.kts` and depend on:

```kotlin
dependencies {
    implementation("io.github.allenyelgerhash:liquid-dock:0.1.0")
}
```

### Option 2: Gradle composite build

Check out LiquidDock alongside your project, then add an included build to your `settings.gradle.kts`:

```kotlin
includeBuild("../LiquidDock") {
    dependencySubstitution {
        substitute(module("io.github.allenyelgerhash:liquid-dock"))
            .using(project(":liquid-dock"))
    }
}
```

## Minimal usage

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
    val tabs = listOf("Home", "Explore", "Inbox", "Me").map { LiquidDockTab(it) }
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

Capture the page under the dock with `layerBackdrop`; passing `null` renders a tinted fallback surface. Tabs show a badge when `badgeCount > 0` (`99+` above 99). Supply both `actionIcon` and `onAction` to show the circular action, along with an accessible `actionLabel`. Customize foreground, badge, and fallback colors via `LiquidDockDefaults.colors()`. Three and five slots are experimental and their proportions are uncalibrated.

Use `DockBottomGap` above the navigation bar inset. `dockOccupiedHeight(stripWidth, hasAction)` includes that gap and the optical overhang. `dockClear(stripWidth, hasAction)` adds 30 dp of scroll clearance. Pass `hasAction = false` for a dock without the circular button so the calculation accounts for its size on narrow screens.

## Compatibility

| Android | Material |
| --- | --- |
| API 33+ | Live base, lens and independent label refraction |
| API 31–32 | Live blur, neutral tint, highlight and drawn selection capsule |
| API 26–30 | Static dark tint and the same selection and gesture behavior |

Run `./gradlew :sample:installDebug` to open the stage on a connected device. The four-page recording stage includes Home and Friends video feeds, Messages, and a scrollable profile, with optional [local clips and images](sample/CREDITS.md).

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Geometry](docs/GEOMETRY.md)
- [Optics](docs/OPTICS.md)
- [Interaction](docs/INTERACTION.md)
- [Calibration](docs/CALIBRATION.md)
- [Compatibility](docs/COMPATIBILITY.md)

## License and attribution

LiquidDock is licensed under [Apache-2.0](LICENSE). It builds on Kyant’s Backdrop and Shapes and adapts components from AndroidLiquidGlass. LiquidDock contributes the normalized geometry, the calibration of its three optical shaders, the dispersion, Fresnel and dark-rim curves, the two-layer recording pipeline, the shadow caches, and the interaction timing. The [NOTICE](NOTICE) identifies upstream and local contributions. The sample APK includes the [upstream license](third_party/AndroidLiquidGlass-LICENSE.txt).

LiquidDock is unaffiliated with and has no endorsement from the upstream project or any third-party app.
