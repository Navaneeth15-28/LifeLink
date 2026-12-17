package com.example.lifelink.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifelink.model.User
import com.example.lifelink.repository.FirebaseRepository
import com.example.lifelink.utils.ErrorUtils
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    private val repository = FirebaseRepository()

    private val _authState = MutableLiveData<Result<Boolean>>()
    val authState: LiveData<Result<Boolean>> get() = _authState

    private val _passwordResetState = MutableLiveData<Result<Boolean>>()
    val passwordResetState: LiveData<Result<Boolean>> get() = _passwordResetState

    private val _verificationEmailSent = MutableLiveData<Result<Boolean>?>()
    val verificationEmailSent: LiveData<Result<Boolean>?> get() = _verificationEmailSent

    private val _verificationStatus = MutableLiveData<Result<Boolean>?>()
    val verificationStatus: LiveData<Result<Boolean>?> get() = _verificationStatus

    val currentUserEmail: String
        get() = repository.currentUserEmail.orEmpty()

    fun isUserLoggedIn(): Boolean = repository.isUserLoggedIn()

    fun isEmailVerified(): Boolean = repository.isEmailVerified()

    fun login(email: String, pass: String) {
        viewModelScope.launch {
            val result = repository.login(email, pass)
            if (result.isSuccess) {
                _authState.value = Result.success(true)
            } else {
                val msg = ErrorUtils.logAndFriendly(
                    "login",
                    result.exceptionOrNull() ?: Exception("Login failed")
                )
                _authState.value = Result.failure(Exception(msg))
            }
        }
    }

    fun register(user: User, pass: String) {
        viewModelScope.launch {
            val result = repository.saveUserProfile(user, pass)
            if (result.isSuccess) {
                _authState.value = result
            } else {
                val msg = ErrorUtils.logAndFriendly(
                    "register",
                    result.exceptionOrNull() ?: Exception("Registration failed")
                )
                _authState.value = Result.failure(Exception(msg))
            }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            val result = repository.sendPasswordReset(email)
            if (result.isSuccess) {
                _passwordResetState.value = result
            } else {
                val msg = ErrorUtils.logAndFriendly(
                    "sendPasswordReset",
                    result.exceptionOrNull() ?: Exception("Reset failed")
                )
                _passwordResetState.value = Result.failure(Exception(msg))
            }
        }
    }

    fun sendVerificationEmail() {
        viewModelScope.launch {
            val result = repository.sendVerificationEmail()
            if (result.isSuccess) {
                _verificationEmailSent.value = result
            } else {
                val msg = ErrorUtils.logAndFriendly(
                    "sendVerificationEmail",
                    result.exceptionOrNull() ?: Exception("Failed to send verification email")
                )
                _verificationEmailSent.value = Result.failure(Exception(msg))
            }
        }
    }

    fun refreshVerificationStatus() {
        viewModelScope.launch {
            val result = repository.refreshVerificationStatus()
            if (result.isSuccess) {
                _verificationStatus.value = result
            } else {
                val msg = ErrorUtils.logAndFriendly(
                    "refreshVerificationStatus",
                    result.exceptionOrNull() ?: Exception("Could not check verification status")
                )
                _verificationStatus.value = Result.failure(Exception(msg))
            }
        }
    }

    fun clearVerificationEvents() {
        _verificationEmailSent.value = null
        _verificationStatus.value = null
    }

    fun logout() = repository.logout()
}
