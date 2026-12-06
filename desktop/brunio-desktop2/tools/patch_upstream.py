#!/usr/bin/env python3
"""Fail-closed BruniO patches for the pinned Nuvio Desktop checkout."""
from pathlib import Path


def once(path: Path, before: str, after: str) -> None:
    value = path.read_text(encoding="utf-8")
    count = value.count(before)
    if count != 1:
        raise RuntimeError(f"Unexpected upstream change {path}: {before!r}: found {count}")
    path.write_text(value.replace(before, after), encoding="utf-8")


def apply(destination: Path) -> None:
    root = destination / "composeApp/src"
    cache = root / "desktopMain/kotlin/com/nuvio/app/core/storage/DesktopCache.kt"
    # JarURLConnection caches jars globally by default, locking the temp files on Windows.
    once(cache, "url.openStream().use { input ->",
        "url.openConnection().apply { useCaches = false }.getInputStream().use { input ->")
    once(cache,
        'is JarURLConnection -> connection.jarEntry.let { entry -> "${entry.size}:${entry.crc}" }',
        'is JarURLConnection -> connection.jarFile.use { jar ->\n'
        '                jar.getJarEntry(connection.entryName).let { entry -> "${entry.size}:${entry.crc}" }\n'
        '            }')
    once(cache, 'when (val connection = url.openConnection()) {',
        'when (val connection = url.openConnection().apply { useCaches = false }) {')
    # FileURLConnection.contentLengthLong leaves a stream open on Windows.
    # Resolve metadata through NIO instead of touching URLConnection for local files.
    once(cache,
        '    private fun resourceStamp(url: URL): String =\n        when (val connection = url.openConnection().apply { useCaches = false }) {',
        '    private fun resourceStamp(url: URL): String =\n        if (url.protocol == "file") {\n'
        '            val path = Path.of(url.toURI())\n'
        '            Files.size(path).toString() + ":" + Files.getLastModifiedTime(path).toMillis().toString()\n'
        '        } else when (val connection = url.openConnection().apply { useCaches = false }) {')

    storage = root / "desktopMain/kotlin/com/nuvio/app/core/storage/DesktopStorage.kt"
    for old, new in [
        ("Library/Application Support/Nuvio", "Library/Application Support/BruniO/Desktop2"),
        ('resolve("Nuvio")', 'resolve("BruniO/Desktop2")'),
        ("Library/Caches/Nuvio", "Library/Caches/BruniO/Desktop2"),
        ('resolve("Nuvio/Cache")', 'resolve("BruniO/Desktop2/Cache")'),
        ("Nuvio desktop preferences", "BruniO Desktop 2 preferences"),
    ]:
        once(storage, old, new)
    # There are two lowercase XDG locations (config and cache).
    value = storage.read_text(encoding="utf-8")
    assert value.count('resolve("nuvio")') == 2, "Upstream XDG location drift"
    storage.write_text(value.replace('resolve("nuvio")', 'resolve("brunio-desktop2")'), encoding="utf-8")

    test = root / "commonTest/kotlin/com/nuvio/app/features/settings/SettingsNavigationTest.kt"
    once(test, "import com.nuvio.app.features.player.AndroidPlaybackEngine",
         "import com.nuvio.app.features.player.AndroidPlaybackEngine\nimport com.nuvio.app.isDesktop")
    once(test,
        "assertEquals(engine != AndroidPlaybackEngine.Libmpv, PlaybackSection.Buffer in android)",
        "assertEquals(!isDesktop && engine != AndroidPlaybackEngine.Libmpv, PlaybackSection.Buffer in android)")

    linux = root / "desktopTest/kotlin/com/nuvio/app/features/updater/LinuxUpdateInstallTest.kt"
    once(linux, 'listOf("xdg-open", "/tmp/updates/Nuvio.rpm")',
        'listOf("xdg-open", File("/tmp/updates/Nuvio.rpm").absolutePath)')
    once(linux, 'listOf("xdg-open", "/tmp/updates/Nuvio.AppImage")',
        'listOf("xdg-open", File("/tmp/updates/Nuvio.AppImage").absolutePath)')
    once(linux,
        'script.contains("cp -f -- \'/tmp/updates/Nuvio.AppImage\' \'/home/user/Apps/Nuvio.AppImage\'")',
        'script.contains("cp -f -- \'${File("/tmp/updates/Nuvio.AppImage").absolutePath}\' \'/home/user/Apps/Nuvio.AppImage\'")')
    once(linux,
        'script.contains("else xdg-open \'/tmp/updates/Nuvio.AppImage\'")',
        'script.contains("else xdg-open \'${File("/tmp/updates/Nuvio.AppImage").absolutePath}\'")')

    progress = root / "commonTest/kotlin/com/nuvio/app/features/watchprogress/WatchProgressIdentityTest.kt"
    # A one-second clip is below upstream's minimum completion sample threshold.
    once(progress, '"lastPositionMs": 940,', '"lastPositionMs": 169200,')
    once(progress, '"durationMs": 1000,', '"durationMs": 180000,')
    once(progress, "assertEquals(940L, decoded.single().lastPositionMs)",
         "assertEquals(169200L, decoded.single().lastPositionMs)")

    updater = root / "desktopMain/kotlin/com/nuvio/app/features/updater/AppUpdaterPlatform.desktop.kt"
    once(updater,
        'get() = currentOs != DesktopUpdaterOs.UNKNOWN && linuxInstallMethod != LinuxInstallMethod.FLATPAK',
        'get() = currentOs == DesktopUpdaterOs.WINDOWS && System.getProperty("os.arch").lowercase() in setOf("amd64", "x86_64")')
    once(updater, 'owner = "NuvioMedia",', 'owner = "Randy3m2",')
    once(updater, 'repo = "NuvioDesktop",', 'repo = "miflix-tv-native",')
    once(updater, 'userAgent = "NuvioDesktop",', 'userAgent = "BruniO-Desktop2",')

    once(updater, 'includePrereleases = true,', 'includePrereleases = false,')
    once(updater, 'userAgent = "BruniO-Desktop2",', 'userAgent = "BruniO-Desktop2",\n        windowsMsiChannel = true,')
    common = root / "commonMain/kotlin/com/nuvio/app/features/updater"
    once(common / "AppUpdaterPlatform.kt", "    val userAgent: String,",
         "    val userAgent: String,\n    val windowsMsiChannel: Boolean = false,")
    repository = common / "AppUpdaterRepository.kt"
    once(repository, '        val response = httpRequestRaw(',
         '        if (source.windowsMsiChannel) return@runCatching getBrunioWindowsUpdate(source)\n'
         '        val response = httpRequestRaw(')
    once(repository, '    internal fun releasePath(channel: UpdateChannel): String = when (channel) {',
         r'''    private suspend fun getBrunioWindowsUpdate(source: AppUpdateReleaseSource): AppUpdate {
        val root = "https://api.github.com/repos/${source.owner}/${source.repo}/releases"
        val response = httpRequestRaw(
            method = "GET",
            url = "$root?per_page=100",
            headers = mapOf("Accept" to "application/vnd.github+json", "User-Agent" to source.userAgent),
            body = "",
        )
        currentCoroutineContext().ensureActive()
        if (response.status !in 200..299) error(getString(Res.string.updates_github_api_error, response.status))
        return selectBrunioWindowsUpdate(response.body) ?: throw NoChannelReleaseException()
    }

    internal fun selectBrunioWindowsUpdate(body: String): AppUpdate? {
        val tagPattern = Regex("""desktop-v(\d+\.\d+\.\d+)""")
        return json.decodeFromString<List<GitHubReleaseDto>>(body).asSequence()
            .filterNot { it.draft || it.prerelease }
            .mapNotNull { release ->
                val tag = release.tagName ?: return@mapNotNull null
                val version = tagPattern.matchEntire(tag)?.groupValues?.get(1) ?: return@mapNotNull null
                val parsed = VersionUtils.parse(version) ?: return@mapNotNull null
                val name = "BruniO-Windows-x64-$version.msi"
                val url = "https://github.com/Randy3m2/miflix-tv-native/releases/download/$tag/$name"
                val asset = release.assets.firstOrNull {
                    it.name == name && it.browserDownloadUrl == url && (it.size ?: 0) > 0
                } ?: return@mapNotNull null
                parsed to AppUpdate(
                    tag = "v$version",
                    title = release.name?.takeIf(String::isNotBlank) ?: "BruniO Desktop $version",
                    notes = release.body.orEmpty(),
                    releaseUrl = "https://github.com/Randy3m2/miflix-tv-native/releases/tag/$tag",
                    assetName = asset.name,
                    assetUrl = asset.browserDownloadUrl,
                    assetSizeBytes = asset.size,
                )
            }.maxByOrNull { it.first }?.second
    }

    internal fun releasePath(channel: UpdateChannel): String = when (channel) {''')
