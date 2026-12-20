package com.vectogram.core.matrix

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.vectogram.core.model.AppLanguage
import com.vectogram.core.model.AppThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStorePreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun persistsAllUserPreferencesFields() = runTest {
        val dataStoreFile = File(tempFolder.newFolder(), "test_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { dataStoreFile },
        )
        val repo = DataStorePreferencesRepository(dataStore)

        repo.setThemeMode(AppThemeMode.PURE_BLACK)
        repo.setLanguage(AppLanguage.ZH_CN)
        repo.setTelegramBotToken("  123456:ABC-DEF  ")
        repo.setPreferSafPicker(false)
        repo.setAutoDownloadImages(false)
        repo.setSendByEnter(true)

        val updated = repo.preferences.first {
            it.themeMode == AppThemeMode.PURE_BLACK &&
                it.language == AppLanguage.ZH_CN &&
                it.telegramBotToken == "123456:ABC-DEF" &&
                !it.preferSafPicker &&
                !it.autoDownloadImages &&
                it.sendByEnter
        }

        assertEquals(AppThemeMode.PURE_BLACK, updated.themeMode)
        assertEquals(AppLanguage.ZH_CN, updated.language)
        assertEquals("123456:ABC-DEF", updated.telegramBotToken)
        assertFalse(updated.preferSafPicker)
        assertFalse(updated.autoDownloadImages)
        assertTrue(updated.sendByEnter)
    }
}
