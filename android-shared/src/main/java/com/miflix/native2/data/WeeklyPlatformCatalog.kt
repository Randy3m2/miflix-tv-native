package com.miflix.native2.data

import com.miflix.native2.BuildConfig
import com.miflix.native2.model.MediaSummary
import org.json.JSONObject

internal data class WeeklyPlatformShelf(
    val id: String, val title: String, val items: List<MediaSummary>, val ranks: Map<String, Int>
)

internal suspend fun weeklyPlatformCatalog(
    provider: String,
    region: String,
    language: String,
    accessToken: String
): List<WeeklyPlatformShelf> {
    val endpoint = BuildConfig.SUPABASE_URL.trimEnd('/') + "/functions/v1/brunio-catalog"
    val payload = JSONObject()
        .put("action", "weekly-platform")
        .put("provider", if (provider == "hbo") "max" else provider)
        .put("region", region)
        .put("language", language.substringBefore('-'))
    val response = Http.text(
        endpoint, "POST",
        mapOf("apikey" to BuildConfig.SUPABASE_KEY, "Authorization" to "Bearer $accessToken"),
        payload.toString()
    )
    val shelves = JSONObject(response).optJSONArray("shelves") ?: return emptyList()
    return (0 until shelves.length()).map { index ->
        val shelf = shelves.getJSONObject(index)
        val items = shelf.getJSONArray("items")
        val ranks = mutableMapOf<String, Int>()
        val media = (0 until items.length()).map { i ->
            val item = items.getJSONObject(i)
            MediaSummary(
                id = item.getInt("id"), type = item.getString("type"), title = item.getString("title"),
                overview = item.optString("overview"),
                backdrop = item.optString("backdrop").takeUnless { item.isNull("backdrop") },
                poster = item.optString("poster").takeUnless { item.isNull("poster") },
                rating = item.optDouble("rating", 0.0), year = item.optString("year"),
                releaseDate = item.optString("date")
            ).also { title ->
                ranks[title.cloudId] = item.optInt("weeklyRank", i + 1)
            }
        }
        WeeklyPlatformShelf(shelf.getString("id"), shelf.getString("title"), media, ranks)
    }
}
