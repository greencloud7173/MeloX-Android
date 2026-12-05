package com.lladlam.melox.ui.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import com.lladlam.melox.ui.theme.MeloXDisplayPreferences

/**
 * Shared MD3-expressive motion. Spatial movement decelerates into place while
 * exits accelerate away; alpha uses a shorter curve so transitions remain
 * transform-first and avoid layout work during animation.
 */
object MeloXMotion {
    const val ContentEnterMillis = 320
    const val ContentExitMillis = 240

    private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    private val StandardDecelerate = CubicBezierEasing(0f, 0f, 0.2f, 1f)
    private val StandardAccelerate = CubicBezierEasing(0.3f, 0f, 1f, 1f)

    fun <T> enterSpatial(durationMillis: Int = 340): FiniteAnimationSpec<T> =
        tween(
            if (MeloXDisplayPreferences.reduceMotion) 1 else durationMillis,
            easing = EmphasizedDecelerate,
        )

    fun <T> exitSpatial(durationMillis: Int = 260): FiniteAnimationSpec<T> =
        tween(
            if (MeloXDisplayPreferences.reduceMotion) 1 else durationMillis,
            easing = EmphasizedAccelerate,
        )

    fun <T> enterEffects(durationMillis: Int = 180): FiniteAnimationSpec<T> =
        tween(
            if (MeloXDisplayPreferences.reduceMotion) 1 else durationMillis,
            easing = StandardDecelerate,
        )

    fun <T> exitEffects(durationMillis: Int = 130): FiniteAnimationSpec<T> =
        tween(
            if (MeloXDisplayPreferences.reduceMotion) 1 else durationMillis,
            easing = StandardAccelerate,
        )

    fun <T> contentEnter(): FiniteAnimationSpec<T> = tween(
        if (MeloXDisplayPreferences.reduceMotion) 1 else ContentEnterMillis,
        easing = FastOutSlowInEasing,
    )

    fun <T> contentExit(): FiniteAnimationSpec<T> = tween(
        if (MeloXDisplayPreferences.reduceMotion) 1 else ContentExitMillis,
        easing = FastOutSlowInEasing,
    )
}
