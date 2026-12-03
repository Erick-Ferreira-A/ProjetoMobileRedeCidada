package com.example.projetorevisao.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WeatherSafetyTelemetry(
    val regionName: String,
    val temperatureCelsius: Double,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val windGustsKmh: Double,
    val humidityPercent: Int,
    val conditionLabel: String,
    val inmetAlertLevel: String, // "VERDE", "AMARELO", "LARANJA", "VERMELHO"
    val cgeFloodRiskLabel: String,
    val cgeKeywordMatchCount: Int,
    val sourceApi: String,
    val lastUpdatedTime: String,
    val isLiveNetworkData: Boolean
)

data class ExternalApiConnectionStatus(
    val id: String,
    val name: String,
    val provider: String,
    val endpointSummary: String,
    val category: String, // "Segurança SP", "Mobilidade SP", "Meteorologia", "Google Cloud"
    val isConnected: Boolean,
    val latencyMs: Int,
    val featuresProvided: String
)

object SpPublicSafetyApiService {

    private val httpClient = HttpClient(Android) {
        install(HttpTimeout) {
            requestTimeoutMillis = 5_000
            connectTimeoutMillis = 5_000
            socketTimeoutMillis = 5_000
        }
    }

    private suspend fun getText(url: String): String? = try {
        val response = httpClient.get(url)
        if (response.status.value in 200..299) response.bodyAsText() else null
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private fun coordinatesForNeighborhood(neighborhood: String): Pair<Double, Double> {
        return when {
            neighborhood.contains("Capão Redondo", ignoreCase = true) -> -23.6596 to -46.7681
            neighborhood.contains("Paulista", ignoreCase = true) -> -23.5614 to -46.6559
            neighborhood.contains("Pinheiros", ignoreCase = true) -> -23.5673 to -46.6928
            else -> -23.5505 to -46.6333
        }
    }

    /**
     * Clima atual no local (Open-Meteo): temperatura, chuva, vento e código WMO.
     * O nível de alerta é calculado aqui a partir dessas medidas; não vem do INMET nem da CGE.
     */
    suspend fun fetchLiveWeatherSafety(
        neighborhood: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): WeatherSafetyTelemetry = withContext(Dispatchers.IO) {
        val (lat, lon) = if (latitude != null && longitude != null) latitude to longitude else coordinatesForNeighborhood(neighborhood)
        val timeLabel = SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")).format(Date())

        try {
            val urlString =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,precipitation,rain,weather_code,wind_speed_10m,wind_gusts_10m" +
                    "&timezone=America%2FSao_Paulo"

            val responseText = getText(urlString)
            if (responseText != null) {
                val json = JSONObject(responseText)
                val current = json.getJSONObject("current")

                val temp = current.optDouble("temperature_2m", 21.5)
                val humidity = current.optInt("relative_humidity_2m", 78)
                val precip = current.optDouble("precipitation", 0.0)
                val wind = current.optDouble("wind_speed_10m", 14.0)
                val gusts = current.optDouble("wind_gusts_10m", 28.0)
                val weatherCode = current.optInt("weather_code", 3)

                val condition = mapWmoWeatherCode(weatherCode, precip)
                // Só com o tempo medido no local: chuva forte, rajadas ou trovoada.
                val alertLevel = when {
                    precip >= 15.0 || gusts >= 60.0 || weatherCode >= 95 -> "LARANJA"
                    precip >= 4.0 || gusts >= 40.0 || weatherCode in 63..67 || weatherCode in 81..82 -> "AMARELO"
                    else -> "VERDE"
                }

                return@withContext WeatherSafetyTelemetry(
                    regionName = neighborhood,
                    temperatureCelsius = temp,
                    precipitationMm = precip,
                    windSpeedKmh = wind,
                    windGustsKmh = gusts,
                    humidityPercent = humidity,
                    conditionLabel = condition,
                    inmetAlertLevel = alertLevel,
                    cgeFloodRiskLabel = "",
                    cgeKeywordMatchCount = 0,
                    sourceApi = "Open-Meteo",
                    lastUpdatedTime = timeLabel,
                    isLiveNetworkData = true
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Fallback resiliente caso o emulador/dispositivo esteja sem internet no momento
        }

        // Sem resposta do Open-Meteo: não inventa clima. Condição vazia faz a tela mostrar "Clima indisponível".
        WeatherSafetyTelemetry(
            regionName = neighborhood,
            temperatureCelsius = 0.0,
            precipitationMm = 0.0,
            windSpeedKmh = 0.0,
            windGustsKmh = 0.0,
            humidityPercent = 0,
            conditionLabel = "",
            inmetAlertLevel = "VERDE",
            cgeFloodRiskLabel = "",
            cgeKeywordMatchCount = 0,
            sourceApi = "Fontes sem resposta",
            lastUpdatedTime = timeLabel,
            isLiveNetworkData = false
        )
    }

    fun getIntegratedApisCatalog(): List<ExternalApiConnectionStatus> = listOf(
        source("src-community", "Relatos da comunidade", "Servidor Rede Cidadã", "Segurança SP",
            "Relatos, fotos e vídeos enviados por moradores. Não são verificados pela polícia."),
        source("src-weather", "Clima", "Open-Meteo", "Meteorologia",
            "Temperatura, chuva e vento no local, atualizados a cada consulta."),
        source("src-artesp", "Status dos trilhos", "ARTESP (API Trilhos)", "Mobilidade SP",
            "Situação das linhas de metrô e trem concedidas, atualizada a cada 5 minutos."),
        source("src-sptrans", "Ônibus municipais", "SPTrans (Olho Vivo)", "Mobilidade SP",
            "Linhas, paradas e previsão de chegada dos ônibus."),
        source("src-maps", "Mapa", "Google Maps ou OpenStreetMap", "Mapas",
            "Mapa da cidade e sua localização.")
    )

    private fun source(id: String, name: String, provider: String, category: String, features: String) =
        ExternalApiConnectionStatus(
            id = id, name = name, provider = provider, endpointSummary = "", category = category,
            isConnected = false, latencyMs = 0, featuresProvided = features
        )

    private fun mapWmoWeatherCode(code: Int, precipMm: Double): String {
        return when {
            code >= 95 -> "Tempestade com Raios e Rajadas de Vento"
            code in 80..82 || precipMm >= 5.0 -> "Pancadas de Chuva Forte"
            code in 61..67 || precipMm > 0.2 -> "Chuva Moderada na Região"
            code in 51..57 -> "Garoa / Chuvisco típico de SP"
            code in 1..3 -> "Parcialmente Nublado"
            else -> "Céu Limpo"
        }
    }
}
