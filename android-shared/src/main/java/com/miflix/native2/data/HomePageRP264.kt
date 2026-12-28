package com.miflix.native2.data

import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** One cursor per shelf. Keep unused results, including those from mixed movie/series requests. */
internal data class HomePageRP264(
    val added: List<MediaSummary> = emptyList(),
    val pending: List<MediaSummary> = emptyList(),
    val next: Int = 1,
    val end: Boolean = false,
) {
    suspend fun extend(
        candidates: List<MediaSummary>,
        occupied: () -> Set<String>,
        fetch: suspend (Int) -> TmdbRepository.GenreSlice,
    ): HomePageRP264 {
        val available=linkedMapOf<String,MediaSummary>()
        val appended=added.mapTo(hashSetOf()) {it.cloudId}
        fun accept(rows:List<MediaSummary>) {
            val used=occupied()
            for (item in rows) if (item.id>0 && item.cloudId !in used && item.cloudId !in appended) available.putIfAbsent(item.cloudId,item)
        }
        accept(pending)
        accept(candidates)
        var page=next
        var exhausted=end
        // A heavily filtered catalog can contain whole pages of repeats. Keep the cursor for retries.
        while (!exhausted && available.size<SIZE && page-next<24) {
            currentCoroutineContext().ensureActive()
            val result=fetch(page)
            page++
            exhausted=!result.hasMore
            available.keys.removeAll(occupied())
            accept(result.rows)
        }
        val batch=available.values.toList()
        return HomePageRP264(added+batch.take(SIZE),batch.drop(SIZE),page,exhausted)
    }

    companion object {
        const val SIZE=20

        /** A short recommendations list must not stop pages from the other watched titles. */
        suspend fun recommendations(
            seeds:List<String>,page:Int,fetch:suspend (String,Int)->TmdbRepository.GenreSlice,
        ):TmdbRepository.GenreSlice = coroutineScope {
            val parts=seeds.distinct().take(3).map {seed -> async {fetch(seed,page)}}.awaitAll()
            val rows=buildList<MediaSummary> {
                repeat(parts.maxOfOrNull {it.rows.size} ?: 0) {i ->
                    for(part in parts) part.rows.getOrNull(i)?.let {add(it)}
                }
            }
            TmdbRepository.GenreSlice(rows,parts.any {it.hasMore})
        }

        /** Resume wins even if progress arrived after a manual page. No mutation of source catalogs. */
        fun display(base:Map<String,List<MediaSummary>>, extras:Map<String,List<MediaSummary>>):Map<String,List<MediaSummary>> {
            val seen=hashSetOf<String>()
            val result=linkedMapOf<String,List<MediaSummary>>()
            fun reserve(key:String, items:List<MediaSummary>) {
                val unique=items.filter {it.id>0 && seen.add(it.cloudId)}
                if(unique.isNotEmpty()) result[key]=result[key].orEmpty()+unique
            }
            reserve("continue",base["continue"].orEmpty()+extras["continue"].orEmpty())
            for((key,rows) in base) if(key!="continue") reserve(key,rows)
            for((key,rows) in extras) if(key!="continue") reserve(key,rows)
            return result
        }
    }
}
