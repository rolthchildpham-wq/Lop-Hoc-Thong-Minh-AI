package com.trungtalk

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HskCachePolicyTest {
    private val allLevels = (1..7).toSet()
    private val ttl = 24L * 60L * 60L * 1000L

    @Test
    fun acceptsCompleteCacheWithinTtl() {
        assertTrue(HskCachePolicy.isFreshCompleteCache(allLevels, 10_000L, 10_000L + ttl - 1L, ttl))
    }

    @Test
    fun rejectsCacheWhenAnyLevelIsMissing() {
        assertFalse(HskCachePolicy.isFreshCompleteCache(allLevels - 6, 10_000L, 10_001L, ttl))
    }

    @Test
    fun rejectsExpiredCache() {
        assertFalse(HskCachePolicy.isFreshCompleteCache(allLevels, 10_000L, 10_000L + ttl, ttl))
    }

    @Test
    fun rejectsMissingTimestampAndInvalidTtl() {
        assertFalse(HskCachePolicy.isFreshCompleteCache(allLevels, 0L, 10_000L, ttl))
        assertFalse(HskCachePolicy.isFreshCompleteCache(allLevels, 10_000L, 10_001L, 0L))
    }
}
