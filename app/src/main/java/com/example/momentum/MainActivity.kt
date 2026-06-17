package com.example.momentum

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.momentum.core.designsystem.theme.MomentumTheme
import com.example.momentum.core.navigation.MomentumAppShell
import com.example.momentum.domain.model.UserSettings
import com.example.momentum.domain.repository.SettingsRepository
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
                MomentumAppShell()
            }
        }
    }
}
