"""Connect real BruniO TV provider rows, custom Home controls and ratings.

Run after patch_home_playback; use exact anchors and fail rather than silently
destroying the pinned Nuvio UI layout when upstream changes.
"""
from pathlib import Path
from patch_runtime import once


def apply(root: Path) -> None:
    app = root / "composeApp/src/commonMain/kotlin/com/nuvio/app"
    repo = app / "features/home/HomeRepository.kt"
    once(repo,
         "import com.nuvio.app.features.brunio.BrunioTmdb",
         "import kotlinx.coroutines.CancellationException\n"
         "import com.nuvio.app.features.brunio.BrunioTmdb\n"
         "import com.nuvio.app.features.brunio.BrunioHomeExtras\n"
         "import com.nuvio.app.features.brunio.BrunioRatingsRecommendations")
    once(repo, "heroItems = results.flatMap { it.items }.distinctBy { it.id }.take(14),",
         "heroItems = com.nuvio.app.features.brunio.BrunioHomeSelection.featured(results),")
    once(repo,
         """                        else -> "TMDB no devolvió resultados. Pulsa Reintentar."
                    },
                )
            }
            return""",
         """                        else -> "TMDB no devolvió resultados. Pulsa Reintentar."
                    },
                )
                // Core Home rows render immediately. Optional provider rows and
                // profile-private recommendations stream in without blocking them.
                val optional = try {
                    BrunioHomeExtras.load()
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) { emptyList() }
                val recommendations = try {
                    BrunioRatingsRecommendations.load()
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (_: Exception) { emptyList() }
                val allRows = results + recommendations + optional
                if (allRows.isNotEmpty()) {
                    _uiState.value = _uiState.value.copy(sections = allRows)
                }
            }
            return""")
    home = app / "features/home/HomeScreen.kt"
    once(home,
         "import com.nuvio.app.features.brunio.BrunioCloud",
         "import com.nuvio.app.features.brunio.BrunioCloud\n"
         "import com.nuvio.app.features.brunio.BrunioStreamingRow")
    once(home,
         """                    if (BrunioCloud.enabled) {
                        homeUiState.sections.forEach { section ->""",
         """                    if (BrunioCloud.enabled) {
                        item(key = "brunio_streaming_tv_row", contentType = "streaming") {
                            BrunioStreamingRow(onRefresh = {
                                HomeRepository.refresh(
                                    addonsUiState.addons.enabledAddons(), force = true,
                                )
                            })
                        }
                        displayHome.sections.forEach { section ->""")
    once(home, "    val homeHeroState = rememberHomeHeroState(homeUiState.heroItems)\n", "")
    anchor = "    val hasContinueWatchingRows = continueWatchingItems.isNotEmpty() || upcomingItems.isNotEmpty()"
    once(home, anchor, anchor + """
    val displayHome = remember(
        homeUiState, continueWatchingItems, upcomingItems,
        continueWatchingPreferences.isVisible, homeSettingsUiState.heroEnabled,
    ) {
        if (!BrunioCloud.enabled) homeUiState else {
            val reserved = if (continueWatchingPreferences.isVisible) {
                (continueWatchingItems + upcomingItems).mapTo(mutableSetOf()) { it.parentMetaId }
            } else emptySet<String>()
            com.nuvio.app.features.brunio.BrunioHomeSelection.visible(
                homeUiState, reserved, homeSettingsUiState.heroEnabled,
            )
        }
    }
    val homeHeroState = rememberHomeHeroState(displayHome.heroItems)""")
    for condition in (
        "hasHeroItems = homeUiState.heroItems.isNotEmpty(),",
        "homeUiState.heroItems.isEmpty() &&\n        isResolvingHeroSources",
        "homeUiState.heroItems.isNotEmpty() -> HomeHeroSection(",
        "homeUiState.sections.isEmpty() && homeUiState.heroItems.isEmpty() &&",
    ):
        once(home, condition, condition.replace("homeUiState.heroItems", "displayHome.heroItems"))
