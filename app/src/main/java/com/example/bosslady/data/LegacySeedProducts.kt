package com.example.bosslady.data

/**
 * Codes that older builds inserted as sample products.
 * Used only to clear those leftovers from existing installs.
 */
object LegacySeedProducts {
    val codes: List<String> = buildList {
        fun add(prefix: String, count: Int) {
            repeat(count) { index ->
                add("$prefix-${(index + 1).toString().padStart(2, '0')}")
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
}
