package com.miflix.native2.data

import org.json.JSONObject

internal data class CarouselFactsRP269(val genre:String?,val duration:String?,val certificate:String?) {
    companion object {
        fun parse(body:JSONObject,series:Boolean,locale:String):CarouselFactsRP269 {
            val genre=body.optJSONArray("genres")?.optJSONObject(0)?.optString("name")?.takeIf {it.isNotBlank()}
            val mins=if(series) body.optJSONArray("episode_run_time")?.optInt(0) ?: 0 else body.optInt("runtime")
            val duration=when {
                mins>=60 -> listOfNotNull("${mins/60} h",if(mins%60!=0) "${mins%60} min" else null).joinToString(" ")
                mins>0 -> "$mins min"
                else -> null
            }
            val ratings=body.optJSONObject(if(series) "content_ratings" else "release_dates")?.optJSONArray("results")
            val byCountry=mutableMapOf<String,String>()
            for(i in 0 until (ratings?.length() ?: 0)) {
                val country=ratings?.optJSONObject(i) ?: continue
                val dates=country.optJSONArray("release_dates")
                val rating=if(series) country.optString("rating") else (0 until (dates?.length() ?: 0))
                    .mapNotNull {dates?.optJSONObject(it)?.optString("certification")}
                    .firstOrNull {it.isNotBlank() && it!="null"}.orEmpty()
                if(rating.isNotBlank() && rating!="null") byCountry[country.optString("iso_3166_1")]=rating
            }
            val regions=listOf(locale.substringAfter('-',"").uppercase(),"US")
            return CarouselFactsRP269(genre,duration,regions.firstNotNullOfOrNull {byCountry[it]})
        }
    }
}
