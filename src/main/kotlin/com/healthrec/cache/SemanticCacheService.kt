package com.healthrec.cache

import com.fasterxml.jackson.databind.ObjectMapper
import com.healthrec.model.RecommendationResponse
import org.slf4j.LoggerFactory
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.ai.document.Document
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Instant

data class CacheResult(
    val response: RecommendationResponse,
    val score: Double
)

@Service
class SemanticCacheService(
    private val vectorStore: VectorStore,
    private val objectMapper: ObjectMapper
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Value("\${semantic.cache.similarity-threshold:0.85}")
    private var similarityThreshold: Double = 0.85

    @Value("\${semantic.cache.ttl-hours:24}")
    private var ttlHours: Long = 24

    fun get(query: String): CacheResult? = runCatching {
        val request = SearchRequest.builder()
            .query(query)
            .topK(3)
            .similarityThreshold(0.0)
            .build()

        val results = vectorStore.similaritySearch(request) ?: emptyList()

        if (results.isEmpty()) {
            log.info("Cache MISS (empty) for query='{}'", query)
            return null
        }

        val exactMatch = results.firstOrNull { doc ->
            runCatching {
                val payload = objectMapper.readValue(doc.getText(), CachePayload::class.java)
                payload.query.trim().lowercase() == query.trim().lowercase()
            }.getOrDefault(false)
        }

        exactMatch?.let { doc ->
            val payload    = objectMapper.readValue(doc.getText(), CachePayload::class.java)
            val response   = objectMapper.readValue(payload.response, RecommendationResponse::class.java)
            val distance   = doc.metadata["distance"]?.toString()?.toDoubleOrNull() ?: 0.0
            val similarity = 1.0 - distance
            log.info("Cache HIT (exact) for query='{}' similarity={}", query, similarity)
            return CacheResult(response = response, score = similarity)
        }

        val best       = results.first()
        val distance   = best.metadata["distance"]?.toString()?.toDoubleOrNull() ?: 1.0
        val similarity = 1.0 - distance

        log.info("Cache candidate for query='{}' distance={} similarity={} threshold={}",
            query, distance, similarity, similarityThreshold)

        if (similarity >= similarityThreshold) {
            val payload  = objectMapper.readValue(best.getText(), CachePayload::class.java)
            val response = objectMapper.readValue(payload.response, RecommendationResponse::class.java)
            log.info("Cache HIT (semantic) for query='{}' similarity={}", query, similarity)
            CacheResult(response = response, score = similarity)
        } else {
            log.info("Cache MISS (below threshold) for query='{}' similarity={} threshold={}",
                query, similarity, similarityThreshold)
            null
        }
    }.getOrElse { e ->
        log.warn("Cache lookup failed for query='{}': {}", query, e.message)
        null
    }
    fun put(query: String, response: RecommendationResponse) {
        try {
            val request = SearchRequest.builder()
                .query(query)
                .topK(3)
                .similarityThreshold(0.0)
                .build()

            val existing = vectorStore.similaritySearch(request) ?: emptyList()

            val exactExists = existing.any { doc ->
                runCatching {
                    val payload = objectMapper.readValue(doc.getText(), CachePayload::class.java)
                    payload.query.trim().lowercase() == query.trim().lowercase()
                }.getOrDefault(false)
            }

            if (exactExists) {
                log.info("Cache SKIP store — exact entry already exists for query='{}'", query)
                return
            }

            val payload = CachePayload(
                query = query,
                response = objectMapper.writeValueAsString(response)
            )

            val doc = Document.builder()
                .text(objectMapper.writeValueAsString(payload))
                .build()

            vectorStore.add(listOf(doc))
            log.info("Cache STORE for query='{}'", query)
        } catch (e: Exception) {
            log.warn("Cache store failed for query='{}': {}", query, e.message)
        }
    }
}
data class CachePayload(
    val query: String,
    val response: String
)