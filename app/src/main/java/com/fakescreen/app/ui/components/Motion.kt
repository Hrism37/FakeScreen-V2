package com.fakescreen.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Small, shared motion helpers.
 *
 * Everything here is intentionally fast (120–220 ms): the app is used in the
 * dark, often one-handed, and slow decorative animation reads as lag.
 */
object Motion {
    const val PAGE_IN_MS = 190
    const val PAGE_OUT_MS = 130
    const val FADE_MS = 160
    const val KEYPAD_MS = 180
    const val SHAKE_MS = 55
}

/** Scales a surface down slightly while pressed. Cheap, no allocation per frame. */
@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pressed) {
        scale.animateTo(
            targetValue = if (pressed) pressedScale else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        )
    }
    return this.scale(scale.value)
}

/**
 * Horizontal shake used to signal a wrong PIN.
 *
 * [trigger] must change for every failure; the animation is skipped while
 * [enabled] is false so a locked keypad stays still.
 */
@Composable
fun Modifier.shake(trigger: Int, enabled: Boolean): Modifier {
    val offset = remember { Animatable(0f) }
    LaunchedEffect(trigger, enabled) {
        if (!enabled || trigger == 0) return@LaunchedEffect
        val distance = 14f
        for (amplitude in listOf(distance, -distance * 0.75f, distance * 0.45f, -distance * 0.2f)) {
            offset.animateTo(amplitude, tween(Motion.SHAKE_MS, easing = FastOutSlowInEasing))
        }
        offset.animateTo(0f, tween(Motion.SHAKE_MS))
    }
    return this.graphicsLayer { translationX = offset.value }
}
