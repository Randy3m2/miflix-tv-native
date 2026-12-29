"""Keep BruniO resume entries independent of the desktop Home shelf."""
from pathlib import Path

from patch_runtime import once


def apply(root: Path) -> None:
    app = root / "composeApp/src/commonMain/kotlin/com/nuvio/app"
    models = app / "features/watchprogress/WatchProgressModels.kt"
    once(models, "    val excludedNextUpSeasons: Set<Int> = emptySet(),",
         "    val excludedNextUpSeasons: Set<Int> = emptySet(),\n    val hiddenFromBrunioShelf: Boolean = false,")

    repository = app / "features/watchprogress/WatchProgressRepository.kt"
    once(repository, "    fun applyBrunioSnapshot(entries: List<WatchProgressEntry>) {",
         """    fun hideFromBrunioShelf(contentId: String) {
        val profileId = currentProfileId
        val entries = localEntriesSnapshot().filter { it.parentMetaId == contentId }
        accountScopeSnapshot().launch {
            try {
                BrunioStateWriter.hideContinueTitle(profileId, contentId)
                if (profileId != currentProfileId || profileId != ProfileRepository.activeProfileId) return@launch
                entries.forEach { entry ->
                    currentEntries().firstOrNull { it.resolvedProgressKey() == entry.resolvedProgressKey() &&
                        it.lastUpdatedEpochMs <= entry.lastUpdatedEpochMs }?.let {
                        upsertLocalEntry(it.copy(hiddenFromBrunioShelf = true))
                    }
                }
                publish()
                persist()
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Throwable) {
                log.e(error) { "Unable to hide BruniO title from Continue Watching" }
            }
        }
    }

    fun applyBrunioSnapshot(entries: List<WatchProgressEntry>) {""")
    once(repository, "    hiddenContentIds = providerSnapshot?.hiddenContentIds.orEmpty(),",
         """    hiddenContentIds = providerSnapshot?.hiddenContentIds.orEmpty() +
        entries.groupBy { it.parentMetaId }.values.mapNotNull { group ->
            group.maxByOrNull { it.lastUpdatedEpochMs }?.takeIf { it.hiddenFromBrunioShelf }?.parentMetaId
        },""")

    main = app / "MainAppContent.kt"
    once(main, "            } else {\n                WatchProgressRepository.removeProgress(contentId = item.parentMetaId)",
         """            } else if (com.nuvio.app.features.brunio.BrunioCloud.enabled) {
                WatchProgressRepository.hideFromBrunioShelf(item.parentMetaId)
            } else {
                WatchProgressRepository.removeProgress(contentId = item.parentMetaId)""")

    shelf = app / "core/ui/ShelfComponents.kt"
    once(shelf, "    itemContent: @Composable (T) -> Unit,",
         "    trailingContent: (@Composable () -> Unit)? = null,\n    itemContent: @Composable (T) -> Unit,")
    shelf_end = """                        itemContent(entry)
                    }
                }
            }
        }
    }
}"""
    once(shelf, shelf_end, shelf_end.replace(
        "            }\n        }",
        '            }\n            trailingContent?.let { footer -> item(key = "brunio-shelf-load-more") { footer() } }\n        }',
    ))

    section = app / "features/home/components/HomeContinueWatchingSection.kt"
    once(section, "import androidx.compose.runtime.getValue",
         """import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.OutlinedButton""")
    once(section, "        val displayEntries = disintegration.sync(dataSourceKey, items, disintegrationRequest)",
         """        var visibleCount by remember(dataSourceKey) { mutableIntStateOf(10) }
        val paged = title == null && com.nuvio.app.features.brunio.BrunioCloud.enabled
        val displayEntries = disintegration.sync(
            dataSourceKey, if (paged) items.take(visibleCount) else items, disintegrationRequest,
        )
        val loadMore: (@Composable () -> Unit)? = if (paged && items.size > visibleCount) {
            { OutlinedButton(onClick = { visibleCount += 10 }) { Text("Load more") } }
        } else null""")
    once(section, "            animatePlacement = true,\n            state = listState,",
         "            animatePlacement = true,\n            state = listState,\n            trailingContent = loadMore,")
