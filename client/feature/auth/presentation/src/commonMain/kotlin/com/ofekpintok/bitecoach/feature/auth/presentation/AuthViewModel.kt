package com.ofekpintok.bitecoach.feature.auth.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ofekpintok.bitecoach.core.navigation.AuthTab
import com.ofekpintok.bitecoach.feature.auth.domain.AuthenticatedUser
import com.ofekpintok.bitecoach.feature.auth.domain.LogInUseCase
import com.ofekpintok.bitecoach.feature.auth.domain.PasswordValidationError
import com.ofekpintok.bitecoach.feature.auth.domain.SignInWithGoogleUseCase
import com.ofekpintok.bitecoach.feature.auth.domain.SignUpUseCase
import com.ofekpintok.bitecoach.feature.auth.domain.ValidateCredentialsUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

public enum class AuthErrorCode {
    INVALID_EMAIL,
    PASSWORD_TOO_SHORT,
    SUBMISSION_FAILED,
}

@Immutable
public data class AuthUiState(
    val selectedTab: AuthTab = AuthTab.SIGN_UP,
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorCode: AuthErrorCode? = null,
    val serverErrorMessage: String? = null,
)

public sealed interface AuthAction {
    public data class SelectTab(val tab: AuthTab) : AuthAction
    public data class UpdateEmail(val email: String) : AuthAction
    public data class UpdatePassword(val password: String) : AuthAction
    public data object TogglePasswordVisibility : AuthAction
    public data object SubmitEmailAuth : AuthAction
    public data object ContinueWithGoogle : AuthAction
    public data object DismissError : AuthAction
}

public sealed interface AuthEffect {
    public data object NavigateToOnboardingProfile : AuthEffect
    public data object NavigateToMain : AuthEffect
}

public class AuthViewModel(
    private val signUpUseCase: SignUpUseCase,
    private val logInUseCase: LogInUseCase,
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
    private val validateCredentialsUseCase: ValidateCredentialsUseCase = ValidateCredentialsUseCase(),
    initialTab: AuthTab = AuthTab.SIGN_UP,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState(selectedTab = initialTab))
    public val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _effects = Channel<AuthEffect>(Channel.BUFFERED)
    public val effects: Flow<AuthEffect> = _effects.receiveAsFlow()

    public fun onAction(action: AuthAction) {
        when (action) {
            is AuthAction.SelectTab -> _uiState.update {
                it.copy(selectedTab = action.tab, errorCode = null, serverErrorMessage = null)
            }
            is AuthAction.UpdateEmail -> _uiState.update {
                it.copy(email = action.email, errorCode = null, serverErrorMessage = null)
            }
            is AuthAction.UpdatePassword -> _uiState.update {
                it.copy(password = action.password, errorCode = null, serverErrorMessage = null)
            }
            AuthAction.TogglePasswordVisibility -> _uiState.update {
                it.copy(isPasswordVisible = !it.isPasswordVisible)
            }
            AuthAction.DismissError -> _uiState.update {
                it.copy(errorCode = null, serverErrorMessage = null)
            }
            AuthAction.SubmitEmailAuth -> submitEmail()
            AuthAction.ContinueWithGoogle -> submitGoogle()
        }
    }

    private fun submitEmail() {
        val current = _uiState.value
        if (current.isSubmitting) return

        val validation = validateCredentialsUseCase(
            email = current.email,
            password = current.password,
            requireMinPasswordLength = true,
        )
        if (!validation.isValid) {
            val code = when {
                validation.emailError != null -> AuthErrorCode.INVALID_EMAIL
                validation.passwordError == PasswordValidationError.TOO_SHORT ||
                    validation.passwordError == PasswordValidationError.BLANK -> AuthErrorCode.PASSWORD_TOO_SHORT
                else -> AuthErrorCode.INVALID_EMAIL
            }
            _uiState.update { it.copy(errorCode = code, serverErrorMessage = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorCode = null, serverErrorMessage = null) }
            val result = when (current.selectedTab) {
                AuthTab.SIGN_UP -> signUpUseCase(current.email, current.password)
                AuthTab.LOG_IN -> logInUseCase(current.email, current.password)
            }
            handleAuthResult(result)
        }
    }

    private fun submitGoogle() {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorCode = null, serverErrorMessage = null) }
            val result = signInWithGoogleUseCase()
            handleAuthResult(result)
        }
    }

    private suspend fun handleAuthResult(result: Result<AuthenticatedUser>) {
        result.fold(
            onSuccess = { user ->
                _uiState.update { it.copy(isSubmitting = false) }
                if (user.goalsConfigured) {
                    _effects.send(AuthEffect.NavigateToMain)
                } else {
                    _effects.send(AuthEffect.NavigateToOnboardingProfile)
                }
            },
            onFailure = { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorCode = AuthErrorCode.SUBMISSION_FAILED,
                        serverErrorMessage = error.message,
                    )
                }
            },
        )
    }
}
