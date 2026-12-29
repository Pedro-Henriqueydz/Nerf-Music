# Graph Report - Nerf Music  (2026-12-29)

## Corpus Check
- 164 files · ~176,720 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 63 file(s) not represented in the graph (top: .xml 44, .otf 5, (none) 2)

## Summary
- 2869 nodes · 7213 edges · 123 communities (59 shown, 64 thin omitted)
- Extraction: 99% EXTRACTED · 1% INFERRED · 0% AMBIGUOUS · INFERRED: 104 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `1de57afd`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- app.js
- PlayerScreen.kt
- RecapStoryPage
- MigrationManager
- SettingsScreen.kt
- AppUpdateManager.kt
- MusicViewModel
- InnerTubeCatalogClientTest
- JamSessionManager
- SocialShareHelper.kt
- steps
- VocalIsolationAudioProcessor
- .parseResponsiveListItem
- PlaylistOptionsBottomSheet
- .syncTimelineState
- HomeScreen
- KaraokeLyricsEngine
- .rank
- LibraryScreen.kt
- UserPlaylist
- SpotifyCanvasRepositoryImpl
- InMemorySharedPreferences
- LoudnessStandard
- .rank
- AudioMetadataTagger
- JamSessionSheet.kt
- LyricsNullSanitizationStressTest
- Block3EmpiricalChallengeTest
- LoudnessNormalizationAudioProcessor
- OnboardingScreen.kt
- index.mjs
- RecapVideoExporter.kt
- MigrationScreen.kt
- ExploreScreen.kt
- MainActivity.kt
- DownloadChunkRangeStressTest.kt
- MusicRepository
- KaraokeAndJamTest.kt
- LibraryRepositoryImpl
- FullPlayerSheet
- MainScreen.kt
- package.json
- SearchScreen.kt
- .update
- UserSettingsRepositoryImpl
- UserHistoryRepository
- SharePreviewSheet
- AudioPlayerService
- Track
- QueueAndConnectivityChallengerTest
- DownloadedTrackEntity
- ShareRules
- InnerTubeParserAdversarialStressTest
- Artist
- LyricsData
- HomeSection
- NERF Music
- HomeFeedData
- InnerTubeStreamResolver
- ShareCardInstrumentedTest.kt
- AudioQuality
- DownloadAudioQuality
- .onCreate
- .updateCurrentLyricsLine
- LyricsRepositoryImpl
- AudioCoreDownloadsCrossfadeQualityTest
- LibraryRepository.kt
- .loadHomeFeed
- launch
- UpdateNotificationHelper
- .initializePlayerController
- JamWebSocketServer.kt
- .applyKaraokeState
- LibraryTrackEntity
- JamGlobalRelayClient
- .updateAllWidgets
- SocialShareHelper
- .extract
- .onReceive
- ThreeByOneWidgetProvider.kt
- MusicRepositoryImpl
- ArtistScreen.kt
- NERF Music 1.5.1
- UserHistoryRepositoryImpl
- .syncNow
- .updateMediaNotificationLayout
- SettingsSubScreen
- OkHttpDownloader.kt
- file
- AudioCoreDownloadsCrossfadeQualityTest.kt
- .send
- CrossfadeEmpiricalTest
- UserAffinityRepository
- MusicViewModel.kt
- .isConnectedToWifi
- IOException
- Test
- .onOpen
- StreamResolver
- NERF Music — widget e prévia de compartilhamento
- NERF Music 1.5.0
- SmartDownloadWorker
- sw.js
- LibraryFilter
- .onCreate
- ConnectivityObserver
- BiquadFilter
- SearchFilter
- LibrarySortOption
- .checkAndTriggerTransition
- TrackRelatedData

## God Nodes (most connected - your core abstractions)
1. `MusicViewModel` - 238 edges
2. `Track` - 206 edges
3. `AudioPlayerService` - 84 edges
4. `InnerTubeCatalogClient` - 63 edges
5. `AudioQuality` - 54 edges
6. `LibraryRepositoryImpl` - 52 edges
7. `HomeSection` - 46 edges
8. `MigrationManager` - 46 edges
9. `UserSettingsRepositoryImpl` - 42 edges
10. `UserHistoryRepositoryImpl` - 36 edges

