package com.healthrec.service

import com.healthrec.model.TokenUsage
import org.springframework.stereotype.Service
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

@Service
class TokenBudgetTracker {

    private val totalRequests      = AtomicInteger(0)
    private val cacheHits          = AtomicInteger(0)
    private val cacheMisses        = AtomicInteger(0)
    private val tokensConsumed     = AtomicLong(0)
    private val tokensSaved        = AtomicLong(0)
    private val costUsd            = AtomicLong(0) // stored as nano-dollars (×1_000_000_000)
    private val hitLatencyTotal    = AtomicLong(0)
    private val missLatencyTotal   = AtomicLong(0)

    fun record(usage: TokenUsage, fromCache: Boolean, latencyMs: Long) {
        totalRequests.incrementAndGet()
        tokensConsumed.addAndGet(usage.totalTokensConsumed.toLong())
        tokensSaved.addAndGet(usage.totalTokensSaved.toLong())
        costUsd.addAndGet((usage.estimatedCostUsd * 1_000_000_000).toLong())

        if (fromCache) {
            cacheHits.incrementAndGet()
            hitLatencyTotal.addAndGet(latencyMs)
        } else {
            cacheMisses.incrementAndGet()
            missLatencyTotal.addAndGet(latencyMs)
        }
    }

    fun stats(): CacheStats {
        val hits    = cacheHits.get()
        val misses  = cacheMisses.get()
        val total   = totalRequests.get()

        return CacheStats(
            totalRequests       = total,
            cacheHits           = hits,
            cacheMisses         = misses,
            hitRatePct          = if (total > 0) (hits * 100.0 / total).round() else 0.0,
            totalTokensConsumed = tokensConsumed.get(),
            totalTokensSaved    = tokensSaved.get(),
            estimatedCostUsd    = (costUsd.get() / 1_000_000_000.0).round(6),
            estimatedSavingsUsd = (tokensSaved.get() * TokenUsage.INPUT_COST_PER_TOKEN).round(6),
            avgHitLatencyMs     = if (hits > 0) hitLatencyTotal.get() / hits else 0,
            avgMissLatencyMs    = if (misses > 0) missLatencyTotal.get() / misses else 0
        )
    }

    fun avgMissTokens(): Int {
        val misses = cacheMisses.get()
        return if (misses > 0) (tokensConsumed.get() / misses).toInt() else 0
    }

    fun reset() {
        totalRequests.set(0); cacheHits.set(0); cacheMisses.set(0)
        tokensConsumed.set(0); tokensSaved.set(0); costUsd.set(0)
        hitLatencyTotal.set(0); missLatencyTotal.set(0)
    }

    private fun Double.round(scale: Int = 2) =
        java.math.BigDecimal(this).setScale(scale, java.math.RoundingMode.HALF_UP).toDouble()
}

data class CacheStats(
    val totalRequests: Int,
    val cacheHits: Int,
    val cacheMisses: Int,
    val hitRatePct: Double,
    val totalTokensConsumed: Long,
    val totalTokensSaved: Long,
    val estimatedCostUsd: Double,
    val estimatedSavingsUsd: Double,
    val avgHitLatencyMs: Long,
    val avgMissLatencyMs: Long
)