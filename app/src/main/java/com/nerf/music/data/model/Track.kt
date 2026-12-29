package com.nerf.music.data.model

import kotlinx.serialization.Serializable

/**
 * Representa um crédito individual de artista (nome + browseId do YouTube Music quando disponível).
 */
@Serializable
data class ArtistCredit(
    val name: String,
    val browseId: String? = null
)

/**
 * Representa os metadados de uma faixa musical ou card reproduzível (álbum/mix/playlist)
 * retornado pelo catálogo InnerTube.
 */
@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val thumbnailUrl: String? = null,
    val durationText: String = "--:--",
    val durationSeconds: Long = 0,
    val sourceIdentifier: String = "INNERTUBE_WEB_REMIX",
    val playlistId: String? = null,
    val browseId: String? = null,
    val artistBrowseId: String? = null,
    val verifiedReleaseDate: String? = null,
    val releaseGenre: String? = null,
    val artists: List<ArtistCredit> = emptyList()
) {
    /**
     * Lista normalizada de artistas clicáveis da faixa.
     * - Quando `artists` vier preenchido do parser (cada um com seu próprio `browseId`), usa diretamente.
     * - Caso contrário, separa colaboradores de `artist` sem compartilhar um `artistBrowseId` errado entre eles.
     */
    val resolvedArtists: List<ArtistCredit>
        get() {
            if (artists.isNotEmpty()) return artists
            val contributors = ReleaseRecommendations.extractContributors(artist)
            return when {
                contributors.size == 1 -> listOf(ArtistCredit(contributors[0], artistBrowseId))
                contributors.size > 1 -> contributors.map { ArtistCredit(it, null) }
                artist.isNotBlank() -> listOf(ArtistCredit(artist.trim(), artistBrowseId))
                else -> emptyList()
            }
        }
    /**
     * Retorna se este item é um Álbum ou Playlist navegável.
     */
    val isAlbumOrPlaylist: Boolean
        get() = (browseId != null && (browseId.startsWith("MPREb_") || browseId.startsWith("VL") || browseId.startsWith("RDAM"))) ||
                id.startsWith("MPREb_") || id.startsWith("VL") || id.startsWith("RDAM")

    /**
     * Retorna a URL da capa em alta resolução (544x544) quando proveniente do Google/YouTube Music,
     * ideal para exibição em destaque nos cards e na tela completa do Player.
     */
    val highResThumbnailUrl: String?
        get() = thumbnailUrl?.replace(Regex("=w\\d+-h\\d+"), "=w544-h544")
}
