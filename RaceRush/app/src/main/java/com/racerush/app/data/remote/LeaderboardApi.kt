package com.racerush.app.data.remote

import com.racerush.app.domain.model.LeaderboardEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Puntaje tal como se guarda en el servicio remoto. */
data class RemoteScore(val trackId: Int, val entry: LeaderboardEntry)

/**
 * Cliente REST de la tabla global de tiempos, sobre la API REST de Cloud Firestore.
 *
 * Se configura en `local.properties` con `firestore.projectId` y `firestore.apiKey`.
 * Si no está configurado, [isConfigured] es false y la app usa solo la tabla local (Room).
 */
class LeaderboardApi(
    private val projectId: String,
    private val apiKey: String
) {
    val isConfigured: Boolean get() = projectId.isNotBlank() && apiKey.isNotBlank()

    private val collectionUrl: String
        get() = "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/leaderboard"

    /** GET: descarga los puntajes publicados. */
    suspend fun fetchScores(): List<RemoteScore> = withContext(Dispatchers.IO) {
        val body = request("GET", "$collectionUrl?pageSize=300&key=$apiKey", null)
        val docs = JSONObject(body).optJSONArray("documents") ?: return@withContext emptyList()
        (0 until docs.length()).mapNotNull { i ->
            val f = docs.getJSONObject(i).optJSONObject("fields") ?: return@mapNotNull null
            runCatching {
                RemoteScore(
                    trackId = f.getJSONObject("trackId").getString("integerValue").toInt(),
                    entry = LeaderboardEntry(
                        player = f.getJSONObject("player").getString("stringValue"),
                        carName = f.optJSONObject("car")?.optString("stringValue").orEmpty(),
                        timeMs = f.getJSONObject("timeMs").getString("integerValue").toLong()
                    )
                )
            }.getOrNull()
        }
    }

    /** POST: publica un nuevo tiempo. */
    suspend fun submit(score: RemoteScore) = withContext(Dispatchers.IO) {
        val fields = JSONObject()
            .put("trackId", JSONObject().put("integerValue", score.trackId.toString()))
            .put("player", JSONObject().put("stringValue", score.entry.player))
            .put("car", JSONObject().put("stringValue", score.entry.carName))
            .put("timeMs", JSONObject().put("integerValue", score.entry.timeMs.toString()))
        request("POST", "$collectionUrl?key=$apiKey", JSONObject().put("fields", fields).toString())
        Unit
    }

    private fun request(method: String, url: String, json: String?): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.setRequestProperty("Accept", "application/json")
            if (json != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            if (code !in 200..299) throw java.io.IOException("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private companion object { const val TIMEOUT_MS = 8000 }
}
