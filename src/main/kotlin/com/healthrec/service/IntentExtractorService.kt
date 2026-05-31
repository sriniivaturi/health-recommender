package com.healthrec.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.healthrec.model.NutritionalIntent
import org.slf4j.LoggerFactory
import org.springframework.ai.chat.client.ChatClient
import org.springframework.stereotype.Service

data class IntentResult(
    val intent: NutritionalIntent,
    val inputTokens: Int,
    val outputTokens: Int
)

@Service
class IntentExtractorService(
    private val chatClient: ChatClient,
    private val objectMapper: ObjectMapper
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun extract(query: String): IntentResult {
        val prompt = """
            You are a nutritional intent extractor. Extract structured nutritional criteria from the user query.
            
            Query: "$query"
            
            Return ONLY a valid JSON object with these fields (use null for unspecified):
            {
              "minFiber": <minimum fiber in grams per serving, or null>,
              "minProtein": <minimum protein in grams per serving, or null>,
              "maxSugar": <maximum sugar in grams per serving, or null>,
              "maxCalories": <maximum calories per serving, or null>,
              "organic": <true if user wants organic only, false if non-organic, null if not specified>,
              "maxPrice": <maximum price in USD, or null>,
              "category": <product category like "Snacks", "Grains", "Seeds", "Protein", "Supplements", or null>
            }
            Return ONLY the JSON. No explanation. No markdown.
        """.trimIndent()

        return try {
            val chatResponse = chatClient.prompt().user(prompt).call().chatResponse()
            val raw          = chatResponse?.result?.output?.text?.trim() ?: "{}"
            val usage        = chatResponse?.metadata?.usage

            log.debug("Intent extracted for query='{}': {}", query, raw)

            IntentResult(
                intent       = objectMapper.readValue(raw, NutritionalIntent::class.java),
                inputTokens  = usage?.promptTokens?.toInt() ?: 0,
                outputTokens = usage?.completionTokens?.toInt() ?: 0            )
        } catch (e: Exception) {
            log.warn("Intent extraction failed: {}", e.message)
            IntentResult(NutritionalIntent(), 0, 0)
        }
    }
}