package com.maxigimenez.nodes.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.sqrt
import kotlin.random.Random

private class ParticleNode(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float
)

@Composable
fun NodesBackground(
    modifier: Modifier = Modifier,
    nodeCount: Int = 50,
    minRadius: Float = 4f,
    maxRadius: Float = 12f,
    speedMultiplier: Float = 1.0f,
    maxDistance: Float = 300f,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var frameTick by remember { mutableLongStateOf(0L) }
    val particles = remember(nodeCount, minRadius, maxRadius) { mutableListOf<ParticleNode>() }

    LaunchedEffect(lifecycleOwner, canvasSize, speedMultiplier) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) return@LaunchedEffect

        if (particles.isEmpty()) {
            val radiusSpan = (maxRadius - minRadius).coerceAtLeast(0f)
            repeat(nodeCount) {
                particles.add(
                    ParticleNode(
                        x = Random.nextFloat() * canvasSize.width,
                        y = Random.nextFloat() * canvasSize.height,
                        vx = (Random.nextFloat() - 0.5f) * 90f,
                        vy = (Random.nextFloat() - 0.5f) * 90f,
                        radius = Random.nextFloat() * radiusSpan + minRadius
                    )
                )
            }
        }

        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastTimeNanos = 0L
            while (true) {
                withFrameNanos { frameTimeNanos ->
                    if (lastTimeNanos != 0L) {
                        val dtSeconds = ((frameTimeNanos - lastTimeNanos) / 1_000_000_000f)
                            .coerceIn(0f, 0.05f)
                        val maxW = canvasSize.width.toFloat()
                        val maxH = canvasSize.height.toFloat()

                        for (node in particles) {
                            node.x += node.vx * speedMultiplier * dtSeconds
                            node.y += node.vy * speedMultiplier * dtSeconds
                            if (node.x <= 0f || node.x >= maxW) {
                                node.vx *= -1f
                                node.x = node.x.coerceIn(0f, maxW)
                            }
                            if (node.y <= 0f || node.y >= maxH) {
                                node.vy *= -1f
                                node.y = node.y.coerceIn(0f, maxH)
                            }
                        }
                    }
                    lastTimeNanos = frameTimeNanos
                    frameTick = frameTimeNanos
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
    ) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick

        for (i in 0 until particles.size) {
            val n1 = particles[i]
            for (j in i + 1 until particles.size) {
                val n2 = particles[j]
                val dx = n1.x - n2.x
                val dy = n1.y - n2.y
                val distance = sqrt(dx * dx + dy * dy)
                if (distance < maxDistance) {
                    val lineOpacity = (1f - (distance / maxDistance)) * 0.4f
                    drawLine(
                        color = color.copy(alpha = lineOpacity),
                        start = Offset(n1.x, n1.y),
                        end = Offset(n2.x, n2.y),
                        strokeWidth = 2.5f
                    )
                }
            }
        }

        for (node in particles) {
            drawCircle(
                color = color.copy(alpha = 0.6f),
                radius = node.radius,
                center = Offset(node.x, node.y)
            )
        }
    }
}
