package com.rukinpavel.wordlyapp.core.ui

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.flow.collectLatest

private const val NANOS_PER_MILLI = 1_000_000L
private const val COLOR_HALF_PERIOD_MS = 18_000L
private const val ROTATION_PERIOD_MS = 60_000L
private const val SWAY_PERIOD_MS = 10_000L
private val SWAY_AMPLITUDE = 6.dp

@Composable
fun FloralBackground(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val frameTimeMillis = remember { mutableLongStateOf(System.nanoTime() / NANOS_PER_MILLI) }

    LaunchedEffect(Unit) {
        val motionScale = coroutineContext[MotionDurationScale]
        snapshotFlow { motionScale?.scaleFactor ?: 1f }.collectLatest { scale ->
            if (scale == 0f) return@collectLatest
            while (true) {
                withInfiniteAnimationFrameMillis { frameTimeMillis.longValue = (it / scale.toDouble()).toLong() }
            }
        }
    }

    val gradientStart = if (darkTheme) BgGradientStartDark else BgGradientStart
    val gradientMid = if (darkTheme) BgGradientMidDark else BgGradientMid
    val gradientEnd = if (darkTheme) BgGradientEndDark else BgGradientEnd
    val swayAmplitudePx = with(LocalDensity.current) { SWAY_AMPLITUDE.toPx() }

    val random = remember { Random(42) }
    val flowers =
        remember {
            List(random.nextInt(6, 11)) {
                FlowerData(
                    xPercent = random.nextFloat(),
                    yPercent = random.nextFloat(),
                    sizePercent = random.nextFloat() * 0.15f + 0.1f,
                    rotationSpeed = (random.nextFloat() - 0.5f) * 2f,
                    color =
                        when (random.nextInt(3)) {
                            0 -> PetalPink.copy(alpha = 0.3f)
                            1 -> LilacSoft.copy(alpha = 0.3f)
                            else -> SkyPeach.copy(alpha = 0.3f)
                        },
                )
            }
        }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val time = frameTimeMillis.longValue
            val colorPhase = trianglePhase(time, COLOR_HALF_PERIOD_MS)
            val rotation = loopPhase(time, ROTATION_PERIOD_MS) * 360f
            val sway = loopPhase(time, SWAY_PERIOD_MS) * 2f * PI.toFloat()
            val colorStart = lerp(gradientStart, gradientMid, colorPhase)
            val colorMid = lerp(gradientMid, gradientEnd, colorPhase)
            val colorEnd = lerp(gradientEnd, gradientStart, colorPhase)

            drawRect(
                brush =
                    Brush.linearGradient(
                        colors = listOf(colorStart, colorMid, colorEnd),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    ),
            )

            flowers.forEach { flower ->
                val x = flower.xPercent * size.width
                val y = flower.yPercent * size.height + sin(sway + flower.xPercent * 10f) * swayAmplitudePx
                val flowerSize = flower.sizePercent * size.width

                rotate(rotation * flower.rotationSpeed, pivot = Offset(x, y)) {
                    translate(x, y) {
                        drawFlower(flowerSize, flower.color)
                    }
                }
            }
        }
        content()
    }
}

internal fun trianglePhase(
    timeMs: Long,
    halfPeriodMs: Long,
): Float {
    val t = (timeMs % (2 * halfPeriodMs)).toFloat() / halfPeriodMs
    return if (t <= 1f) t else 2f - t
}

internal fun loopPhase(
    timeMs: Long,
    periodMs: Long,
): Float = (timeMs % periodMs).toFloat() / periodMs

private fun DrawScope.drawFlower(
    size: Float,
    color: Color,
) {
    val petalCount = 5
    val radius = size / 2f
    val path = Path()

    for (i in 0 until petalCount) {
        val angle = (i * 360f / petalCount).toDouble()
        val rad = Math.toRadians(angle)
        val petalX = (radius * cos(rad)).toFloat()
        val petalY = (radius * sin(rad)).toFloat()

        path.addOval(
            Rect(
                center = Offset(petalX / 2f, petalY / 2f),
                radius = radius / 2f,
            ),
        )
    }
    drawPath(path, color)
}

private data class FlowerData(
    val xPercent: Float,
    val yPercent: Float,
    val sizePercent: Float,
    val rotationSpeed: Float,
    val color: Color,
)
