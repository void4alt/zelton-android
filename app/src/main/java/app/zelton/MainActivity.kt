package app.zelton

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.zelton.core.share.ShareInbox
import app.zelton.designsystem.ZeltonTheme
import app.zelton.feature.ZeltonRoot
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        ShareInbox.receive(intent)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZeltonTheme {
                ZeltonRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        ShareInbox.receive(intent)
    }
}