## Surprising Connections (you probably didn't know these)
- `Adicionado` --references--> `ArtistCredit`  [INFERRED]
  .github/release-notes/v1.5.2.md → app/src/main/java/com/nerf/music/data/model/Track.kt
- `Aprimorado e corrigido` --references--> `HomeFeedSynthesizer`  [INFERRED]
  .github/release-notes/v1.5.2.md → app/src/main/java/com/nerf/music/data/repository/HomeFeedSynthesizer.kt
- `Aprimorado e corrigido` --references--> `LibraryRepositoryImpl`  [INFERRED]
  .github/release-notes/v1.5.2.md → app/src/main/java/com/nerf/music/data/repository/LibraryRepository.kt
- `Aprimorado e corrigido` --references--> `AudioPlayerService`  [INFERRED]
  .github/release-notes/v1.5.2.md → app/src/main/java/com/nerf/music/player/AudioPlayerService.kt
- `Aprimorado e corrigido` --references--> `InnerTubeStreamResolver`  [INFERRED]
  .github/release-notes/v1.5.2.md → app/src/main/java/com/nerf/music/player/InnerTubeStreamResolver.kt

## Import Cycles
- None detected.

## Communities (123 total, 64 thin omitted)

### Community 0 - "app.js"
Cohesion: 0.10
Nodes (53): action(), advance(), apiSearch(), audio, card(), current(), download(), downloads (+45 more)

### Community 1 - "PlayerScreen.kt"
Cohesion: 0.03
Nodes (3): NestedScrollConnection, largestFittingCharacterBoundary(), splitInlineLyricIntoSegments()

### Community 2 - "RecapStoryPage"
Cohesion: 0.12
Nodes (19): RecapArtistStats, RecapSummary, RecapTrackStats, ArtistRow(), EmptyRecap(), formatRecapPlayCount(), formattedRecapDuration(), LegacyRecapStoryPage() (+11 more)

### Community 3 - "MigrationManager"
Cohesion: 0.07
Nodes (4): MigrationManager, PlaylistSummary, RawImportedItem, SecureStorageHelper

### Community 4 - "SettingsScreen.kt"
Cohesion: 0.21
Nodes (25): AboutSettingsScreen(), ContentDisplaySettingsScreen(), DataSaverSettingsScreen(), LoudnessNormalizationBottomSheet(), MediaQualitySettingsScreen(), PlaybackSettingsScreen(), QuickAccessCard(), RecommendationsSettingsScreen() (+17 more)

### Community 5 - "AppUpdateManager.kt"
Cohesion: 0.08
Nodes (7): SemanticVersion, UpdateRepository, UpdateRepositoryImpl, AppUpdateInfo, AppUpdateManager, BroadcastReceiver, AppUpdateManagerTest

### Community 8 - "JamSessionManager"
Cohesion: 0.06
Nodes (35): JamCommandType, ADD_TO_QUEUE, KICK_PARTICIPANT, MOVE_QUEUE_ITEM, PAUSE, PLAY, PLAY_NEXT_IN_QUEUE, PLAY_TRACK (+27 more)

### Community 10 - "steps"
Cohesion: 0.05
Nodes (39): if, runs-on, steps, GH_REPO, GH_TOKEN, RELEASE_KEY_ALIAS, RELEASE_KEY_PASSWORD, RELEASE_KEYSTORE_BASE64 (+31 more)

### Community 15 - "HomeScreen"
Cohesion: 0.13
Nodes (17): rememberSmoothFlingBehavior(), FlingBehavior, ExploreScreen(), HomeScreen(), HomeSongCard(), HomeSpeedDialPlaybackSection(), YtmDailyDiscoverHeroSection(), YtmDownloadCard() (+9 more)

### Community 16 - "KaraokeLyricsEngine"
Cohesion: 0.21
Nodes (3): BatchTranslationResult, KaraokeLyricsEngine, TranslationLanguageOption

