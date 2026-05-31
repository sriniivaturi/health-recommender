package com.healthrec.model

data class TokenUsage(
    val intentInputTokens: Int = 0,
    val intentOutputTokens: Int = 0,
    val summaryInputTokens: Int = 0,
    val summaryOutputTokens: Int = 0,
    val embeddingTokens: Int = 0,
    val totalTokensConsumed: Int = 0,
    val totalTokensSaved: Int = 0,
    val estimatedCostUsd: Double = 0.0
) {
    companion object {
        // gpt-4o-mini pricing per 1M tokens
        const val INPUT_COST_PER_TOKEN  = 0.15 / 1_000_000
        const val OUTPUT_COST_PER_TOKEN = 0.60 / 1_000_000
        const val EMBED_COST_PER_TOKEN  = 0.02 / 1_000_000

        fun fromCacheHit(embeddingTokens: Int, savedTokens: Int): TokenUsage {
            val embedCost = embeddingTokens * EMBED_COST_PER_TOKEN
            return TokenUsage(
                embeddingTokens      = embeddingTokens,
                totalTokensConsumed  = embeddingTokens,
                totalTokensSaved     = savedTokens,
                estimatedCostUsd     = embedCost
            )
        }

        fun fromCacheMiss(
            intentInput: Int,
            intentOutput: Int,
            summaryInput: Int,
            summaryOutput: Int,
            embeddingTokens: Int
        ): TokenUsage {
            val total = intentInput + intentOutput + summaryInput + summaryOutput + embeddingTokens
            val cost  = (intentInput + summaryInput) * INPUT_COST_PER_TOKEN +
                    (intentOutput + summaryOutput) * OUTPUT_COST_PER_TOKEN +
                    embeddingTokens * EMBED_COST_PER_TOKEN
            return TokenUsage(
                intentInputTokens   = intentInput,
                intentOutputTokens  = intentOutput,
                summaryInputTokens  = summaryInput,
                summaryOutputTokens = summaryOutput,
                embeddingTokens     = embeddingTokens,
                totalTokensConsumed = total,
                totalTokensSaved    = 0,
                estimatedCostUsd    = cost
            )
        }
    }
}