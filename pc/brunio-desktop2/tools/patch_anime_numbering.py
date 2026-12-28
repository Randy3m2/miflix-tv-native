"""Use split anime coordinates for streams without changing playback identity."""
import re
from patch_runtime import once


def apply(root):
    app = root / "composeApp/src/commonMain/kotlin/com/nuvio/app/features"
    for feature, name, route in (
        ("streams", "StreamsRepository.kt", "routeVideoId"),
        ("player", "PlayerStreamsRepository.kt", "videoId"),
    ):
        repository = app / feature / name
        source = repository.read_text(encoding="utf-8")
        imports = source.index("import ")
        source = source[:imports] + (
            "import com.nuvio.app.features.brunio.BrunioEpisodeNumbering\n"
        ) + source[imports:]
        repository.write_text(source, encoding="utf-8")
        once(repository, "        val streamAddons = installedAddons",
             f"        val lookupIds = BrunioEpisodeNumbering.addonCandidates({route}, videoId)\n"
             "        val streamAddons = installedAddons")
        once(repository,
             "if (!manifest.supportsStream(type, videoId)) return@mapNotNull null",
             "if (lookupIds.none { manifest.supportsStream(type, it) }) return@mapNotNull null")
        source = repository.read_text(encoding="utf-8")
        beginning = source.index("                    val url = buildAddonResourceUrl(", source.index("streamAddons.forEach"))
        end = source.index("                    }.fold(", beginning)
        original = source[beginning:end]
        parser = re.search(r"                        StreamParser\.parse\(\n(?:.+\n)+?                        \)\n", original)
        if not parser:
            raise ValueError(f"Missing expected stream parser block: {repository}")
        parse = parser.group().replace("                        StreamParser", "                        val streams = StreamParser", 1)
        replacement = '''                    val displayName = addon.addonName
                    val group = runCatchingUnlessCancelled search@ {
                        val supported = lookupIds.filter { addon.manifest.supportsStream(type, it) }
                        var lastError: Throwable? = null
                        var receivedResponse = false
                        for (candidate in supported) {
                            val url = buildAddonResourceUrl(
                                manifestUrl = addon.manifest.transportUrl,
                                resource = "stream",
                                type = type,
                                id = candidate,
                            )
                            val result = runCatchingUnlessCancelled {
                                val payload = fetchAddonResponseText(url = url, forceRefresh = forceRefresh)
'''+ "".join("        " + line.replace("val streams = ", "") for line in parse.splitlines(keepends=True)) + '''                            }
                            result.onFailure { lastError = it }.onSuccess { streams ->
                                receivedResponse = true
                                if (streams.isNotEmpty()) return@search streams
                            }
                        }
                        if (!receivedResponse) lastError?.let { throw it }
                        emptyList()
'''
        once(repository, original, replacement)

    party = app / "player/PlayerScreenRuntimeParty.kt"
    once(party, "import com.nuvio.app.features.brunio.BrunioCloud",
         "import com.nuvio.app.features.brunio.BrunioEpisodeNumbering\n"
         "import com.nuvio.app.features.brunio.BrunioCloud")
    once(party, "internal fun PlayerScreenRuntime.currentPartyMedia(): PartyMedia = PartyMedia(",
         "private fun PlayerScreenRuntime.canonicalPartyEpisode() =\n"
         "    activeVideoId?.let(BrunioEpisodeNumbering::canonical)\n\n"
         "internal fun PlayerScreenRuntime.currentPartyMedia(): PartyMedia = PartyMedia(")
    once(party, "    season = activeSeasonNumber,\n    episode = activeEpisodeNumber,",
         "    season = canonicalPartyEpisode()?.season ?: activeSeasonNumber,\n"
         "    episode = canonicalPartyEpisode()?.episode ?: activeEpisodeNumber,")
    for prefix in ("media", "remote.media"):
        for field in ("season", "episode"):
            active = f"active{field.title()}Number"
            once(party, f" {prefix}.{field} == {active}",
                 f" {prefix}.{field} == (canonicalPartyEpisode()?.{field} ?: {active})")