### Community 18 - "LibraryScreen.kt"
Cohesion: 0.26
Nodes (9): LibraryGridCard(), LibraryListItem(), LibraryScreen(), NewBottomSheetOption(), PlaylistCollageCover(), TrackListDetailView(), UserPlaylistDetailView(), SaveToPlaylistSheet() (+1 more)

### Community 20 - "SpotifyCanvasRepositoryImpl"
Cohesion: 0.17
Nodes (6): CanvasStatus, NotFound, ServerError, SpotifyCanvasRepository, SpotifyCanvasRepositoryImpl, Success

### Community 21 - "InMemorySharedPreferences"
Cohesion: 0.11
Nodes (8): PlaybackSessionStore, SavedPlaybackSession, InMemorySharedPreferences, PlaybackSessionStoreTest, Adicionado, NERF Music 1.5.2, Notas técnicas da versão, Reprodução mais estável, tela inicial renovada e novo ícone

### Community 22 - "LoudnessStandard"
Cohesion: 0.07
Nodes (8): LoudnessStandard, APPLE_MUSIC, BROADCAST_EBU, CD_LOUD, CD_STANDARD, OFF, SPOTIFY, UserSettingsRepository

### Community 23 - ".rank"
Cohesion: 0.13
Nodes (4): ExploreRecommendations, ReleaseRecommendations, ExploreRecommendationsTest, ReleaseRecommendationsTest

### Community 24 - "AudioMetadataTagger"
Cohesion: 0.10
Nodes (4): AudioMetadataTagger, ExtractedMetadata, AudioMetadataTaggerTest, Editor

### Community 27 - "Block3EmpiricalChallengeTest"
Cohesion: 0.14
Nodes (6): Block3EmpiricalChallengeTest, DownloadOutcome, ALLOWED, BLOCKED_ALWAYS_ON, BLOCKED_AUTOMATIC_DATA_SAVER, BLOCKED_CELLULAR_DISABLED

### Community 28 - "LoudnessNormalizationAudioProcessor"
Cohesion: 0.09
Nodes (3): Biquad, LoudnessNormalizationAudioProcessor, LoudnessNormalizationAudioProcessorTest

### Community 29 - "OnboardingScreen.kt"
Cohesion: 0.07
Nodes (12): applePressFeedback(), AppleArtistSelectionStep(), AppleArtistSphereCard(), AppleGlassFeatureCard(), AppleWelcomeStep(), OnboardingScreen(), artistListeningShares(), ArtistMosaicTile() (+4 more)

### Community 30 - "index.mjs"
Cohesion: 0.09
Nodes (17): hash, manifest, root, worker, server, bridge, createCatalog(), validId() (+9 more)

### Community 32 - "MigrationScreen.kt"
Cohesion: 0.11
Nodes (7): AnonymousFileCard(), AnonymousLinkCard(), ConnectedServiceCard(), MigrationScreen(), WebViewClient, PrivacyBadgeCard(), SectionHeader()

### Community 33 - "ExploreScreen.kt"
Cohesion: 0.08
Nodes (3): AnimatedEqualizerBars(), ExploreMotionItem(), YtmExploreQuickButton()

### Community 35 - "DownloadChunkRangeStressTest.kt"
Cohesion: 0.05
Nodes (8): DownloadChunkRangeStressTest, ContextWrapper, InvocationHandler, StreamResolver, MimeAndContainerDetectionStressTest, ContextWrapper, InvocationHandler, StreamResolver

### Community 39 - "FullPlayerSheet"
Cohesion: 0.06
Nodes (28): PlaybackState, JamPersonWavesIcon(), JamSessionSheet(), JamSettingToggleRow(), JamVisualMatrixBadge(), AppleLyricsOptionsPopover(), AppleMusicLyricsView(), AppleMusicVolumeBar() (+20 more)

### Community 40 - "MainScreen.kt"
Cohesion: 0.06
Nodes (7): Explore, Home, Library, MainScreen(), Screen, Search, YtmPivotBar()

### Community 41 - "package.json"
Cohesion: 0.09
Nodes (18): @playwright/test, devDependencies, @playwright/test@1.65.2, engines, node, name, private, scripts (+10 more)

