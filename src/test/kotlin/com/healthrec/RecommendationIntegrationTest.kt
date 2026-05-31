package com.healthrec

import com.healthrec.service.RecommendationService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.junit.jupiter.api.Assertions.*

@SpringBootTest
@ActiveProfiles("test")
class RecommendationIntegrationTest {

    @Autowired
    lateinit var recommendationService: RecommendationService

    @Test
    fun `first query should be a cache miss`() {
        val response = recommendationService.recommend("high fiber organic snacks")
        assertFalse(response.fromCache)
        assertTrue(response.products.isNotEmpty())
    }

    @Test
    fun `semantically similar query should be a cache hit`() {
        // Seed the cache with first query
        recommendationService.recommend("products with high fiber and high nutrition")

        // Semantically similar — should hit
        val response = recommendationService.recommend("healthy snacks rich in fibre")
        assertTrue(response.fromCache)
        assertNotNull(response.cacheScore)
    }

    @Test
    fun `different intent should be a cache miss`() {
        recommendationService.recommend("high fiber products")

        // Different nutritional intent
        val response = recommendationService.recommend("high protein low sugar bars")
        assertFalse(response.fromCache)
    }
}
