package co.bitfuse.momentum

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.bitfuse.momentum.core.designsystem.theme.MomentumTheme
import co.bitfuse.momentum.core.navigation.MomentumSessionGate
import co.bitfuse.momentum.domain.model.UserSettings
import co.bitfuse.momentum.domain.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.observeSettings()
                .collectAsStateWithLifecycle(initialValue = UserSettings())
            MomentumTheme(
                darkTheme = settings.darkModeEnabled,
                dynamicColor = settings.dynamicColorEnabled,
            ) {
                // Phase 8A: login first; the app only when there's a session.
                MomentumSessionGate()
            }
        }
    }
}
