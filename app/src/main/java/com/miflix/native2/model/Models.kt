package com.miflix.native2.model

data class MediaSummary(
    val id: Int,
    val type: String,
    val title: String,
    val overview: String,
    val backdrop: String?,
    val poster: String?,
    val rating: Double,
    val year: String,
    val popularity: Double = 0.0,
    val releaseDate: String = ""
) {
    val cloudId: String get() = "tmdb:$type:$id"
}

data class CastMember(
    val name: String,
    val character: String,
    val profile: String?,
    val id: Int = 0,
    val creditRole: String = "cast"
)

data class TrailerSummary(
    val name: String,
    val key: String,
    val site: String,
    val type: String,
    val official: Boolean
) {
    val thumbnail: String?
        get() = if (site.equals("YouTube", ignoreCase = true) && key.isNotBlank()) {
            "https://img.youtube.com/vi/$key/hqdefault.jpg"
        } else null

    val watchUrl: String?
        get() = if (site.equals("YouTube", ignoreCase = true) && key.isNotBlank()) {
            "https://www.youtube.com/watch?v=$key"
        } else null
}

data class MediaDetails(
    val summary: MediaSummary,
    val imdbId: String?,
    val runtimeText: String,
    val genres: List<String>,
    val seasonCount: Int = 0,
    val releaseInfo: String = "",
    val originCountry: String = "",
    val originalLanguage: String = "",
    val cast: List<CastMember> = emptyList(),
    val trailers: List<TrailerSummary> = emptyList(),
    val originalTitle: String = "",
    val releaseDate: String = "",
    val logo: String? = null,
    val runtimeMinutes: Int = 0,
    val genreIds: List<Int> = emptyList(),
    val directors: List<String> = emptyList(),
    val cinematographers: List<String> = emptyList(),
    val directorCast: List<CastMember> = emptyList()
)

data class EpisodeSummary(
    val season: Int,
    val episode: Int,
    val title: String,
    val overview: String,
    val still: String?,
    val rating: Double,
    val airDate: String,
    val absoluteEpisodeRP102: Int = 0,
    val runtimeMinutesRP150: Int = 0,
    val displaySeason: Int = season,
    val displayEpisode: Int = episode
)

data class StreamChoice(
    val name: String,
    val url: String,
    val title: String,
    val subtitles: List<SubtitleChoice> = emptyList(),
    val filename: String = "",
    val videoHash: String = "",
    val videoSize: Long = 0L,
    val requestHeaders: Map<String, String> = emptyMap(),
    val addonName: String = "",
    val nativeSource: com.miflix.native2.data.NativeSource? = null,
    val audioLanguages: List<String> = emptyList(),
    // Local identity of the list entry when materialization replaces its playback URL.
    val sourceUrl: String = "",
    // Manifest host only; never stores configuration tokens or private URL paths.
    val sourceAddonHost: String = "",
    // Local stable identity of an installed add-on, independent of its display label.
    val sourceAddonId: String = ""
)

data class SubtitleChoice(
    val url: String,
    val lang: String,
    val label: String,
    val source: String = "stream"
)

data class Profile(
    val id: String,
    val name: String,
    val avatarValue: String? = null,
    val primary: Boolean = false,
    val isKids: Boolean = false
)

data class CloudSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String
)

data class PrivateSetup(
    val tmdbToken: String = "",
    val torrentioManifest: String = "",
    val addonManifests: List<String> = emptyList()
)

data class PlaybackProgress(
    val percent: Double = 0.0,
    val position: Long = 0L,
    val duration: Long = 0L,
    val updatedAt: Long = 0L,
    val season: Int = 0,
    val episode: Int = 0
)

data class CollectionTile(
    val id: String,
    val title: String,
    val coverUrl: String,
    val focusGifUrl: String? = null
)

data class UpdateInfo(
    val version: String,
    val downloadUrl: String,
    val isNewer: Boolean,
    val versionCode: Int = 0,
    val sha256: String = "",
    val sizeBytes: Long = 0
)

data class CatalogSection(
    val id: String,
    val title: String,
    val items: List<MediaSummary>,
    val landscape: Boolean = false,
    val ranks: Map<String, Int> = emptyMap()
)

data class GenreDefinition(
    val id: String,
    val title: String,
    val movieGenreId: Int,
    val tvGenreId: Int,
    val coverUrl: String = ""
)

data class WatchParty(
    val roomCode: String,
    val hostUserId: String,
    val cloudId: String,
    val season: Int,
    val episode: Int,
    val positionMs: Long,
    val playing: Boolean,
    val updatedAt: Long,
    val liveChannelId: String = "",
    val liveProvider: String = "",
    val liveTitle: String = "",
    val liveType: String = "tv",
    val title: String = "",
    val overview: String = "",
    val poster: String? = null,
    val logo: String? = null,
    val sourceName: String = "",
    val sourceFilename: String = "",
    val sourceSize: Long = 0L,
    val sourceKey: String = "",
    val shareStream: Boolean = false,
    val hostOnlyControls: Boolean = false
)

enum class PartyRole { HOST, GUEST }

data class PairingRequest(
    val code: String,
    val secretBase64Url: String,
    val url: String
)

data class PairingPayload(
    val accessToken: String = "",
    val refreshToken: String = "",
    val userId: String = "",
    val email: String = "",
    val addonManifest: String = "",
    val avatarData: String = ""
)

// Release IDs remain remembered after clearing notifications, so they do not reappear.
data class ReleaseNotice(val id: String, val item: MediaSummary, val message: String, val date: String)
data class SkipSegment(val startMs: Long, val endMs: Long)
data class PlaybackSegments(val intro: SkipSegment? = null, val outro: SkipSegment? = null, val postCredits: SkipSegment? = null)
