package com.nerf.music.data.repository

import android.util.Log
import com.nerf.music.data.model.*
import com.nerf.music.data.network.InnerTubeCatalogClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Calendar
import kotlin.random.Random

/**
 * Orquestrador e Sintetizador do feed dinâmico da Home do NERF Music.
 *
 * Constrói uma experiência viva, dinâmica e parecida com o YouTube Music:
 * 1. Acesso rápido / Speed Dial 3x3 Paginado (sempre completo em múltiplos de 9 com backfill inteligente).
 * 2. "Seu Supermix" (Equilíbrio entre favoritos conhecidos + descobertas com rotação de seed).
 * 3. Prateleiras Algorítmicas Dedicadas ("Porque você ouve [Artista]") com rotação entre sessões/refresh.
 * 4. Seção Contextual de Horário ("Vibe Noturna", "Energia", "Para o Fim de Semana").
 * 5. Seus Downloads (Cartões com gradientes para reprodução offline imediata).
 * 6. Covers e Remixes exclusivos (Slowed, Sped-up, VIP edits e versões alternativas).
 * 7. Hero Card "Sua descoberta diária" ("Parecido com X de Y") com rotação diária/refresh.
 * 8. Da comunidade (playlists públicas alinhadas ao gosto do usuário).
 * 9. Suporte completo a Mood Chips (Energia, Relax, Foco, Treino).
 */
