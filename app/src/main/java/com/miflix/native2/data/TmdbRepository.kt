package com.miflix.native2.data

import com.miflix.native2.model.CastMember
import com.miflix.native2.model.EpisodeSummary
import com.miflix.native2.model.MediaDetails
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.TrailerSummary
import com.miflix.native2.model.ReleaseNotice
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

class TmdbRepository internal constructor(var token:String,private val fetchRP141:suspend (String,Map<String,String>)->String) {
    constructor(token:String):this(token,{url,headers->Http.text(url,headers=headers)})
    var language: String = "en-US"
    private val base = "https://api.themoviedb.org/3"

    private val carouselCache=java.util.Collections.synchronizedMap(object:LinkedHashMap<String,CarouselFactsRP269>() {
        override fun removeEldestEntry(eldest:MutableMap.MutableEntry<String,CarouselFactsRP269>?)=size>160
    })
    internal suspend fun carouselFactsRP269(item:MediaSummary):CarouselFactsRP269 {
        val locale=language
        val key="$locale:${item.cloudId}"
        carouselCache.get(key)?.let {return it}
        val series=item.type=="series"
        return withContext(Dispatchers.Default) {
            val body=get("/${if(series) "tv" else "movie"}/${item.id}",mapOf("language" to locale,
                "append_to_response" to if(series) "content_ratings" else "release_dates"))
            CarouselFactsRP269.parse(body,series,locale).also {carouselCache.put(key,it)}
        }
    }
    private val browseLogos=linkedMapOf<String,String?>()
    suspend fun browseLogo(item: MediaSummary): String? {
        val key="$language:${item.cloudId}"
        if(browseLogos.containsKey(key)) return browseLogos[key]
        val a=get("/${if(item.type=="series") "tv" else "movie"}/${item.id}/images",mapOf("include_image_language" to "${language.substringBefore('-')},en,null")).optJSONArray("logos")
        val rows=(0 until (a?.length() ?: 0)).mapNotNull {a?.optJSONObject(it)}
        val logo=rows.sortedBy {if(it.optString("iso_639_1")==language.substringBefore('-')) 0 else 1}.firstOrNull()?.optString("file_path")?.takeIf {it.isNotBlank()}?.let {image(it,"w500")}
        if(browseLogos.size>=60) browseLogos.remove(browseLogos.keys.first())
        browseLogos[key]=logo
        return logo
    }
    private val filterCreditsCache=linkedMapOf<String,List<JSONObject>>()
    suspend fun filterPeople(query: String): List<CatalogPerson> {
        val a=get("/search/person",mapOf("query" to query.trim(),"include_adult" to "false")).optJSONArray("results") ?: return emptyList()
        return (0 until a.length()).map { a.getJSONObject(it) }.filter { !it.optBoolean("adult") }.map { x ->
            val known=x.optJSONArray("known_for") ?: org.json.JSONArray()
            CatalogPerson(x.getInt("id"),x.getString("name"),image(x.optString("profile_path"),"w185"),
                (0 until known.length()).map { known.getJSONObject(it).let { k -> k.optString("title").ifBlank { k.optString("name") } } }.filter { it.isNotBlank() }.take(3).joinToString(" · "),x.optString("known_for_department"))
        }
    }
    internal data class PersonInfoRP289(val biography:String,val birthday:String,val birthplace:String,val department:String)
    internal suspend fun personInfoRP289(personId:Int):PersonInfoRP289 {
        require(personId>0)
        val body=get("/person/$personId",mapOf("language" to language))
        val bio=body.optString("biography").ifBlank {
            if(language.startsWith("en")) "" else get("/person/$personId",mapOf("language" to "en-US")).optString("biography")
        }
        return PersonInfoRP289(bio,body.optString("birthday").takeUnless {it=="null"}.orEmpty(),body.optString("place_of_birth").takeUnless {it=="null"}.orEmpty(),body.optString("known_for_department"))
    }
    suspend fun actorCredits(personId:Int):List<MediaSummary> = personCreditsRP141(personId,"actor")
    internal suspend fun personCreditsRP141(personId:Int,role:String="actor"):List<MediaSummary> {
        require(personId>0)
        val locale=language
        val body=get("/person/$personId/combined_credits",mapOf("language" to locale))
        return PersonFilmographyRP141.rows(body,personId,role)
            .map {mapItem(it,if(it.optString("media_type")=="tv") "series" else "movie")}
            .distinctBy {it.cloudId}.sortedByDescending {it.popularity}
    }

    suspend fun filterGenres(type: String): List<CatalogGenre> {
        val a=get("/genre/${if(type=="series") "tv" else "movie"}/list").getJSONArray("genres")
        return (0 until a.length()).map { a.getJSONObject(it).let { x -> CatalogGenre(x.getInt("id"),x.getString("name")) } }
    }
    private suspend fun filterCredits(person: CatalogPerson,type: String,director: Boolean): List<JSONObject> {
        val key="$language:${person.id}:$type:$director"
        filterCreditsCache[key]?.let { return it }
        val data=get("/person/${person.id}/${if(type=="series") "tv" else "movie"}_credits")
        val a=data.optJSONArray(if(director) "crew" else "cast") ?: org.json.JSONArray()
        val rows=(0 until a.length()).map { a.getJSONObject(it) }
            .filter { !it.optBoolean("adult") && (!director || it.optString("job")=="Director") }
            .distinctBy { it.getInt("id") }
        if(filterCreditsCache.size>=12) filterCreditsCache.remove(filterCreditsCache.keys.first())
        filterCreditsCache[key]=rows
        return rows
    }
    suspend fun customCatalog(filter: CustomCatalogFilter,page: Int): CustomCatalogPage {
        filter.validate();require(page in 1..500)
        val tv=filter.type=="series"
        val sort=when(filter.sort) { "rating" -> "vote_average.desc";"newest" -> if(tv) "first_air_date.desc" else "primary_release_date.desc";else -> "popularity.desc" }
        if(filter.actor==null && filter.director==null) {
            val params=linkedMapOf("include_adult" to "false","sort_by" to sort,"page" to page.toString(),"vote_average.gte" to filter.minimumRating.toString())
            filter.genre?.let { params["with_genres"]=it.id.toString() }
            val field=if(tv) "first_air_date" else "primary_release_date"
            if(filter.fromYear.isNotBlank()) params["$field.gte"]="${filter.fromYear}-01-01"
            if(filter.toYear.isNotBlank()) params["$field.lte"]="${filter.toYear}-12-31"
            val result=get("/discover/${if(tv) "tv" else "movie"}",params)
            return CustomCatalogPage(parseList(result,filter.type,20),page<minOf(result.optInt("total_pages"),500))
        }
        // A crew credit alone is insufficient: explicitly require job == Director.
        val cast=filter.actor?.let { filterCredits(it,filter.type,false) }
        val crew=filter.director?.let { filterCredits(it,filter.type,true) }
        val allowed=crew?.map { it.getInt("id") }?.toSet()
        val dateField=if(tv) "first_air_date" else "release_date"
        val rows=(cast ?: crew.orEmpty()).filter { x ->
            val date=x.optString(dateField);val year=date.take(4).toIntOrNull()
            val genres=x.optJSONArray("genre_ids") ?: org.json.JSONArray()
            (cast==null || allowed==null || x.getInt("id") in allowed) &&
                (filter.genre==null || (0 until genres.length()).any { genres.optInt(it)==filter.genre.id }) &&
                (filter.fromYear.isBlank() || year!=null && year>=filter.fromYear.toInt()) &&
                (filter.toYear.isBlank() || year!=null && year<=filter.toYear.toInt()) &&
                x.optDouble("vote_average",0.0)>=filter.minimumRating
        }.sortedWith(when(filter.sort) {
            "rating" -> compareByDescending<JSONObject> { it.optDouble("vote_average",0.0) }.thenByDescending { it.optDouble("popularity",0.0) }
            "newest" -> compareByDescending<JSONObject> { it.optString(dateField) }
            else -> compareByDescending<JSONObject> { it.optDouble("popularity",0.0) }
        }.thenBy { it.getInt("id") })
        return CustomCatalogPage(rows.drop((page-1)*20).take(20).map { mapItem(it,filter.type) },rows.size>page*20)
    }

