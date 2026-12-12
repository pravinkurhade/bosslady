package com.example.bosslady.domain

import java.math.BigDecimal
import java.math.RoundingMode

fun rupeesToPaise(rupees: BigDecimal): Long {
    return rupees.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()
}

fun parseRupeesToPaise(raw: String): Long? {
    val cleaned = raw.trim()
        .replace("₹", "")
        .replace("Rs.", "", ignoreCase = true)
        .replace("Rs", "", ignoreCase = true)
        .replace(",", "")
        .replace(" ", "")
    if (cleaned.isEmpty()) return null
    val value = cleaned.toBigDecimalOrNull() ?: return null
    if (value < BigDecimal.ZERO) return null
    return runCatching { rupeesToPaise(value) }.getOrNull()
}

fun formatPercent(scaledHundredths: Long): String {
    val clamped = scaledHundredths.coerceAtLeast(0)
    val whole = clamped / InvoiceCalculator.PERCENT_SCALE
    val fraction = (clamped % InvoiceCalculator.PERCENT_SCALE).toInt()
    if (fraction == 0) return "$whole%"
    val decimals = fraction.toString().padStart(2, '0').trimEnd('0')
    return "$whole.$decimals%"
}

fun formatRupees(paise: Long): String {
    val negative = paise < 0
    val abs = kotlin.math.abs(paise)
    val rupees = abs / 100
    val fraction = (abs % 100).toInt()
    val body = if (fraction == 0) {
        groupIndian(rupees)
    } else {
        "${groupIndian(rupees)}.${fraction.toString().padStart(2, '0')}"
    }
    return if (negative) "-₹$body" else "₹$body"
}

internal fun groupIndian(value: Long): String {
    val digits = value.toString()
    if (digits.length <= 3) return digits
    val lastThree = digits.takeLast(3)
    var rest = digits.dropLast(3)
    val parts = ArrayDeque<String>()
    while (rest.length > 2) {
        parts.addFirst(rest.takeLast(2))
        rest = rest.dropLast(2)
    }
    if (rest.isNotEmpty()) parts.addFirst(rest)
    return parts.joinToString(",") + "," + lastThree
}
