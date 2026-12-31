package com.kulzos.android.data.remote

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RateLimiter(
    private val minIntervalMs: Long = 1_000L,
) {
    private val mutex = Mutex()
    private var lastRequestAt = 0L

    suspend fun <T> withPermit(block: suspend () -> T): T = mutex.withLock {
        val now = System.currentTimeMillis()
        val wait = minIntervalMs - (now - lastRequestAt)
        if (wait > 0) delay(wait)
        try {
            block()
        } finally {
            lastRequestAt = System.currentTimeMillis()
        }
    }
}