    private val franchiseIds=mutableMapOf<String,Pair<List<Int>,List<Int>>>()
    private suspend fun franchiseMetadata(brand: String): Pair<List<Int>,List<Int>> = coroutineScope {
        franchiseIds[brand]?.let { return@coroutineScope it }
        require(brand in listOf("marvel","dc"))
        val names=if(brand=="marvel") listOf("Marvel Studios","Marvel Entertainment","Marvel Television","Marvel Animation") else listOf("DC Entertainment","DC Films","DC Studios")
        val companies=names.map { name -> async {
            val a=get("/search/company",mapOf("query" to name)).optJSONArray("results") ?: org.json.JSONArray()
            (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("name").equals(name,true) }.map { it.getInt("id") }
        } }
        val word=if(brand=="marvel") "marvel comics" else "dc comics"
        val a=get("/search/keyword",mapOf("query" to word)).optJSONArray("results") ?: org.json.JSONArray()
        val keywords=(0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("name").equals(word,true) }.map { it.getInt("id") }
        val result=companies.awaitAll().flatten().distinct() to keywords.distinct()
        require(result.first.isNotEmpty() || result.second.isNotEmpty()) { "Franchise metadata unavailable" }
        franchiseIds[brand]=result;result
    }
    private val curatedFranchisePagesRP29=PlaybackLinkCache<String,CustomCatalogPage>(32) {System.currentTimeMillis()}
    private suspend fun curatedFranchiseRP29(brand:String,type:String,page:Int):CustomCatalogPage=coroutineScope {
        val locale=language
        val key="$locale:$brand:$type:$page"
        curatedFranchisePagesRP29.get(key)?.let {return@coroutineScope it}
        val entries=FranchiseCatalogRP29.entries(brand,type)
        val selected=entries.drop((page-1)*25).take(25)
        var failed=false
        val rows=selected.chunked(5).flatMap {batch -> batch.map {entry -> async {
            try {
                val tv=type=="series"
                val result=get("/search/${if(tv) "tv" else "movie"}",mapOf("language" to locale,
                    "query" to entry.title,"include_adult" to "false",
                    (if(tv) "first_air_date_year" else "primary_release_year") to entry.year.toString()))
                val a=result.optJSONArray("results") ?: org.json.JSONArray()
                val matched=(0 until a.length()).map {a.getJSONObject(it)}.firstOrNull {
                    !it.optBoolean("adult") && it.optString(if(tv) "first_air_date" else "release_date").take(4)==entry.year.toString() &&
                    listOf(it.optString(if(tv) "original_name" else "original_title"),it.optString(if(tv) "name" else "title"))
                        .any {name -> val actual=FlexibleSearch.normalize(name);val wanted=FlexibleSearch.normalize(entry.title);actual==wanted || (brand=="star_wars" && actual.removePrefix("star wars ")==wanted.removePrefix("star wars "))}
                }
                if(matched==null) failed=true
                matched?.let {mapItem(it,type)}
            } catch(e:CancellationException) {throw e} catch(_:Exception) {failed=true;null}
        }}.awaitAll().filterNotNull()}
        if(selected.isNotEmpty() && rows.isEmpty()) throw IllegalStateException("Franchise catalog unavailable; please retry")
        val result=CustomCatalogPage(rows.distinctBy {it.cloudId},page*25<entries.size)
        if(!failed) curatedFranchisePagesRP29.put(key,result)
        result
    }
    suspend fun franchiseCatalog(brand: String,type: String,page: Int): CustomCatalogPage = coroutineScope {
        require(page in 1..500 && type in listOf("movie","series"))
        if(FranchiseCatalogRP29.curated(brand)) return@coroutineScope curatedFranchiseRP29(brand,type,page)
        val (companies,keywords)=franchiseMetadata(brand)
        val filters=buildList {
            if(companies.isNotEmpty()) add("with_companies" to companies.joinToString("|"))
            if(keywords.isNotEmpty()) add("with_keywords" to keywords.joinToString("|"))
        }
        val pages=filters.map { (key,value) -> async {
            val result=get("/discover/${if(type=="series") "tv" else "movie"}",mapOf(key to value,"include_adult" to "false","sort_by" to "popularity.desc","page" to page.toString()))
            CustomCatalogPage(parseList(result,type,20),page<minOf(result.optInt("total_pages"),500))
        } }.awaitAll()
        CustomCatalogPage(pages.flatMap { it.items }.distinctBy { it.cloudId }.sortedByDescending { it.popularity },pages.any { it.hasMore })
    }

    suspend fun directorPerson(name: String): DirectorPerson? {
        val a=get("/search/person",mapOf("query" to name,"include_adult" to "false")).optJSONArray("results") ?: return null
        val people=(0 until a.length()).map { a.getJSONObject(it) }
        val person=people.filter { it.optString("name").equals(name,true) && !it.optBoolean("adult") }
            .sortedWith(compareByDescending<JSONObject> { it.optString("known_for_department")=="Directing" }.thenByDescending { it.optDouble("popularity") }).firstOrNull() ?: return null
        return DirectorPerson(person.getInt("id"),person.getString("name"),image(person.optString("profile_path"),"w185"))
    }
    suspend fun directedMovies(people: List<DirectorPerson>): List<MediaSummary> = coroutineScope {
        people.map { person -> async {
            val crew=get("/person/${person.id}/movie_credits").optJSONArray("crew") ?: org.json.JSONArray()
            (0 until crew.length()).map { crew.getJSONObject(it) }.filter { it.optString("job")=="Director" && !it.optBoolean("adult") }
                .map { mapItem(it,"movie") }
        } }.awaitAll().flatten().distinctBy { it.cloudId }.filter { it.poster!=null || it.backdrop!=null }
            .sortedByDescending { it.popularity }
    }

    private suspend fun get(path: String, params: Map<String, String> = emptyMap()): JSONObject {
        val all = LinkedHashMap(params)
        if (!all.containsKey("language")) all["language"] = language
        val credential = token.trim()
        if (credential.isBlank()) throw IllegalStateException("TMDB is not configured")
        if (!credential.startsWith("eyJ")) all["api_key"] = credential
        val query = all.entries.joinToString("&") { (k, v) ->
            URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
        }
        val headers = if (credential.startsWith("eyJ")) mapOf("Authorization" to "Bearer $credential") else emptyMap()
        return JSONObject(fetchRP141("$base$path?$query",headers))
    }

    // Theme keywords describe the subject, unlike title searches for "Christmas".
    suspend fun seasonal(theme: String): List<MediaSummary> {
        val keyword=when(theme) { "halloween" -> "halloween"; "christmas" -> "christmas"; else -> null }
        if(keyword!=null) {
            val matches=get("/search/keyword",mapOf("query" to keyword)).optJSONArray("results")
            val ids=(0 until (matches?.length() ?: 0)).mapNotNull { i -> matches?.optJSONObject(i) }
                .filter { it.optString("name").equals(keyword,ignoreCase=true) }.map { it.optInt("id") }.filter { it>0 }
            if(ids.isNotEmpty()) {
                val rows=parseList(get("/discover/movie",mapOf("with_keywords" to ids.joinToString("|"),
                    "include_adult" to "false","sort_by" to "popularity.desc")),"movie",20)
                if(rows.isNotEmpty()) return rows
            }
        }
        if(theme=="christmas") return emptyList()
        return discoverMovieGenre(SeasonalProgramming.genre(theme),pages=1,limit=20)
    }

    private val kidsChecks=linkedMapOf<String,Pair<Long,Boolean>>()
    private val kidsPermits=Semaphore(4)
    suspend fun kidsAllowed(item: MediaSummary): Boolean {
        val key=item.cloudId
        kidsChecks[key]?.takeIf { System.currentTimeMillis()-it.first<24*60*60*1000L }?.let { return it.second }
        return kidsPermits.withPermit {
            kidsChecks[key]?.takeIf { System.currentTimeMillis()-it.first<24*60*60*1000L }?.let { return@withPermit it.second }
            try {
                val series=item.type=="series"
                if(!series && item.type!="movie") return@withPermit false
                val j=get("/${if(series) "tv" else "movie"}/${item.id}",mapOf("append_to_response" to if(series) "content_ratings" else "release_dates"))
                val g=j.optJSONArray("genres")
                val genres=(0 until (g?.length() ?: 0)).map { g!!.getJSONObject(it).optInt("id") }.toIntArray()
                val ratings=mutableListOf<String>()
                val all=j.optJSONObject(if(series) "content_ratings" else "release_dates")?.optJSONArray("results")
                for(i in 0 until (all?.length() ?: 0)) {
                    val country=all!!.getJSONObject(i)
                    if(country.optString("iso_3166_1")!="US") continue
                    if(series) country.optString("rating").takeIf {it.isNotBlank()}?.let {ratings.add(it)}
                    else {
                        val dates=country.optJSONArray("release_dates")
                        for(n in 0 until (dates?.length() ?: 0)) dates!!.getJSONObject(n).optString("certification").takeIf {it.isNotBlank()}?.let {ratings.add(it)}
                    }
                }
                val allowed=KidsContentPolicy.allows(j.optBoolean("adult"),series,genres,ratings.toTypedArray())
                if(kidsChecks.size>=200) kidsChecks.remove(kidsChecks.keys.first())
                kidsChecks[key]=System.currentTimeMillis() to allowed
                allowed
            } catch(e: CancellationException) { throw e }
            catch(_: Exception) { false } // Missing/unavailable rating never admits a title.
        }
    }
    suspend fun kidsFilter(rows: List<MediaSummary>): List<MediaSummary> = coroutineScope {
        rows.distinctBy {it.cloudId}.map { item -> async { if(kidsAllowed(item)) item else null } }.awaitAll().filterNotNull()
    }
    suspend fun kidsCatalog(series: Boolean): List<MediaSummary> = kidsPageRP264(series,1).rows
    internal suspend fun kidsPageRP264(series:Boolean,page:Int):GenreSlice {
        require(page in 1..500)
        val params=linkedMapOf("include_adult" to "false","sort_by" to "popularity.desc","with_genres" to if(series) "10762" else "16|10751")
        if(!series) {params["certification_country"]="US";params["certification.lte"]="PG"}
        val response=get("/discover/${if(series) "tv" else "movie"}",params+("page" to page.toString()))
        val rows=parseList(response,if(series) "series" else "movie",20)
        return GenreSlice(kidsFilter(rows),page<response.optInt("total_pages",page).coerceAtMost(500))
    }

