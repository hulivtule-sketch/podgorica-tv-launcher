package com.example.minitvlauncher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

enum class WeatherCondition {
    CLEAR, CLOUDY, RAIN, STORM, FOG, SNOW
}

data class PodgoricaWeather(
    val tempCelsius: Int,
    val description: String,
    val condition: WeatherCondition,
    val isDay: Boolean
)

object WeatherRepository {
    private const val API_URL =
        "https://open-meteo.com"

    suspend fun fetchPodgoricaWeather(): PodgoricaWeather? = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) return@withContext null

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val current = JSONObject(body).getJSONObject("current")
            val temp = current.getDouble("temperature_2m").roundToInt()
            val code = current.getInt("weather_code")
            val isDay = current.getInt("is_day") == 1

            val (desc, cond) = mapWmoCode(code)
            PodgoricaWeather(
                tempCelsius = temp,
                description = desc,
                condition = cond,
                isDay = isDay
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun mapWmoCode(code: Int): Pair<String, WeatherCondition> = when (code) {
        0 -> "Ясно" to WeatherCondition.CLEAR
        1 -> "Преимущественно ясно" to WeatherCondition.CLEAR
        2 -> "Переменная облачность" to WeatherCondition.CLOUDY
        3 -> "Пасмурно" to WeatherCondition.CLOUDY
        45, 48 -> "Туман" to WeatherCondition.FOG
        51, 53, 55, 56, 57 -> "Морось" to WeatherCondition.RAIN
        61, 63, 65, 66, 67 -> "Дождь" to WeatherCondition.RAIN
        71, 73, 75, 77, 85, 86 -> "Снег" to WeatherCondition.SNOW
        80, 81, 82 -> "Ливень" to WeatherCondition.RAIN
        95, 96, 99 -> "Гроза" to WeatherCondition.STORM
        else -> "Облачно" to WeatherCondition.CLOUDY
    }
}
