package com.example.mototrack.viewmodel

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class LoginState(
    val email: String = "",
    val passwordInput: String = "",
    val isPasswordVisible: Boolean = false,
    val isRememberMeChecked: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isLoginSuccess: Boolean = false,
    val isPasswordResetSent: Boolean = false
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(LoginState())
    val uiState: StateFlow<LoginState> = _uiState.asStateFlow()

    private val auth = FirebaseAuth.getInstance()

    private val sharedPreferences: SharedPreferences = application.getSharedPreferences("MotoTrackPrefs", Context.MODE_PRIVATE)

    init {
        loadSavedCredentials()
    }

    private fun loadSavedCredentials() {
        val savedEmail = sharedPreferences.getString("SAVED_EMAIL", "") ?: ""
        val savedPassword = sharedPreferences.getString("SAVED_PASSWORD", "") ?: ""
        val isRemembered = sharedPreferences.getBoolean("IS_REMEMBERED", false)

        _uiState.update {
            it.copy(
                email = savedEmail,
                passwordInput = savedPassword,
                isRememberMeChecked = isRemembered
            )
        }
    }

    fun updateEmail(email: String) {
        _uiState.update { it.copy(email = email) }
    }

    fun updatePassword(password: String) {
        _uiState.update { it.copy(passwordInput = password) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun toggleRememberMe() {
        _uiState.update { it.copy(isRememberMeChecked = !it.isRememberMeChecked) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, isPasswordResetSent = false) }
    }

    fun loginUser() {
        val currentState = _uiState.value

        if (currentState.email.isBlank() || currentState.passwordInput.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter both email and password.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                auth.signInWithEmailAndPassword(currentState.email, currentState.passwordInput).await()

                if (currentState.isRememberMeChecked) {
                    sharedPreferences.edit()
                        .putString("SAVED_EMAIL", currentState.email)
                        .putString("SAVED_PASSWORD", currentState.passwordInput)
                        .putBoolean("IS_REMEMBERED", true)
                        .apply()
                } else {
                    sharedPreferences.edit().clear().apply()
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoginSuccess = true
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Login failed. Please check your credentials."
                    )
                }
            }
        }
    }

    fun resetPassword() {
        val email = _uiState.value.email

        if (email.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter your email address first to reset your password.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                auth.sendPasswordResetEmail(email).await()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isPasswordResetSent = true
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to send reset email. Please make sure the email is correct."
                    )
                }
            }
        }
    }
}