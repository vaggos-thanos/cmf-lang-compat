package dev.vaggos.cmflangcompat.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import dev.vaggos.cmflangcompat.text.EmojiMode
import dev.vaggos.cmflangcompat.text.GreekTransliterationMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class SettingsRepository(val dataStore: DataStore<Preferences>) {
    val settings: Flow<CompatibilitySettings> = dataStore.data.map(::decode)

    suspend fun current(): CompatibilitySettings = settings.first()
    suspend fun setFixerEnabled(value: Boolean) = update(FIXER_ENABLED, value)
    suspend fun setGreekTransliterationMode(value: GreekTransliterationMode) = update(GREEK_MODE, value.name)
    suspend fun setEmojiMode(value: EmojiMode) = update(EMOJI_MODE, value.name)
    suspend fun setSelectedPackages(value: Set<String>) = update(SELECTED_PACKAGES, value)
    suspend fun setAdvancedCategories(value: Boolean) = update(ADVANCED_CATEGORIES, value)
    suspend fun setCloneVisibility(value: CloneVisibility) = update(CLONE_VISIBILITY, value.name)

    suspend fun markEmojiSupported(grapheme: String) {
        dataStore.edit {
            it[SUPPORTED_EMOJI] = it[SUPPORTED_EMOJI].orEmpty() + grapheme
            it[UNSUPPORTED_EMOJI] = it[UNSUPPORTED_EMOJI].orEmpty() - grapheme
        }
    }

    suspend fun markEmojiUnsupported(grapheme: String) {
        dataStore.edit {
            it[UNSUPPORTED_EMOJI] = it[UNSUPPORTED_EMOJI].orEmpty() + grapheme
            it[SUPPORTED_EMOJI] = it[SUPPORTED_EMOJI].orEmpty() - grapheme
        }
    }

    suspend fun clearEmojiSupport() {
        dataStore.edit {
            it.remove(SUPPORTED_EMOJI)
            it.remove(UNSUPPORTED_EMOJI)
        }
    }

    private suspend fun <T> update(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }

    private fun decode(preferences: Preferences) = CompatibilitySettings(
        fixerEnabled = preferences[FIXER_ENABLED] ?: false,
        greekTransliterationMode = enumValueOrDefault(preferences[GREEK_MODE], GreekTransliterationMode.READABLE),
        emojiMode = enumValueOrDefault(preferences[EMOJI_MODE], EmojiMode.SAFE_REPLACE),
        selectedPackages = preferences[SELECTED_PACKAGES].orEmpty(),
        supportedEmoji = preferences[SUPPORTED_EMOJI].orEmpty(),
        unsupportedEmoji = preferences[UNSUPPORTED_EMOJI].orEmpty(),
        advancedCategories = preferences[ADVANCED_CATEGORIES] ?: false,
        cloneVisibility = enumValueOrDefault(preferences[CLONE_VISIBILITY], CloneVisibility.SILENT),
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: default

    private companion object {
        val FIXER_ENABLED = booleanPreferencesKey("fixer_enabled")
        val GREEK_MODE = stringPreferencesKey("greek_mode")
        val EMOJI_MODE = stringPreferencesKey("emoji_mode")
        val SELECTED_PACKAGES = stringSetPreferencesKey("selected_packages")
        val SUPPORTED_EMOJI = stringSetPreferencesKey("supported_emoji")
        val UNSUPPORTED_EMOJI = stringSetPreferencesKey("unsupported_emoji")
        val ADVANCED_CATEGORIES = booleanPreferencesKey("advanced_categories")
        val CLONE_VISIBILITY = stringPreferencesKey("clone_visibility")
    }
}
