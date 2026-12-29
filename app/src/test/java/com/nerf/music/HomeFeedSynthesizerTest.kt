package com.nerf.music

import com.nerf.music.data.model.HomeChip
import com.nerf.music.data.model.HomeFeedData
import com.nerf.music.data.model.HomeSection
import com.nerf.music.data.model.HomeSectionStyle
import com.nerf.music.data.model.Track
import com.nerf.music.data.repository.HomeFeedSynthesizer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFeedSynthesizerTest {

    private fun track(id: String) = Track(
        id = id,
        title = "Track $id",
        artist = "Artist $id"
    )

    @Test
    fun speedDialBackfillsToNineWhenUserHasFewerItems() {
        val personal = (1..4).map { track("p$it") }
        val recs = (1..10).map { track("r$it") }

        val balanced = HomeFeedSynthesizer.buildBalancedSpeedDialItems(personal, recs)

        assertEquals(9, balanced.size)
        assertEquals(listOf("p1", "p2", "p3", "p4", "r1", "r2", "r3", "r4", "r5"), balanced.map { it.id })
    }

    @Test
    fun speedDialBackfillsDeduplicatingAgainstPersonalItems() {
        val personal = (1..5).map { track("t$it") }
        val recs = listOf(track("t1"), track("t3")) + (6..12).map { track("t$it") }

        val balanced = HomeFeedSynthesizer.buildBalancedSpeedDialItems(personal, recs)

        assertEquals(9, balanced.size)
        assertEquals(9, balanced.map { it.id }.distinct().size)
        assertEquals(listOf("t1", "t2", "t3", "t4", "t5", "t6", "t7", "t8", "t9"), balanced.map { it.id })
    }

    @Test
    fun speedDialTrimsPartialSecondPageWhenRecommendationsRunOut() {
        val personal = (1..11).map { track("p$it") }
        val recs = (1..2).map { track("r$it") }

        val balanced = HomeFeedSynthesizer.buildBalancedSpeedDialItems(personal, recs)

        assertEquals(9, balanced.size)
    }

    @Test
    fun speedDialFillsFullSecondPageWhenEnoughRecommendationsExist() {
        val personal = (1..12).map { track("p$it") }
        val recs = (1..10).map { track("r$it") }

        val balanced = HomeFeedSynthesizer.buildBalancedSpeedDialItems(personal, recs)

        assertEquals(18, balanced.size)
        assertEquals(0, balanced.size % 9)
    }

    @Test
    fun speedDialReturnsEmptyWhenNoItemsExist() {
        val balanced = HomeFeedSynthesizer.buildBalancedSpeedDialItems(emptyList(), emptyList())
        assertTrue(balanced.isEmpty())
    }

    @Test
    fun rotatedSeedsAndArtistsChangeWithRefreshSeed() {
        val seeds = listOf("s1", "s2", "s3", "s4", "s5")
        val day0 = HomeFeedSynthesizer.selectRotatedSeeds(seeds, rotationIndex = 0)
        val day1 = HomeFeedSynthesizer.selectRotatedSeeds(seeds, rotationIndex = 1)
        val day3 = HomeFeedSynthesizer.selectRotatedSeeds(seeds, rotationIndex = 3)

        assertEquals(3, day0.size)
        assertNotEquals(day0, day1)
        assertNotEquals(day1, day3)

        val artists = listOf("A", "B", "C", "D", "E")
        val artists0 = HomeFeedSynthesizer.selectRotatedArtists(artists, rotationIndex = 0, limit = 3)
        val artists2 = HomeFeedSynthesizer.selectRotatedArtists(artists, rotationIndex = 2, limit = 3)

        assertEquals(listOf("A", "B", "C"), artists0)
        assertEquals(listOf("C", "D", "E"), artists2)
    }

    @Test
    fun speedDialIsOmittedOnFirstLaunchWithoutUserActivity() = runBlocking {
        val baseFeed = HomeFeedData(
            sections = listOf(
                HomeSection(
                    title = "Catálogo",
                    items = (1..12).map { track("b$it") },
                    style = HomeSectionStyle.QUICK_PICKS_GRID
                )
            )
        )

        val result = HomeFeedSynthesizer().synthesizeHomeFeed(
            baseFeedData = baseFeed,
            historyRepo = null,
            libraryRepo = null,
            affinityRepo = null,
            selectedChip = null,
            includeRemoteContent = false
        )

        assertTrue(result.sections.none { it.style == HomeSectionStyle.SPEED_DIAL })
        assertTrue(result.sections.any { it.title == "Catálogo" })
    }

    @Test
    fun selectedMoodChipPreservesNativeQuickPicksSections() = runBlocking {
        val baseFeed = HomeFeedData(
            sections = listOf(
                HomeSection(
                    title = "Escolha a dedo",
                    items = (1..8).map { track("m$it") },
                    style = HomeSectionStyle.QUICK_PICKS_GRID
                )
            )
        )

        val result = HomeFeedSynthesizer().synthesizeHomeFeed(
            baseFeedData = baseFeed,
            historyRepo = null,
            libraryRepo = null,
            affinityRepo = null,
            selectedChip = HomeChip(title = "Energia", params = "params_energia"),
            includeRemoteContent = false
        )

        assertTrue(result.sections.any { it.title == "Escolha a dedo" })
    }

    @Test
    fun speedDialBackfillCapsSingleArtistToPreserveVariety() {
        val personal = listOf(Track(id = "p1", title = "Fav 1", artist = "FavArtist"))
        val recs = listOf(
            Track(id = "r1", title = "Rock 1", artist = "RockBand"),
            Track(id = "r2", title = "Rock 2", artist = "RockBand"),
            Track(id = "r3", title = "Rock 3", artist = "RockBand"),
            Track(id = "r4", title = "Rock 4", artist = "RockBand"),
            Track(id = "r5", title = "Rock 5", artist = "RockBand"),
            Track(id = "r6", title = "Rock 6", artist = "RockBand"),
            Track(id = "a1", title = "Pop 1", artist = "PopStar"),
            Track(id = "a2", title = "Pop 2", artist = "PopStar"),
            Track(id = "e1", title = "Phonk 1", artist = "Altare"),
            Track(id = "e2", title = "Phonk 2", artist = "Altare"),
            Track(id = "j1", title = "Synth 1", artist = "Justice"),
            Track(id = "j2", title = "Synth 2", artist = "Justice")
        )

        val balanced = HomeFeedSynthesizer.buildBalancedSpeedDialItems(
            personalItems = personal,
            recommendationPool = recs,
            maxPerArtistInBackfill = 2
        )

        assertEquals(9, balanced.size)
        val rockCount = balanced.count { it.artist == "RockBand" }
        assertEquals(2, rockCount)
        assertTrue(balanced.any { it.artist == "PopStar" })
        assertTrue(balanced.any { it.artist == "Altare" })
        assertTrue(balanced.any { it.artist == "Justice" })
    }
}
