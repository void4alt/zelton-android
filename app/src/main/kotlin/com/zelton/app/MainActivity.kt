package com.zelton.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.theme.ZeltonThemeMode
import com.zelton.domain.model.ThemeMode
import com.zelton.domain.repository.PreferencesRepository
import com.zelton.domain.repository.UserPreferences
import com.zelton.navigation.ZeltonNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    private var incomingFileUri by mutableStateOf<String?>(null)
    private var prefsLoaded by mutableStateOf(false)
    private var quickSearchToggleNonce by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        window.callback?.let { baseCallback ->
            window.callback = object : Window.Callback by baseCallback {
                override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                    if (event.action == KeyEvent.ACTION_DOWN &&
                        event.keyCode == KeyEvent.KEYCODE_K &&
                        (event.isCtrlPressed || event.isMetaPressed)
                    ) {
                        quickSearchToggleNonce++
                        return true
                    }
                    return baseCallback.dispatchKeyEvent(event)
                }
            }
        }
        splashScreen.setKeepOnScreenCondition { !prefsLoaded }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        incomingFileUri = if (savedInstanceState == null) {
            extractIncomingUri(intent)
        } else {
            savedInstanceState.getString(KEY_INCOMING_FILE_URI)
        }

        setContent {
            val prefsState by preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = null as UserPreferences?
            )
            val prefs = prefsState
            if (prefs == null) return@setContent
            prefsLoaded = true

            val zeltonThemeMode = when (prefs.themeMode) {
                ThemeMode.DARK -> ZeltonThemeMode.DARK
                ThemeMode.LIGHT -> ZeltonThemeMode.LIGHT
                ThemeMode.SYSTEM -> ZeltonThemeMode.SYSTEM
            }
            val systemDark = isSystemInDarkTheme()
            val useDarkSystemIcons = when (prefs.themeMode) {
                ThemeMode.DARK -> false
                ThemeMode.LIGHT -> true
                ThemeMode.SYSTEM -> !systemDark
            }

            SideEffect {
                val barStyle = if (useDarkSystemIcons) {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            ZeltonTheme(themeMode = zeltonThemeMode) {
                ZeltonNavHost(
                    showOnboarding = !prefs.onboardingCompleted,
                    onCompleteOnboarding = {
                        lifecycleScope.launch {
                            preferencesRepository.setOnboardingCompleted(true)
                        }
                    },
                    appVersionName = BuildConfig.VERSION_NAME,
                    incomingFileUri = incomingFileUri,
                    onConsumeIncomingFile = { incomingFileUri = null },
                    quickSearchToggleNonce = quickSearchToggleNonce
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_INCOMING_FILE_URI, incomingFileUri)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingFileUri = extractIncomingUri(intent)
    }

    private fun extractIncomingUri(intent: Intent?): String? {
        if (intent == null) return null
        val uri = when (intent.action) {
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            Intent.ACTION_VIEW -> intent.data
            else -> null
        }
        return uri?.toString()
    }

    private companion object {
        const val KEY_INCOMING_FILE_URI = "zelton_incoming_file_uri"
    }
}
