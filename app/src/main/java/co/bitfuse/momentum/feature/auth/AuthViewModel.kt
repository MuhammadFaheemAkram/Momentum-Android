package co.bitfuse.momentum.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.domain.usecase.auth.LoginUseCase
import co.bitfuse.momentum.domain.usecase.auth.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isRegisterMode: Boolean = false,
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val fullNameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    /** From the server, e.g. "Incorrect email or password." */
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false,
)

/**
 * Login and sign-up (Phase 8A, ported from Evently Android). When login succeeds, the token store's
 * session flips to LoggedIn and MomentumSessionGate swaps this screen for
 * the app; no navigation call is needed here.
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
) : ViewModel() {
    private val state = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = state.asStateFlow()

    fun toggleMode() = state.update {
        AuthUiState(isRegisterMode = !it.isRegisterMode, email = it.email)
    }

    fun updateFullName(value: String) = state.update { it.copy(fullName = value, fullNameError = null, errorMessage = null) }
    fun updateEmail(value: String) = state.update { it.copy(email = value, emailError = null, errorMessage = null) }
    fun updatePassword(value: String) = state.update { it.copy(password = value, passwordError = null, errorMessage = null) }

    fun submit() {
        val current = state.value
        // Quick checks for instant feedback. The SERVER still validates
        // everything; these only save a round trip for obvious mistakes.
        val fullNameError = if (current.isRegisterMode && current.fullName.isBlank()) "Enter your name" else null
        val emailError = if (!current.email.contains('@')) "Enter a valid email" else null
        val passwordError = when {
            current.password.isEmpty() -> "Enter your password"
            current.isRegisterMode && current.password.length < MIN_PASSWORD_LENGTH ->
                "Use at least $MIN_PASSWORD_LENGTH characters"
            else -> null
        }
        if (fullNameError != null || emailError != null || passwordError != null) {
            state.update { it.copy(fullNameError = fullNameError, emailError = emailError, passwordError = passwordError) }
            return
        }

        viewModelScope.launch {
            state.update { it.copy(isSubmitting = true, errorMessage = null) }
            runCatching {
                if (current.isRegisterMode) {
                    registerUseCase(current.fullName, current.email, current.password)
                } else {
                    loginUseCase(current.email, current.password)
                }
            }.onFailure { error ->
                state.update { it.copy(isSubmitting = false, errorMessage = error.message ?: "Something went wrong.") }
            }
            // On success this screen disappears, so there's nothing to reset.
        }
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 8 // same rule as the API
    }
}
