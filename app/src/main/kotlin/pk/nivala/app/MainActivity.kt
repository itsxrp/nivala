package pk.nivala.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.androidx.viewmodel.ext.android.viewModel
import pk.nivala.app.navigation.NivalaApp
import pk.nivala.app.update.UpdateRoot
import pk.nivala.core.designsystem.theme.NivalaTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !viewModel.state.value.isReady }
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            NivalaTheme {
                if (state.isReady) {
                    NivalaApp(startWithOnboarding = !state.hasProfile, showUrdu = state.showUrdu)
                    UpdateRoot()
                }
            }
        }
    }
}
