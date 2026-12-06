package io.github.allenyelgerhash.liquiddock

import android.os.Build
import androidx.compose.ui.graphics.Color

/**
 * User-supplied colors for parts of the dock outside its calibrated optical material.
 *
 * @property badge Badge background color.
 * @property translucentFallback Surface tint for blur-capable devices and for a missing backdrop.
 * @property legacyFallback Surface color for devices below API 31.
 */
public data class LiquidDockColors(
    public val badge: Color,
    public val translucentFallback: Color,
    public val legacyFallback: Color,
)

/** Default badge and fallback surface colors. */
public object LiquidDockDefaults {
    /**
     * Builds a dock palette with optional badge and fallback color overrides.
     *
     * @param badge Badge background color.
     * @param translucentFallback Surface tint for API 31–32 and for a missing backdrop on API 33+.
     * @param legacyFallback Surface color for API 26–30.
     */
    public fun colors(
        badge: Color = Color(0xFFFE2C55),
        translucentFallback: Color = Color.Black.copy(alpha = 0.24f),
        legacyFallback: Color = Color(0xFF373737).copy(alpha = 0.92f),
    ): LiquidDockColors = LiquidDockColors(badge, translucentFallback, legacyFallback)
}

internal fun dockContainerColor(colors: LiquidDockColors = LiquidDockDefaults.colors()): Color =
    if (Build.VERSION.SDK_INT >= 31) colors.translucentFallback else colors.legacyFallback
