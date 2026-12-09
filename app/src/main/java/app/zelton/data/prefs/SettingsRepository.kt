package app.zelton.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.zelton.designsystem.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "zelton_settings")

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {

    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val onboarding = booleanPreferencesKey("onboarding_done")
        val rates = stringPreferencesKey("currency_rates")
        val ratesAt = stringPreferencesKey("currency_rates_at")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.theme]) {
            "DARK" -> ThemeMode.DARK
            "LIGHT" -> ThemeMode.LIGHT
            else -> ThemeMode.SYSTEM
        }
    }

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[Keys.onboarding] ?: false }

    val currencyRates: Flow<Pair<String?, Long>> = context.dataStore.data.map { prefs ->
        prefs[Keys.rates] to (prefs[Keys.ratesAt]?.toLongOrNull() ?: 0L)
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.theme] = mode.name }
    }

    suspend fun setOnboardingDone() {
        context.dataStore.edit { it[Keys.onboarding] = true }
    }

    suspend fun saveCurrencyRates(json: String) {
        context.dataStore.edit {
            it[Keys.rates] = json
            it[Keys.ratesAt] = System.currentTimeMillis().toString()
        }
    }
}
