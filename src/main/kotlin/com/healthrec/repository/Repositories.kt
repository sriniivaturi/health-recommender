package com.healthrec.repository

import com.healthrec.model.Coupon
import com.healthrec.model.Product
import jakarta.persistence.criteria.Predicate
import org.springframework.data.jpa.domain.Specification
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.util.UUID

@Repository
interface ProductRepository : JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product>

@Repository
interface CouponRepository : JpaRepository<Coupon, UUID> {

    @Query("""
        SELECT c FROM Coupon c
        WHERE c.productId IN :productIds
        AND   c.isActive = TRUE
        AND   c.validUntil >= CURRENT_DATE
        ORDER BY c.discountPct DESC
    """)
    fun findActiveByProductIds(@Param("productIds") productIds: List<UUID>): List<Coupon>
}

object ProductSpecifications {

    fun withCriteria(
        minFiber: Double?,
        minProtein: Double?,
        maxSugar: Double?,
        maxCalories: Int?,
        organic: Boolean?,
        maxPrice: Double?,
        category: String?
    ): Specification<Product> = Specification { root, _, cb ->
        val predicates = mutableListOf<Predicate>()

        minFiber?.let    { predicates.add(cb.ge(root.get("fiberG"),   BigDecimal(it))) }
        minProtein?.let  { predicates.add(cb.ge(root.get("proteinG"), BigDecimal(it))) }
        maxSugar?.let    { predicates.add(cb.le(root.get("sugarG"),   BigDecimal(it))) }
        maxCalories?.let { predicates.add(cb.le(root.get("calories"), it)) }
        organic?.let     { predicates.add(cb.equal(root.get<Boolean>("isOrganic"), it)) }
        maxPrice?.let    { predicates.add(cb.le(root.get("price"),    BigDecimal(it))) }
        category?.let    { predicates.add(cb.equal(cb.lower(root.get("category")), it.lowercase())) }

        cb.and(*predicates.toTypedArray())
    }
}