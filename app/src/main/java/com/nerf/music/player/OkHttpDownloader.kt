package com.nerf.music.player

import android.util.Log
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Response
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/**
 * Implementação de [Downloader] para o NewPipeExtractor utilizando OkHttpClient.
 * Gerencia requisições de rede, cookies e extração de páginas do YouTube de forma eficiente.
 */
class OkHttpDownloader(
    private val client: OkHttpClient = sharedClient
) : Downloader() {

    companion object {
        private const val TAG = "OkHttpDownloader"
        const val STREAM_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"

        /**
         * Força resolução IPv4-first para garantir que /youtubei/v1/player e googlevideo.com
         * usem a mesma família de IP (evita HTTP 403 por mismatch IPv4/IPv6 em redes dual-stack).
         */
        private val ipv4FirstDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val addresses = Dns.SYSTEM.lookup(hostname)
                return addresses.sortedBy { if (it is Inet4Address) 0 else 1 }
            }
        }

        val sharedClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .dns(ipv4FirstDns)
                .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        }

        private val probeClient: OkHttpClient by lazy {
            sharedClient.newBuilder()
                .callTimeout(5, TimeUnit.SECONDS)
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(4, TimeUnit.SECONDS)
                .build()
        }

        /**
         * Faz um probe leve sem cabeçalho Range (exatamente como o ExoPlayer abre o stream)
         * fechando a resposta imediatamente após ler os headers. Isso evita falsos positivos HTTP 206
         * em URLs limitadas aos primeiros 512 KB (gate de PO Token / anti-bot do YouTube).
         */
        fun isStreamUrlReachable(url: String, userAgent: String? = null): Boolean {
            if (url.isBlank()) return false
            return try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", userAgent ?: STREAM_USER_AGENT)
                    .get()
                    .build()
                probeClient.newCall(req).execute().use { resp ->
                    val ok = resp.code == 200 || resp.code == 206
                    if (!ok) {
                        Log.w(TAG, "Stream probe (full) rejeitou URL (HTTP ${resp.code})")
                    }
                    ok
                }
            } catch (e: Exception) {
                Log.w(TAG, "Stream probe falhou: ${e.message}")
                false
            }
        }
    }
    @Throws(IOException::class)
    override fun execute(request: org.schabi.newpipe.extractor.downloader.Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val headersBuilder = Headers.Builder()
        var hasUserAgent = false
        var contentTypeHeader: String? = null
        for ((key, values) in headers) {
            if (key.equals("User-Agent", ignoreCase = true) && values.isNotEmpty()) {
                hasUserAgent = true
            }
            if (key.equals("Content-Type", ignoreCase = true) && values.isNotEmpty()) {
                contentTypeHeader = values[0]
            }
            for (value in values) {
                headersBuilder.add(key, value)
            }
        }

        // Garante cabeçalhos padrão úteis
        if (!hasUserAgent) {
            headersBuilder.add(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"
            )
        }

        val requestBody = if (dataToSend != null && (httpMethod == "POST" || httpMethod == "PUT")) {
            val contentType = contentTypeHeader ?: "application/json; charset=utf-8"
            dataToSend.toRequestBody(contentType.toMediaType())
        } else if (httpMethod == "POST") {
            byteArrayOf().toRequestBody(null)
        } else {
            null
        }

        val okHttpRequest = Request.Builder()
            .url(url)
            .headers(headersBuilder.build())
            .method(httpMethod, requestBody)
            .build()

        return client.newCall(okHttpRequest).execute().use { response ->
            val bodyString = response.body?.string() ?: ""
            val responseCode = response.code
            val responseMessage = response.message
            val responseHeaders = response.headers.toMultimap()
            val latestUrl = response.request.url.toString()

            Response(
                responseCode,
                responseMessage,
                responseHeaders,
                bodyString,
                latestUrl
            )
        }
    }
}
