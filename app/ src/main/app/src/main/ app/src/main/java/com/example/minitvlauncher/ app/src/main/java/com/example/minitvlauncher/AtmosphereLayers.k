package com.example.minitvlauncher

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.random.Random

@Composable
fun TimeOfDayOverlay(hour: Int) {
    val targetTopColor = when (hour) {
        in 6..8 -> Color(0x55FF9E5E)
        in 9..16 -> Color(0x4858A6FF)
        in 17..20 -> Color(0x66D95B43)
        else -> Color(0x00000000)
    }
    val targetBottomColor = when (hour) {
        in 6..8 -> Color(0x28FFD2A6)
        in 9..16 -> Color(0x25A8D5FF)
        in 17..20 -> Color(0x452A1B3D)
        else -> Color(0x1804070D)
    }

    val topColor by animateColorAsState(targetTopColor, tween(3000), label = "topTint")
    val bottomColor by animateColorAsState(targetBottomColor, tween(3000), label = "bottomTint")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
    )
}

@Composable
fun DriftingCloudsLayer(condition: WeatherCondition) {
    val alphaFactor = when (condition) {
        WeatherCondition.CLEAR -> 0.06f
        WeatherCondition.CLOUDY, WeatherCondition.FOG -> 0.24f
        WeatherCondition.RAIN, WeatherCondition.STORM, WeatherCondition.SNOW -> 0.34f
    }

    val infiniteTransition = rememberInfiniteTransition(label = "clouds")
    val drift1 by infiniteTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 95_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloudDrift1"
    )
    val drift2 by infiniteTransition.animateFloat(
        initialValue = 1.2f,
        targetValue = -0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 130_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloudDrift2"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = alphaFactor), Color.Transparent),
                center = Offset(w * drift1, h * 0.16f),
                radius = w * 0.36f
            ),
            radius = w * 0.36f,
            center = Offset(w * drift1, h * 0.16f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFD6E2F0).copy(alpha = alphaFactor * 0.85f), Color.Transparent),
                center = Offset(w * drift2, h * 0.24f),
                radius = w * 0.42f
            ),
            radius = w * 0.42f,
            center = Offset(w * drift2, h * 0.24f)
        )
    }
}

private data class RainDrop(val xRatio: Float, val yOffset: Float, val speed: Float, val length: Float)

@Composable
fun PrecipitationAndLightningLayer(condition: WeatherCondition) {
    val isRaining = condition == WeatherCondition.RAIN || condition == WeatherCondition.STORM
    val isStorm = condition == WeatherCondition.STORM

    val wetSurfaceAlpha by animateFloatAsState(
        targetValue = if (isRaining) 0.32f else 0f,
        animationSpec = tween(2500),
        label = "wetSurface"
    )

    if (wetSurfaceAlpha > 0.01f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.68f to Color.Transparent,
                        0.85f to Color(0xFF7CA4C4).copy(alpha = wetSurfaceAlpha * 0.45f),
                        1.0f to Color(0xFF182635).copy(alpha = wetSurfaceAlpha)
                    )
                )
        )
    }

    var flashAlpha by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isStorm) {
        if (!isStorm) {
            flashAlpha = 0f
            return@LaunchedEffect
        }
        while (true) {
            delay(Random.nextLong(7000, 18000))
            flashAlpha = 0.42f
            delay(75)
            flashAlpha = 0f
            delay(110)
            flashAlpha = 0.28f
            delay(90)
            flashAlpha = 0f
        }
    }

    if (flashAlpha > 0f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFE6F0FF).copy(alpha = flashAlpha), Color.Transparent),
                        radius = 1200f
                    )
                )
        )
    }

    if (!isRaining) return

    val drops = remember {
        List(70) {
            RainDrop(
                xRatio = Random.nextFloat(),
                yOffset = Random.nextFloat(),
                speed = 0.65f + Random.nextFloat() * 0.55f,
                length = 18f + Random.nextFloat() * 16f
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "rain")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rainProgress"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val windShift = 10f

        for (drop in drops) {
            val y = ((drop.yOffset + progress * drop.speed) % 1f) * h
            val x = (drop.xRatio * w + y * 0.08f) % w
            drawLine(
                color = Color(0xFFCCE2F5).copy(alpha = 0.34f),
                start = Offset(x, y),
                end = Offset(x + windShift, y + drop.length),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )
        }
    }
}

fun currentHourPodgorica(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
