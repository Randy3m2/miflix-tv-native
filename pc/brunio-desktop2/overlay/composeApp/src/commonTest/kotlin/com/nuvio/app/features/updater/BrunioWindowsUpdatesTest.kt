package com.nuvio.app.features.updater

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class BrunioWindowsUpdatesTest {
    private val digest = "sha256:" + "a".repeat(64)

    private fun release(version: String): GitHubReleaseDto {
        val name = "BruniO-Windows-x64-$version.msi"
        return GitHubReleaseDto(
            tagName = "desktop-v$version",
            assets = listOf(GitHubAssetDto(
                name = name,
                browserDownloadUrl = "https://github.com/Randy3m2/miflix-tv-native/releases/download/desktop-v$version/$name",
                size = 200_000_000L,
                digest = digest,
            )),
        )
    }

    @Test
    fun selectsHighestStableWindowsVersionNotGlobalLatest() {
        val android = release("9.9.9").copy(tagName = "v9.9.9")
        val preview = release("2.3.0").copy(prerelease = true)
        val draft = release("3.0.0").copy(draft = true)
        val legacy = release("9.9.8").copy(tagName = "pc-latest")
        val update = BrunioWindowsUpdates.bestUpdate(
            listOf(android, preview, draft, legacy, release("2.2.8"), release("2.2.10")),
        )
        assertEquals("2.2.10", update?.tag)
        assertEquals("BruniO-Windows-x64-2.2.10.msi", update?.assetName)
        assertFalse(VersionUtils.isRemoteNewer(update?.tag, "2.2.10"))
        assertFalse(VersionUtils.isRemoteNewer(update?.tag, "2.2.11"))
    }

    @Test
    fun rejectsArchivesForeignHostsMissingDigestsAndDuplicateInstallers() {
        val candidate = release("2.2.10")
        val asset = candidate.assets.single()
        assertNull(BrunioWindowsUpdates.eligibleAsset(candidate.copy(assets = listOf(asset.copy(name = "BruniO.apk")))))
        assertNull(BrunioWindowsUpdates.eligibleAsset(candidate.copy(assets = listOf(asset.copy(name = "BruniO-Windows-x64-2.2.10.zip")))))
        assertNull(BrunioWindowsUpdates.eligibleAsset(candidate.copy(assets = listOf(asset.copy(
            browserDownloadUrl = asset.browserDownloadUrl.replace("github.com", "example.org"),
        )))))
        assertNull(BrunioWindowsUpdates.eligibleAsset(candidate.copy(assets = listOf(asset.copy(digest = null)))))
        assertNull(BrunioWindowsUpdates.eligibleAsset(candidate.copy(assets = listOf(asset.copy(size = null)))))
        assertNull(BrunioWindowsUpdates.eligibleAsset(candidate.copy(assets = listOf(asset, asset))))
    }
}
