package com.healthrec.controller

import com.healthrec.model.RecommendationResponse
import com.healthrec.service.RecommendationService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/recommendations")
class RecommendationController(
    private val recommendationService: RecommendationService
) {
    /**
     * GET /api/recommendations?query=high fiber healthy snacks
     */
    @GetMapping
    fun recommend(
        @RequestParam query: String
    ): ResponseEntity<RecommendationResponse> {
        if (query.isBlank()) {
            return ResponseEntity.badRequest().build()
        }
        return ResponseEntity.ok(recommendationService.recommend(query))
    }
}
