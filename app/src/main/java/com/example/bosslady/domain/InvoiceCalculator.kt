package com.example.bosslady.domain

enum class DiscountKind {
    NONE,
    AMOUNT,
    PERCENT,
}

enum class PaymentMode {
    CASH,
    UPI,
}

data class LineInput(
    val quantity: Int,
    val unitPricePaise: Long,
)

data class BillTotals(
    val subtotalPaise: Long,
    val discountPaise: Long,
    val totalPaise: Long,
)

object InvoiceCalculator {
    const val PERCENT_SCALE = 100L

    fun lineTotal(quantity: Int, unitPricePaise: Long): Long {
        return quantity.coerceAtLeast(0) * unitPricePaise.coerceAtLeast(0)
    }

    fun calculate(
        lines: List<LineInput>,
        kind: DiscountKind,
        discountInput: Long,
    ): BillTotals {
        val subtotal = lines.sumOf { lineTotal(it.quantity, it.unitPricePaise) }
        val discount = discountPaise(subtotal, kind, discountInput)
        return BillTotals(
            subtotalPaise = subtotal,
            discountPaise = discount,
            totalPaise = (subtotal - discount).coerceAtLeast(0),
        )
    }

    fun discountPaise(subtotalPaise: Long, kind: DiscountKind, discountInput: Long): Long {
        if (subtotalPaise <= 0L) return 0L
        return when (kind) {
            DiscountKind.NONE -> 0L
            DiscountKind.AMOUNT -> discountInput.coerceIn(0L, subtotalPaise)
            DiscountKind.PERCENT -> {
                val percent = discountInput.coerceIn(0L, 100L * PERCENT_SCALE)
                (subtotalPaise * percent) / (100L * PERCENT_SCALE)
            }
        }
    }
}
