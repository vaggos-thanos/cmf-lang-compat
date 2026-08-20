package dev.vaggos.cmflangcompat.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.vaggos.cmflangcompat.text.EmojiMode
import dev.vaggos.cmflangcompat.text.GreekTransliterationMode
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun `defaults are conservative and disabled`() = runTest {
        val repository = repository(this)
        val settings = repository.current()

        assertFalse(settings.fixerEnabled)
        assertEquals(GreekTransliterationMode.READABLE, settings.greekTransliterationMode)
        assertEquals(EmojiMode.SAFE_REPLACE, settings.emojiMode)
        assertEquals(emptySet<String>(), settings.selectedPackages)
        assertEquals(emptySet<String>(), settings.supportedEmoji)
        assertEquals(CloneVisibility.SILENT, settings.cloneVisibility)
    }

    @Test
    fun `support decisions are exact persistent and mutually exclusive`() = runTest {
        val repository = repository(this)
        repository.setSelectedPackages(setOf("chat.app", "mail.app"))
        repository.markEmojiSupported("👍🏽")
        repository.markEmojiUnsupported("👍🏽")

        val restored = SettingsRepository(repository.dataStore).current()
        assertEquals(setOf("chat.app", "mail.app"), restored.selectedPackages)
        assertEquals(emptySet<String>(), restored.supportedEmoji)
        assertEquals(setOf("👍🏽"), restored.unsupportedEmoji)
    }

    private fun repository(scope: TestScope): SettingsRepository {
        val store = PreferenceDataStoreFactory.create(
            scope = TestScope(UnconfinedTestDispatcher(scope.testScheduler)),
            produceFile = { File(temporaryFolder.root, "settings.preferences_pb") },
        )
        return SettingsRepository(store)
    }
}
