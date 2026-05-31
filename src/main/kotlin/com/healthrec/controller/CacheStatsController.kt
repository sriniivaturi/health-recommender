package com.healthrec.controller

import com.healthrec.service.CacheStats
import com.healthrec.service.TokenBudgetTracker
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/cache")
class CacheStatsController(
    private val tokenTracker: TokenBudgetTracker
) {
    @GetMapping("/stats")
    fun stats(): ResponseEntity<CacheStats> =
        ResponseEntity.ok(tokenTracker.stats())

    @DeleteMapping("/stats")
    fun reset(): ResponseEntity<Void> {
        tokenTracker.reset()
        return ResponseEntity.noContent().build()
    }
}