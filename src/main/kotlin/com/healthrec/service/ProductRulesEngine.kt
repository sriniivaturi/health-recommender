package com.healthrec.service

import com.healthrec.model.NutritionalIntent
import com.healthrec.model.Product
import com.healthrec.repository.ProductRepository
import com.healthrec.repository.ProductSpecifications
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service

@Service
class ProductRulesEngine(
    private val productRepository: ProductRepository
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun match(intent: NutritionalIntent): List<Product> {
        log.debug("Matching products for intent: {}", intent)

        val spec = ProductSpecifications.withCriteria(
            minFiber    = intent.minFiber,
            minProtein  = intent.minProtein,
            maxSugar    = intent.maxSugar,
            maxCalories = intent.maxCalories,
            organic     = intent.organic,
            maxPrice    = intent.maxPrice,
            category    = intent.category
        )

        val products = productRepository.findAll(
            spec,
            Sort.by(Sort.Direction.DESC, "fiberG", "proteinG")
        )

        log.info("Rules engine matched {} products for intent={}", products.size, intent)
        return products
    }
}