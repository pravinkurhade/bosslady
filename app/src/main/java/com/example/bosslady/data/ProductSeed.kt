package com.example.bosslady.data

/**
 * Sample jewellery codes for trying the shop. Prices are rupees stored as paise.
 */
object ProductSeed {
    private val rupees = intArrayOf(
        149, 199, 249, 299, 349, 399, 449, 499, 549, 599,
        649, 699, 749, 799, 899, 999, 1099, 1299, 1499, 1799,
        1999, 2499, 2999, 3499,
    )

    val products: List<Pair<String, Long>> = buildList {
        var priceIndex = 0
        fun add(prefix: String, count: Int) {
            repeat(count) { index ->
                val code = "$prefix-${(index + 1).toString().padStart(2, '0')}"
                val paise = rupees[priceIndex % rupees.size] * 100L
                priceIndex += 1
                add(code to paise)
            }
        }
        add("ER", 15)
        add("NK", 12)
        add("BG", 12)
        add("RG", 12)
        add("AN", 10)
        add("ST", 10)
        add("PD", 10)
        add("CH", 10)
        add("BR", 9)
    }

    init {
        check(products.size == 100)
        check(products.map { it.first }.distinct().size == 100)
    }
}