### Community 42 - "SearchScreen.kt"
Cohesion: 0.12
Nodes (5): ArtistResultCard(), RecentSearchCard(), SearchHistoryRowItem(), SearchScreen(), SearchSongRowItem()

### Community 43 - ".update"
Cohesion: 0.22
Nodes (5): Size, FOUR, THREE, TWO, WidgetRenderer

### Community 44 - "UserSettingsRepositoryImpl"
Cohesion: 0.09
Nodes (5): DataSaverMode, ALWAYS_OFF, ALWAYS_ON, AUTOMATIC, UserSettingsRepositoryImpl

### Community 46 - "SharePreviewSheet"
Cohesion: 0.33
Nodes (7): CircleAction(), DividerLine(), SectionLabel(), ShareAction(), ShareActionModern(), SharePreviewSheet(), StyleOption()

### Community 48 - "Track"
Cohesion: 0.21
Nodes (3): ArtistCredit, Track, TrackArtistCreditsTest

### Community 49 - "QueueAndConnectivityChallengerTest"
Cohesion: 0.19
Nodes (7): QueueExpansionState, COLLAPSED, EXPANDED, HALF_EXPANDED, ConnectivityRecoveryHarness, QueueAndConnectivityChallengerTest, QueueScrollControllerMock

### Community 50 - "DownloadedTrackEntity"
Cohesion: 0.17
Nodes (4): DownloadedTrackEntity, DownloadedTrack, PersistenceAndOrphanScannerStressTest, RoomDownloadedTrackEntityTest

### Community 53 - "Artist"
Cohesion: 0.21
Nodes (3): Artist, ArtistDetail, SearchResult

### Community 54 - "LyricsData"
Cohesion: 0.14
Nodes (3): LyricsData, SyncedLyricsLine, SyncedLyricsWord

### Community 55 - "HomeSection"
Cohesion: 0.13
Nodes (14): HomeChip, HomeFeedData, HomeSection, HomeSectionStyle, COMMUNITY_PLAYLIST, DAILY_DISCOVER, QUICK_PICKS_GRID, SPEED_DIAL (+6 more)

### Community 56 - "NERF Music"
Cohesion: 0.09
Nodes (21): Android, Compilar e instalar, NERF Music, Organização do código, Recursos, Requisitos, Tecnologias, Testes (+13 more)

### Community 58 - "InnerTubeStreamResolver"
Cohesion: 0.10
Nodes (5): CandidateFormat, ClientConfig, InnerTubeStreamResolver, InnerTubeStreamResolverTest, StreamQualitySelectorStressTest

### Community 61 - "AudioQuality"
Cohesion: 0.09
Nodes (13): AudioQuality, AUTOMATIC, HIGH, LOW, NORMAL, VERY_HIGH, CompositeStreamResolver, createDefaultStreamResolver() (+5 more)

### Community 62 - "DownloadAudioQuality"
Cohesion: 0.15
Nodes (7): SmartDownloadManager, SmartDownloadSyncState, DownloadAudioQuality, HIGH, LOSSLESS, NORMAL, VERY_HIGH

### Community 65 - "LyricsRepositoryImpl"
Cohesion: 0.20
Nodes (3): LyricsRepository, LyricsRepositoryImpl, optCleanString()

### Community 68 - "AudioCoreDownloadsCrossfadeQualityTest"
Cohesion: 0.13
Nodes (4): AudioCoreDownloadsCrossfadeQualityTest, InvocationHandler, StreamResolver, StreamResolver

### Community 76 - ".initializePlayerController"
Cohesion: 0.15
Nodes (6): BackupPreviewState, normalizeRecapArtistName(), RecapArtistContribution, RecapArtistCredit, splitNames(), splitRecapArtistCredit()

### Community 77 - "JamWebSocketServer.kt"
Cohesion: 0.09
Nodes (5): ImportedPlaylistIdentity, ClientConnection, JamWebSocketServer, WsFrame, ImportedPlaylistIdentityTest

### Community 80 - "LibraryTrackEntity"
Cohesion: 0.06
Nodes (13): AnnualTrackStatsEntity, AppDatabase, AnnualTrackStatsWithTrack, LibraryTrackDao, LibraryTrackEntity, BackupPreferenceEntry, BackupPreview, BackupRepository (+5 more)

