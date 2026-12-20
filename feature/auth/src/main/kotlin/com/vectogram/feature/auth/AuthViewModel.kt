package com.vectogram.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vectogram.core.model.AppLanguage
import com.vectogram.core.model.AppThemeMode
import com.vectogram.core.model.AuthSessionState
import com.vectogram.core.model.LoginResult
import com.vectogram.core.model.MatrixClientRepository
import com.vectogram.core.model.PreferencesRepository
import com.vectogram.core.model.UserPreferences
import com.vectogram.core.model.VerificationState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val homeserver: String = AuthViewModel.PRESET_HOMESERVERS.first(),
    val username: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isDiscoveringHomeserver: Boolean = false,
    val discoveredHomeserver: String? = null,
    val homeserverError: String? = null,
    val isLoggingIn: Boolean = false,
    val loginError: String? = null,
) {
    val canSubmit: Boolean
        get() = homeserver.isNotBlank() &&
            username.isNotBlank() &&
            password.isNotBlank() &&
            !isLoggingIn
}

data class SecurityUiState(
    val recoveryKeyInput: String = "",
    val isRecovering: Boolean = false,
    val recoverySuccess: Boolean = false,
    val isGeneratingRecoveryKey: Boolean = false,
    val generatedRecoveryKey: String? = null,
    val isRefreshingStatus: Boolean = false,
    val isVerificationBusy: Boolean = false,
    val errorMessage: String? = null,
)

