package com.nuvio.app.features.updater

import com.nuvio.app.features.addons.httpRequestRaw
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.Json

/** The shared repository publishes Android, TV and Windows independently. */
internal object BrunioWindowsUpdates {
    private val json = Json { ignoreUnknownKeys = true }
    private const val repoUrl = "https://github.com/Randy3m2/miflix-tv-native"
    private const val apiUrl = "https://api.github.com/repos/Randy3m2/miflix-tv-native"
    private val versionPattern = Regex("[0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4}")
    private val shaPattern = Regex("sha256:[a-fA-F0-9]{64}")
    private val filePattern = Regex("BruniO-Windows-x64-([0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4})\\.msi")

    data class VerifiedAsset(
        val version: String,
        val name: String,
        val url: String,
        val size: Long,
        val sha256: String,
    )

    fun eligibleAsset(release: GitHubReleaseDto): VerifiedAsset? {
        if (release.draft || release.prerelease) return null
        val tag = release.tagName?.takeIf { it.startsWith("desktop-v") } ?: return null
        val version = tag.removePrefix("desktop-v").takeIf(versionPattern::matches) ?: return null
        val name = "BruniO-Windows-x64-$version.msi"
        val url = "$repoUrl/releases/download/$tag/$name"
        val asset = release.assets.singleOrNull { it.name == name } ?: return null
        if (asset.browserDownloadUrl != url) return null
        val size = asset.size?.takeIf { it in 1L..1_073_741_824L } ?: return null
        val digest = asset.digest?.takeIf(shaPattern::matches) ?: return null
        return VerifiedAsset(version, name, url, size, digest.removePrefix("sha256:").lowercase())
    }

    fun bestUpdate(releases: List<GitHubReleaseDto>): AppUpdate? =
        releases.mapNotNull { release -> eligibleAsset(release)?.let { release to it } }
            .maxByOrNull { (_, asset) -> requireNotNull(VersionUtils.parse(asset.version)) }
            ?.let { (release, asset) ->
                AppUpdate(
                    tag = asset.version,
                    title = "BruniO Desktop ${asset.version}",
                    notes = release.body.orEmpty(),
                    releaseUrl = "$repoUrl/releases/tag/desktop-v${asset.version}",
                    assetName = asset.name,
                    assetUrl = asset.url,
                    assetSizeBytes = asset.size,
                )
            }

    private suspend fun get(path: String): String {
        val response = httpRequestRaw(
            method = "GET",
            url = "$apiUrl/$path",
            headers = mapOf("Accept" to "application/vnd.github+json", "User-Agent" to "BruniO-Desktop2"),
            body = "",
        )
        currentCoroutineContext().ensureActive()
        check(response.status in 200..299) { "GitHub Releases: HTTP ${response.status}" }
        return response.body
    }

    suspend fun latest(): AppUpdate {
        val releases = mutableListOf<GitHubReleaseDto>()
        for (page in 1..3) {
            val pageReleases = json.decodeFromString<List<GitHubReleaseDto>>(get("releases?per_page=100&page=$page"))
            releases += pageReleases
            if (pageReleases.size < 100) break
        }
        return bestUpdate(releases) ?: throw NoChannelReleaseException()
    }

    suspend fun verifyBeforeDownload(assetName: String, assetUrl: String, currentVersion: String): VerifiedAsset {
        val version = filePattern.matchEntire(assetName)?.groupValues?.get(1)
            ?: error("Not a BruniO Windows x64 installer")
        check(VersionUtils.isRemoteNewer(version, currentVersion)) { "Installer is not newer than this BruniO version" }
        val release = json.decodeFromString<GitHubReleaseDto>(get("releases/tags/desktop-v$version"))
        return requireNotNull(eligibleAsset(release)?.takeIf { it.name == assetName && it.url == assetUrl }) {
            "Could not verify the official Windows installer"
        }
    }
}
