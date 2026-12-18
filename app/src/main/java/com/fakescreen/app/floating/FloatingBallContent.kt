package com.fakescreen.app.floating

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fakescreen.app.ui.theme.Accent
import com.fakescreen.app.ui.theme.Panel
import com.fakescreen.app.ui.theme.TextPrimary

/**
 * The draggable floating ball.
 *
 * One gesture handler decides between tap and drag: a tap starts the session,
 * a drag reports the delta to the service, which moves the window itself.
 * Keeping the two apart avoids a drag accidentally ending as a tap.
 */
@Composable
fun FloatingBallContent(
    onTap: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "floatingBallScale",
    )
    Box(
        modifier = Modifier
            .size(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Panel.copy(alpha = 0.94f))
            .border(1.dp, Accent.copy(alpha = 0.65f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    val slop = viewConfiguration.touchSlop
                    var dragging = false
                    var last = down.position
                    val start = down.position
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val delta = change.position - last
                        last = change.position
                        if (!dragging && (change.position - start).getDistance() > slop) {
                            dragging = true
                        }
                        if (dragging && delta != Offset.Zero) {
                            change.consume()
                            onDrag(delta.x, delta.y)
                        }
                    }
                    pressed = false
                    if (dragging) onDragEnd() else onTap()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "息屏",
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
