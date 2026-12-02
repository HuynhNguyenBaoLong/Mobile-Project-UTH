package com.example.mymoney.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.mymoney.data.repository.AuthRepository

enum class AuthMode {
    LOGIN,
    REGISTER,
    FORGOT_PASSWORD
}

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    var userProfile by mutableStateOf(authRepository.getUserProfile())
        private set

    var isRealLoggedIn by mutableStateOf(authRepository.isLoggedIn())
        private set

    var notice by mutableStateOf("")
        private set

    var isAuthOpen by mutableStateOf(false)
        private set

    var authMode by mutableStateOf(AuthMode.LOGIN)
        private set

    var isLoading by mutableStateOf(false)
        private set

    // Email đang chờ người dùng bấm link xác minh trong hộp thư trước khi hoàn tất đăng ký
    var pendingVerificationEmail by mutableStateOf<String?>(null)
        private set

    private var pendingWasGuestUpgrade: Boolean = false
    private var authGeneration: Long = 0L
    private var isCheckingVerification: Boolean = false

    fun refreshUser() {
        userProfile = authRepository.getUserProfile()
        isRealLoggedIn = authRepository.isLoggedIn()
    }

    fun ensureSessionUid(onReady: (String?) -> Unit) {
        authRepository.ensureSessionUid { uid ->
            refreshUser()
            if (pendingVerificationEmail == null) {
                authRepository.getPendingUnverifiedEmail()?.let { pendingEmail ->
                    pendingVerificationEmail = pendingEmail
                }
            }
            onReady(uid)
        }
    }

    fun updateDisplayName(newName: String, onResult: (Boolean, String) -> Unit) {
        authRepository.updateDisplayName(newName) { ok, msg ->
            if (ok) refreshUser()
            onResult(ok, msg)
        }
    }

    fun sendPasswordResetForCurrentUser(onResult: (Boolean, String) -> Unit) {
        authRepository.sendPasswordResetForCurrentUser(onResult)
    }

    fun openAuth(mode: AuthMode = AuthMode.LOGIN) {
        authGeneration++
        isLoading = false
        notice = ""
        authMode = if (pendingVerificationEmail != null && mode == AuthMode.REGISTER) {
            AuthMode.REGISTER
        } else {
            mode
        }
        isAuthOpen = true
    }

    fun closeAuth(onClosed: () -> Unit = {}) {
        val gen = ++authGeneration
        if (pendingVerificationEmail != null) {
            val wasGuest = pendingWasGuestUpgrade
            isLoading = true
            authRepository.cancelPendingRegistration(wasGuest) { ok, err ->
                if (gen != authGeneration) return@cancelPendingRegistration
                isLoading = false
                if (ok) {
                    pendingVerificationEmail = null
                    pendingWasGuestUpgrade = false
                    refreshUser()
                    notice = ""
                    isAuthOpen = false
                    onClosed()
                } else {
                    notice = err ?: "Không thể hủy phiên đăng ký đang chờ."
                }
            }
        } else {
            isLoading = false
            notice = ""
            isAuthOpen = false
            onClosed()
        }
    }

    fun switchAuthMode(mode: AuthMode) {
        val gen = ++authGeneration
        if (pendingVerificationEmail != null && mode != AuthMode.REGISTER) {
            val wasGuest = pendingWasGuestUpgrade
            isLoading = true
            authRepository.cancelPendingRegistration(wasGuest) { ok, err ->
                if (gen != authGeneration) return@cancelPendingRegistration
                isLoading = false
                if (ok) {
                    pendingVerificationEmail = null
                    pendingWasGuestUpgrade = false
                    refreshUser()
                    notice = ""
                    authMode = mode
                } else {
                    notice = err ?: "Không thể hủy phiên đăng ký đang chờ."
                }
            }
            return
        }
        notice = ""
        authMode = mode
    }

    fun login(email: String, password: String, onSuccess: () -> Unit = {}) {
        val gen = authGeneration
        isLoading = true
        notice = ""
        authRepository.login(email, password) { success, message ->
            if (gen != authGeneration) return@login
            isLoading = false
            notice = message
            if (success) {
                refreshUser()
                isAuthOpen = false
                onSuccess()
            }
        }
    }

    fun signInWithGoogleIdToken(
        idToken: String,
        onSuccess: (String?) -> Unit = {}
    ) {
        val gen = authGeneration
        isLoading = true
        notice = ""
        authRepository.signInWithGoogleIdToken(idToken) { success, message, upgradedFromGuest ->
            if (gen != authGeneration) return@signInWithGoogleIdToken
            isLoading = false
            notice = message
            if (success) {
                refreshUser()
                isAuthOpen = false
                onSuccess(if (upgradedFromGuest) message else null)
            }
        }
    }

    fun reportAuthError(message: String) {
        isLoading = false
        notice = message
    }

    fun register(email: String, password: String) {
        val gen = authGeneration
        isLoading = true
        notice = ""
        val cleanEmail = email.trim()
        authRepository.register(cleanEmail, password) { outcome ->
            if (gen != authGeneration) return@register
            isLoading = false
            notice = outcome.message
            refreshUser()
            if (outcome.accountCreated) {
                pendingVerificationEmail = cleanEmail
                pendingWasGuestUpgrade = outcome.upgradedFromGuest
            }
        }
    }

    fun checkPendingEmailVerified(
        silentIfUnverified: Boolean = false,
        onVerified: (String) -> Unit = {}
    ) {
        if (pendingVerificationEmail == null || !isAuthOpen || isCheckingVerification) return
        val gen = authGeneration
        isCheckingVerification = true
        if (!silentIfUnverified) {
            isLoading = true
        }
        authRepository.checkPendingEmailVerified { verified, message ->
            isCheckingVerification = false
            if (gen != authGeneration || pendingVerificationEmail == null || !isAuthOpen) {
                if (!silentIfUnverified) {
                    isLoading = false
                }
                return@checkPendingEmailVerified
            }
            if (!silentIfUnverified) {
                isLoading = false
            }
            if (verified) {
                pendingVerificationEmail = null
                pendingWasGuestUpgrade = false
                refreshUser()
                notice = message
                authMode = AuthMode.LOGIN
                onVerified(message)
            } else if (!silentIfUnverified) {
                notice = message
            }
        }
    }

    fun resendPendingVerification() {
        val gen = authGeneration
        isLoading = true
        authRepository.resendPendingVerification { ok, message ->
            if (gen != authGeneration) return@resendPendingVerification
            isLoading = false
            notice = message
            if (ok && message.startsWith("Đăng ký thành công")) {
                pendingVerificationEmail = null
                pendingWasGuestUpgrade = false
                refreshUser()
                authMode = AuthMode.LOGIN
            }
        }
    }

    fun cancelPendingRegistration(goBackToLogin: Boolean = false) {
        val gen = ++authGeneration
        val wasGuest = pendingWasGuestUpgrade
        isLoading = true
        authRepository.cancelPendingRegistration(wasGuest) { ok, err ->
            if (gen != authGeneration) return@cancelPendingRegistration
            isLoading = false
            if (ok) {
                pendingVerificationEmail = null
                pendingWasGuestUpgrade = false
                notice = ""
                refreshUser()
                if (goBackToLogin) {
                    authMode = AuthMode.LOGIN
                }
            } else {
                notice = err ?: "Không thể hủy phiên đăng ký đang chờ."
            }
        }
    }

    fun resetPassword(email: String) {
        val gen = authGeneration
        isLoading = true
        notice = ""
        authRepository.resetPassword(email) { _, message ->
            if (gen != authGeneration) return@resetPassword
            isLoading = false
            notice = message
        }
    }

    fun resendVerification(email: String, password: String) {
        val gen = authGeneration
        isLoading = true
        notice = "Đang gửi lại email xác minh..."
        authRepository.resendVerification(email, password) { _, message ->
            if (gen != authGeneration) return@resendVerification
            isLoading = false
            notice = message
        }
    }

    fun logout(onLoggedOut: () -> Unit = {}) {
        authGeneration++
        isCheckingVerification = false
        pendingVerificationEmail = null
        pendingWasGuestUpgrade = false
        authRepository.logout()
        refreshUser()
        notice = "Bạn đã đăng xuất khỏi VCN."
        isAuthOpen = false
        onLoggedOut()
    }
}