### Community 83 - "SocialShareHelper"
Cohesion: 0.27
Nodes (6): PaletteColors, SocialShareHelper, Style, FULL_COVER, GLASS, MINIMAL

### Community 84 - ".extract"
Cohesion: 0.24
Nodes (3): ArtworkColorsInstrumentedTest, ArtworkColors, Colors

### Community 88 - "ArtistScreen.kt"
Cohesion: 0.12
Nodes (9): AlbumHeroHeader(), AlbumScreen(), AlbumTrackRow(), ArtistAboutCard(), ArtistCircularCard(), ArtistHeroHeader(), ArtistScreen(), ArtistTopSongRow() (+1 more)

### Community 89 - "NERF Music 1.5.1"
Cohesion: 0.33
Nodes (5): Adicionado, Aprimorado e corrigido, Backups mais seguros e recomendações no seu controle, NERF Music 1.5.1, Notas técnicas da versão

### Community 90 - "UserHistoryRepositoryImpl"
Cohesion: 0.05
Nodes (6): artistMatchKey(), UserAffinityRepositoryImpl, UserHistoryRepositoryImpl, OnboardingFlowTest, ContextWrapper, InvocationHandler

### Community 93 - "SettingsSubScreen"
Cohesion: 0.20
Nodes (10): SettingsSubScreen, ABOUT, CONTENT_DISPLAY, DATA_SAVER, MAIN, MEDIA_QUALITY, MIGRATION, PLAYBACK (+2 more)

### Community 94 - "OkHttpDownloader.kt"
Cohesion: 0.08
Nodes (4): NerfMusicApp, NewPipeStreamResolver, OkHttpDownloader, NewPipeStreamResolverTest

### Community 101 - "MusicViewModel.kt"
Cohesion: 0.08
Nodes (8): RecapCalendar, RecapCalendarState, RadioTuningMode, BALANCED, DEEP_CUTS, DISCOVERY, FAMILIAR, SmartRadioEngine

### Community 108 - "NERF Music — widget e prévia de compartilhamento"
Cohesion: 0.40
Nodes (4): NERF Music — widget e prévia de compartilhamento, Prévia de compartilhamento, Revisão visual, Widget expandido

### Community 110 - "NERF Music 1.5.0"
Cohesion: 0.33
Nodes (5): Adicionado, Alterado e corrigido, NERF Music 1.5.0, Notas técnicas da versão, Seu ano com música está aqui 🎧

### Community 113 - "LibraryFilter"
Cohesion: 0.29
Nodes (7): LibraryFilter, ALBUMS, ALL, ARTISTS, DOWNLOADS, PLAYLISTS, SONGS

### Community 115 - "ConnectivityObserver"
Cohesion: 0.28
Nodes (6): ConnectivityObserver, Status, Available, Losing, Lost, Unavailable

### Community 117 - "SearchFilter"
Cohesion: 0.33
Nodes (5): SearchFilter, ALBUMS, ALL, ARTISTS, SONGS

### Community 120 - "LibrarySortOption"
Cohesion: 0.50
Nodes (4): LibrarySortOption, A_TO_Z, RECENT, RECENTLY_ADDED

