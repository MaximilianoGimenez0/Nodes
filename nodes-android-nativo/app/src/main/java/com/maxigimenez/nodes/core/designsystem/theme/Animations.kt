package com.maxigimenez.nodes.core.designsystem.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

object NodesAnimations {
    const val TopLevelDuration = 200
    const val MediumDuration = 350

    val FastOutSlowIn = FastOutSlowInEasing
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun topLevelEnter(): EnterTransition =
        fadeIn(animationSpec = tween(TopLevelDuration, easing = FastOutSlowIn))

    fun topLevelExit(): ExitTransition =
        fadeOut(animationSpec = tween(TopLevelDuration, easing = FastOutSlowIn))

    fun hierarchicalEnter(): EnterTransition =
        fadeIn(animationSpec = tween(MediumDuration, easing = FastOutSlowIn)) +
            slideInHorizontally(
                initialOffsetX = { it / 4 },
                animationSpec = tween(MediumDuration, easing = FastOutSlowIn)
            )

    fun hierarchicalExit(): ExitTransition =
        fadeOut(animationSpec = tween(MediumDuration, easing = FastOutSlowIn)) +
            slideOutHorizontally(
                targetOffsetX = { -it / 4 },
                animationSpec = tween(MediumDuration, easing = FastOutSlowIn)
            )

    fun hierarchicalPopEnter(): EnterTransition =
        fadeIn(animationSpec = tween(MediumDuration, easing = FastOutSlowIn)) +
            slideInHorizontally(
                initialOffsetX = { -it / 4 },
                animationSpec = tween(MediumDuration, easing = FastOutSlowIn)
            )

    fun hierarchicalPopExit(): ExitTransition =
        fadeOut(animationSpec = tween(MediumDuration, easing = FastOutSlowIn)) +
            slideOutHorizontally(
                targetOffsetX = { it / 4 },
                animationSpec = tween(MediumDuration, easing = FastOutSlowIn)
            )
}

@Composable
fun Modifier.entranceAnimation(
    delay: Int = 0,
    duration: Int = NodesAnimations.MediumDuration
): Modifier {
    val animationState = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        animationState.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = duration,
                delayMillis = delay,
                easing = NodesAnimations.EmphasizedEasing
            )
        )
    }

    return this
        .alpha(animationState.value)
        .scale(0.95f + (0.05f * animationState.value))
        .offset(y = (20 * (1f - animationState.value)).dp)
}

fun staggeredDelay(index: Int, baseDelay: Int = 50): Int = (index * baseDelay).coerceAtMost(300)

@Composable
fun Modifier.pressClickEffect(): Modifier {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        label = "pressScale",
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )

    return this
        .scale(scale)
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    isPressed = true
                    tryAwaitRelease()
                    isPressed = false
                }
            )
        }
}
