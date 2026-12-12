package com.example.bosslady.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.bosslady.domain.ShopDefaults
import com.example.bosslady.domain.ShopProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.shopDataStore by preferencesDataStore(name = "shop_profile")

class ShopProfileStore(private val context: Context) {
    private val nameKey = stringPreferencesKey("name")
    private val addressKey = stringPreferencesKey("address")
    private val phoneKey = stringPreferencesKey("phone")

    val profile: Flow<ShopProfile> = context.shopDataStore.data.map { prefs ->
        ShopProfile(
            name = prefs[nameKey] ?: ShopDefaults.NAME,
            address = prefs[addressKey] ?: ShopDefaults.ADDRESS,
            phone = prefs[phoneKey] ?: ShopDefaults.PHONE,
        )
    }

    suspend fun ensureDefaults() {
        context.shopDataStore.edit { prefs ->
            if (nameKey !in prefs) prefs[nameKey] = ShopDefaults.NAME
            if (addressKey !in prefs) prefs[addressKey] = ShopDefaults.ADDRESS
            if (phoneKey !in prefs) prefs[phoneKey] = ShopDefaults.PHONE
        }
    }

    suspend fun save(profile: ShopProfile) {
        context.shopDataStore.edit { prefs ->
            prefs[nameKey] = profile.name.trim()
            prefs[addressKey] = profile.address.trim()
            prefs[phoneKey] = profile.phone.trim()
        }
    }
}