## Knowledge Gaps
- **97 isolated node(s):** `SPEED_DIAL`, `QUICK_PICKS_GRID`, `TWO_ROW_CAROUSEL`, `DAILY_DISCOVER`, `YOUR_DOWNLOADS` (+92 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 662 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **64 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Track` connect `Track` to `PlayerScreen.kt`, `RecapStoryPage`, `MigrationManager`, `TrackRelatedData`, `MusicViewModel`, `InnerTubeCatalogClientTest`, `JamSessionManager`, `SocialShareHelper.kt`, `.parseResponsiveListItem`, `.syncTimelineState`, `HomeScreen`, `KaraokeLyricsEngine`, `LibraryScreen.kt`, `UserPlaylist`, `InMemorySharedPreferences`, `.rank`, `AudioMetadataTagger`, `JamSessionSheet.kt`, `DownloadChunkRangeStressTest.kt`, `KaraokeAndJamTest.kt`, `LibraryRepositoryImpl`, `FullPlayerSheet`, `MainScreen.kt`, `SearchScreen.kt`, `.update`, `UserHistoryRepository`, `SharePreviewSheet`, `DownloadedTrackEntity`, `Artist`, `LyricsData`, `HomeSection`, `HomeFeedData`, `ShareCardInstrumentedTest.kt`, `WidgetRenderer.kt`, `DownloadAudioQuality`, `.loadLyrics`, `LibraryRepository.kt`, `.initializePlayerController`, `AudioPlayerService.kt`, `LibraryTrackEntity`, `SocialShareHelper`, `MusicRepositoryImpl`, `ArtistScreen.kt`, `UserHistoryRepositoryImpl`, `.syncNow`, `.updateMediaNotificationLayout`, `AudioCoreDownloadsCrossfadeQualityTest.kt`, `UserAffinityRepository`, `.onStartCommand`, `MusicViewModel.kt`, `.isConnectedToWifi`, `.prefetchStandbyInstrumentalForTrack`?**
  _High betweenness centrality (0.218) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `AudioPlayerService` (e.g. with `VocalIsolationAudioProcessor` and `Aprimorado e corrigido`) actually correct?**
  _`AudioPlayerService` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `SPEED_DIAL`, `QUICK_PICKS_GRID`, `TWO_ROW_CAROUSEL` to the rest of the system?**
  _97 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `app.js` be split into smaller, more focused modules?**
  _Cohesion score 0.09877264757451783 - nodes in this community are weakly interconnected._
- **Why does `MusicViewModel` connect `MusicViewModel` to `RecapStoryPage`, `MigrationManager`, `SettingsScreen.kt`, `AppUpdateManager.kt`, `JamSessionManager`, `.syncTimelineState`, `HomeScreen`, `LibraryScreen.kt`, `UserPlaylist`, `SpotifyCanvasRepositoryImpl`, `InMemorySharedPreferences`, `LoudnessStandard`, `.rank`, `JamSessionSheet.kt`, `MigrationScreen.kt`, `ExploreScreen.kt`, `MainActivity.kt`, `MusicRepository`, `FullPlayerSheet`, `MainScreen.kt`, `SearchScreen.kt`, `UserSettingsRepositoryImpl`, `UserHistoryRepository`, `AudioPlayerService`, `Track`, `DownloadedTrackEntity`, `Artist`, `LyricsData`, `HomeSection`, `HomeFeedData`, `AudioQuality`, `DownloadAudioQuality`, `.updateCurrentLyricsLine`, `LyricsRepositoryImpl`, `.loadLyrics`, `LibraryRepository.kt`, `.loadHomeFeed`, `UpdateNotificationHelper`, `.initializePlayerController`, `AudioPlayerService.kt`, `MusicRepositoryImpl`, `ArtistScreen.kt`, `OkHttpDownloader.kt`, `file`, `UserAffinityRepository`, `MusicViewModel.kt`, `.isConnectedToWifi`, `.clearStreamCache`, `SmartDownloadWorker`, `ConnectivityObserver`, `SearchFilter`, `.prefetchStandbyInstrumentalForTrack`?**
  _High betweenness centrality (0.206) - this node is a cross-community bridge._
- **Should `PlayerScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.029304029304029304 - nodes in this community are weakly interconnected._
- **Why does `AudioPlayerService` connect `AudioPlayerService` to `MusicViewModel`, `JamSessionManager`, `VocalIsolationAudioProcessor`, `LoudnessStandard`, `LibraryRepositoryImpl`, `.update`, `WidgetRenderer.kt`, `AudioQuality`, `.loadLyrics`, `LibraryRepository.kt`, `.initializePlayerController`, `AudioPlayerService.kt`, `.applyKaraokeState`, `.updateMediaNotificationLayout`, `AudioCoreDownloadsCrossfadeQualityTest.kt`, `.onStartCommand`, `MusicViewModel.kt`, `.clearStreamCache`, `.onCreate`, `.prefetchStandbyInstrumentalForTrack`, `.checkAndTriggerTransition`?**
  _High betweenness centrality (0.048) - this node is a cross-community bridge._