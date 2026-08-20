package dev.vaggos.cmflangcompat

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import dev.vaggos.cmflangcompat.data.AppDatabase
import dev.vaggos.cmflangcompat.settings.SettingsRepository

private val Context.compatibilityDataStore by preferencesDataStore(name = "compatibility_settings")

class CmfLangCompatApplication : Application() {
    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(compatibilityDataStore)
    }
    val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "cmf-lang-compat.db").build()
    }
}
