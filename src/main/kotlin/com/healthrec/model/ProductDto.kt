package com.healthrec.model

fun Product.toDto() = ProductDto(
    id          = id,
    name        = name,
    brand       = brand,
    category    = category,
    description = description,
    calories    = calories,
    proteinG    = proteinG,
    fiberG      = fiberG,
    sugarG      = sugarG,
    isOrganic   = isOrganic,
    price       = price
)

fun Coupon.toDto() = CouponDto(
    code        = code,
    productId   = productId,
    discountPct = discountPct,
    validUntil  = validUntil,
    minPurchase = minPurchase
)