package com.example.bosslady.domain

data class ShopProfile(
    val name: String,
    val address: String,
    val phone: String,
)

object ShopDefaults {
    const val NAME = "Boss Lady - Fashion And Immitation Jewellery"
    const val ADDRESS =
        "Shop 23, Azure by Paranjape Schemes, Bhumkar Chowk Rd, Tathawade, Pimpri-Chinchwad, Maharashtra 411033"
    const val PHONE = "097304 09668"

    val profile = ShopProfile(NAME, ADDRESS, PHONE)
}
