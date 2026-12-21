package com.example.bosslady

import android.app.Application
import com.example.bosslady.data.AppSettingsStore
import com.example.bosslady.data.ShopProfileStore
import com.example.bosslady.data.ShopRepository
import com.example.bosslady.data.local.BossLadyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BossLadyApplication : Application() {
    lateinit var repository: ShopRepository
        private set

    lateinit var settings: AppSettingsStore
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val database = BossLadyDatabase.create(this)
        val shopStore = ShopProfileStore(this)
        settings = AppSettingsStore(this)
        repository = ShopRepository(database, shopStore)
        appScope.launch {
            shopStore.ensureDefaults()
            if (!settings.legacySeedProductsRemoved()) {
                repository.removeLegacySeedProducts()
                settings.markLegacySeedProductsRemoved()
            }
        }
    }
}
