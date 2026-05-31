package com.healthrec.model

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "products")
data class Product(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID = UUID.randomUUID(),

    @Column(nullable = false)
    val name: String = "",

    val brand: String? = null,
    val category: String? = null,
    val description: String? = null,
    val calories: Int? = null,

    @Column(name = "protein_g")
    val proteinG: BigDecimal = BigDecimal.ZERO,

    @Column(name = "fiber_g")
    val fiberG: BigDecimal = BigDecimal.ZERO,

    @Column(name = "sugar_g")
    val sugarG: BigDecimal = BigDecimal.ZERO,

    @Column(name = "fat_g")
    val fatG: BigDecimal = BigDecimal.ZERO,

    @Column(name = "is_organic")
    val isOrganic: Boolean = false,

    @Column(nullable = false)
    val price: BigDecimal = BigDecimal.ZERO,

    @Column(name = "image_url")
    val imageUrl: String? = null,

    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "coupons")
data class Coupon(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID = UUID.randomUUID(),

    @Column(name = "product_id")
    val productId: UUID = UUID.randomUUID(),

    @Column(unique = true, nullable = false)
    val code: String = "",

    @Column(name = "discount_pct", nullable = false)
    val discountPct: Int = 0,

    @Column(name = "valid_from")
    val validFrom: LocalDate = LocalDate.now(),

    @Column(name = "valid_until")
    val validUntil: LocalDate = LocalDate.now(),

    @Column(name = "min_purchase")
    val minPurchase: BigDecimal = BigDecimal.ZERO,

    @Column(name = "is_active")
    val isActive: Boolean = true,

    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now()
)

// ── Request / Response DTOs ──────────────────────────────────

data class RecommendationRequest(
    val query: String
)

data class ProductDto(
    val id: UUID,
    val name: String,
    val brand: String?,
    val category: String?,
    val description: String?,
    val calories: Int?,
    val proteinG: BigDecimal,
    val fiberG: BigDecimal,
    val sugarG: BigDecimal,
    val isOrganic: Boolean,
    val price: BigDecimal
)

data class CouponDto(
    val code: String,
    val productId: UUID,
    val discountPct: Int,
    val validUntil: LocalDate,
    val minPurchase: BigDecimal
)

data class RecommendationResponse(
    val query: String,
    val products: List<ProductDto>,
    val coupons: List<CouponDto>,
    val summary: String,
    val fromCache: Boolean = false,
    val cacheScore: Double? = null,
    val tokenUsage: TokenUsage? = null,
    val latencyMs: Long? = null

)

// ── Intent extracted by LLM ──────────────────────────────────

data class NutritionalIntent(
    val minFiber: Double? = null,
    val minProtein: Double? = null,
    val maxSugar: Double? = null,
    val maxCalories: Int? = null,
    val organic: Boolean? = null,
    val maxPrice: Double? = null,
    val category: String? = null
)
