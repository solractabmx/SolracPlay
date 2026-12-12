package com.solractabmx.solracplay.sources

import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class StreamCheckResult(
    val success: Boolean,
    val message: String,
    val httpCode: Int? = null,
    val contentType: String? = null
)

/** Checks transport reachability and MIME only; it never certifies content rights. */
object SourceCompatibilityChecker {
    fun check(streamUrl: String): StreamCheckResult {
        val uri = runCatching { URI(streamUrl.trim()) }.getOrNull()
            ?: return StreamCheckResult(false, "URL no válida.")
        if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank() ||
            uri.userInfo != null || uri.fragment != null
        ) return StreamCheckResult(false, "Solo se aceptan URLs HTTPS limpias.")

        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(streamUrl.trim()).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 7_000
                readTimeout = 7_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "SolracPlay/0.9 source-check")
                setRequestProperty("Accept", "video/*,audio/*,application/vnd.apple.mpegurl,application/x-mpegURL,application/dash+xml")
            }
            var code = connection.responseCode
            var type = connection.contentType?.substringBefore(';')?.trim()?.lowercase()
            if (code == HttpURLConnection.HTTP_BAD_METHOD ||
                code == HttpURLConnection.HTTP_NOT_IMPLEMENTED
            ) {
                connection.disconnect()
                connection = (URL(streamUrl.trim()).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7_000
                    readTimeout = 7_000
                    instanceFollowRedirects = false
                    setRequestProperty("Range", "bytes=0-0")
                    setRequestProperty("User-Agent", "SolracPlay/0.9 source-check")
                }
                code = connection.responseCode
                type = connection.contentType?.substringBefore(';')?.trim()?.lowercase()
            }
            when {
                code in 300..399 -> StreamCheckResult(false, "El servidor redirige la URL. Revisa el destino manualmente.", code, type)
                code !in 200..299 -> StreamCheckResult(false, "El servidor respondió HTTP $code.", code, type)
                type.isNullOrBlank() || !isMediaMime(type) ->
                    StreamCheckResult(false, "El servidor no confirmó un MIME audiovisual compatible.", code, type)
                else -> StreamCheckResult(true, "Enlace accesible · $type. Los derechos aún requieren revisión.", code, type)
            }
        } catch (error: Exception) {
            StreamCheckResult(false, error.message ?: "No se pudo comprobar el enlace.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun isMediaMime(type: String): Boolean =
        type.startsWith("video/") || type.startsWith("audio/") ||
            type in setOf("application/vnd.apple.mpegurl", "application/x-mpegurl", "application/dash+xml")
}
