package com.example.util

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object UrlShortener {

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000

    suspend fun acortarUrl(
        urlLarga: String,
        fetcher: suspend (String) -> Pair<Int, String> = ::httpGetText
    ): Result<String> {
        val limpia = urlLarga.trim()
        if (!limpia.startsWith("https://") || limpia.contains(' ')) {
            return Result.failure(IllegalArgumentException("La URL debe iniciar con https://"))
        }

        val encoded = URLEncoder.encode(limpia, "UTF-8")
        val proveedores = listOf(
            "https://is.gd/create.php?format=simple&url=$encoded",
            "https://v.gd/create.php?format=simple&url=$encoded",
            "https://tinyurl.com/api-create.php?url=$encoded"
        )

        var ultimoError: Throwable? = null
        for (endpoint in proveedores) {
            try {
                val (code, rawBody) = fetcher(endpoint)
                val candidato = validarRespuestaCorta(code, rawBody, limpia)
                if (candidato != null) {
                    return Result.success(candidato)
                }
            } catch (e: Exception) {
                ultimoError = e
            }
        }

        return Result.failure(
            ultimoError ?: IOException("No se pudo obtener un enlace corto.")
        )
    }

    internal fun validarRespuestaCorta(
        statusCode: Int,
        rawBody: String,
        urlOriginal: String
    ): String? {
        if (statusCode !in 200..299) return null
        var body = rawBody.trim()
        if (body.isEmpty() ||
            body.contains('<') ||
            body.contains(' ') ||
            body.contains('\n') ||
            body.contains('\r')
        ) {
            return null
        }
        if (body.startsWith("http://", ignoreCase = true)) {
            body = "https://" + body.substring(7)
        }
        if (!body.startsWith("https://", ignoreCase = true)) return null
        val parsed = runCatching { Uri.parse(body) }.getOrNull() ?: return null
        val host = parsed.host?.lowercase().orEmpty()
        if (host !in setOf("is.gd", "v.gd", "tinyurl.com")) return null
        val path = parsed.path?.trim('/').orEmpty()
        if (path.isEmpty()) return null
        if (body.length >= urlOriginal.length) return null
        return body
    }

    private suspend fun httpGetText(endpoint: String): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "text/plain")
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
