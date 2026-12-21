package com.foodnote.app.data

import com.foodnote.app.util.LatLng
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class SearchResult(val label: String, val point: LatLng)

/**
 * Recherche d'adresses via Nominatim (OpenStreetMap), gratuit et sans clé.
 * Règles d'usage respectées : une requête à la fois, déclenchée par l'utilisateur
 * (pas d'autocomplétion), avec un User-Agent identifiant l'application.
 */
object GeoSearch {
    suspend fun search(query: String): Result<List<SearchResult>> = withContext(Dispatchers.IO) {
        try {
            val url = URL(
                "https://nominatim.openstreetmap.org/search?format=json&limit=6&accept-language=fr&q=" +
                    URLEncoder.encode(query, "UTF-8"),
            )
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("User-Agent", "FoodNote/1.0 (application Android)")
            try {
                if (connection.responseCode != 200) error("HTTP ${connection.responseCode}")
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                val array = JSONArray(text)
                val results = (0 until array.length()).map { i ->
                    val item = array.getJSONObject(i)
                    SearchResult(
                        label = item.getString("display_name"),
                        point = LatLng(item.getString("lat").toDouble(), item.getString("lon").toDouble()),
                    )
                }
                Result.success(results)
            } finally {
                connection.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
