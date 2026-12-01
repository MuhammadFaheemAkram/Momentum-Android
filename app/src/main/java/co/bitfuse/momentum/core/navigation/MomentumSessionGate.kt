package co.bitfuse.momentum.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.core.sync.SyncScheduler
import co.bitfuse.momentum.domain.repository.AccountSettingsRepository
import co.bitfuse.momentum.domain.usecase.auth.ObserveSessionUseCase
import co.bitfuse.momentum.feature.auth.AuthScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    observeSessionUseCase: ObserveSessionUseCase,
    syncScheduler: SyncScheduler,
    accountSettings: AccountSettingsRepository,
) : ViewModel() {
    /** null = still reading the stored tokens. */
    val isLoggedIn: StateFlow<Boolean?> = observeSessionUseCase()
        .distinctUntilChanged()
        .onEach { loggedIn ->
            // Every app start while logged in: sync now (other devices may have
            // changed things) and make sure the 15-minute periodic sync exists.
            if (loggedIn == true) {
                // Phase 8B: a new zone (travel) goes to the server first, in the same sync.
                // (Before the first download there are no account settings yet: nothing happens.)
                accountSettings.syncTimeZone()
                syncScheduler.syncNow()
                syncScheduler.schedulePeriodic()
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)
}

/**
 * Phase 8A (ported from Evently Android): the app's top level.
 *
 *   tokens still loading -> spinner
 *   logged out           -> AuthScreen (login / sign-up)
 *   logged in            -> the app (MomentumAppShell, with its own NavHost)
 *
 * The login screen is NOT a NavHost destination: when the session ends
 * (logout, or the refresh token was rejected), the WHOLE app is replaced,
 * so no back-stack entry can show another user's screens.
 */
@Composable
fun MomentumSessionGate(viewModel: SessionViewModel = hiltViewModel()) {
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    when (isLoggedIn) {
        null -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        false -> AuthScreen()
        true -> MomentumAppShell()
    }
}
