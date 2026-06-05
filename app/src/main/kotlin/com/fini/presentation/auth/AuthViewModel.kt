package com.fini.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.data.preferences.SecurePreferences
import com.fini.domain.repository.CategoryRepository
import com.fini.receiver.AlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AuthState {
    data object Loading : AuthState
    data object NeedsPinSetup : AuthState
    data object WaitingForAuth : AuthState
    data object Authenticated : AuthState
    data class LockedOut(val secondsRemaining: Int) : AuthState
    data class Error(val message: String) : AuthState
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val securePrefs: SecurePreferences,
    private val appPreferences: com.fini.data.preferences.AppPreferences,
    private val categoryRepo: CategoryRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState

    private var failedAttempts = 0
    private val MAX_ATTEMPTS = 3
    private val LOCKOUT_SECONDS = 30

    init {
        viewModelScope.launch {
            if (!securePrefs.isPinSet()) {
                _authState.value = AuthState.NeedsPinSetup
            } else {
                _authState.value = AuthState.WaitingForAuth
            }
        }
    }

    fun onBiometricSuccess() {
        viewModelScope.launch {
            onAuthSuccess()
        }
    }

    fun onBiometricError() {
        _authState.value = AuthState.WaitingForAuth
    }

    fun submitPin(pin: String) {
        viewModelScope.launch {
            val correct = securePrefs.verifyPin(pin)
            if (correct) {
                failedAttempts = 0
                onAuthSuccess()
            } else {
                failedAttempts++
                if (failedAttempts >= MAX_ATTEMPTS) {
                    startLockout()
                } else {
                    _authState.value = AuthState.Error("Incorrect PIN (${MAX_ATTEMPTS - failedAttempts} attempts left)")
                    delay(1500)
                    _authState.value = AuthState.WaitingForAuth
                }
            }
        }
    }

    fun setupPin(pin: String) {
        viewModelScope.launch {
            securePrefs.setPin(pin)
            val (h, m) = appPreferences.scanTime.value
            AlarmScheduler.scheduleNext(context, h, m)
            onAuthSuccess()
        }
    }

    private suspend fun onAuthSuccess() {
        if (securePrefs.isFirstLaunch()) {
            categoryRepo.seedDefaults()
            securePrefs.markFirstLaunchDone()
        }
        _authState.value = AuthState.Authenticated
    }

    private fun startLockout() {
        viewModelScope.launch {
            for (remaining in LOCKOUT_SECONDS downTo 0) {
                _authState.value = AuthState.LockedOut(remaining)
                if (remaining > 0) delay(1000)
            }
            failedAttempts = 0
            _authState.value = AuthState.WaitingForAuth
        }
    }
}
