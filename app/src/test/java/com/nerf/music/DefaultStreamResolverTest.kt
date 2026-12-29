package com.nerf.music

import com.nerf.music.data.repository.AudioQuality
import com.nerf.music.player.CompositeStreamResolver
import com.nerf.music.player.InnerTubeStreamResolver
import com.nerf.music.player.NewPipeStreamResolver
import com.nerf.music.player.StreamResolver
import com.nerf.music.player.createDefaultStreamResolver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultStreamResolverTest {

    @Test
    fun defaultResolverPrefersQualityAwareNewPipeAndKeepsInnerTubeFallback() {
        val resolver = createDefaultStreamResolver(context = null) as CompositeStreamResolver

        assertTrue(resolver.primary is NewPipeStreamResolver)
        assertTrue(resolver.secondary is InnerTubeStreamResolver)
    }

    @Test
    fun compositeStreamResolverPassesTargetQualityToSecondaryOnPrimaryFailure() = runBlocking {
        var receivedPrimaryQuality: AudioQuality? = null
        var receivedSecondaryQuality: AudioQuality? = null

        val mockPrimary = object : StreamResolver {
            override suspend fun resolveStreamUrl(videoId: String): Result<String> = Result.failure(Exception("fail"))
            override suspend fun resolveStreamUrl(videoId: String, targetQuality: AudioQuality?): Result<String> {
                receivedPrimaryQuality = targetQuality
                return Result.failure(Exception("primary failed"))
            }
        }
        val mockSecondary = object : StreamResolver {
            override suspend fun resolveStreamUrl(videoId: String): Result<String> = Result.success("http://example.com/stream")
            override suspend fun resolveStreamUrl(videoId: String, targetQuality: AudioQuality?): Result<String> {
                receivedSecondaryQuality = targetQuality
                return Result.success("http://example.com/stream")
            }
        }

        val composite = CompositeStreamResolver(mockPrimary, mockSecondary)
        val result = composite.resolveStreamUrl("test_vid", AudioQuality.LOW)

        assertTrue(result.isSuccess)
        assertEquals(AudioQuality.LOW, receivedPrimaryQuality)
        assertEquals(AudioQuality.LOW, receivedSecondaryQuality)
    }

    @Test
    fun compositeStreamResolverPreferSecondaryTriesSecondaryFirstAndFallsBackToPrimary() = runBlocking {
        val callOrder = mutableListOf<String>()

        val mockPrimary = object : StreamResolver {
            override suspend fun resolveStreamUrl(videoId: String): Result<String> = Result.success("http://primary")
            override suspend fun resolveStreamUrl(videoId: String, targetQuality: AudioQuality?): Result<String> {
                callOrder.add("primary")
                return Result.success("http://primary/stream")
            }
        }
        val mockSecondary = object : StreamResolver {
            override suspend fun resolveStreamUrl(videoId: String): Result<String> = Result.failure(Exception("sec fail"))
            override suspend fun resolveStreamUrl(videoId: String, targetQuality: AudioQuality?): Result<String> {
                callOrder.add("secondary")
                return Result.failure(Exception("secondary failed"))
            }
        }

        val composite = CompositeStreamResolver(mockPrimary, mockSecondary)
        val result = composite.resolveStreamUrlWithFallbackHint("test_vid", AudioQuality.HIGH, preferSecondary = true)

        assertTrue(result.isSuccess)
        assertEquals("http://primary/stream", result.getOrNull())
        assertEquals(listOf("secondary", "primary"), callOrder)
    }
}
