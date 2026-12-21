package com.example.minitvlauncher

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TvApp(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PodgoricaAppleTvLauncher()
        }
    }
}

@Composable
fun PodgoricaAppleTvLauncher() {
    val context = LocalContext.current
    val apps = remember { loadTvApps(context) }

    // Безопасная загрузка фона с экономией ОЗУ для Mi Box 4
    val bgBitmap = remember {
        try {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                inSampleSize = 1
            }
            BitmapFactory.decodeResource(context.resources, R.drawable.podgorica_night, opts)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    var weather by remember { mutableStateOf<PodgoricaWeather?>(null) }
    var timeString by remember { mutableStateOf(formatCurrentTime()) }
    var currentHour by remember { mutableIntStateOf(currentHourPodgorica()) }

    LaunchedEffect(Unit) {
        while (true) {
            timeString = formatCurrentTime()
            currentHour = currentHourPodgorica()
            delay(30_000L)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            WeatherRepository.fetchPodgoricaWeather()?.let { weather = it }
            delay(25 * 60_000L)
        }
    }

    val condition = weather?.condition ?: WeatherCondition.CLEAR

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B12))
    ) {
        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap,
                contentDescription = "Панорама Подгорицы",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        TimeOfDayOverlay(hour = currentHour)
        DriftingCloudsLayer(condition = condition)
        PrecipitationAndLightningLayer(condition = condition)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f))
                    )
                )
        )

        TopStatusWidget(
            time = timeString,
            weather = weather,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 32.dp, end = 48.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            items(apps, key = { it.packageName }) { app ->
                AppleTvAppTile(app = app, onClick = {
                    val launchIntent =
                        context.packageManager.getLeanbackLaunchIntentForPackage(app.packageName)
                            ?: context.packageManager.getLaunchIntentForPackage(app.packageName)
                    launchIntent?.let { context.startActivity(it) }
                })
            }
        }
    }
}

@Composable
private fun TopStatusWidget(
    time: String,
    weather: PodgoricaWeather?,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0E1420).copy(alpha = 0.48f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        if (weather != null) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Подгорица · ${weather.tempCelsius}°",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = weather.description,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(Color.White.copy(alpha = 0.22f))
            )
        }

        Text(
            text = time,
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun AppleTvAppTile(app: TvApp, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.09f else 1.0f,
        animationSpec = tween(durationMillis = 160),
        label = "tileScale"
    )
    val bitmap = remember(app.packageName) {
        try {
            app.icon.toBitmap(200, 120).asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .scale(scale)
            .size(width = 164.dp, height = 96.dp)
            .shadow(
                elevation = if (focused) 18.dp else 4.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color.Black,
                spotColor = Color.White.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF141B29).copy(alpha = if (focused) 0.72f else 0.42f))
            .border(
                width = if (focused) 2.5.dp else 1.dp,
                color = if (focused) Color.White else Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(16.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .padding(12.dp)
                    .fillMaxSize()
            )
        }
    }
}

private fun formatCurrentTime(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun loadTvApps(context: Context): List<TvApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
    return try {
        pm.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                try {
                    TvApp(
                        label = info.loadLabel(pm).toString(),
                        packageName = info.activityInfo.packageName,
                        icon = info.loadIcon(pm)
                    )
                } catch (_: Throwable) {
                    null
                }
            }
            .filter { it.packageName != context.packageName }
            .sortedBy { it.label.lowercase() }
    } catch (_: Throwable) {
        emptyList()
    }
}
