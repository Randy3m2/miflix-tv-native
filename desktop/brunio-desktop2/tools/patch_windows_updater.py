"""Enable only the verified BruniO Windows MSI updater on the pinned desktop UI."""
from patch_runtime import once


def apply(root):
    kotlin = root / "composeApp/src"
    common = kotlin / "commonMain/kotlin/com/nuvio/app/features/updater"
    desktop = kotlin / "desktopMain/kotlin/com/nuvio/app"
    policy = desktop / "core/build/AppFeaturePolicy.desktop.kt"
    once(policy, "    actual val inAppUpdaterEnabled: Boolean = false",
         "    actual val inAppUpdaterEnabled: Boolean = java.lang.System.getProperty(\"os.name\").startsWith(\"Windows\", ignoreCase = true) &&\n"
         "        java.lang.System.getProperty(\"os.arch\").lowercase() in setOf(\"amd64\", \"x86_64\")")

    repo = common / "AppUpdaterRepository.kt"
    once(repo, '@SerialName("content_type") val contentType: String? = null,',
         '@SerialName("content_type") val contentType: String? = null,\n    val digest: String? = null,')
    once(repo, """        val source = AppUpdaterPlatform.releaseSource
        val response = httpRequestRaw(""",
         """        val source = AppUpdaterPlatform.releaseSource
        if (source.userAgent == "BruniO-Desktop2") return@runCatching BrunioWindowsUpdates.latest()
        val response = httpRequestRaw(""")

    controller = common / "AppUpdater.kt"
    once(controller, """    fun ensureAutoCheckStarted() {
        if (autoCheckStarted""",
         """    fun ensureAutoCheckStarted() {
        if (AppUpdaterPlatform.releaseSource.userAgent == "BruniO-Desktop2") return
        if (autoCheckStarted""")
    once(controller, """                    if (!AppUpdaterPlatform.isDebugBuild) {
                        checkForUpdates(force = true, showNoUpdateFeedback = false)""",
         """                    if (!AppUpdaterPlatform.isDebugBuild &&
                        AppUpdaterPlatform.releaseSource.userAgent != "BruniO-Desktop2"
                    ) {
                        checkForUpdates(force = true, showNoUpdateFeedback = false)""")
    once(controller, """                installDownloadedUpdate()
            }.onFailure { error ->""",
         """                if (AppUpdaterPlatform.releaseSource.userAgent != "BruniO-Desktop2") {
                    installDownloadedUpdate()
                }
            }.onFailure { error ->""")

    platform = desktop / "features/updater/AppUpdaterPlatform.desktop.kt"
    once(platform, "import java.time.Duration",
         "import java.time.Duration\nimport java.security.MessageDigest\nimport java.util.HexFormat")
    once(platform, "        get() = false // No cross-product Nuvio updates until signed BruniO desktop releases exist",
         "        get() = currentOs == DesktopUpdaterOs.WINDOWS &&\n"
         "            System.getProperty(\"os.arch\").lowercase() in setOf(\"amd64\", \"x86_64\")")
    once(platform, "        includePrereleases = true,", "        includePrereleases = false,")
    once(platform, "    actual suspend fun downloadUpdateAsset(",
         """    @Volatile private var verifiedMsi: Pair<String, BrunioWindowsUpdates.VerifiedAsset>? = null

    private fun installerSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(65536)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return HexFormat.of().formatHex(digest.digest())
    }

    actual suspend fun downloadUpdateAsset(""")
    once(platform, """        runCatching {
            clearDir(updatesDir())""",
         """        runCatching {
            check(isSupported) { "Windows x64 updates only" }
            val expected = BrunioWindowsUpdates.verifyBeforeDownload(assetName, assetUrl, currentVersionName)
            verifiedMsi = null
            clearDir(updatesDir())""")
    once(platform, """                .uri(URI(assetUrl))
                .GET()""",
         """                .uri(URI(expected.url))
                .timeout(Duration.ofMinutes(10))
                .GET()""")
    once(platform, """                            output.write(buffer, 0, read)
                            downloadedBytes += read.toLong()
                            onProgress(downloadedBytes, totalBytes)""",
         """                            downloadedBytes += read.toLong()
                            check(downloadedBytes <= expected.size) { "Windows installer exceeds its published size" }
                            output.write(buffer, 0, read)
                            onProgress(downloadedBytes, expected.size)""")
    once(platform, """                if (!tempFile.renameTo(destination)) {""",
         """                check(downloadedBytes == expected.size && installerSha256(tempFile) == expected.sha256) {
                    "Windows installer did not match GitHub's SHA-256"
                }
                if (!tempFile.renameTo(destination)) {""")
    once(platform, """                destination.absolutePath
            } catch""",
         """                verifiedMsi = destination.canonicalPath to expected
                destination.absolutePath
            } catch""")
    once(platform, """        launchInstaller(updateFile)
        scheduleAppExit()""",
         """        check(isSupported) { "Windows x64 updates only" }
        val (verifiedPath, expected) = requireNotNull(verifiedMsi) { "Download the verified MSI again" }
        check(updateFile.canonicalPath == verifiedPath &&
            updateFile.canonicalFile.parentFile == updatesDir().canonicalFile &&
            updateFile.name == expected.name && updateFile.length() == expected.size &&
            installerSha256(updateFile) == expected.sha256
        ) { "The installer changed after verification; download it again" }

        launchInstaller(updateFile)
        scheduleAppExit()""")
