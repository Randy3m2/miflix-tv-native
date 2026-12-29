package com.miflix.native2.data

import org.junit.Assert.*
import org.junit.Test

class NativeSourceMatchingTest {
    @Test fun matchesExactEpisodeNotSimilarNumbersOrMultipleEpisodes() {
        assertTrue(NativeSourceMatching.episodeMatches("Show/Show.S01E02.1080p.mkv",1,2))
        assertTrue(NativeSourceMatching.episodeMatches("Show 1x02.mkv",1,2))
        assertFalse(NativeSourceMatching.episodeMatches("Show.S01E20.mkv",1,2))
        assertFalse(NativeSourceMatching.episodeMatches("Show.S02E02.mkv",1,2))
        assertFalse(NativeSourceMatching.episodeMatches("Show.S01E02E03.mkv",1,2))
        assertFalse(NativeSourceMatching.episodeMatches("Show.S01E02-03.mkv",1,2))
        assertFalse(NativeSourceMatching.episodeMatches("Show.S01/02.mkv",1,2))
    }
    @Test fun titleBoundaryAndSamplesAreRespected() {
        assertTrue(NativeSourceMatching.titleMatches("[GROUP] Alien.1979.1080p",listOf("Alien")))
        assertFalse(NativeSourceMatching.titleMatches("Aliens.1986.1080p",listOf("Alien")))
        assertFalse(NativeSourceMatching.titleMatches("The.Alien.1979",listOf("Alien")))
        assertTrue(NativeSourceMatching.video("Example.1080p.mkv"))
        assertFalse(NativeSourceMatching.video("Example.sample.mkv"))
        assertFalse(NativeSourceMatching.video("Example.mkv.exe"))
    }

    @Test fun similarShowsAreNotTheSameShow() {
        val filter=NativeSourceMatching.Identity(listOf("Harry Potter"),"series","2026",1,2)
        assertTrue(filter.releaseMatches("Harry.Potter.S01E02.2160p.WEB-DL"))
        assertTrue(filter.releaseMatches("[GROUP] Harry Potter 2026 Season 1 1080p"))
        assertFalse(filter.releaseMatches("Harry Potter Wizards of Baking S01E02 1080p"))
        assertFalse(filter.releaseMatches("Harry Potter and the Philosophers Stone S01E02 1080p"))
        assertFalse(filter.releaseMatches("Harry Potter 2024 S01E02 1080p"))
        assertFalse(filter.releaseMatches("Harry Potter S02E02 1080p"))
        assertFalse(filter.releaseMatches("Harry Potter S01E20 1080p"))
        assertFalse(filter.fileMatches("Harry Potter Wizards of Baking S01E02.mkv"))
        assertFalse(filter.fileMatches("Harry Potter S01E02E03.mkv"))
        assertFalse(filter.fileMatches("Harry Potter S01E02-03.mkv"))
        assertFalse(filter.fileMatches("Harry Potter S01E02 S02E02.mkv"))
        assertTrue(filter.fileMatches("Harry Potter S01E02 4K.mkv"))
    }

    @Test fun verifiedSeasonPacksMustContainTheExactSingleEpisode() {
        val filter=NativeSourceMatching.Identity(listOf("Example Show","La serie de ejemplo"),"series","2020",1,2)
        assertTrue(filter.releaseMatches("Example.Show.S01-S03.1080p"))
        assertTrue(filter.releaseMatches("Example Show Complete Series 1080p"))
        assertTrue(filter.releaseMatches("Example Show S01E01-E08 1080p"))
        assertTrue(filter.fileMatches("Example Show S01/Season 1/S01E02.mkv"))
        assertTrue(filter.fileMatches("La serie de ejemplo 1x02.mkv"))
        assertTrue(filter.fileMatches("Example Show Temporada 1 Episodio 2.mkv"))
        assertFalse(filter.fileMatches("Unrelated Show/Season 1/S01E02.mkv"))
        assertFalse(filter.fileMatches("Example Show S01E01.mkv"))
        assertFalse(filter.fileMatches("Example Show S02E02.mkv"))
        assertFalse(filter.fileMatches("Example Show S01E02 sample.mkv"))
        assertFalse(filter.fileMatches("Example Show S01/Extras/S01E02.mkv"))
        assertFalse(filter.fileMatches("Episode 2.mkv"))
        assertFalse(filter.fileMatches("Season 2/Example Show S01E02.mkv"))
        assertFalse(filter.fileMatches("Example Show S01E02 Season 2 Episode 2.mkv"))
    }

    @Test fun moviesRequireExactTitleAndYearAndActualFileIdentity() {
        val film=NativeSourceMatching.Identity(listOf("Alien","Alien el octavo pasajero"),"movie","1979",0,0)
        assertTrue(film.releaseMatches("Alien.1979.2160p.BluRay.REMUX"))
        assertTrue(film.releaseMatches("Alien el octavo pasajero 1979 1080p"))
        assertTrue(film.fileMatches("Alien.1979.1080p.mkv"))
        assertTrue(film.fileMatches("Alien.1080p.mkv"))
        assertFalse(film.releaseMatches("Alien Covenant 1979 1080p"))
        assertFalse(film.releaseMatches("Aliens 1979 1080p"))
        assertFalse(film.releaseMatches("Alien 2024 1080p"))
        assertFalse(film.releaseMatches("Alien 1080p"))
        assertFalse(film.releaseMatches("Alien 1979 S01E01 1080p"))
        assertFalse(film.fileMatches("Alien.Covenant.1979.mkv"))
        assertFalse(film.fileMatches("Alien.2024.1080p.mkv"))
        assertFalse(film.fileMatches("movie.mkv"))
        assertFalse(film.fileMatches("Alien.1979.S01E01.mkv"))
    }

    @Test fun numericTitlesAndKnownAlternateNamesArePreserved() {
        val film=NativeSourceMatching.Identity(listOf("Blade Runner 2049"),"movie","2017",0,0)
        assertTrue(film.releaseMatches("Blade.Runner.2049.2017.2160p"))
        assertFalse(film.releaseMatches("Blade.Runner.2049.2160p"))
        val translated=NativeSourceMatching.Identity(listOf("Le fabuleux destin d'Amélie Poulain","Amélie"),"movie","2001",0,0)
        assertTrue(translated.releaseMatches("[GROUP] Amelie 2001 1080p"))
        assertTrue(translated.fileMatches("Amélie.2001.mkv"))
    }

    @Test fun resolutionAllowsRootPrefixButNeverAnUnrelatedFolder() {
        assertTrue(NativeSourceMatching.sameFilePath("root/Show/S01E02.mkv","Show/S01E02.mkv"))
        assertTrue(NativeSourceMatching.sameFilePath("Show\\S01E02.mkv","Show/S01E02.mkv"))
        assertFalse(NativeSourceMatching.sameFilePath("Wrong Show/S01E02.mkv","Show/S01E02.mkv"))
    }
}