class AuthViewModel(
    private val matrixRepository: MatrixClientRepository,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val authState: StateFlow<AuthSessionState> = matrixRepository.authState
    val verificationState: StateFlow<VerificationState> = matrixRepository.verificationState
    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _securityState = MutableStateFlow(SecurityUiState())
    val securityState: StateFlow<SecurityUiState> = _securityState.asStateFlow()

    init {
        viewModelScope.launch {
            verificationState.collect { state ->
                if (state is VerificationState.Completed) {
                    matrixRepository.refreshSecurityStatus()
                }
            }
        }
    }

    fun onHomeserverChanged(value: String) {
        _loginState.update { current ->
            current.copy(
                homeserver = value,
                discoveredHomeserver = if (value.trim() == current.homeserver.trim()) {
                    current.discoveredHomeserver
                } else {
                    null
                },
                homeserverError = null,
                loginError = null,
            )
        }
    }

    fun selectPresetHomeserver(server: String) {
        _loginState.update {
            it.copy(
                homeserver = server,
                discoveredHomeserver = null,
                homeserverError = null,
                loginError = null,
            )
        }
        discoverHomeserver(server)
    }

    fun onUsernameChanged(value: String) {
        _loginState.update {
            it.copy(
                username = value,
                loginError = null,
            )
        }
    }

    fun onPasswordChanged(value: String) {
        _loginState.update {
            it.copy(
                password = value,
                loginError = null,
            )
        }
    }

    fun togglePasswordVisibility() {
        _loginState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun discoverHomeserver(input: String = _loginState.value.homeserver) {
        val target = input.trim()
        if (target.isEmpty()) return

        viewModelScope.launch {
            _loginState.update {
                it.copy(
                    isDiscoveringHomeserver = true,
                    homeserverError = null,
                    discoveredHomeserver = null,
                )
            }
            val result = matrixRepository.discoverHomeserver(target)
            result.fold(
                onSuccess = { resolved ->
                    _loginState.update {
                        it.copy(
                            isDiscoveringHomeserver = false,
                            discoveredHomeserver = resolved,
                            homeserverError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _loginState.update {
                        it.copy(
                            isDiscoveringHomeserver = false,
                            discoveredHomeserver = null,
                            homeserverError = error.message ?: target,
                        )
                    }
                },
            )
        }
    }

    fun loginWithPassword() {
        val snapshot = _loginState.value
        val rawServer = snapshot.homeserver.trim()
        val username = snapshot.username.trim()
        val password = snapshot.password
        if (rawServer.isEmpty() || username.isEmpty() || password.isEmpty() || snapshot.isLoggingIn) {
            return
        }

        val homeserverTarget = snapshot.discoveredHomeserver?.takeIf { it.isNotBlank() } ?: rawServer

        viewModelScope.launch {
            _loginState.update {
                it.copy(
                    isLoggingIn = true,
                    loginError = null,
                )
            }
            when (val result = matrixRepository.loginWithPassword(homeserverTarget, username, password)) {
                is LoginResult.Success -> {
                    _loginState.update {
                        it.copy(
                            isLoggingIn = false,
                            loginError = null,
                            password = "",
                        )
                    }
                    if (matrixRepository.authState.value !is AuthSessionState.Ready &&
                        matrixRepository.authState.value !is AuthSessionState.SyncingInitial
                    ) {
                        matrixRepository.startInitialSync()
                    }
                }

                is LoginResult.Error -> {
                    _loginState.update {
                        it.copy(
                            isLoggingIn = false,
                            loginError = result.message,
                        )
                    }
                }
            }
        }
    }

    fun startInitialSync() {
        viewModelScope.launch {
            matrixRepository.startInitialSync()
        }
    }

    fun cycleThemeMode() {
        val next = when (preferences.value.themeMode) {
            AppThemeMode.WHITE -> AppThemeMode.DARK_GRAY
            AppThemeMode.DARK_GRAY -> AppThemeMode.PURE_BLACK
            AppThemeMode.PURE_BLACK -> AppThemeMode.WHITE
        }
        viewModelScope.launch {
            preferencesRepository.setThemeMode(next)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    // --- Security Center & Key Recovery ---

    fun onRecoveryKeyInputChanged(value: String) {
        _securityState.update {
            it.copy(
                recoveryKeyInput = value,
                recoverySuccess = false,
                errorMessage = null,
            )
        }
    }

    fun refreshSecurityStatus() {
        viewModelScope.launch {
            _securityState.update { it.copy(isRefreshingStatus = true, errorMessage = null) }
            val result = matrixRepository.refreshSecurityStatus()
            _securityState.update { current ->
                current.copy(
                    isRefreshingStatus = false,
                    errorMessage = result.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun recoverKeys(recoveryKey: String = _securityState.value.recoveryKeyInput) {
        val trimmed = recoveryKey.trim()
        if (trimmed.isEmpty() || _securityState.value.isRecovering) return

        viewModelScope.launch {
            _securityState.update {
                it.copy(
                    isRecovering = true,
                    recoverySuccess = false,
                    errorMessage = null,
                )
            }
            val result = matrixRepository.recoverKeys(trimmed)
            result.fold(
                onSuccess = {
                    matrixRepository.refreshSecurityStatus()
                    _securityState.update {
                        it.copy(
                            isRecovering = false,
                            recoverySuccess = true,
                            recoveryKeyInput = "",
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _securityState.update {
                        it.copy(
                            isRecovering = false,
                            recoverySuccess = false,
                            errorMessage = error.message ?: "Key recovery failed",
                        )
                    }
                },
            )
        }
    }

    fun createRecoveryKey() {
        if (_securityState.value.isGeneratingRecoveryKey) return

        viewModelScope.launch {
            _securityState.update {
                it.copy(
                    isGeneratingRecoveryKey = true,
                    errorMessage = null,
                )
            }
            val result = matrixRepository.createRecoveryKey()
            result.fold(
                onSuccess = { key ->
                    matrixRepository.refreshSecurityStatus()
                    _securityState.update {
                        it.copy(
                            isGeneratingRecoveryKey = false,
                            generatedRecoveryKey = key,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _securityState.update {
                        it.copy(
                            isGeneratingRecoveryKey = false,
                            errorMessage = error.message ?: "Failed to create recovery key",
                        )
                    }
                },
            )
        }
    }

    fun resetRecoveryKey() {
        if (_securityState.value.isGeneratingRecoveryKey) return

        viewModelScope.launch {
            _securityState.update {
                it.copy(
                    isGeneratingRecoveryKey = true,
                    errorMessage = null,
                )
            }
            val result = matrixRepository.resetRecoveryKey()
            result.fold(
                onSuccess = { key ->
                    matrixRepository.refreshSecurityStatus()
                    _securityState.update {
                        it.copy(
                            isGeneratingRecoveryKey = false,
                            generatedRecoveryKey = key,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _securityState.update {
                        it.copy(
                            isGeneratingRecoveryKey = false,
                            errorMessage = error.message ?: "Failed to reset recovery key",
                        )
                    }
                },
            )
        }
    }

    fun dismissGeneratedRecoveryKey() {
        _securityState.update { it.copy(generatedRecoveryKey = null) }
    }

    fun clearSecurityError() {
        _securityState.update { it.copy(errorMessage = null) }
    }

    // --- Cross-Signing Verification ---

    fun requestSelfVerification() {
        runVerificationAction { matrixRepository.requestSelfVerification() }
    }

    fun requestUserVerification(userId: String) {
        val trimmed = userId.trim()
        if (trimmed.isEmpty()) return
        runVerificationAction { matrixRepository.requestUserVerification(trimmed) }
    }

    fun acceptVerification(flowId: String) {
        runVerificationAction { matrixRepository.acceptVerification(flowId) }
    }

    fun startSasVerification(flowId: String) {
        runVerificationAction { matrixRepository.startSasVerification(flowId) }
    }

    fun confirmSasMatch(flowId: String) {
        runVerificationAction { matrixRepository.confirmSasMatch(flowId) }
    }

    fun mismatchSas(flowId: String) {
        runVerificationAction { matrixRepository.mismatchSas(flowId) }
    }

    fun cancelVerification(flowId: String) {
        runVerificationAction { matrixRepository.cancelVerification(flowId) }
    }

    fun clearVerificationState() {
        matrixRepository.clearVerificationState()
        _securityState.update { it.copy(isVerificationBusy = false, errorMessage = null) }
    }

    private fun runVerificationAction(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _securityState.update { it.copy(isVerificationBusy = true, errorMessage = null) }
            val result = block()
            _securityState.update { current ->
                current.copy(
                    isVerificationBusy = false,
                    errorMessage = result.exceptionOrNull()?.message,
                )
            }
        }
    }

    companion object {
        val PRESET_HOMESERVERS: List<String> = listOf(
            "matrix.org",
            "mozilla.org",
            "envs.net",
            "tchncs.de",
        )

        fun factory(
            matrixRepository: MatrixClientRepository,
            preferencesRepository: PreferencesRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                    return AuthViewModel(matrixRepository, preferencesRepository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
