package com.trungtalk

/** Pure cache policy so completeness and expiry rules can be regression-tested without Android.
 * A future timestamp is treated as age zero to tolerate small device-clock corrections.
 */
internal object HskCachePolicy {
    fun isFreshCompleteCache(
        cachedLevels: Set<Int>,
        refreshedAt: Long,
        now: Long,
        ttlMs: Long
    ): Boolean {
        if (!(1..7).all { it in cachedLevels }) return false
        if (refreshedAt <= 0L || ttlMs <= 0L) return false
        val ageMs = (now - refreshedAt).coerceAtLeast(0L)
        return ageMs < ttlMs
    }
}