    suspend fun trending(): List<MediaSummary> = parseList(get("/trending/all/week"), limit = 20)
    suspend fun popularMovies(): List<MediaSummary> = parseList(get("/movie/popular"), "movie", 20)
    suspend fun popularSeries(): List<MediaSummary> = parseList(get("/tv/popular"), "series", 20)
    suspend fun topRatedMovies(): List<MediaSummary> = parseList(get("/movie/top_rated"), "movie", 20)
    suspend fun nowPlayingMovies(): List<MediaSummary> = parseList(get("/movie/now_playing"),"movie",20)
    suspend fun topRatedSeries(): List<MediaSummary> = parseList(get("/tv/top_rated"),"series",20)
    private val tasteKeywords=linkedMapOf<String,Set<Int>>()
    private suspend fun keywordIds(item:MediaSummary):Set<Int> {
        tasteKeywords[item.cloudId]?.let {return it}
        val j=get("/${if(item.type=="series") "tv" else "movie"}/${item.id}/keywords")
        val a=j.optJSONArray(if(item.type=="series") "results" else "keywords") ?: org.json.JSONArray()
        val ids=(0 until a.length()).map {a.getJSONObject(it).optInt("id")}.filter {it>0}.toSet()
        if(tasteKeywords.size>=80) tasteKeywords.remove(tasteKeywords.keys.first())
        tasteKeywords[item.cloudId]=ids;return ids
    }
    suspend fun tasteMatches(seed:MediaSummary,traits:Set<String>,maxCandidates:Int=16):List<MediaSummary> = coroutineScope {
        val original=details(seed)
        val keys=keywordIds(seed)
        val candidates=recommendations(seed).filter {it.cloudId!=seed.cloudId}.take(maxCandidates.coerceIn(1,16))
        val gate=Semaphore(3)
        candidates.map {candidate ->async {gate.withPermit {
            try {
                val d=details(candidate)
                if("action" in traits && 28 !in d.genreIds) return@withPermit null
                val sharedKeys=if(traits.any {it in setOf("themes","plot","ending","pace")}) keywordIds(candidate).intersect(keys).size else 0
                val acting=if("acting" in traits) d.cast.count {c ->c.id>0 && original.cast.any {it.id==c.id}} else 0
                val visual=if("visual" in traits) d.cinematographers.intersect(original.cinematographers.toSet()).size else 0
                val score=sharedKeys*2+acting*3+visual*5+if("action" in traits) 5 else 0
                if(score>0) candidate to score else null
            } catch(e:CancellationException) {throw e} catch(_:Exception) {null}
        }}}.awaitAll().filterNotNull().sortedWith(compareByDescending<Pair<MediaSummary,Int>> {it.second}.thenByDescending {it.first.rating}).map {it.first}
    }

    private val moodCache=linkedMapOf<String,Pair<Long,List<MediaSummary>>>()
    internal suspend fun assistantDiscoverRP150(plan:AssistantPlanRP150):List<MediaSummary> {
        plan.checked()
        if(plan.query.isNotBlank()) return search(plan.query).filter {it.type=="movie"}
        val params=linkedMapOf("language" to language,"include_adult" to "false","sort_by" to "popularity.desc","vote_count.gte" to "20")
        if(plan.genres.isNotEmpty()) params["with_genres"]=plan.genres.joinToString(",")
        if(plan.minutes>0) {params["with_runtime.gte"]="1";params["with_runtime.lte"]=plan.minutes.toString()}
        if(plan.minMinutes>0) params["with_runtime.gte"]=plan.minMinutes.toString()
        if(plan.decade>0) {params["primary_release_date.gte"]="${plan.decade}-01-01";params["primary_release_date.lte"]="${plan.decade+9}-12-31"}
        if(plan.keyword.isNotBlank()) {
            val keywords=get("/search/keyword",mapOf("query" to plan.keyword)).optJSONArray("results")
            val keyword=(0 until (keywords?.length() ?: 0)).mapNotNull {keywords?.optJSONObject(it)}.firstOrNull {it.optString("name").equals(plan.keyword,true)}
                ?: return emptyList()
            params["with_keywords"]=keyword.getInt("id").toString()
        }
        params["primary_release_date.lte"]=minOf(params["primary_release_date.lte"] ?: "9999-12-31",java.time.LocalDate.now().toString())
        return parseList(get("/discover/movie",params),"movie",20)
    }

    suspend fun moodPage(mood:String,page:Int,period:IntRange?=null,best:Boolean=false):GenreSlice {
        require(page in 1..500)
        require(mood in setOf("christmas","halloween","quick","marathon","meaningful","background","comfort","family","twist","happy","sad","documentary","cozy","romantic","adrenaline","mindbending","nostalgia"))
        val locale=language
        val tv=mood in setOf("quick","marathon","background")
        val params=linkedMapOf("include_adult" to "false","sort_by" to "popularity.desc","vote_count.gte" to "100")
        params[if(tv) "first_air_date.lte" else "primary_release_date.lte"]=java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(java.util.Date())
        when(mood) {
            "christmas" -> {params["with_keywords"]=christmasKeywords();params["vote_count.gte"]="10"}
            "halloween" -> params["with_genres"]="27"
            "quick" -> {params["with_runtime.gte"]="1";params["with_runtime.lte"]="30"}
            "happy","cozy" -> {params["with_genres"]="35|10751";params["without_genres"]="27,53"}
            "sad" -> {params["with_genres"]="18";params["vote_average.gte"]="7"}
            "documentary" -> params["with_genres"]="99"
            "romantic" -> params["with_genres"]="10749"
            "adrenaline" -> params["with_genres"]="28|12"
            "mindbending" -> params["with_genres"]="878,9648"
            "nostalgia" -> {params["primary_release_date.lte"]="1999-12-31";params["vote_average.gte"]="7"}
            "background" -> params["with_genres"]="35"
            "meaningful" -> {params["with_genres"]="18|99";params["vote_average.gte"]="7.5"}
            "comfort" -> {params["with_genres"]="35|10749";params["without_genres"]="27,53"}
            "family" -> {params["with_genres"]="10751";params["certification_country"]="US";params["certification.lte"]="PG"}
            "twist" -> params["with_genres"]="9648,53"
        }
        if(best) params["sort_by"]="vote_average.desc"
        if(period!=null) {
            val field=if(tv) "first_air_date" else "primary_release_date"
            params["$field.gte"]="${period.first}-01-01"
            params["$field.lte"]=minOf(params.getValue("$field.lte"),"${period.last}-12-31")
        }
        val response=get("/discover/${if(tv) "tv" else "movie"}",params+mapOf("page" to page.toString(),"language" to locale))
        return GenreSlice(parseList(response,if(tv) "series" else "movie",20),page<response.optInt("total_pages",page).coerceAtMost(500))
    }
    suspend fun moodPicks(mood:String,pageStart:Int=1):List<MediaSummary> {
        val key="$language:$mood:$pageStart"
        moodCache[key]?.takeIf {System.currentTimeMillis()-it.first<30*60*1000L}?.let {return it.second}
        val first=moodPage(mood,pageStart)
        val result=(first.rows+if(first.hasMore) moodPage(mood,pageStart+1).rows else emptyList()).distinctBy {it.cloudId}
        if(moodCache.size>=16) moodCache.remove(moodCache.keys.first())
        moodCache[key]=System.currentTimeMillis() to result
        return result
    }

    private val previewCache=linkedMapOf<String,List<TrailerSummary>>()
    suspend fun previewTrailers(item: MediaSummary): List<TrailerSummary> {
        val locale=language
        val key="$locale:${item.cloudId}"
        previewCache[key]?.let {return it}
        val path="/${if(item.type=="series") "tv" else "movie"}/${item.id}/videos"
        fun parse(j: JSONObject): List<TrailerSummary> {
            val a=j.optJSONArray("results") ?: return emptyList()
            return (0 until a.length()).mapNotNull {i ->
                val v=a.getJSONObject(i);val id=v.optString("key")
                if(v.optString("site")!="YouTube" || !id.matches(Regex("[a-zA-Z0-9_-]{11}")) || v.optString("type") !in setOf("Trailer","Teaser")) null
                else TrailerSummary(v.optString("name"),id,"YouTube",v.optString("type"),v.optBoolean("official"))
            }.sortedWith(compareByDescending<TrailerSummary> {it.official}.thenByDescending {it.type=="Trailer"})
        }
        var rows=parse(get(path,mapOf("language" to locale)))
        if(rows.isEmpty() && !locale.startsWith("en")) rows=parse(get(path,mapOf("language" to "en-US")))
        if(previewCache.size>=48) previewCache.remove(previewCache.keys.first())
        if(rows.isNotEmpty()) previewCache[key]=rows
        return rows
    }

    suspend fun search(query: String,searchLocale:String=language): List<MediaSummary> =
        parseList(get("/search/multi", mapOf("query" to query,"language" to searchLocale,"include_adult" to "false")), limit = 40)

    // Resolve subject words separately from translated titles and actor names.
    internal suspend fun topicRP269(term:String,locale:String):List<MediaSummary> = coroutineScope {
        val word=when(term) {
            "zombie","zombies","zombi","zombis","muertos vivientes" -> "zombie"
            "vampiros","vampiro","vampires" -> "vampire"
            "tiburones","tiburon","sharks" -> "shark"
            "dinosaurios","dinosaurio","dinosaurs" -> "dinosaur"
            "fantasmas","fantasma","ghosts" -> "ghost"
            else -> term
        }
        val id=platformKeywordIds(word)
        if(id.isBlank()) return@coroutineScope emptyList()
        listOf("movie","tv").map {kind -> async {
            try {
                val result=get("/discover/$kind",mapOf("with_keywords" to id.toString(),
                    "sort_by" to "popularity.desc","language" to locale,"include_adult" to "false"))
                parseList(result,if(kind=="tv") "series" else "movie")
            } catch(e:CancellationException) {throw e} catch(_:Exception) {emptyList<MediaSummary>()}
        }}.awaitAll().flatten().sortedByDescending {it.popularity}
    }

