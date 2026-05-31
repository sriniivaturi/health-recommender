package com.healthrec.service

import com.healthrec.cache.SemanticCacheService
import com.healthrec.model.*
import com.healthrec.repository.CouponRepository
import org.slf4j.LoggerFactory
import org.springframework.ai.chat.client.ChatClient
import org.springframework.stereotype.Service

@Service
class RecommendationService(
    private val semanticCache: SemanticCacheService,
    private val intentExtractor: IntentExtractorService,
    private val rulesEngine: ProductRulesEngine,
    private val couponRepository: CouponRepository,
    private val chatClient: ChatClient,
    private val tokenTracker: TokenBudgetTracker
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun recommend(query: String): RecommendationResponse {
        val start = System.currentTimeMillis()
        log.info("Processing recommendation query='{}'", query)

        // Step 1: Semantic cache lookup
        semanticCache.get(query)?.let { cached ->
            val latency = System.currentTimeMillis() - start
            // Estimate what a miss would have cost — used for savings calculation
            val savedTokens = tokenTracker.avgMissTokens()
            val usage = TokenUsage.fromCacheHit(
                embeddingTokens = 10,
                savedTokens     = savedTokens
            )
            tokenTracker.record(usage, fromCache = true, latencyMs = latency)
            return cached.response.copy(
                fromCache  = true,
                cacheScore = cached.score,
                query      = query,
                tokenUsage = usage,
                latencyMs  = latency
            )
        }

        // Step 2: Extract intent
        val intentResult = intentExtractor.extract(query)

        // Step 3: Rules engine
        val products = rulesEngine.match(intentResult.intent)

        if (products.isEmpty()) {
            return RecommendationResponse(
                query     = query,
                products  = emptyList(),
                coupons   = emptyList(),
                summary   = "No products found matching your criteria.",
                fromCache = false
            )
        }

        // Step 4: Coupons
        val coupons = couponRepository.findActiveByProductIds(products.map { it.id })

        // Step 5: LLM summary
        val (summary, summaryInputTokens, summaryOutputTokens) = formatSummary(query, products, coupons)

        // Step 6: Build token usage
        val usage = TokenUsage.fromCacheMiss(
            intentInput     = intentResult.inputTokens,
            intentOutput    = intentResult.outputTokens,
            summaryInput    = summaryInputTokens,
            summaryOutput   = summaryOutputTokens,
            embeddingTokens = 10
        )


        val response = RecommendationResponse(
            query      = query,
            products   = products.map { it.toDto() },
            coupons    = coupons.map { it.toDto() },
            summary    = summary,
            fromCache  = false,
            tokenUsage = usage,
            latencyMs  = System.currentTimeMillis() - start
        )

        // Step 7: Cache store
        semanticCache.put(query, response)

        tokenTracker.record(usage, fromCache = false, latencyMs = response.latencyMs!!)
        return response
    }


    private data class SummaryResult(val text: String, val inputTokens: Int, val outputTokens: Int)

    private fun formatSummary(
        query: String,
        products: List<Product>,
        coupons: List<Coupon>
    ): SummaryResult {
        val productList = products.joinToString("\n") { p ->
            "- ${p.name}: fiber ${p.fiberG}g, protein ${p.proteinG}g, sugar ${p.sugarG}g — \$${p.price}"
        }
        val couponList = if (coupons.isEmpty()) "No coupons available."
        else coupons.joinToString("\n") { c -> "- Code ${c.code}: ${c.discountPct}% off (expires ${c.validUntil})" }

        val prompt = """
            A user searched for: "$query"
            Products: $productList
            Coupons: $couponList
            Write a concise 2-3 sentence summary. Be direct. No fluff.
        """.trimIndent()

        return try {
            val chatResponse = chatClient.prompt().user(prompt).call().chatResponse()
            val raw          = chatResponse?.result?.output?.text?.trim() ?: "{}"
            val usage        = chatResponse?.metadata?.usage

            SummaryResult(
                text         = chatResponse?.result?.output?.text?.trim() ?: "{}",
                inputTokens  = usage?.promptTokens?.toInt() ?: 0,
                outputTokens = usage?.completionTokens?.toInt() ?: 0          )
        } catch (e: Exception) {
            log.warn("Summary generation failed: {}", e.message)
            SummaryResult("Found ${products.size} matching products.", 0, 0)
        }
    }
}