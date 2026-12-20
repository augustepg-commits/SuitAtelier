package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class BcvEuroQuote(
    val tasa: Double,
    val fechaActualizacion: String,
    val fuente: String
)

object BcvEuroRateService {

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000

    private val ENDPOINTS = listOf(
        "https://pydolarve.org/api/v1/euro?page=bcv" to "pydolarve",
        "https://ve.dolarapi.com/v1/euros/oficial" to "dolarapi",
        "https://ve.dolarapi.com/v1/euros/oficial/ultimo" to "dolarapi"
    )

    suspend fun obtenerTasaEuroBcv(
        fetcher: suspend (String) -> Pair<Int, String> = ::httpGetJson
    ): Result<BcvEuroQuote> {
        var ultimoError: Throwable? = null
        for ((endpoint, fuente) in ENDPOINTS) {
            try {
                val (code, body) = fetcher(endpoint)
                if (code in 200..299) {
                    val parsed = parsearRespuestaJson(body, fuente)
                    if (parsed != null) {
                        return Result.success(parsed)
                    }
                }
            } catch (e: Exception) {
                ultimoError = e
            }
        }
        return Result.failure(
            ultimoError ?: IOException("No se pudo consultar la tasa del Euro BCV.")
        )
    }

    internal fun parsearRespuestaJson(rawBody: String, fuenteFallback: String = "bcv"): BcvEuroQuote? {
        val text = rawBody.trim()
        if (!text.startsWith("{")) return null
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return null

        val dataObj = root.optJSONObject("data")
        val monitorsObj = root.optJSONObject("monitors")
        val bcvMonitorObj = monitorsObj?.optJSONObject("bcv")
        val datetimeObj = root.optJSONObject("datetime") ?: dataObj?.optJSONObject("datetime")

        val candidatosPrecio = listOfNotNull(
            root.readPositiveDouble("price"),
            dataObj?.readPositiveDouble("price"),
            bcvMonitorObj?.readPositiveDouble("price"),
            root.readPositiveDouble("promedio"),
            root.readPositiveDouble("venta"),
            root.readPositiveDouble("compra"),
            root.readPositiveDouble("1.0")
        )
        val tasa = candidatosPrecio.firstOrNull { it.isFinite() && it > 0.0 && it < 1_000_000_000.0 }
            ?: return null

        val fecha = listOf(
            root.optString("last_update", ""),
            dataObj?.optString("last_update", "").orEmpty(),
            bcvMonitorObj?.optString("last_update", "").orEmpty(),
            root.optString("fechaActualizacion", ""),
            datetimeObj?.optString("date", "").orEmpty()
        ).firstOrNull { it.isNotBlank() }?.trim()?.take(80).orEmpty()

        return BcvEuroQuote(
            tasa = tasa,
            fechaActualizacion = fecha,
            fuente = fuenteFallback
        )
    }

    private fun JSONObject.readPositiveDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val num = optDouble(key, Double.NaN)
        if (num.isFinite() && num > 0.0) return num
        val asStr = optString(key, "").trim().replace(",", ".")
        return asStr.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
    }

    private suspend fun httpGetJson(endpoint: String): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "GiuliaModisteria-Android/1.0")
            }
            try {
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                code to text
            } finally {
                conn.disconnect()
            }
        }
}