    private val peopleCacheRP81=linkedMapOf<String,Pair<Long,PeopleSearchRP81>>()
    internal suspend fun searchPeopleRP81(query:SearchQueryRP81,locale:String=language):PeopleSearchRP81 = coroutineScope {
        val text=query.query
        if(text.length<3) return@coroutineScope PeopleSearchRP81()
        val key="$locale:${query.role}:${query.mediaType}:$text"
        peopleCacheRP81[key]?.takeIf {System.currentTimeMillis()-it.first<5*60_000L}?.let {return@coroutineScope it.second}
        val candidates=mutableListOf<JSONObject>()
        val scores=mutableMapOf<String,Int>()
        val phonetic=SearchQueryRP81.phoneticName(text)
        fun score(person:JSONObject):Int {
            val name=person.optString("name")
            return scores.getOrPut(name) {maxOf(FlexibleSearch.score(name,text),FlexibleSearch.score(
                SearchQueryRP81.phoneticName(name),phonetic).coerceAtMost(900))}
        }
        suspend fun lookup(name:String) {
            val rows=get("/search/person",mapOf("query" to name,"language" to locale,"include_adult" to "false")).optJSONArray("results") ?: return
            candidates.addAll((0 until rows.length()).map {rows.getJSONObject(it)}.filter {!it.optBoolean("adult")})
        }
        lookup(text)
        val words=text.split(' ').filter {it.length>=3}
        // Surname/first-name lookups can recover a misspelled full name, but must still
        // pass the full-name score before any credits are fetched. At most two retries.
        for(variant in listOfNotNull(words.lastOrNull(),words.firstOrNull()).distinct().filter {it!=text}.take(2)) {
            if(candidates.any {score(it)>=750}) break
            lookup(variant)
        }
        val ordered=candidates.distinctBy {it.optInt("id")}.filter {it.optInt("id")>0 && score(it)>=700}
            .sortedWith(compareByDescending<JSONObject> {score(it)}.thenByDescending {
                when(query.role) {"director" -> it.optString("known_for_department")=="Directing";"actor" -> it.optString("known_for_department")=="Acting";else -> true}
            }.thenByDescending {it.optDouble("popularity")})
        val best=ordered.firstOrNull()?.let {score(it)} ?: 0
        val chosen=ordered.filter {score(it)>=best-40}.take(2)
        val rows=chosen.map {person ->async {
            val body=get("/person/${person.getInt("id")}/combined_credits",mapOf("language" to locale))
            val cast=if(query.role!="director") body.optJSONArray("cast") else null
            val crew=if(query.role!="actor") body.optJSONArray("crew") else null
            val credits=(0 until (cast?.length() ?: 0)).map {cast!!.getJSONObject(it)}+
                (0 until (crew?.length() ?: 0)).map {crew!!.getJSONObject(it)}.filter {it.optString("job")=="Director"}
            credits.filter {credit ->
                val media=credit.optString("media_type")
                val genres=credit.optJSONArray("genre_ids")
                val talk=media=="tv" && (0 until (genres?.length() ?: 0)).any {genres!!.optInt(it) in setOf(10763,10767)}
                !credit.optBoolean("adult") && !talk && media in setOf("movie","tv") &&
                    (query.mediaType=="all" || query.mediaType==if(media=="tv") "series" else "movie")
            }.map {mapItem(it,if(it.optString("media_type")=="tv") "series" else "movie")}
        }}.awaitAll().flatten().distinctBy {it.cloudId}.filter {it.poster!=null || it.backdrop!=null}
            .sortedWith(compareByDescending<MediaSummary> {it.popularity}.thenByDescending {it.rating}).take(120)
        val result=PeopleSearchRP81(rows,best)
        if(peopleCacheRP81.size>=16) peopleCacheRP81.remove(peopleCacheRP81.keys.first())
        peopleCacheRP81[key]=System.currentTimeMillis() to result
        result
    }

    suspend fun discoverGenre(genreId: Int): List<MediaSummary> = discoverMovieGenre(genreId, "popularity.desc", 1, 20)

    suspend fun discoverMovieGenre(genreId: Int, sortBy: String = "popularity.desc", pages: Int = 3, limit: Int = 50): List<MediaSummary> =
        discoverPaged(
            path = "/discover/movie",
            type = "movie",
            baseParams = mapOf("with_genres" to genreId.toString(), "sort_by" to sortBy, "vote_count.gte" to if (sortBy.startsWith("vote_average")) "150" else "0"),
            pages = pages,
            limit = limit
        )

    suspend fun discoverTvGenre(genreId: Int, sortBy: String = "popularity.desc", pages: Int = 3, limit: Int = 50): List<MediaSummary> =
        discoverPaged(
            path = "/discover/tv",
            type = "series",
            baseParams = mapOf("with_genres" to genreId.toString(), "sort_by" to sortBy, "vote_count.gte" to if (sortBy.startsWith("vote_average")) "100" else "0"),
            pages = pages,
            limit = limit
        )

    data class GenreSlice(val rows: List<MediaSummary>,val hasMore: Boolean)
    private val christmasPages=PlaybackLinkCache<String,GenreSlice>(24) {System.currentTimeMillis()}
    private val platformKeywordCache=PlaybackLinkCache<String,String>(12) {System.currentTimeMillis()}
    private suspend fun platformKeywordIds(keyword: String): String =
        platformKeywordCache.get(keyword) ?: run {
            val found=get("/search/keyword",mapOf("query" to keyword)).optJSONArray("results")
            val ids=(0 until (found?.length() ?: 0)).mapNotNull { found?.optJSONObject(it) }
                .filter { it.optString("name").equals(keyword,ignoreCase=true) }
                .map { it.optInt("id") }.filter { it>0 }
            ids.joinToString("|").also { platformKeywordCache.put(keyword,it) }
        }

    private suspend fun christmasKeywords() =
        platformKeywordIds("christmas").also { check(it.isNotEmpty()) {"Christmas keyword unavailable"} }

