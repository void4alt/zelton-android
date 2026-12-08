package com.zelton.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zelton.data.repository.DataStorePreferencesRepository
import com.zelton.domain.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PreferencesRepositoryTest {

    @Test
    fun preferencesDefaultsAndUpdatesPersist() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = DataStorePreferencesRepository(ctx)

        val initial = repo.preferences.first()
        assertEquals(ThemeMode.DARK, initial.themeMode)
        assertFalse(initial.offlineOnlyMode)
        assertTrue(initial.autoCleanTempFiles)
        assertFalse(initial.onboardingCompleted)

        repo.setThemeMode(ThemeMode.LIGHT)
        repo.setOfflineOnlyMode(true)
        repo.setAutoCleanTempFiles(false)
        repo.setOnboardingCompleted(true)

        val updated = repo.preferences.first()
        assertEquals(ThemeMode.LIGHT, updated.themeMode)
        assertTrue(updated.offlineOnlyMode)
        assertFalse(updated.autoCleanTempFiles)
        assertTrue(updated.onboardingCompleted)

        repo.setThemeMode(ThemeMode.SYSTEM)
        assertEquals(ThemeMode.SYSTEM, repo.preferences.first().themeMode)
    }
}
