package com.nerf.music.player

import android.content.Context
import android.util.Log
import com.nerf.music.data.repository.AudioQuality
import com.nerf.music.util.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Resolvedor de stream real para o catálogo do YouTube Music via InnerTube.
 *
 * Utiliza o endpoint `/youtubei/v1/player` com estratégias de fallback de múltiplos clientes,
 * priorizando clientes da Apple (IOS_MUSIC, IOS) e Web Remix com sincronização estrita de headers
 * (User-Agent, Origin, Referer) para contornar restrições de DRM e autenticação em faixas musicais.
 */
class InnerTubeStreamResolver(
    private val httpClient: OkHttpClient = OkHttpDownloader.sharedClient,
    private val context: Context? = null
) : StreamResolver {

    companion object {
        private const val TAG = "InnerTubeStreamResolver"
        private const val YOUTUBE_PLAYER_URL = "https://www.youtube.com/youtubei/v1/player"
        private const val YOUTUBE_MUSIC_PLAYER_URL = "https://music.youtube.com/youtubei/v1/player"
        private const val YOUTUBE_VISITOR_ID_URL = "https://www.youtube.com/youtubei/v1/visitor_id"
        private const val VISITOR_DATA_TTL_MS = 30L * 60L * 1000L
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        @Volatile
        private var cachedVisitorData: String? = null

        @Volatile
        private var cachedVisitorDataAtMs: Long = 0L
    }

    private fun getOrFetchVisitorData(): String? {
        val now = System.currentTimeMillis()
        val existing = cachedVisitorData
        if (!existing.isNullOrBlank() && (now - cachedVisitorDataAtMs) < VISITOR_DATA_TTL_MS) {
            return existing
        }
        return try {
            val payload = JSONObject().put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB")
                        .put("clientVersion", "2.20250317.01.00")
                        .put("hl", "pt-BR")
                        .put("gl", "BR")
                )
            )
            val request = Request.Builder()
                .url(YOUTUBE_VISITOR_ID_URL)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("User-Agent", OkHttpDownloader.STREAM_USER_AGENT)
                .build()
            httpClient.newCall(request).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val vd = JSONObject(body).optJSONObject("responseContext")?.optString("visitorData")
                    if (!vd.isNullOrBlank()) {
                        cachedVisitorData = vd
                        cachedVisitorDataAtMs = now
                        vd
                    } else null
                } else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao obter visitorData: ${e.message}")
            null
        }
    }

    override suspend fun resolveStreamUrl(videoId: String): Result<String> =
        resolveStreamUrl(videoId, targetQuality = null)

    override suspend fun resolveStreamUrl(videoId: String, targetQuality: AudioQuality?): Result<String> = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Identificador de vídeo vazio"))
        }

        // Lista de clientes ordenados por eficácia comprovada no catálogo musical (IOS primeiro)
        val clientConfigs = listOf(
            // 1. IOS moderno (20.x — maior taxa de URLs diretas sem LOGIN_REQUIRED)
            ClientConfig(
                clientName = "IOS",
                clientVersion = "20.10.4",
                endpointUrl = YOUTUBE_PLAYER_URL,
                userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
                origin = "https://www.youtube.com",
                deviceMake = "Apple",
                deviceModel = "iPhone16,2",
                osName = "iPhone",
                osVersion = "18.3.2"
            ),
            // 2. ANDROID_VR (perfil Quest 3 — fallback direto quando disponível)
            ClientConfig(
                clientName = "ANDROID_VR",
                clientVersion = "1.65.10",
                endpointUrl = YOUTUBE_PLAYER_URL,
                userAgent = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
                origin = "https://www.youtube.com",
                deviceMake = "Oculus",
                deviceModel = "Quest 3",
                osName = "Android",
                osVersion = "12L",
                platform = "MOBILE"
            ),
            // 3. IOS_MUSIC (cliente oficial do app YouTube Music no iOS)
            ClientConfig(
                clientName = "IOS_MUSIC",
                clientVersion = "7.16",
                endpointUrl = YOUTUBE_MUSIC_PLAYER_URL,
                userAgent = "com.google.ios.youtubemusic/7.16 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
                origin = "https://music.youtube.com",
                deviceMake = "Apple",
                deviceModel = "iPhone16,2",
                osName = "iOS",
                osVersion = "18.3.2"
            ),
            // 4. WEB_REMIX (cliente web do YouTube Music)
            ClientConfig(
                clientName = "WEB_REMIX",
                clientVersion = "1.20250317.01.00",
                endpointUrl = YOUTUBE_MUSIC_PLAYER_URL,
                userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36",
                origin = "https://music.youtube.com"
            )
        )

        val visitorData = getOrFetchVisitorData()

        for (config in clientConfigs) {
            try {
                val payload = buildPlayerPayload(videoId, config, visitorData)
                val requestBuilder = Request.Builder()
                    .url(config.endpointUrl)
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .header("User-Agent", config.userAgent)
                    .header("Origin", config.origin)
                    .header("Referer", "${config.origin}/")
                    .header("Accept-Language", "pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7")
                if (!visitorData.isNullOrBlank()) {
                    requestBuilder.header("X-Goog-Visitor-Id", visitorData)
                }
                val request = requestBuilder.build()

                val candidates = httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string() ?: ""
                        extractCandidateAudioUrls(body, config.clientName, targetQuality)
                    } else {
                        Log.w(TAG, "[${config.clientName}] HTTP ${response.code} ao resolver videoId=$videoId")
                        emptyList()
                    }
                }
                for (candidate in candidates) {
                    if (OkHttpDownloader.isStreamUrlReachable(candidate.url, OkHttpDownloader.STREAM_USER_AGENT)) {
                        Log.i(TAG, "[${config.clientName}] URL validada (itag=${candidate.itag}, bitrate=${candidate.bitrate}) para videoId=$videoId")
                        return@withContext Result.success(candidate.url)
                    }
                    Log.w(TAG, "[${config.clientName}] Candidate itag=${candidate.itag} rejeitado pelo probe HTTP para videoId=$videoId")
                }
            } catch (e: Exception) {
                Log.w(TAG, "[${config.clientName}] Falha na requisição para videoId=$videoId: ${e.message}")
            }
        }

        Log.e(TAG, "Nenhum cliente conseguiu resolver uma URL de áudio direta para videoId=$videoId")
        Result.failure(IOException("Falha ao carregar a faixa. O servidor recusou a conexão."))
    }

    private data class ClientConfig(
        val clientName: String,
        val clientVersion: String,
        val endpointUrl: String,
        val userAgent: String,
        val origin: String,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val osName: String? = null,
        val osVersion: String? = null,
        val platform: String? = null
    )

    private fun buildPlayerPayload(videoId: String, config: ClientConfig, visitorData: String? = null): JSONObject {
        val root = JSONObject()
        root.put("videoId", videoId)
        root.put("contentCheckOk", true)
        root.put("racyCheckOk", true)

        val context = JSONObject()
        val client = JSONObject()
        client.put("clientName", config.clientName)
        client.put("clientVersion", config.clientVersion)
        client.put("hl", "pt-BR")
        client.put("gl", "BR")
        if (!visitorData.isNullOrBlank()) {
            client.put("visitorData", visitorData)
        }

        config.deviceMake?.let { client.put("deviceMake", it) }
        config.deviceModel?.let { client.put("deviceModel", it) }
        config.osName?.let { client.put("osName", it) }
        config.osVersion?.let { client.put("osVersion", it) }
        config.platform?.let { client.put("platform", it) }

        context.put("client", client)
        root.put("context", context)
        return root
    }

    /**
     * Extrai a URL direta de áudio disponível no JSON retornado pelo endpoint player com suporte
     * à seleção de qualidade alvo (AudioQuality) e priorização de Opus (audio/webm, itag 251).
     */
    fun extractAudioUrlFromPlayerResponse(
        jsonString: String,
        clientName: String = "CLIENT",
        targetQuality: AudioQuality? = null
    ): String? {
        val selected = extractCandidateAudioUrls(jsonString, clientName, targetQuality).firstOrNull() ?: return null
        Log.i(TAG, "[$clientName] Faixa selecionada com sucesso (itag: ${selected.itag}, bitrate: ${selected.bitrate}, mime: ${selected.mimeType})")
        return selected.url
    }

    private fun extractCandidateAudioUrls(
        jsonString: String,
        clientName: String = "CLIENT",
        targetQuality: AudioQuality? = null
    ): List<CandidateFormat> {
        if (jsonString.isBlank()) return emptyList()

        return try {
            val root = JSONObject(jsonString)
            val playabilityStatus = root.optJSONObject("playabilityStatus")
            val status = playabilityStatus?.optString("status") ?: "STATUS_AUSENTE"
            val reason = playabilityStatus?.optString("reason") ?: ""

            if (status != "OK") {
                Log.w(TAG, "[$clientName] playabilityStatus não OK: status=$status, reason=$reason")
                return emptyList()
            }

            val streamingData = root.optJSONObject("streamingData")
            if (streamingData == null) {
                Log.w(TAG, "[$clientName] streamingData ausente na resposta")
                return emptyList()
            }

            val candidates = mutableListOf<CandidateFormat>()

            // 1. Procura em adaptiveFormats (DASH / formatos isolados de áudio)
            val adaptiveFormats = streamingData.optJSONArray("adaptiveFormats")
            if (adaptiveFormats != null) {
                for (i in 0 until adaptiveFormats.length()) {
                    val format = adaptiveFormats.optJSONObject(i) ?: continue
                    val mimeType = format.optString("mimeType")
                    val isAudio = mimeType.startsWith("audio/")
                    val url = format.optString("url")
                    val hasCipher = format.has("signatureCipher") || format.has("cipher")
                    val itag = format.optInt("itag", -1)
                    val bitrate = format.optLong("bitrate", 0L)

                    if (isAudio && url.isNullOrBlank() && hasCipher) {
                        Log.w(TAG, "[$clientName] Áudio bloqueado por Cipher para itag=$itag (mime=$mimeType)")
                    }

                    if (isAudio && !url.isNullOrBlank() && !hasCipher) {
                        candidates.add(CandidateFormat(url = url, mimeType = mimeType, itag = itag, bitrate = bitrate))
                    }
                }
            }

            // 2. Se não encontrou URL direta em adaptiveFormats, verifica formats progressivos
            if (candidates.isEmpty()) {
                val formats = streamingData.optJSONArray("formats")
                if (formats != null) {
                    for (i in 0 until formats.length()) {
                        val format = formats.optJSONObject(i) ?: continue
                        val url = format.optString("url")
                        val hasCipher = format.has("signatureCipher") || format.has("cipher")
                        val mimeType = format.optString("mimeType")
                        val itag = format.optInt("itag", -1)
                        val bitrate = format.optLong("bitrate", 0L)

                        if (url.isNullOrBlank() && hasCipher) {
                            Log.w(TAG, "[$clientName] Áudio progressivo bloqueado por Cipher para itag=$itag")
                        }

                        if (!url.isNullOrBlank() && !hasCipher &&
                            (mimeType.contains("audio") || mimeType.contains("mp4") || mimeType.contains("webm"))
                        ) {
                            candidates.add(CandidateFormat(url = url, mimeType = mimeType, itag = itag, bitrate = bitrate))
                        }
                    }
                }
            }

            if (candidates.isEmpty()) {
                Log.w(TAG, "[$clientName] Nenhum formato de áudio reproduzível direto encontrado")
                return emptyList()
            }

            val selected = selectPrimaryCandidate(candidates, targetQuality)
            val fallbackAac = candidates.filter { it.itag == 140 && it.url != selected.url }
            val remaining = candidates
                .filter { it.url != selected.url && it.itag != 140 }
                .sortedByDescending { it.bitrate }
            listOf(selected) + fallbackAac + remaining
        } catch (e: Exception) {
            Log.e(TAG, "[$clientName] Erro ao analisar resposta do player: ${e.message}")
            emptyList()
        }
    }

    private fun selectPrimaryCandidate(
        candidates: List<CandidateFormat>,
        targetQuality: AudioQuality?
    ): CandidateFormat {
        return when (targetQuality) {
            AudioQuality.LOW -> candidates.minByOrNull { it.bitrate }
            AudioQuality.NORMAL -> candidates.minByOrNull { kotlin.math.abs(it.bitrate - 128_000) }
            AudioQuality.HIGH, AudioQuality.VERY_HIGH -> {
                val itag251 = candidates.firstOrNull { it.itag == 251 }
                if (itag251 != null) {
                    itag251
                } else {
                    val opusCandidates = candidates.filter {
                        it.mimeType.contains("webm", ignoreCase = true) || it.mimeType.contains("opus", ignoreCase = true)
                    }
                    opusCandidates.maxByOrNull { it.bitrate } ?: candidates.maxByOrNull { it.bitrate }
                }
            }
            AudioQuality.AUTOMATIC -> {
                val isWifi = context?.let { NetworkUtils.isConnectedToWifi(it) } ?: true
                if (isWifi) {
                    val itag251 = candidates.firstOrNull { it.itag == 251 }
                    if (itag251 != null) {
                        itag251
                    } else {
                        val opusCandidates = candidates.filter {
                            it.mimeType.contains("webm", ignoreCase = true) || it.mimeType.contains("opus", ignoreCase = true)
                        }
                        opusCandidates.maxByOrNull { it.bitrate } ?: candidates.maxByOrNull { it.bitrate }
                    }
                } else {
                    candidates.minByOrNull { kotlin.math.abs(it.bitrate - 128_000) }
                }
            }
            null -> {
                val itag251 = candidates.firstOrNull { it.itag == 251 }
                val maxBitrate = candidates.maxOfOrNull { it.bitrate } ?: 0L
                if (itag251 != null && itag251.bitrate >= maxBitrate) {
                    itag251
                } else {
                    candidates.maxByOrNull { it.bitrate }
                }
            }
        } ?: candidates.first()
    }

    private data class CandidateFormat(
        val url: String,
        val mimeType: String,
        val itag: Int,
        val bitrate: Long
    )
}