    suspend fun christmasPage(page: Int): GenreSlice {
        require(page in 1..500)
        val locale=language
        val key="$locale:$page"
        christmasPages.get(key)?.let {return it}
        val keywords=christmasKeywords()
        val today=java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(java.util.Date())
        val result=get("/discover/movie",mapOf("language" to locale,"with_keywords" to keywords,
            "include_adult" to "false","sort_by" to "vote_average.desc","vote_count.gte" to "100",
            "primary_release_date.lte" to today,"page" to page.toString()))
        val slice=GenreSlice(parseList(result,"movie",20),page<result.optInt("total_pages",page).coerceAtMost(500))
        christmasPages.put(key,slice)
        return slice
    }
    private val novelaPages=linkedMapOf<String,Pair<Long,GenreSlice>>()
    /** Spanish-language novelas: exact requested anchors plus related titles and paged soaps. */
    suspend fun novelaPage(page:Int):GenreSlice=coroutineScope {
        require(page in 1..500)
        val locale=language;val key="$locale:$page"
        novelaPages[key]?.takeIf {System.currentTimeMillis()-it.first<6*60*60_000L}?.let {return@coroutineScope it.second}
        val discover=async {get("/discover/tv",mapOf("language" to locale,"with_genres" to "10766","with_original_language" to "es",
            "include_adult" to "false","sort_by" to "popularity.desc","vote_count.gte" to "5","page" to page.toString()))}
        val anchors=if(page==1) listOf(
            Triple("Pasión de gavilanes",2003,11250),Triple("Café con aroma de mujer",2021,0),
            Triple("Sin senos no hay paraíso",2008,0),Triple("Yo soy Betty, la fea",1999,16286),
            Triple("Tierra de reyes",2014,0),Triple("Café con aroma de mujer",1994,16961)
        ).map {entry ->async {
            try {
                if(entry.third>0) mapItem(get("/tv/${entry.third}",mapOf("language" to locale)),"series")
                else {
                    val found=get("/search/tv",mapOf("language" to locale,"query" to entry.first,"first_air_date_year" to entry.second.toString(),"include_adult" to "false")).optJSONArray("results") ?: org.json.JSONArray()
                    val exact=(0 until found.length()).map {found.getJSONObject(it)}.firstOrNull {
                        !it.optBoolean("adult") && it.optString("first_air_date").take(4)==entry.second.toString() &&
                        FlexibleSearch.normalize(it.optString("original_name",it.optString("name")))==FlexibleSearch.normalize(entry.first)
                    }
                    exact?.let {mapItem(it,"series")}
                }
            } catch(e:CancellationException) {throw e} catch(_:Exception) {null}
        }}.awaitAll().filterNotNull() else emptyList()
        val related=if(page==1) listOf(11250,16286).map {id ->async {
            try {val a=get("/tv/$id/recommendations",mapOf("language" to locale,"page" to "1")).optJSONArray("results") ?: org.json.JSONArray()
                (0 until a.length()).map {a.getJSONObject(it)}.filter {it.optString("original_language")=="es" && !it.optBoolean("adult")}.map {mapItem(it,"series")}
            } catch(e:CancellationException) {throw e} catch(_:Exception) {emptyList<MediaSummary>()}
        }}.awaitAll().flatten() else emptyList()
        val response=try {discover.await()} catch(e:CancellationException) {throw e} catch(e:Exception) {if(anchors.isEmpty() && related.isEmpty()) throw e else JSONObject().put("results",org.json.JSONArray()).put("total_pages",page+1)}
        val slice=GenreSlice((anchors+related+parseList(response,"series",20)).distinctBy {it.cloudId},page<response.optInt("total_pages",page).coerceAtMost(500))
        if(novelaPages.size>=16) novelaPages.remove(novelaPages.keys.first())
        novelaPages[key]=System.currentTimeMillis() to slice
        slice
    }
    suspend fun tasteActors(query:String=""):List<DirectorPerson> {
        val locale=language
        val response=if(query.isBlank()) get("/person/popular",mapOf("language" to locale,"page" to "1"))
            else get("/search/person",mapOf("language" to locale,"query" to query.trim().take(80),"include_adult" to "false","page" to "1"))
        val a=response.optJSONArray("results") ?: org.json.JSONArray()
        return (0 until a.length()).map {a.getJSONObject(it)}.filter {!it.optBoolean("adult") && it.optString("known_for_department")=="Acting"}
            .map {DirectorPerson(it.getInt("id"),it.getString("name"),image(it.optString("profile_path"),"w185"))}.take(20)
    }
    /** Five requested comfort comedies lead the first page; discovery supplies more. */
    suspend fun comfortComedyPage(page:Int):GenreSlice=coroutineScope {
        require(page in 1..500)
        val locale=language
        val cacheKey="$locale:comfort_comedies:$page"
        homeShelfPages.get(cacheKey)?.let {return@coroutineScope it}
        val discovery=async {
            try {Result.success(get("/discover/tv",mapOf("language" to locale,"with_genres" to "35",
                "without_genres" to "16,10762","with_origin_country" to "US|GB",
                "include_adult" to "false","sort_by" to "popularity.desc",
                "vote_count.gte" to "100","page" to page.toString())))} catch(e:CancellationException) {throw e} catch(e:Exception) {Result.failure<JSONObject>(e)}
        }
        val anchors=if(page==1) listOf("Seinfeld" to 1989,"The Big Bang Theory" to 2007,
            "Friends" to 1994,"The Office" to 2005,"Ted Lasso" to 2020).map { (title,year) -> async {
            try {
                val results=get("/search/tv",mapOf("language" to locale,"query" to title,
                    "first_air_date_year" to year.toString(),"include_adult" to "false")).optJSONArray("results") ?: org.json.JSONArray()
                (0 until results.length()).map {results.getJSONObject(it)}.firstOrNull {
                    !it.optBoolean("adult") && it.optString("first_air_date").take(4)==year.toString() &&
                    FlexibleSearch.normalize(it.optString("original_name"))==FlexibleSearch.normalize(title)
                }?.let {mapItem(it,"series")}
            } catch(e:CancellationException) {throw e} catch(_:Exception) {null}
        }}.awaitAll().filterNotNull() else emptyList()
        val response=try {discovery.await().getOrThrow()} catch(e:CancellationException) {throw e} catch(e:Exception) {
            if(anchors.isEmpty()) throw e
            JSONObject().put("results",org.json.JSONArray()).put("total_pages",page+1)
        }
        val result=GenreSlice((anchors+parseList(response,"series",20)).distinctBy {it.cloudId},
            page<response.optInt("total_pages",page).coerceAtMost(500))
        // Retry incomplete anchor lookups instead of caching an incomplete featured lineup.
        if(page!=1 || anchors.size==5) homeShelfPages.put(cacheKey,result)
        result
    }
    private val homeShelfPages=PlaybackLinkCache<String,GenreSlice>(48) {System.currentTimeMillis()}
    fun pageableHomeShelf(key: String): Boolean=key in TvHomeCatalogRP262.byKey || key in setOf("comfort_comedies","novelas","movies","series","ranked_movies","top","best_series","now_playing",
        "rewatch_favorites","romance_picks","korean_picks","classic_picks","action","scifi","comedy","thrillers","horror_movies","christmas_movies","seasonal","because_you_watched","coming_soon_home")
    suspend fun homeShelfPage(key: String,page: Int,seed: String,theme: String): GenreSlice = coroutineScope {
        require(page in 1..500)
        if(key=="comfort_comedies") return@coroutineScope comfortComedyPage(page)
        if(key=="novelas") return@coroutineScope novelaPage(page)
        if(key=="christmas_movies" || (key=="seasonal" && theme=="christmas")) return@coroutineScope christmasPage(page)
        val locale=language
        val themeRow=TvHomeCatalogRP262.byKey[key]
        val today=java.time.LocalDate.now().toString()
        val cacheKey=if(themeRow!=null) "$locale:$key:$page:$today" else "$locale:$key:$page:$seed:$theme"
        homeShelfPages.get(cacheKey)?.let {return@coroutineScope it}
        suspend fun part(path: String,type: String,filters: Map<String,String> = emptyMap()): GenreSlice {
            val params=linkedMapOf("language" to locale,"page" to page.toString(),"include_adult" to "false")
            params.putAll(filters)
            val result=get(path,params)
            return GenreSlice(parseList(result,type,20),page<result.optInt("total_pages",page).coerceAtMost(500))
        }
        fun genre(id: Int)=mapOf("with_genres" to "$id","sort_by" to "popularity.desc")
        val slice=if(themeRow!=null) {
            if(themeRow.series) part("/discover/tv","series",themeRow.filters(today))
            else part("/discover/movie","movie",themeRow.filters(today))
        } else when(key) {
            "movies","ranked_movies" -> part("/movie/popular","movie")
            "series" -> part("/tv/popular","series")
            "top" -> part("/movie/top_rated","movie")
            "best_series" -> part("/tv/top_rated","series")
            "now_playing" -> part("/movie/now_playing","movie")
            "la_vega" -> part("/discover/movie","movie",genre(10752))
            "action" -> part("/discover/movie","movie",genre(28))
            "scifi" -> part("/discover/movie","movie",genre(878))
            "comedy" -> part("/discover/movie","movie",genre(35))
            "thrillers" -> part("/discover/movie","movie",genre(53))
            "horror_movies" -> part("/discover/movie","movie",genre(27))
            "romance_picks" -> part("/discover/movie","movie",genre(10749)+mapOf("vote_average.gte" to "6","vote_count.gte" to "80"))
            "korean_picks" -> part("/discover/tv","series",genre(18)+mapOf("with_original_language" to "ko","vote_average.gte" to "6","vote_count.gte" to "80"))
            "classic_picks" -> part("/discover/movie","movie",mapOf("primary_release_date.lte" to "1999-12-31","sort_by" to "vote_average.desc","vote_count.gte" to "500"))
            "because_you_watched" -> {
                val id=seed.substringAfterLast(':').toIntOrNull()
                if(id==null) GenreSlice(emptyList(),false)
                else part("/${if(seed.contains(":series:")) "tv" else "movie"}/$id/recommendations",if(seed.contains(":series:")) "series" else "movie")
            }
            "seasonal" -> {
                if(theme=="halloween") {
                    val matches=get("/search/keyword",mapOf("query" to "halloween")).optJSONArray("results")
                    val ids=(0 until (matches?.length() ?: 0)).mapNotNull {matches?.optJSONObject(it)}
                        .filter {it.optString("name").equals("halloween",true)}.map {it.optInt("id")}.filter {it>0}
                    check(ids.isNotEmpty()) {"Halloween keyword unavailable"}
                    part("/discover/movie","movie",mapOf("with_keywords" to ids.joinToString("|"),"sort_by" to "popularity.desc"))
                } else part("/discover/movie","movie",genre(SeasonalProgramming.genre(theme)))
            }
            "rewatch_favorites","coming_soon_home" -> {
                val format=java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US)
                val start=format.format(java.util.Calendar.getInstance().apply {add(java.util.Calendar.DAY_OF_YEAR,1)}.time)
                val end=format.format(java.util.Calendar.getInstance().apply {add(java.util.Calendar.MONTH,12)}.time)
                val movies=async {if(key=="rewatch_favorites") part("/movie/top_rated","movie") else part("/discover/movie","movie",
                    mapOf("primary_release_date.gte" to start,"primary_release_date.lte" to end,"sort_by" to "popularity.desc"))}
                val shows=async {if(key=="rewatch_favorites") part("/tv/top_rated","series") else part("/discover/tv","series",
                    mapOf("first_air_date.gte" to start,"first_air_date.lte" to end,"sort_by" to "popularity.desc"))}
                val m=movies.await();val t=shows.await()
                val combined=if(key==TvHomeCatalogRP262.UPCOMING) {
                    (0 until maxOf(m.rows.size,t.rows.size)).flatMap {index ->
                        listOfNotNull(m.rows.getOrNull(index),t.rows.getOrNull(index))
                    }
                } else (m.rows+t.rows).filter {it.rating>=8.0}
                GenreSlice(combined.distinctBy {it.cloudId},m.hasMore || t.hasMore)
            }
            else -> GenreSlice(emptyList(),false)
        }
        homeShelfPages.put(cacheKey,slice)
        slice
    }
    suspend fun genrePage(movieGenreId: Int,tvGenreId: Int,page: Int): GenreSlice = coroutineScope {
        require(page in 1..500)
        suspend fun part(series: Boolean,genre: Int): Pair<List<MediaSummary>,Boolean> {
            if(genre<=0) return emptyList<MediaSummary>() to false
            val j=get("/discover/${if(series) "tv" else "movie"}",mapOf("with_genres" to genre.toString(),
                "sort_by" to "popularity.desc","include_adult" to "false","page" to page.toString()))
            return parseList(j,if(series) "series" else "movie",20) to (page<j.optInt("total_pages",page).coerceAtMost(500))
        }
        val movies=async {part(false,movieGenreId)};val shows=async {part(true,tvGenreId)}
        val m=movies.await();val t=shows.await()
        GenreSlice((m.first+t.first).distinctBy {it.cloudId}.sortedByDescending {it.popularity},m.second || t.second)
    }

    suspend fun discoverGenreMixed(movieGenreId: Int, tvGenreId: Int, limit: Int = 50): List<MediaSummary> = coroutineScope {
        val movies = async { discoverMovieGenre(movieGenreId, pages = 2, limit = 35) }
        val tv = async { discoverTvGenre(tvGenreId, pages = 2, limit = 35) }
        (movies.await() + tv.await())
            .distinctBy { it.cloudId }
            .sortedByDescending { it.popularity }
            .take(limit)
    }

    suspend fun discoverProvider(providerId: Int, region: String = "US"): List<MediaSummary> = discoverProviders(listOf(providerId), region)

    suspend fun discoverProviders(providerIds: List<Int>, region: String = "US"): List<MediaSummary> =
        discoverProviderType(providerIds, "movie", region = region, sortBy = "popularity.desc", limit = 20)

    private val platformDiscoverSlots = Semaphore(6)

    suspend fun discoverProviderType(
        providerIds: List<Int>,
        type: String,
        region: String = "US",
        sortBy: String = "popularity.desc",
        genreId: Int? = null,
        pages: Int = 1,
        limit: Int = 20,
        releasedSince: String? = null,
        christmas: Boolean = false,
        topic: String? = null,
        minimumVotes: Int? = null,
        maximumVotes: Int? = null,
        maximumRuntime: Int? = null
    ): List<MediaSummary> {
        val kind = if (type == "series") "tv" else "movie"
        val params = linkedMapOf("sort_by" to sortBy, "include_adult" to "false")
        if(providerIds.isNotEmpty()) {
            params["with_watch_providers"] = providerIds.joinToString("|")
            params["watch_region"] = region
            params["with_watch_monetization_types"] = "flatrate"
        }
        if(christmas) params["with_keywords"] = christmasKeywords()
        if(topic != null) {
            val ids = platformKeywordIds(topic)
            if(ids.isBlank()) return emptyList()
            params["with_keywords"] = ids
        }
        val date = if (kind == "tv") "first_air_date" else "primary_release_date"
        val today = java.time.LocalDate.now()
        params["$date.lte"] = today.toString()
        genreId?.let {
            params["with_genres"] = it.toString()
            if (sortBy == "$date.desc") params["$date.gte"] = today.minusYears(1).toString()
        }
        releasedSince?.let { params["$date.gte"] = it }
        if (sortBy.startsWith("vote_average")) params["vote_count.gte"] = if (kind == "movie") "100" else "75"
        minimumVotes?.let { params["vote_count.gte"] = it.toString() }
        maximumVotes?.let { params["vote_count.lte"] = it.toString() }
        maximumRuntime?.let { params["with_runtime.lte"] = it.toString() }
        return discoverPaged("/discover/$kind", if (kind == "tv") "series" else "movie", params, pages, limit, platformDiscoverSlots)
    }

    suspend fun platformRecommendations(
        candidates: List<MediaSummary>, providers: List<Int>, region: String, known: Set<String>
    ): List<MediaSummary> = coroutineScope {
        candidates.take(20).map { item ->
            async {
                if(item.cloudId in known) item else try {
                    val type = if(item.type=="series") "tv" else "movie"
                    val offers = get("/$type/${item.id}/watch/providers").optJSONObject("results")
                        ?.optJSONObject(region)?.optJSONArray("flatrate")
                    item.takeIf { (0 until (offers?.length() ?: 0)).any { index ->
                        (offers?.optJSONObject(index)?.optInt("provider_id") ?: -1) in providers
                    } }
                } catch(e: CancellationException) {
                    throw e
                } catch(_: Exception) {
                    null
                }
            }
        }.awaitAll().filterNotNull()
    }

    suspend fun moviesByYear(year: Int, limit: Int = 50): List<MediaSummary> = discoverPaged(
        "/discover/movie",
        "movie",
        mapOf("primary_release_year" to year.toString(), "sort_by" to "popularity.desc"),
        pages = 3,
        limit = limit
    )

    suspend fun catalogByYear(year: Int, category: String): List<MediaSummary> {
        val tv=category=="series"
        val params=mutableMapOf((if(tv) "first_air_date_year" else "primary_release_year") to year.toString(),"sort_by" to "popularity.desc")
        if(category=="documentary") params["with_genres"]="99"
        return discoverPaged(if(tv) "/discover/tv" else "/discover/movie",if(tv) "series" else "movie",params,3,50)
    }

    suspend fun nationalGeographic(): List<MediaSummary> = coroutineScope {
        val tv=async { discoverPaged("/discover/tv","series",mapOf("with_networks" to "43|6750","sort_by" to "popularity.desc"),3,50) }
        val companies=get("/search/company",mapOf("query" to "National Geographic")).optJSONArray("results")
        val ids=if(companies==null) emptyList() else (0 until companies.length()).map { companies.getJSONObject(it) }
            .filter { it.optString("name").contains("National Geographic",ignoreCase=true) }.map { it.getInt("id") }
        val movies=if(ids.isEmpty()) emptyList() else discoverPaged("/discover/movie","movie",mapOf("with_companies" to ids.joinToString("|"),"sort_by" to "popularity.desc"),3,50)
        (tv.await()+movies).distinctBy { it.cloudId }
    }

    private suspend fun discoverPaged(
        path: String,
        type: String,
        baseParams: Map<String, String>,
        pages: Int,
        limit: Int,
        permits: Semaphore? = null
    ): List<MediaSummary> = coroutineScope {
        (1..pages.coerceIn(1, 5)).map { page ->
            async {
                val params = LinkedHashMap(baseParams).apply { put("page", page.toString()) }
                val pageData = if(permits == null) get(path,params) else permits.withPermit { get(path,params) }
                parseList(pageData,type,20)
            }
        }.awaitAll().flatten().distinctBy { it.cloudId }.take(limit)
    }

    private val animeLayouts = java.util.concurrent.ConcurrentHashMap<Int, AnimeSeasonLayout>()
    internal fun displayEpisode(showId: Int, season: Int, episode: Int): Pair<Int, Int> =
        animeLayouts[showId]?.coordinate(season, episode) ?: (season to episode)

    internal fun displaySeason(showId: Int, season: Int, episode: Int): Int =
        if (AbsoluteEpisodeRP102.enabled(showId)) 1 else displayEpisode(showId, season, episode).first

    internal fun usesAnimeLayout(showId: Int): Boolean = animeLayouts.containsKey(showId)

    internal suspend fun browseSeason(item: MediaSummary, season: Int): List<EpisodeSummary> {
        val layout = animeLayouts[item.id] ?: run {
            // Populate the mapping if this screen was entered directly from a saved episode.
            if (item.type == "series") details(item)
            animeLayouts[item.id]
        }
        return if (layout == null) season(item.id, season)
        else if (season !in 1..layout.counts.size) emptyList()
        else season(item.id, 1).filter { it.displaySeason == season }
    }

    private suspend fun animeLayout(showId: Int, details: JSONObject): AnimeSeasonLayout? {
        if (AbsoluteEpisodeRP102.enabled(showId)) return null
        val seasons = details.optInt("number_of_seasons")
        val episodes = details.optInt("number_of_episodes")
        AnimeSeasonLayout.known(showId, seasons, episodes)?.let { return it }
        val genres = details.optJSONArray("genres")
        val animation = (0 until (genres?.length() ?: 0)).any { genres?.optJSONObject(it)?.optInt("id") == 16 }
        if (seasons != 1 || episodes !in 2..1000 || !animation || details.optString("original_language") != "ja") return null
        // A provider error or an ambiguous alternative must leave the canonical catalog intact.
        return try {
            kotlinx.coroutines.withTimeoutOrNull(3500L) {
                val index = get("/tv/$showId/episode_groups")
                val groups = AnimeSeasonLayout.groupIds(index, episodes).map { id ->
                    AnimeSeasonLayout.fromAiredGroups(get("/tv/episode_group/$id"), episodes)
                }.filterNotNull().distinct()
                groups.singleOrNull()
            }
        } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
    }

    private val detailCache=linkedMapOf<String,Pair<Long,MediaDetails>>()
    suspend fun details(item: MediaSummary): MediaDetails {
        val detailKey="$language:${item.cloudId}"
        detailCache[detailKey]?.takeIf {System.currentTimeMillis()-it.first<30*60*1000L}?.let {return it.second}

        val kind = if (item.type == "series") "tv" else "movie"
        val j = get("/$kind/${item.id}", mapOf("append_to_response" to "external_ids,credits,images", "include_image_language" to "${language.substringBefore('-')},en,null"))
        val ext = j.optJSONObject("external_ids")
        val imdb = if (kind == "movie") j.optString("imdb_id") else ext?.optString("imdb_id")
        val genres = j.optJSONArray("genres")?.let { a ->
            (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() } }
        } ?: emptyList()

        val runtime = if (kind == "movie") {
            val mins = j.optInt("runtime", 0)
            if (mins > 0) "${mins / 60}h ${mins % 60}m" else if(language.startsWith("es")) "Película" else "Movie"
        } else {
            val mins = j.optJSONArray("episode_run_time")?.optInt(0, 0) ?: 0
            if (mins > 0) "${mins}m ${if(language.startsWith("es")) "por episodio" else "episodes"}" else "${j.optInt("number_of_seasons", 0)} ${if(language.startsWith("es")) "temporadas" else "seasons"}"
        }

        val release = if (kind == "movie") j.optString("release_date") else j.optString("first_air_date")
        val origin = if (kind == "movie") {
            j.optJSONArray("production_countries")?.let { a ->
                (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() } }.take(2).joinToString(", ")
            }.orEmpty()
        } else {
            j.optJSONArray("origin_country")?.let { a ->
                (0 until a.length()).map { i -> a.optString(i) }.filter { it.isNotBlank() }.joinToString(", ")
            }.orEmpty()
        }
        val originalLanguage = j.optString("original_language").uppercase(Locale.US)

        val cast = j.optJSONObject("credits")?.optJSONArray("cast")?.let { a ->
            (0 until minOf(a.length(), 10)).mapNotNull { i ->
                val x = a.optJSONObject(i) ?: return@mapNotNull null
                val name = x.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                CastMember(
                    id = x.optInt("id"),
                    name = name,
                    character = x.optString("character"),
                    profile = image(x.optString("profile_path"), "w185")
                )
            }
        } ?: emptyList()

        val logos=j.optJSONObject("images")?.optJSONArray("logos")
        val logoRows=(0 until (logos?.length() ?: 0)).mapNotNull {logos?.optJSONObject(it)}
        val logo=logoRows.sortedBy {if(it.optString("iso_639_1")==language.substringBefore('-')) 0 else 1}.firstOrNull()?.optString("file_path")?.let {image(it,"w500")}

        val displayLayout = if (kind == "tv") animeLayout(item.id, j) else null
        if (displayLayout != null) animeLayouts[item.id] = displayLayout
        else if (kind == "tv") animeLayouts.remove(item.id)

        return MediaDetails(
            summary = item,
            imdbId = imdb?.takeIf { it.isNotBlank() },
            runtimeText = runtime,
            runtimeMinutes = if(kind=="movie") j.optInt("runtime",0) else j.optJSONArray("episode_run_time")?.optInt(0,0) ?: 0,
            genreIds = j.optJSONArray("genres")?.let {a -> (0 until a.length()).map {a.getJSONObject(it).optInt("id")} } ?: emptyList(),
            cinematographers = j.optJSONObject("credits")?.optJSONArray("crew")?.let {a -> (0 until a.length()).map {a.getJSONObject(it)}.filter {it.optString("job")=="Director of Photography"}.map {it.optString("name")}.distinct()} ?: emptyList(),
            directors = j.optJSONObject("credits")?.optJSONArray("crew")?.let {a -> (0 until a.length()).map {a.getJSONObject(it)}.filter {it.optString("job")=="Director"}.map {it.optString("name")}.distinct()} ?: emptyList(),
            genres = genres,
            seasonCount = displayLayout?.counts?.size ?: if(kind=="tv" && AbsoluteEpisodeRP102.enabled(item.id)) 1 else j.optInt("number_of_seasons", 0),
            releaseInfo = release.take(4).ifBlank { item.year },
            releaseDate = release,
            originCountry = origin,
            originalLanguage = originalLanguage,
            cast = cast,
            directorCast = DetailPeopleRP18.directors(j.optJSONObject("credits")) {image(it,"w185")},
            logo = logo,
            originalTitle = j.optString(if(kind=="movie") "original_title" else "original_name")
        ).also {if(detailCache.size>=64) detailCache.remove(detailCache.keys.first());detailCache[detailKey]=System.currentTimeMillis() to it}
    }

    private val absoluteLockRP102=Mutex()
    private val absoluteCacheRP102=linkedMapOf<String,Pair<Long,List<EpisodeSummary>>>()
    suspend fun season(showId:Int,season:Int):List<EpisodeSummary> =
        if(AbsoluteEpisodeRP102.enabled(showId) && season>0) completeAnimeRP102(showId) else rawSeasonRP102(showId,season).let { rows ->
            animeLayouts[showId]?.let { layout -> rows.map(layout::decorate) } ?: rows
        }

    private suspend fun completeAnimeRP102(showId:Int):List<EpisodeSummary> = absoluteLockRP102.withLock {
        val locale=language
        val key="$locale:$showId"
        absoluteCacheRP102[key]?.takeIf {System.currentTimeMillis()-it.first<6*60*60*1000L}?.let {return@withLock it.second}
        val rows=withContext(Dispatchers.IO) {
            val data=get("/tv/$showId",mapOf("language" to locale))
            val seasons=data.optJSONArray("seasons") ?: error("No anime seasons available")
            val numbers=(0 until seasons.length()).mapNotNull {i ->seasons.optJSONObject(i)?.optInt("season_number")?.takeIf {it>0}}.distinct().sorted()
            val permits=Semaphore(3)
            val all=coroutineScope {numbers.map {number ->async {permits.withPermit {rawSeasonRP102(showId,number,locale)}}}.awaitAll().flatten()}
            AbsoluteEpisodeRP102.flatten(showId,all)
        }
        if(absoluteCacheRP102.size>=4) absoluteCacheRP102.remove(absoluteCacheRP102.keys.first())
        absoluteCacheRP102[key]=System.currentTimeMillis() to rows
        rows
    }

    suspend fun absoluteNumberRP102(showId:Int,season:Int,episode:Int):Int? =
        if(!AbsoluteEpisodeRP102.enabled(showId)) null else completeAnimeRP102(showId).firstOrNull {it.season==season && it.episode==episode}?.absoluteEpisodeRP102

    internal suspend fun assistantEnglishSeasonRP157(showId:Int,season:Int)=rawSeasonRP102(showId,season,"en-US")

    private suspend fun rawSeasonRP102(showId: Int, season: Int,locale:String=language): List<EpisodeSummary> {
        val j = get("/tv/$showId/season/$season",mapOf("language" to locale))
        val a = j.optJSONArray("episodes") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val x = a.optJSONObject(i) ?: return@mapNotNull null
            EpisodeSummary(
                season = season,
                episode = x.optInt("episode_number", i + 1),
                title = x.optString("name", (if(language.startsWith("es")) "Episodio ${i + 1}" else "Episode ${i + 1}")),
                overview = x.optString("overview"),
                still = image(x.optString("still_path"), "w500"),
                rating = x.optDouble("vote_average", 0.0),
                airDate = x.optString("air_date"),
                runtimeMinutesRP150=x.optInt("runtime",0)
            )
        }
    }

    private val randomSeasons=linkedMapOf<Int,Pair<Long,List<Pair<Int,Int>>>>()
    suspend fun randomEpisode(item: MediaSummary,exclude: Pair<Int,Int>?=null): EpisodeSummary {
        require(item.type=="series")
        if(AbsoluteEpisodeRP102.enabled(item.id)) {
            val today=java.time.LocalDate.now().toString()
            val all=season(item.id,1).filter {RandomEpisodePolicy.aired(it.airDate,today)}
            return all.filterNot {it.season==exclude?.first && it.episode==exclude?.second}.ifEmpty {all}.random()
        }
        val now=System.currentTimeMillis()
        val today=java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(java.util.Date())
        val seasons=randomSeasons[item.id]?.takeIf {now-it.first<6*60*60*1000L}?.second ?: run {
            val all=get("/tv/${item.id}").optJSONArray("seasons") ?: org.json.JSONArray()
            val available=(0 until all.length()).mapNotNull {index ->
                val row=all.optJSONObject(index) ?: return@mapNotNull null
                val number=row.optInt("season_number");val count=row.optInt("episode_count");val date=row.optString("air_date")
                if(RandomEpisodePolicy.season(number,count,date,today)) number to count else null
            }
            if(randomSeasons.size>=12) randomSeasons.remove(randomSeasons.keys.first())
            randomSeasons[item.id]=now to available;available
        }
        val remaining=seasons.toMutableList()
        while(remaining.isNotEmpty()) {
            val total=remaining.sumOf {it.second}
            val draw=kotlin.random.Random.nextInt(total)
            val pickedSeason=remaining[RandomEpisodePolicy.indexForDraw(remaining.map {it.second}.toIntArray(),draw)].first
            val aired=season(item.id,pickedSeason).filter {RandomEpisodePolicy.aired(it.airDate,today)}
            val choices=aired.filterNot {it.season==exclude?.first && it.episode==exclude.second}
            if(choices.isNotEmpty()) return choices.random()
            remaining.removeAll {it.first==pickedSeason}
            if(remaining.isEmpty() && aired.isNotEmpty()) return aired.random()
        }
        error(if(language.startsWith("es")) "No hay episodios estrenados disponibles" else "No aired episodes available")
    }

    private val summaryCache=linkedMapOf<String,Pair<Long,MediaSummary>>()
    suspend fun byCloudId(cloudId: String): MediaSummary? {
        val summaryKey="$language:$cloudId"
        summaryCache[summaryKey]?.takeIf {System.currentTimeMillis()-it.first<30*60*1000L}?.let {return it.second}
        val m = Regex("^tmdb:(movie|series):(\\d+)$").find(cloudId) ?: return null
        val type = m.groupValues[1]
        val id = m.groupValues[2].toIntOrNull() ?: return null
        val kind = if (type == "series") "tv" else "movie"
        val j = get("/$kind/$id")
        return mapItem(j, type).also {if(summaryCache.size>=128) summaryCache.remove(summaryCache.keys.first());summaryCache[summaryKey]=System.currentTimeMillis() to it}
    }

    suspend fun comingSoon(type: String): List<MediaSummary> {
        val format=java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US)
        val nextDay=java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR,1) }
        val nextYear=java.util.Calendar.getInstance().apply { add(java.util.Calendar.MONTH,12) }
        val start=format.format(nextDay.time)
        val end=format.format(nextYear.time)
        val field=if(type=="series") "first_air_date" else "primary_release_date"
        return parseList(get("/discover/${if(type=="series") "tv" else "movie"}",mapOf("$field.gte" to start,"$field.lte" to end,"sort_by" to "popularity.desc","include_adult" to "false")),type,20)
    }
    private val discoveryCache=PlaybackLinkCache<String,List<MediaSummary>>(40) { System.currentTimeMillis() }
    private val spanishTitles=PlaybackLinkCache<String,String>(80) { System.currentTimeMillis() }
    suspend fun spanishTitle(item: MediaSummary): String {
        spanishTitles.get(item.cloudId)?.let { return it }
        val json=get("/${if(item.type=="series") "tv" else "movie"}/${item.id}",mapOf("language" to "es-ES"))
        val title=json.optString(if(item.type=="series") "name" else "title")
        if(title.isNotBlank()) spanishTitles.put(item.cloudId,title)
        return title
    }
    private val awardSlots=Semaphore(3)
    internal suspend fun awardCatalog(kind:String,year:Int=AwardSelections.latestYear(kind)):List<MediaSummary> {
        val locale=language
        val key="awards:v2:$year:$locale:$kind"
        discoveryCache.get(key)?.let {return it}
        val rows=coroutineScope {
            AwardSelections.entries(kind,year).map {entry ->async {awardSlots.withPermit {
                try {
                    val type=entry.type;val path=if(type=="series") "tv" else "movie"
                    val results=get("/search/$path",mapOf("query" to entry.title,"language" to "en-US","include_adult" to "false")).optJSONArray("results")
                    fun normalized(value:String)=java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFD)
                        .replace(Regex("\\p{M}+"),"").lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"),"").removeSuffix("themovie")
                    val expected=normalized(entry.title)
                    val matches=(0 until (results?.length() ?: 0)).mapNotNull {results?.optJSONObject(it)}.filter {x ->
                        !x.optBoolean("adult") && listOf(x.optString("title"),x.optString("name"),x.optString("original_title"),x.optString("original_name")).any {normalized(it)==expected}
                    }
                    val selected=matches.filter {x ->
                        val date=x.optString(if(type=="series") "first_air_date" else "release_date").take(4).toIntOrNull()
                        date!=null && date<=year && (type=="series" || date>=year-2)
                    }.maxByOrNull {it.optString(if(type=="series") "first_air_date" else "release_date")}
                    if(selected==null) null else {
                        val json=if(locale=="en-US") selected else get("/$path/${selected.getInt("id")}",mapOf("language" to locale))
                        mapItem(json,type).also {AwardSelections.register(it.id,entry)}
                    }
                } catch(e:CancellationException) {throw e} catch(_:Exception) {null}
            }}}.awaitAll().filterNotNull()
        }
        if(rows.isNotEmpty()) discoveryCache.put(key,rows)
        return rows
    }

    /** Action stars and war films, balanced so a popular actor cannot fill the whole shelf. */
    internal suspend fun laVegaMoviesRP85():List<MediaSummary> {
        val locale=language;val key="la-vega-rp85:$locale"
        discoveryCache.get(key)?.let {return it}
        val groups=coroutineScope {
            val actors=listOf("Jason Statham","Jean-Claude Van Damme","Dwayne Johnson").map {name ->async {
                try {
                    val people=filterPeople(name)
                    val actor=people.firstOrNull {FlexibleSearch.normalize(it.name)==FlexibleSearch.normalize(name)}
                    if(actor==null) emptyList() else parseList(get("/discover/movie",mapOf(
                        "language" to locale,"include_adult" to "false","with_cast" to actor.id.toString(),
                        "with_genres" to "28|53|10752","sort_by" to "popularity.desc","vote_count.gte" to "20")),"movie",12)
                } catch(e:CancellationException) {throw e} catch(_:Exception) {emptyList()}
            }}
            val war=async {
                try {discoverMovieGenre(10752,pages=1,limit=12)}
                catch(e:CancellationException) {throw e} catch(_:Exception) {emptyList()}
            }
            actors.awaitAll()+listOf(war.await())
        }
        val balanced=(0 until (groups.maxOfOrNull {it.size} ?: 0)).flatMap {index ->groups.mapNotNull {it.getOrNull(index)}}
            .distinctBy {it.cloudId}.filter {it.type=="movie"}.take(24)
        if(balanced.isNotEmpty() && language==locale) discoveryCache.put(key,balanced)
        return balanced
    }

    suspend fun familiarCatalog(kind: String): List<MediaSummary> {
        val locale=language
        val key="familiar:$locale:$kind"
        discoveryCache.get(key)?.let {return it}
        if(kind=="christmas") {
            val themed=try {seasonal("christmas")} catch(e:CancellationException) {throw e} catch(_:Exception) {emptyList()}
            val rows=if(themed.isNotEmpty()) themed else coroutineScope {
                listOf(771,10719,508965,5255,360920,1581,5825,508).map {id ->async {awardSlots.withPermit {
                    try {mapItem(get("/movie/$id",mapOf("language" to locale)),"movie")}
                    catch(e:CancellationException) {throw e} catch(_:Exception) {null}
                }}}.awaitAll().filterNotNull()
            }
            if(rows.isNotEmpty()) discoveryCache.put(key,rows)
            return rows
        }
        val type=if(kind=="kdrama") "series" else "movie"
        val params=linkedMapOf("language" to locale,"include_adult" to "false","sort_by" to "popularity.desc",
            "vote_count.gte" to "80","vote_average.gte" to "6")
        when(kind) {
            "romance" -> params["with_genres"]="10749"
            "horror" -> params["with_genres"]="27"
            "kdrama" -> {params["with_original_language"]="ko";params["with_genres"]="18"}
            "classics" -> {params["primary_release_date.lte"]="1999-12-31";params["sort_by"]="vote_average.desc";params["vote_count.gte"]="500"}
            else -> error("Unknown catalog")
        }
        val rows=parseList(get("/discover/${if(type=="series") "tv" else "movie"}",params),type,20)
        discoveryCache.put(key,rows)
        return rows
    }
    suspend fun recommendations(item: MediaSummary): List<MediaSummary> {
        val locale=language
        val key="recommend:$locale:${item.cloudId}"
        discoveryCache.get(key)?.let {return it}
        val rows=parseList(get("/${if(item.type == "series") "tv" else "movie"}/${item.id}/recommendations",mapOf("language" to locale)), item.type,20)
        discoveryCache.put(key,rows)
        return rows
    }

    suspend fun episodeInfo(item: MediaSummary, season: Int, episode: Int): EpisodeSummary? =
        season(item.id, season).firstOrNull { it.season==season && it.episode == episode }

    private val cardDatesCache=PlaybackLinkCache<String,Pair<String,String>>(500) {System.currentTimeMillis()}
    internal suspend fun cardDates(item:MediaSummary):Pair<String,String> {
        cardDatesCache.get(item.cloudId)?.let {return it}
        val json=get("/${if(item.type=="series") "tv" else "movie"}/${item.id}")
        val release=json.optString(if(item.type=="series") "first_air_date" else "release_date")
        val episode=if(item.type=="series") json.optJSONObject("last_episode_to_air")?.optString("air_date").orEmpty() else ""
        return (release to episode).also {cardDatesCache.put(item.cloudId,it)}
    }

    suspend fun latestRelease(item: MediaSummary): ReleaseNotice? {
        val j = get("/${if(item.type == "series") "tv" else "movie"}/${item.id}")
        if(item.type == "series") {
            val e = j.optJSONObject("last_episode_to_air") ?: return null
            val date = e.optString("air_date")
            if(date.isBlank() || date > java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())) return null
            return ReleaseNotice("${item.cloudId}:${e.optInt("id")}", item,
                "${if(language.startsWith("es")) "Nuevo episodio" else "New episode"}: S${e.optInt("season_number")} E${e.optInt("episode_number")} · ${e.optString("name")}", date)
        }
        val date = j.optString("release_date")
        if(date.isBlank() || date > java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())) return null
        return ReleaseNotice("${item.cloudId}:$date", item, "${if(language.startsWith("es")) "Estreno de película" else "Movie release"} · $date", date)
    }

    private fun parseList(j: JSONObject, forceType: String? = null, limit: Int = 20): List<MediaSummary> {
        val a = j.optJSONArray("results") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i ->
            val x = a.optJSONObject(i) ?: return@mapNotNull null
            val mediaType = forceType ?: when (x.optString("media_type")) {
                "tv" -> "series"
                "movie" -> "movie"
                else -> return@mapNotNull null
            }
            mapItem(x, mediaType)
        }.filter { it.backdrop != null || it.poster != null }.take(limit)
    }

    private fun mapItem(x: JSONObject, type: String): MediaSummary {
        val isSeries = type == "series"
        val title = if (isSeries) x.optString("name", x.optString("original_name")) else x.optString("title", x.optString("original_title"))
        val date = if (isSeries) x.optString("first_air_date") else x.optString("release_date")
        return MediaSummary(
            id = x.optInt("id"),
            type = type,
            title = title.ifBlank { if(language.startsWith("es")) "Sin título" else "Untitled" },
            overview = x.optString("overview"),
            backdrop = image(x.optString("backdrop_path"), "w1280"),
            poster = image(x.optString("poster_path"), "w500"),
            rating = x.optDouble("vote_average", 0.0),
            year = date.take(4),
            popularity = x.optDouble("popularity", 0.0),
            releaseDate = date
        )
    }

    private fun image(path: String?, size: String): String? = path
        ?.takeIf { it.isNotBlank() && it != "null" }
        ?.let { "https://image.tmdb.org/t/p/$size$it" }
}

data class DirectorPerson(val id: Int,val name: String,val photo: String?)
data class DirectorCollection(val key: String,val title: String,val names: List<String>,val people: List<DirectorPerson> = emptyList())