class HomeFeedSynthesizer(
    private val catalogClient: InnerTubeCatalogClient = InnerTubeCatalogClient()
) {
    companion object {
        private const val TAG = "HomeFeedSynthesizer"
        internal const val SPEED_DIAL_PAGE_SIZE = 9
        internal const val SPEED_DIAL_MAX_ITEMS = 27

        /**
         * Seleciona até 3 seeds distintos rotacionando pelo dia/refresh para evitar recomendações fixas.
         */
        internal fun selectRotatedSeeds(pool: List<String>, rotationIndex: Int): List<String> {
            val distinctPool = pool.filter { it.isNotBlank() }.distinct()
            if (distinctPool.isEmpty()) return emptyList()
            val safeOffset = ((rotationIndex % distinctPool.size) + distinctPool.size) % distinctPool.size
            val rotated = distinctPool.drop(safeOffset) + distinctPool.take(safeOffset)
            return listOf(
                rotated[0],
                rotated.getOrElse(1) { rotated[0] },
                rotated.getOrElse(2) { rotated.getOrElse(1) { rotated[0] } }
            )
        }

        /**
         * Rotaciona a lista de artistas preferidos para variar prateleiras "Porque você ouve X".
         */
        internal fun selectRotatedArtists(artists: List<String>, rotationIndex: Int, limit: Int = 3): List<String> {
            val distinctArtists = artists.filter { it.isNotBlank() }.distinct()
            if (distinctArtists.isEmpty()) return emptyList()
            val safeOffset = ((rotationIndex % distinctArtists.size) + distinctArtists.size) % distinctArtists.size
            return (distinctArtists.drop(safeOffset) + distinctArtists.take(safeOffset)).take(limit)
        }

        /**
         * Completa o Speed Dial 3x3 com recomendações diversas até atingir um múltiplo exato de 9
         * (9, 18 ou 27 itens), limitando quantas faixas de um mesmo artista entram no preenchimento
         * para que uma única música exploratória nunca domine a grade inteira.
         */
        internal fun buildBalancedSpeedDialItems(
            personalItems: List<Track>,
            recommendationPool: List<Track>,
            maxItems: Int = SPEED_DIAL_MAX_ITEMS,
            maxPerArtistInBackfill: Int = 2
        ): List<Track> {
            val result = mutableListOf<Track>()
            val seenIds = mutableSetOf<String>()

            personalItems.forEach { track ->
                if (result.size < maxItems && track.id.isNotBlank() && seenIds.add(track.id)) {
                    result.add(track)
                }
            }

            if (result.isEmpty() && recommendationPool.isEmpty()) return emptyList()

            val targetCount = when {
                result.size <= SPEED_DIAL_PAGE_SIZE -> SPEED_DIAL_PAGE_SIZE
                result.size <= SPEED_DIAL_PAGE_SIZE * 2 -> SPEED_DIAL_PAGE_SIZE * 2
                else -> maxItems
            }.coerceAtMost(maxItems)

            val backfillArtistCounts = mutableMapOf<String, Int>()
            val deferredBackfill = mutableListOf<Track>()

            recommendationPool.forEach { candidate ->
                if (result.size < targetCount && candidate.id.isNotBlank() && seenIds.add(candidate.id)) {
                    val primaryArtist = ReleaseRecommendations.extractContributors(candidate.artist)
                        .firstOrNull()
                        ?.lowercase()
                        ?.trim()
                        .orEmpty()
                    val count = if (primaryArtist.isNotEmpty()) backfillArtistCounts.getOrDefault(primaryArtist, 0) else 0
                    if (primaryArtist.isEmpty() || count < maxPerArtistInBackfill) {
                        result.add(candidate)
                        if (primaryArtist.isNotEmpty()) {
                            backfillArtistCounts[primaryArtist] = count + 1
                        }
                    } else {
                        deferredBackfill.add(candidate)
                    }
                }
            }

            // Só usa candidatos excedentes do mesmo artista se ainda faltarem slots para fechar o múltiplo de 9
            deferredBackfill.forEach { candidate ->
                if (result.size < targetCount) {
                    result.add(candidate)
                }
            }

            // Se passou de 9 e não completou a página seguinte inteira, corta a página parcial para manter 3x3 perfeito
            return if (result.size > SPEED_DIAL_PAGE_SIZE && result.size % SPEED_DIAL_PAGE_SIZE != 0) {
                val fullPages = (result.size / SPEED_DIAL_PAGE_SIZE) * SPEED_DIAL_PAGE_SIZE
                result.take(fullPages)
            } else {
                result
            }
        }
    }

    suspend fun synthesizeHomeFeed(
        baseFeedData: HomeFeedData,
        historyRepo: UserHistoryRepository?,
        libraryRepo: LibraryRepository?,
        affinityRepo: UserAffinityRepository?,
        selectedChip: HomeChip? = null,
        includeRemoteContent: Boolean = true,
        refreshSeed: Int = 0
    ): HomeFeedData = withContext(Dispatchers.IO) {
        val syntheticSections = mutableListOf<HomeSection>()
        val usedTrackIdsAcrossSections = mutableSetOf<String>()

        val cal = Calendar.getInstance()
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val hourOfDay = cal.get(Calendar.HOUR_OF_DAY)
        val rotationIndex = dayOfYear + refreshSeed
        val rng = Random(dayOfYear * 31 + refreshSeed)

        val userRecent = historyRepo?.getRecentlyPlayed().orEmpty()
        val userLiked = libraryRepo?.likedTracksFlow?.value.orEmpty()
        val userPlaylists = libraryRepo?.playlistsFlow?.value.orEmpty()
        val downloadedTracks = libraryRepo?.downloadedTracksFlow?.value.orEmpty()

        val allTopArtists = (affinityRepo?.getTopAffinitiveArtists(8).orEmpty() +
            historyRepo?.getTopArtists(8).orEmpty())
            .distinct()
            .filter { affinityRepo?.isArtistPenalized(it) != true }
        val rotatedArtists = selectRotatedArtists(allTopArtists, rotationIndex, limit = 3)
        val primaryArtist = rotatedArtists.firstOrNull() ?: userRecent.firstOrNull()?.artist

        // Ancora a seed do Speed Dial em favoritos/afinidade de longo prazo (curtidas + faixas com afinidade positiva)
        // para que tocar 1 música exploratória (ex.: rock) não mude todo o Speed Dial de uma vez.
        val highAffinityRecentIds = userRecent
            .filter {
                it.id.isNotBlank() &&
                    affinityRepo?.isTrackPenalized(it.id) != true &&
                    ((affinityRepo?.getTrackAffinity(it.id) ?: 0) > 0 || (affinityRepo?.getArtistAffinity(it.artist) ?: 0) > 0)
            }
            .map { it.id }
        val longTermSeedPool = (
            userLiked.take(10).map { it.id } +
                highAffinityRecentIds.take(10)
            )
            .filter { it.isNotBlank() && affinityRepo?.isTrackPenalized(it) != true }
            .distinct()
        val seedPool = longTermSeedPool.ifEmpty {
            (
                userRecent.take(10).map { it.id } +
                    listOfNotNull(historyRepo?.getFavoriteSeedVideoId())
                )
                .filter { it.isNotBlank() && affinityRepo?.isTrackPenalized(it) != true }
                .distinct()
        }
        val rotatedSeeds = selectRotatedSeeds(seedPool, rotationIndex)
        val speedDialSeed = rotatedSeeds.getOrNull(0)
        val supermixSeed = rotatedSeeds.getOrNull(1)
        val dailyDiscoverSeed = rotatedSeeds.getOrNull(2)

        // Faixas disponíveis localmente do catálogo base (útil para backfill instantâneo do Speed Dial)
        val baseFeedTracks = baseFeedData.sections
            .flatMap { it.items }
            .filter {
                it.id.isNotBlank() &&
                    !it.isAlbumOrPlaylist &&
                    affinityRepo?.isTrackPenalized(it.id) != true &&
                    affinityRepo?.isArtistPenalized(it.artist) != true
            }
            .distinctBy { it.id }

        // -----------------------------------------------------------------------------------------
        // Busca remota em paralelo (reaproveitando chamadas de rádio para evitar duplicação)
        // -----------------------------------------------------------------------------------------
        val radioCache = mutableMapOf<String, List<Track>>()
        var artistShelvesResult: List<HomeSection> = emptyList()
        var timeShelfResult: HomeSection? = null
        var coversShelfResult: HomeSection? = null
        var moodShelfResult: HomeSection? = null
        var communityShelfResult: HomeSection? = null

        val isWeekend = (dayOfWeek == Calendar.FRIDAY && hourOfDay >= 17) ||
            dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
        val (timeTitle, timeStrapline, timeQuery) = when {
            isWeekend -> Triple(
                "Para o fim de semana",
                "CHURRASCO, FESTA E DESCONTRAÇÃO",
                if (!primaryArtist.isNullOrBlank()) "$primaryArtist festa remix live" else "churrasco sertanejo pagode festa funk"
            )
            hourOfDay in 5..11 -> Triple(
                "Energia para o seu dia",
                "COMECE A MANHÃ NO RITMO CERTO",
                if (!primaryArtist.isNullOrBlank()) "$primaryArtist up tempo energia" else "energia treino motivacao pop rock"
            )
            hourOfDay in 12..17 -> Triple(
                "Foco e ritmo",
                "MÚSICA PARA ACOMPANHAR SUA TARDE",
                if (!primaryArtist.isNullOrBlank()) "$primaryArtist beat ritmo" else "foco trabalho ritmo pop indie"
            )
            hourOfDay in 18..23 -> Triple(
                "Para desacelerar",
                "VIBE NOTURNA E RELAX",
                if (!primaryArtist.isNullOrBlank()) "$primaryArtist chill wave slowed" else "chill relax instrumental"
            )
            else -> Triple(
                "Madrugada calma",
                "LO-FI, AMBIENTE E TRANQUILIDADE",
                if (!primaryArtist.isNullOrBlank()) "$primaryArtist ambient lofi" else "lofi sleep ambient calm instrumental"
            )
        }

        if (includeRemoteContent) {
            coroutineScope {
                if (selectedChip == null) {
                    val distinctSeedsToFetch = rotatedSeeds.filter { it.isNotBlank() }.distinct()
                    val radioDeferreds = distinctSeedsToFetch.map { seedId ->
                        async {
                            val tracks = try {
                                catalogClient.getUpNextRadio(seedId).getOrNull()?.tracks.orEmpty()
                            } catch (e: Exception) {
                                Log.w(TAG, "Falha ao buscar rádio para seed=$seedId: ${e.message}")
                                emptyList()
                            }
                            seedId to tracks
                        }
                    }

                    val artistDeferreds = rotatedArtists.map { artist ->
                        async {
                            try {
                                val res = catalogClient.search(artist, SearchFilter.SONGS).getOrNull()
                                val songs = res?.songs?.filter { track ->
                                    track.id.isNotBlank() && affinityRepo?.isTrackPenalized(track.id) != true
                                }.orEmpty()
                                if (songs.isNotEmpty()) {
                                    HomeSection(
                                        title = "Porque você ouve $artist",
                                        strapline = "COM BASE NAS SUAS PREFERÊNCIAS",
                                        items = songs.shuffled(rng).take(12),
                                        style = HomeSectionStyle.TWO_ROW_CAROUSEL
                                    )
                                } else null
                            } catch (e: Exception) {
                                Log.w(TAG, "Falha ao buscar músicas do artista $artist: ${e.message}")
                                null
                            }
                        }
                    }

                    val timeDeferred = async {
                        try {
                            val res = catalogClient.search(timeQuery, SearchFilter.SONGS).getOrNull()
                            val filtered = res?.songs?.filter {
                                affinityRepo?.isTrackPenalized(it.id) != true
                            }.orEmpty()
                            if (filtered.isNotEmpty()) {
                                HomeSection(
                                    title = timeTitle,
                                    strapline = timeStrapline,
                                    items = filtered.shuffled(rng).take(16),
                                    style = HomeSectionStyle.QUICK_PICKS_GRID
                                )
                            } else null
                        } catch (e: Exception) {
                            Log.w(TAG, "Falha ao buscar seção contextual: ${e.message}")
                            null
                        }
                    }

                    val coversDeferred = async {
                        try {
                            val artistForRemix = rotatedArtists.firstOrNull() ?: userRecent.firstOrNull()?.artist
                            val remixQuery = if (!artistForRemix.isNullOrBlank()) {
                                "$artistForRemix slowed remix vip cover"
                            } else {
                                "popular remix cover"
                            }
                            val res = catalogClient.search(remixQuery, SearchFilter.SONGS).getOrNull()
                            if (res != null && res.songs.isNotEmpty()) {
                                val filteredCovers = res.songs.filter { track ->
                                    val t = track.title.lowercase()
                                    (t.contains("remix") || t.contains("slowed") || t.contains("sped") ||
                                        t.contains("cover") || t.contains("reverb") || t.contains("vip") ||
                                        t.contains("edit") || t.contains("version")) &&
                                        affinityRepo?.isTrackPenalized(track.id) != true
                                }.ifEmpty { res.songs }
                                HomeSection(
                                    title = "Covers e remixes",
                                    strapline = "VERSÕES ALTERNATIVAS E RELEITURAS",
                                    items = filteredCovers.shuffled(rng).take(16),
                                    style = HomeSectionStyle.QUICK_PICKS_GRID
                                )
                            } else null
                        } catch (e: Exception) {
                            Log.w(TAG, "Falha ao buscar covers e remixes: ${e.message}")
                            null
                        }
                    }

                    val communityDeferred = async {
                        fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
                            .replace(Regex("\\p{M}+"), "")
                            .lowercase()
                            .trim()

                        val tasteArtists = (allTopArtists + userLiked.map { it.artist } + userRecent.map { it.artist })
                            .flatMap { ReleaseRecommendations.extractContributors(it) }
                            .map(::normalize)
                            .filter { it.length >= 3 && it != "various artists" }
                            .distinct()
                            .take(12)
                        val tasteTrackIds = (userLiked + userRecent).map { it.id }.filter { it.isNotBlank() }.toSet()
                        val allPublicPlaylists = baseFeedData.sections
                            .flatMap { it.items }
                            .filter { item ->
                                val identity = item.browseId ?: item.playlistId ?: item.id
                                val isPublicPlaylist = identity.startsWith("VLPL") || identity.startsWith("PL")
                                isPublicPlaylist && affinityRepo?.isArtistPenalized(item.artist) != true
                            }
                            .distinctBy { it.playlistId ?: it.browseId ?: it.id }

                        val scoredPlaylists = coroutineScope {
                            allPublicPlaylists.take(12).map { playlist ->
                                async {
                                    val identity = playlist.browseId ?: playlist.playlistId ?: playlist.id
                                    val browseId = if (identity.startsWith("VL")) identity else "VL$identity"
                                    val tracks = catalogClient.getAlbumOrPlaylist(browseId).getOrNull()?.tracks.orEmpty()
                                    if (tracks.isEmpty()) return@async playlist to 0

                                    var score = 0
                                    var matchingTracks = 0
                                    tracks.take(40).forEach { candidate ->
                                        if (candidate.id in tasteTrackIds) {
                                            score += 8
                                            matchingTracks++
                                        }
                                        val candidateArtists = ReleaseRecommendations.extractContributors(candidate.artist)
                                            .map(::normalize)
                                        val artistMatches = candidateArtists.count { artist ->
                                            tasteArtists.any { preferred -> artist.contains(preferred) || preferred.contains(artist) }
                                        }
                                        if (artistMatches > 0) {
                                            score += artistMatches * 4
                                            matchingTracks++
                                        }
                                        val affinity = affinityRepo?.getArtistAffinity(candidate.artist) ?: 0
                                        if (affinity > 0) score += affinity.coerceAtMost(8)
                                        if (affinityRepo?.isTrackPenalized(candidate.id) == true) score -= 5
                                    }
                                    val metadata = normalize("${playlist.title} ${playlist.artist}")
                                    if (tasteArtists.any(metadata::contains)) score += 3
                                    playlist to if (matchingTracks > 0) score else 0
                                }
                            }.awaitAll()
                        }

                        val communityPlaylists = scoredPlaylists
                            .filter { (_, score) -> score >= 4 }
                            .sortedByDescending { (_, score) -> score }
                            .map { it.first }
                            .take(10)
                        if (communityPlaylists.isNotEmpty()) {
                            HomeSection(
                                title = "Da comunidade",
                                strapline = "PLAYLISTS ESCOLHIDAS PARA O SEU GOSTO",
                                items = communityPlaylists,
                                style = HomeSectionStyle.COMMUNITY_PLAYLIST
                            )
                        } else null
                    }

                    radioDeferreds.awaitAll().forEach { (id, tracks) -> radioCache[id] = tracks }
                    artistShelvesResult = artistDeferreds.awaitAll().filterNotNull()
                    timeShelfResult = timeDeferred.await()
                    coversShelfResult = coversDeferred.await()
                    communityShelfResult = communityDeferred.await()
                } else {
                    // Prioriza seções nativas do InnerTube filtradas pelos params do chip.
                    // Só gera o "Mix de <chip>" por busca textual quando há afinidade de artista ou poucos resultados nativos.
                    val nativeSectionsCount = baseFeedData.sections.count { it.items.isNotEmpty() }
                    val shouldFetchPersonalizedMoodMix = !primaryArtist.isNullOrBlank() || nativeSectionsCount < 2
                    if (shouldFetchPersonalizedMoodMix) {
                        val moodQuery = if (!primaryArtist.isNullOrBlank()) {
                            "$primaryArtist ${selectedChip.title}"
                        } else {
                            "${selectedChip.title} music"
                        }
                        try {
                            val moodSearch = catalogClient.search(moodQuery, SearchFilter.SONGS).getOrNull()
                            val moodSongs = moodSearch?.songs?.filter {
                                affinityRepo?.isTrackPenalized(it.id) != true
                            }.orEmpty()
                            if (moodSongs.isNotEmpty()) {
                                moodShelfResult = HomeSection(
                                    title = "Mix de ${selectedChip.title}",
                                    strapline = "PERSONALIZADO PARA O SEU MOMENTO",
                                    items = moodSongs.shuffled(rng).take(16),
                                    style = HomeSectionStyle.QUICK_PICKS_GRID
                                )
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Falha ao sintetizar seção do chip ${selectedChip.title}: ${e.message}")
                        }
                    }
                }
            }
        }

        // -----------------------------------------------------------------------------------------
        // 1. SPEED DIAL / ACESSO RÁPIDO (Grade 3x3 Paginada — só aparece após atividade do usuário)
        // -----------------------------------------------------------------------------------------
        val hasUserListeningActivity = userRecent.isNotEmpty() || userLiked.isNotEmpty() || userPlaylists.isNotEmpty()
        if (selectedChip == null && hasUserListeningActivity) {
            val personalSpeedDial = mutableListOf<Track>()
            val seenPersonalIds = mutableSetOf<String>()

            // A. Atalho especial: Músicas Curtidas
            if (userLiked.isNotEmpty()) {
                val likedShortcut = Track(
                    id = "shortcut_liked_music",
                    title = "Músicas Curtidas",
                    artist = "Playlist automática",
                    album = "${userLiked.size} músicas",
                    thumbnailUrl = userLiked.firstOrNull()?.thumbnailUrl,
                    durationText = "${userLiked.size} músicas",
                    sourceIdentifier = "SHORTCUT_LIKED"
                )
                personalSpeedDial.add(likedShortcut)
                seenPersonalIds.add(likedShortcut.id)
            }

            // B. Playlists criadas pelo usuário
            userPlaylists.forEach { playlist ->
                if (personalSpeedDial.size < SPEED_DIAL_MAX_ITEMS && seenPersonalIds.add(playlist.id)) {
                    personalSpeedDial.add(
                        Track(
                            id = playlist.id,
                            title = playlist.title,
                            artist = "Sua playlist",
                            album = "${playlist.tracks.size} músicas",
                            thumbnailUrl = playlist.thumbnailUrl,
                            durationText = "${playlist.tracks.size} músicas",
                            sourceIdentifier = "USER_PLAYLIST",
                            playlistId = playlist.id
                        )
                    )
                }
            }

            // C. Faixas pessoais ranqueadas pelo gosto de longo prazo (curtidas + afinidade + leve bônus de recência)
            // para que ouvir 1 música diferente não tome conta de todo o Speed Dial.
            val likedIds = userLiked.map { it.id }.toSet()
            val recentRankMap = userRecent.mapIndexed { idx, t -> t.id to idx }.toMap()
            val rankedPersonalTracks = (userLiked + userRecent)
                .filter {
                    it.id.isNotBlank() &&
                        !it.isAlbumOrPlaylist &&
                        affinityRepo?.isTrackPenalized(it.id) != true
                }
                .distinctBy { it.id }
                .sortedByDescending { track ->
                    val likedBonus = if (track.id in likedIds) 10 else 0
                    val trackAffinity = (affinityRepo?.getTrackAffinity(track.id) ?: 0) * 2
                    val artistAffinity = (affinityRepo?.getArtistAffinity(track.artist) ?: 0).coerceIn(0, 15)
                    val recentIdx = recentRankMap[track.id]
                    val recencyBonus = when {
                        recentIdx == null -> 0
                        recentIdx < 3 -> 4
                        recentIdx < 8 -> 2
                        else -> 0
                    }
                    likedBonus + trackAffinity + artistAffinity + recencyBonus
                }

            rankedPersonalTracks.forEach { track ->
                if (personalSpeedDial.size < SPEED_DIAL_MAX_ITEMS && seenPersonalIds.add(track.id)) {
                    personalSpeedDial.add(track)
                }
            }

            // Pool de recomendações diverso para preencher espaços vazios (< 9 ou página incompleta):
            // 1) artistas favoritos/onboarding intercalados (round-robin)
            // 2) rádios multi-seed intercaladas
            // 3) catálogo base como último recurso
            val artistLists = artistShelvesResult.map { shelf ->
                shelf.items.filter {
                    it.id.isNotBlank() &&
                        affinityRepo?.isTrackPenalized(it.id) != true &&
                        affinityRepo?.isArtistPenalized(it.artist) != true
                }
            }.filter { it.isNotEmpty() }
            val interleavedArtistPicks = mutableListOf<Track>()
            val maxArtistListSize = artistLists.maxOfOrNull { it.size } ?: 0
            for (i in 0 until maxArtistListSize) {
                for (list in artistLists) {
                    if (i < list.size) interleavedArtistPicks.add(list[i])
                }
            }

            val radioLists = radioCache.values.map { list ->
                list.filter {
                    it.id.isNotBlank() &&
                        affinityRepo?.isTrackPenalized(it.id) != true &&
                        affinityRepo?.isArtistPenalized(it.artist) != true
                }.shuffled(rng)
            }.filter { it.isNotEmpty() }
            val interleavedRadioPicks = mutableListOf<Track>()
            val maxRadioListSize = radioLists.maxOfOrNull { it.size } ?: 0
            for (i in 0 until maxRadioListSize) {
                for (list in radioLists) {
                    if (i < list.size) interleavedRadioPicks.add(list[i])
                }
            }

            val fallbackPool = (interleavedArtistPicks + interleavedRadioPicks + baseFeedTracks.shuffled(rng))
                .distinctBy { it.id }

            val balancedSpeedDial = buildBalancedSpeedDialItems(
                personalItems = personalSpeedDial,
                recommendationPool = fallbackPool,
                maxItems = SPEED_DIAL_MAX_ITEMS,
                maxPerArtistInBackfill = 2
            )

            if (balancedSpeedDial.isNotEmpty()) {
                syntheticSections.add(
                    HomeSection(
                        title = "Acesso rápido",
                        strapline = "OUÇA DE NOVO E DESCUBRA",
                        items = balancedSpeedDial,
                        style = HomeSectionStyle.SPEED_DIAL
                    )
                )
            }
        }

        // -----------------------------------------------------------------------------------------
        // 2. SEU SUPERMIX (Favoritos Conhecidos + Novidades Contextuais rotacionadas)
        // -----------------------------------------------------------------------------------------
        if (includeRemoteContent && selectedChip == null && !supermixSeed.isNullOrBlank()) {
            val supermixItems = mutableListOf<Track>()
            val supermixSeenIds = mutableSetOf<String>()

            // 40% Favoritas e Recentes (embaralhadas levemente pelo seed diário/refresh)
            (userLiked + userRecent)
                .filter { it.id.isNotBlank() && affinityRepo?.isTrackPenalized(it.id) != true }
                .distinctBy { it.id }
                .shuffled(rng)
                .take(6)
                .forEach {
                    if (supermixSeenIds.add(it.id)) supermixItems.add(it)
                }

            // 60% Novidades da Rádio
            val supermixRadio = radioCache[supermixSeed].orEmpty().shuffled(rng)
            supermixRadio.forEach { rec ->
                if (supermixItems.size < 16 && supermixSeenIds.add(rec.id)) {
                    if (affinityRepo?.isTrackPenalized(rec.id) != true && affinityRepo?.isArtistPenalized(rec.artist) != true) {
                        supermixItems.add(rec)
                    }
                }
            }

            if (supermixItems.size >= 6) {
                val chosen = supermixItems.take(16)
                usedTrackIdsAcrossSections.addAll(chosen.map { it.id })
                syntheticSections.add(
                    HomeSection(
                        title = "Seu Supermix",
                        strapline = "FAVORITOS E NOVAS DESCOBERTAS",
                        items = chosen,
                        style = HomeSectionStyle.QUICK_PICKS_GRID
                    )
                )
            }
        }

        // -----------------------------------------------------------------------------------------
        // 3. PRATELEIRAS DEDICADAS POR ARTISTA ("Porque você ouve [Artista]")
        // -----------------------------------------------------------------------------------------
        syntheticSections.addAll(artistShelvesResult)

        // -----------------------------------------------------------------------------------------
        // 4. SEÇÃO CONTEXTUAL DE HORÁRIO
        // -----------------------------------------------------------------------------------------
        timeShelfResult?.let { section ->
            val deduped = section.items.filterNot { it.id in usedTrackIdsAcrossSections }
                .ifEmpty { section.items }
            usedTrackIdsAcrossSections.addAll(deduped.map { it.id })
            syntheticSections.add(section.copy(items = deduped))
        }

        // -----------------------------------------------------------------------------------------
        // 5. SEUS DOWNLOADS
        // -----------------------------------------------------------------------------------------
        if (selectedChip == null && (downloadedTracks.isNotEmpty() || userLiked.isNotEmpty())) {
            val downloadCards = listOf(
                Track(
                    id = "downloads_liked_music",
                    title = "Músicas Curtidas",
                    artist = "Playlist automática",
                    album = "${userLiked.size} músicas",
                    thumbnailUrl = userLiked.firstOrNull()?.thumbnailUrl,
                    durationText = "${userLiked.size} músicas",
                    sourceIdentifier = "DOWNLOADS_LIKED"
                ),
                Track(
                    id = "downloads_offline_mix",
                    title = "Mix Offline",
                    artist = "NERF Music",
                    album = "${if (downloadedTracks.isNotEmpty()) downloadedTracks.size else userLiked.size.coerceAtLeast(25)} faixas baixadas",
                    thumbnailUrl = downloadedTracks.firstOrNull()?.track?.thumbnailUrl ?: userRecent.firstOrNull()?.thumbnailUrl,
                    durationText = "${if (downloadedTracks.isNotEmpty()) downloadedTracks.size else userLiked.size.coerceAtLeast(25)} músicas",
                    sourceIdentifier = "DOWNLOADS_OFFLINE_MIX"
                )
            )

            syntheticSections.add(
                HomeSection(
                    title = "Seus downloads",
                    strapline = "DISPONÍVEIS OFFLINE",
                    items = downloadCards,
                    style = HomeSectionStyle.YOUR_DOWNLOADS
                )
            )
        }

        // -----------------------------------------------------------------------------------------
        // 6. COVERS E REMIXES
        // -----------------------------------------------------------------------------------------
        coversShelfResult?.let { syntheticSections.add(it) }

        // -----------------------------------------------------------------------------------------
        // 7. SUA DESCOBERTA DIÁRIA (Hero Card "Parecido com X de Y")
        // -----------------------------------------------------------------------------------------
        if (includeRemoteContent && selectedChip == null && !dailyDiscoverSeed.isNullOrBlank()) {
            val favoriteTrack = (userRecent + userLiked).firstOrNull { it.id == dailyDiscoverSeed }
                ?: userRecent.firstOrNull()
                ?: userLiked.firstOrNull()
            val radioCandidates = radioCache[dailyDiscoverSeed].orEmpty().shuffled(rng)
            if (favoriteTrack != null) {
                val candidate = radioCandidates.firstOrNull { c ->
                    c.id != favoriteTrack.id &&
                        c.id !in usedTrackIdsAcrossSections &&
                        userRecent.none { it.id == c.id } &&
                        userLiked.none { it.id == c.id } &&
                        affinityRepo?.isTrackPenalized(c.id) != true
                } ?: radioCandidates.firstOrNull { c ->
                    c.id != favoriteTrack.id &&
                        userRecent.none { it.id == c.id } &&
                        userLiked.none { it.id == c.id } &&
                        affinityRepo?.isTrackPenalized(c.id) != true
                }

                if (candidate != null) {
                    usedTrackIdsAcrossSections.add(candidate.id)
                    syntheticSections.add(
                        HomeSection(
                            title = "Sua descoberta diária",
                            strapline = "ESCOLHA ESPECIAL DE HOJE",
                            items = listOf(candidate),
                            style = HomeSectionStyle.DAILY_DISCOVER,
                            heroCategory = "NOVA DESCOBERTA",
                            heroSubtitle = "Parecido com ${favoriteTrack.title} de ${favoriteTrack.artist}"
                        )
                    )
                }
            }
        }

        // -----------------------------------------------------------------------------------------
        // 8. MOOD CHIP ATIVO
        // -----------------------------------------------------------------------------------------
        moodShelfResult?.let { syntheticSections.add(it) }

        // -----------------------------------------------------------------------------------------
        // 9. DA COMUNIDADE
        // -----------------------------------------------------------------------------------------
        communityShelfResult?.let { syntheticSections.add(it) }

        // -----------------------------------------------------------------------------------------
        // 10. SEÇÕES DO CATÁLOGO ORIGINAL
        // -----------------------------------------------------------------------------------------
        baseFeedData.sections.forEach { section ->
            val titleLower = section.title.lowercase()
            val isDuplicate = if (selectedChip != null) {
                // Em chips de humor/atividade, preserva as seções nativas retornadas pelos params do InnerTube
                titleLower.contains("speed dial") || titleLower.contains("acesso rápido")
            } else {
                titleLower.contains("escolha a dedo") ||
                    titleLower.contains("ouvir novamente") ||
                    titleLower.contains("speed dial") ||
                    titleLower.contains("acesso rápido") ||
                    titleLower.contains("supermix") ||
                    titleLower.contains("em alta") ||
                    titleLower.contains("trending") ||
                    titleLower.contains("novos vídeos") ||
                    titleLower.contains("new videos") ||
                    titleLower.contains("novos álbuns e singles") ||
                    titleLower.contains("new albums and singles")
            }

            if (!isDuplicate && section.items.isNotEmpty()) {
                val nonPenalized = section.items.filter { affinityRepo?.isTrackPenalized(it.id) != true }
                if (nonPenalized.isNotEmpty()) {
                    syntheticSections.add(section.copy(items = nonPenalized))
                }
            }
        }

        HomeFeedData(
            chips = baseFeedData.chips,
            sections = syntheticSections
        )
    }
}
