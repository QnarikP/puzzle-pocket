package com.puzzlepocket.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Shrinks slightly while pressed. Pass the same [interaction] to the clickable. */
fun Modifier.pressScale(interaction: MutableInteractionSource): Modifier = composed {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "press")
    graphicsLayer { scaleX = scale; scaleY = scale }
}

/** One-shot "pop": scales from [from] to 1 each time [trigger] changes (skips the first composition when [trigger] is 0). */
fun Modifier.popOnChange(trigger: Any, from: Float = 0.6f): Modifier = composed {
    val anim = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        anim.snapTo(from)
        anim.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
    }
    graphicsLayer { scaleX = anim.value; scaleY = anim.value }
}

/** Horizontal shake each time [trigger] changes (used for wrong answers). */
fun Modifier.shakeOnChange(trigger: Int): Modifier = composed {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        for (x in listOf(14f, -12f, 9f, -6f, 3f, 0f)) anim.animateTo(x, tween(45))
    }
    graphicsLayer { translationX = anim.value }
}

private class Particle(val x: Float, val vx: Float, val vy: Float, val spin: Float, val color: Color, val w: Float)

/** Falling confetti over the whole screen, about 2 seconds. */
@Composable
fun Confetti(colors: List<Color>, modifier: Modifier = Modifier, seed: Int = 0) {
    val particles = remember(seed) {
        val r = Random(seed)
        List(90) {
            val angle = r.nextDouble(-Math.PI * 0.85, -Math.PI * 0.15)
            val speed = r.nextDouble(0.5, 1.3)
            Particle(
                x = r.nextFloat(),
                vx = (cos(angle) * speed).toFloat() * 0.5f,
                vy = (sin(angle) * speed).toFloat(),
                spin = r.nextFloat() * 720f - 360f,
                color = colors[r.nextInt(colors.size)],
                w = r.nextFloat() * 8f + 8f,
            )
        }
    }
    val t = remember(seed) { Animatable(0f) }
    LaunchedEffect(seed) { t.animateTo(1f, tween(2200, easing = LinearEasing)) }
    if (t.value >= 1f) return
    Canvas(modifier.fillMaxSize()) {
        val time = t.value * 2.2f
        particles.forEach { p ->
            // simple ballistic path: start near the bottom, fly up, fall with gravity
            val x = (p.x + p.vx * time) * size.width
            val y = size.height * (1f + p.vy * time + 0.9f * time * time)
            if (y < -50f || y > size.height + 50f) return@forEach
            rotate(p.spin * time, Offset(x, y)) {
                drawRect(p.color.copy(alpha = (1.2f - t.value).coerceIn(0f, 1f)), Offset(x, y), Size(p.w, p.w * 0.55f))
            }
        }
    }
}

/**
 * Calls [onTick] once a second while [running] is true and the app is on screen.
 * (A plain delay loop keeps counting in the background, which would inflate times.)
 */
@Composable
fun TickWhileResumed(key: Any, running: () -> Boolean, onTick: () -> Unit) {
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val tick by androidx.compose.runtime.rememberUpdatedState(onTick)
    val isRunning by androidx.compose.runtime.rememberUpdatedState(running)
    LaunchedEffect(key, owner) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            if (!isRunning()) continue
            if (owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) tick()
        }
    }
}
