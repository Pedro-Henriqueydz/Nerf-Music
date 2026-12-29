package com.nerf.music

import com.nerf.music.data.model.ArtistCredit
import com.nerf.music.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackArtistCreditsTest {

    @Test
    fun splitsMultiArtistFieldWithoutSharingSingleWrongBrowseId() {
        val track = Track(
            id = "astra",
            title = "Astra",
            artist = "Altare e Devilish Trio",
            artistBrowseId = "UC_DEVILISH_TRIO"
        )

        val resolved = track.resolvedArtists

        assertEquals(2, resolved.size)
        assertEquals("Altare", resolved[0].name)
        assertNull(resolved[0].browseId)
        assertEquals("Devilish Trio", resolved[1].name)
        assertNull(resolved[1].browseId)
    }

    @Test
    fun preservesExplicitArtistCreditsWithIndividualBrowseIds() {
        val track = Track(
            id = "astra",
            title = "Astra",
            artist = "Altare e Devilish Trio",
            artistBrowseId = "UC_ALTARE",
            artists = listOf(
                ArtistCredit(name = "Altare", browseId = "UC_ALTARE"),
                ArtistCredit(name = "Devilish Trio", browseId = "UC_DEVILISH_TRIO")
            )
        )

        val resolved = track.resolvedArtists

        assertEquals(
            listOf(
                ArtistCredit(name = "Altare", browseId = "UC_ALTARE"),
                ArtistCredit(name = "Devilish Trio", browseId = "UC_DEVILISH_TRIO")
            ),
            resolved
        )
    }

    @Test
    fun splitsThreeCollaboratorsCleanly() {
        val track = Track(
            id = "vice",
            title = "My Only Vice (part. The Weeknd)",
            artist = "Justice, The Weeknd e Grand Theft Auto VI"
        )

        val resolved = track.resolvedArtists

        assertEquals(
            listOf("Justice", "The Weeknd", "Grand Theft Auto VI"),
            resolved.map { it.name }
        )
    }
}
