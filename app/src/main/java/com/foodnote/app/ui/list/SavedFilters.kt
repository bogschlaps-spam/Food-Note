package com.foodnote.app.ui.list

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Un filtre nommé que l'utilisateur peut réappliquer en un toucher. */
data class SavedFilter(
    val name: String,
    val category: String?,
    val maxPrice: Long?,
    val maxDistanceKm: Int?,
    val favoritesOnly: Boolean,
)

/** Stockage local (préférences de l'appli) des filtres enregistrés. */
class SavedFilterStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("foodnote_prefs", Context.MODE_PRIVATE)

    fun load(): List<SavedFilter> = try {
        val array = JSONArray(prefs.getString(KEY, "[]") ?: "[]")
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            SavedFilter(
                name = o.getString("name"),
                category = if (o.has("category")) o.getString("category") else null,
                maxPrice = if (o.has("maxPrice")) o.getLong("maxPrice") else null,
                maxDistanceKm = if (o.has("maxDistanceKm")) o.getInt("maxDistanceKm") else null,
                favoritesOnly = o.optBoolean("favoritesOnly", false),
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun save(filters: List<SavedFilter>) {
        val array = JSONArray()
        filters.forEach { f ->
            val o = JSONObject()
            o.put("name", f.name)
            f.category?.let { o.put("category", it) }
            f.maxPrice?.let { o.put("maxPrice", it) }
            f.maxDistanceKm?.let { o.put("maxDistanceKm", it) }
            o.put("favoritesOnly", f.favoritesOnly)
            array.put(o)
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private companion object {
        const val KEY = "saved_filters"
    }
}
