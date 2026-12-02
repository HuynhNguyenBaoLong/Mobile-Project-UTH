
package com.example.mymoney.data.repository

import android.util.Patterns
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest

data class RegisterOutcome(
    val accountCreated: Boolean,
    val verificationSent: Boolean,
    val message: String,
    val upgradedFromGuest: Boolean
)

class AuthRepository {

    private val auth = FirebaseAuth.getInstance()

    private fun isValidEmailFormat(email: String): Boolean {
        val trimmed = email.trim()
        if (trimmed.isBlank() || trimmed.contains(" ")) return false
        val atIdx = trimmed.indexOf('@')
        if (atIdx <= 0 || atIdx != trimmed.lastIndexOf('@')) return false
        val domain = trimmed.substring(atIdx + 1)
        val dotIdx = domain.lastIndexOf('.')
        if (dotIdx <= 0 || domain.length - dotIdx - 1 < 2) return false
        return try {
            Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
        } catch (_: Exception) {
            true
        }
    }

    private fun hasRealProvider(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.providerData.any {
            it.providerId == EmailAuthProvider.PROVIDER_ID ||
                it.providerId == GoogleAuthProvider.PROVIDER_ID
        }
    }

    private fun isGuestOrUnlinked(user: FirebaseUser?): Boolean {
        return user != null && (user.isAnonymous || !hasRealProvider(user))
    }

    private fun isVerifiedRealUser(user: FirebaseUser?): Boolean {
        if (user == null || isGuestOrUnlinked(user)) return false
        val isGoogleLinked = user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
        return user.isEmailVerified || isGoogleLinked
    }

    fun getPendingUnverifiedEmail(): String? {
        val user = auth.currentUser ?: return null
        if (isGuestOrUnlinked(user) || isVerifiedRealUser(user)) return null
        return user.email?.takeIf { it.isNotBlank() }
    }

    private fun getOrCreateSecondaryAuth(): FirebaseAuth? {
        return try {
            val existing = FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext)
                .firstOrNull { it.name == "vcn_aux_auth" }
            val auxApp = existing ?: FirebaseApp.initializeApp(
                FirebaseApp.getInstance().applicationContext,
                FirebaseApp.getInstance().options,
                "vcn_aux_auth"
            )
            FirebaseAuth.getInstance(auxApp)
        } catch (_: Throwable) {
            null
        }
    }

    // 1. Đăng ký tài khoản — gửi email xác minh và GIỮ ở bước chờ xác nhận (chưa chuyển sang Đăng nhập cho đến khi xác minh thật)
    fun register(
        email: String,
        password: String,
        onResult: (RegisterOutcome) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (!isValidEmailFormat(cleanEmail)) {
            onResult(
                RegisterOutcome(
                    accountCreated = false,
                    verificationSent = false,
                    message = "Địa chỉ email không hợp lệ. Vui lòng nhập đúng định dạng email thật.",
                    upgradedFromGuest = false
                )
            )
            return
        }
        if (password.length < 6) {
            onResult(
                RegisterOutcome(
                    accountCreated = false,
                    verificationSent = false,
                    message = "Mật khẩu phải có ít nhất 6 ký tự.",
                    upgradedFromGuest = false
                )
            )
            return
        }

        val currentUser = auth.currentUser
        if (currentUser != null && isGuestOrUnlinked(currentUser)) {
            val credential = EmailAuthProvider.getCredential(cleanEmail, password)
            currentUser.linkWithCredential(credential)
                .addOnCompleteListener { linkTask ->
                    if (linkTask.isSuccessful) {
                        val linkedUser = linkTask.result?.user ?: auth.currentUser
                        if (linkedUser == null) {
                            auth.signOut()
                            onResult(
                                RegisterOutcome(
                                    accountCreated = false,
                                    verificationSent = false,
                                    message = "Không thể tạo tài khoản.",
                                    upgradedFromGuest = false
                                )
                            )
                            return@addOnCompleteListener
                        }
                        linkedUser.sendEmailVerification()
                            .addOnCompleteListener { verifyTask ->
                                if (verifyTask.isSuccessful) {
                                    onResult(
                                        RegisterOutcome(
                                            accountCreated = true,
                                            verificationSent = true,
                                            message = "Đã gửi liên kết xác minh tới $cleanEmail. Vui lòng mở hộp thư (hoặc Spam) bấm xác nhận để hoàn tất đăng ký.",
                                            upgradedFromGuest = true
                                        )
                                    )
                                } else {
                                    onResult(
                                        RegisterOutcome(
                                            accountCreated = true,
                                            verificationSent = false,
                                            message = verifyTask.exception?.localizedMessage
                                                ?: "Tài khoản đã được tạo nhưng chưa gửi được email xác minh. Vui lòng bấm \"Gửi lại email xác minh\".",
                                            upgradedFromGuest = true
                                        )
                                    )
                                }
                            }
                    } else {
                        val err = linkTask.exception
                        val msg = if (err is FirebaseAuthUserCollisionException) {
                            "Email này đã được đăng ký trước đó. Hãy quay lại màn Đăng nhập."
                        } else {
                            err?.localizedMessage ?: "Không thể đăng ký tài khoản."
                        }
                        onResult(
                            RegisterOutcome(
                                accountCreated = false,
                                verificationSent = false,
                                message = msg,
                                upgradedFromGuest = false
                            )
                        )
                    }
                }
            return
        }

        auth.createUserWithEmailAndPassword(cleanEmail, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = task.result?.user
                    if (user == null) {
                        onResult(
                            RegisterOutcome(
                                accountCreated = false,
                                verificationSent = false,
                                message = "Không thể tạo tài khoản.",
                                upgradedFromGuest = false
                            )
                        )
                        return@addOnCompleteListener
                    }

                    user.sendEmailVerification()
                        .addOnCompleteListener { verifyTask ->
                            if (verifyTask.isSuccessful) {
                                onResult(
                                    RegisterOutcome(
                                        accountCreated = true,
                                        verificationSent = true,
                                        message = "Đã gửi liên kết xác minh tới $cleanEmail. Vui lòng mở hộp thư (hoặc Spam) bấm xác nhận để hoàn tất đăng ký.",
                                        upgradedFromGuest = false
                                    )
                                )
                            } else {
                                onResult(
                                    RegisterOutcome(
                                        accountCreated = true,
                                        verificationSent = false,
                                        message = verifyTask.exception?.localizedMessage
                                            ?: "Tài khoản đã được tạo nhưng chưa gửi được email xác minh. Hãy bấm \"Gửi lại email xác minh\".",
                                        upgradedFromGuest = false
                                    )
                                )
                            }
                        }
                } else {
                    val err = task.exception
                    val msg = if (err is FirebaseAuthUserCollisionException) {
                        "Email này đã được đăng ký trước đó. Hãy quay lại màn Đăng nhập."
                    } else {
                        err?.localizedMessage ?: "Đăng ký thất bại."
                    }
                    onResult(
                        RegisterOutcome(
                            accountCreated = false,
                            verificationSent = false,
                            message = msg,
                            upgradedFromGuest = false
                        )
                    )
                }
            }
    }

    // 1b. Kiểm tra xem người dùng đang chờ đăng ký đã bấm link xác minh email hay chưa
    fun checkPendingEmailVerified(onResult: (Boolean, String) -> Unit) {
        val user = auth.currentUser
        if (user == null || isGuestOrUnlinked(user)) {
            onResult(false, "Phiên đăng ký đã hết hạn. Vui lòng nhập lại email để đăng ký.")
            return
        }
        val email = user.email.orEmpty()
        user.reload().addOnCompleteListener { reloadTask ->
            if (!reloadTask.isSuccessful) {
                onResult(false, "Chưa kiểm tra được trạng thái xác minh. Hãy thử lại sau vài giây.")
                return@addOnCompleteListener
            }
            if (user.isEmailVerified) {
                // Đăng xuất phiên tạm để chuyển sang màn Đăng nhập chuẩn theo đúng luồng người dùng
                auth.signOut()
                onResult(
                    true,
                    "Đăng ký thành công! Email $email đã được xác minh, bạn có thể đăng nhập ngay."
                )
            } else {
                onResult(
                    false,
                    "Email $email chưa được xác nhận. Hãy mở hộp thư (hoặc Spam) bấm vào liên kết xác minh rồi thử lại."
                )
            }
        }
    }

    // 1c. Gửi lại email xác minh cho tài khoản đang ở màn chờ xác nhận
    fun resendPendingVerification(onResult: (Boolean, String) -> Unit) {
        val user = auth.currentUser
        if (user == null || isGuestOrUnlinked(user)) {
            onResult(false, "Phiên đăng ký đã hết hạn. Vui lòng đăng ký lại.")
            return
        }
        if (user.isEmailVerified) {
            auth.signOut()
            onResult(true, "Đăng ký thành công! Email đã được xác minh, bạn có thể đăng nhập ngay.")
            return
        }
        user.sendEmailVerification().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                onResult(true, "Đã gửi lại liên kết xác minh tới ${user.email}. Hãy kiểm tra hộp thư hoặc Spam.")
            } else {
                onResult(false, task.exception?.localizedMessage ?: "Không gửi lại được email. Vui lòng đợi một lát rồi thử lại.")
            }
        }
    }

    // 1d. Hủy đăng ký khi chưa xác minh: xóa hẳn tài khoản mới (hoặc gỡ email ảo khỏi tài khoản Khách) để không lưu rác trên Firebase Auth
    fun cancelPendingRegistration(wasGuestUpgrade: Boolean, onDone: (Boolean, String?) -> Unit) {
        val user = auth.currentUser
        if (user == null || isGuestOrUnlinked(user)) {
            onDone(true, null)
            return
        }
        if (user.isEmailVerified) {
            auth.signOut()
            onDone(true, null)
            return
        }
        if (wasGuestUpgrade) {
            // Gỡ email chưa xác minh khỏi tài khoản Khách -> giữ dữ liệu Khách, kiểm tra kết quả & reload lại token
            user.unlink(EmailAuthProvider.PROVIDER_ID).addOnCompleteListener { unlinkTask ->
                if (!unlinkTask.isSuccessful) {
                    onDone(
                        false,
                        unlinkTask.exception?.localizedMessage
                            ?: "Không thể gỡ email chưa xác minh khỏi phiên Khách. Vui lòng kiểm tra mạng và thử lại."
                    )
                    return@addOnCompleteListener
                }
                user.reload().addOnCompleteListener {
                    user.getIdToken(true).addOnCompleteListener {
                        onDone(true, null)
                    }
                }
            }
        } else {
            user.delete().addOnCompleteListener {
                auth.signOut()
                onDone(true, null)
            }
        }
    }

    fun resendVerification(
        email: String,
        password: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val targetAuth = getOrCreateSecondaryAuth()
        if (targetAuth == null && isGuestOrUnlinked(auth.currentUser)) {
            onResult(false, "Không thể gửi lại email xác minh khi đang ở chế độ Khách. Vui lòng thử lại.")
            return
        }
        val activeAuth = targetAuth ?: auth
        activeAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = activeAuth.currentUser
                    if (user == null) {
                        activeAuth.signOut()
                        onResult(false, "Không tìm thấy tài khoản.")
                        return@addOnCompleteListener
                    }

                    if (user.isEmailVerified) {
                        activeAuth.signOut()
                        onResult(true, "Email đã được xác minh.")
                        return@addOnCompleteListener
                    }

                    user.sendEmailVerification()
                        .addOnCompleteListener { verifyTask ->
                            activeAuth.signOut()
                            if (verifyTask.isSuccessful) {
                                onResult(true, "Đã gửi lại email xác minh.")
                            } else {
                                onResult(
                                    false,
                                    verifyTask.exception?.localizedMessage
                                        ?: "Không gửi được email."
                                )
                            }
                        }
                } else {
                    onResult(
                        false,
                        task.exception?.localizedMessage
                            ?: "Không thể xác thực tài khoản."
                    )
                }
            }
    }

    // 2. Đăng nhập
    fun login(
        email: String,
        password: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val hadGuestSession = isGuestOrUnlinked(auth.currentUser)
        val auxAuth = if (hadGuestSession) getOrCreateSecondaryAuth() else null

        if (auxAuth != null) {
            // Xác thực trước trên secondary instance để không ghi đè mất phiên Khách nếu sai mật khẩu / chưa xác minh
            auxAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { auxTask ->
                    if (!auxTask.isSuccessful) {
                        onResult(
                            false,
                            auxTask.exception?.localizedMessage ?: "Đăng nhập thất bại."
                        )
                        return@addOnCompleteListener
                    }
                    val auxUser = auxTask.result?.user
                    if (auxUser == null) {
                        auxAuth.signOut()
                        onResult(false, "Không tìm thấy tài khoản.")
                        return@addOnCompleteListener
                    }
                    if (auxUser.isEmailVerified) {
                        auxAuth.signOut()
                        signInPrimaryVerified(email, password, onResult)
                    } else {
                        auxUser.reload().addOnCompleteListener { reloadTask ->
                            val verified = reloadTask.isSuccessful && auxUser.isEmailVerified
                            auxAuth.signOut()
                            if (!reloadTask.isSuccessful) {
                                onResult(false, "Không thể kiểm tra trạng thái xác minh tài khoản.")
                            } else if (!verified) {
                                onResult(
                                    false,
                                    "Email chưa được xác minh. Vui lòng kiểm tra hộp thư (hoặc Spam) rồi bấm link xác nhận, hoặc bấm \"Gửi lại email xác minh\"."
                                )
                            } else {
                                signInPrimaryVerified(email, password, onResult)
                            }
                        }
                    }
                }
            return
        }

        signInPrimaryVerified(email, password, onResult)
    }

    private fun signInPrimaryVerified(
        email: String,
        password: String,
        onResult: (Boolean, String) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = task.result?.user
                    if (user == null) {
                        auth.signOut()
                        onResult(false, "Không tìm thấy tài khoản.")
                        return@addOnCompleteListener
                    }

                    if (user.isEmailVerified) {
                        onResult(true, "Đăng nhập thành công!")
                        return@addOnCompleteListener
                    }

                    user.reload().addOnCompleteListener { reloadTask ->
                        if (!reloadTask.isSuccessful) {
                            auth.signOut()
                            onResult(false, "Không thể kiểm tra tài khoản.")
                            return@addOnCompleteListener
                        }

                        if (!user.isEmailVerified) {
                            auth.signOut()
                            onResult(
                                false,
                                "Email chưa được xác minh. Vui lòng kiểm tra hộp thư (hoặc Spam) rồi bấm link xác nhận, hoặc bấm \"Gửi lại email xác minh\"."
                            )
                            return@addOnCompleteListener
                        }

                        onResult(true, "Đăng nhập thành công!")
                    }
                } else {
                    onResult(
                        false,
                        task.exception?.localizedMessage
                            ?: "Đăng nhập thất bại."
                    )
                }
            }
    }

    // 2b. Đăng nhập nhanh bằng Google (giữ dữ liệu nếu đang là Khách và Gmail mới, hoặc vào thẳng tài khoản Gmail đã có)
    fun signInWithGoogleIdToken(
        idToken: String,
        onResult: (Boolean, String, Boolean) -> Unit
    ) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val currentUser = auth.currentUser
        if (currentUser != null && isGuestOrUnlinked(currentUser)) {
            currentUser.linkWithCredential(credential)
                .addOnCompleteListener { linkTask ->
                    if (linkTask.isSuccessful) {
                        val linkedEmail = linkTask.result?.user?.email ?: auth.currentUser?.email ?: "Google"
                        onResult(
                            true,
                            "Đã nâng cấp tài khoản Khách sang $linkedEmail và giữ nguyên toàn bộ dữ liệu!",
                            true
                        )
                    } else if (linkTask.exception is FirebaseAuthUserCollisionException) {
                        // Gmail này đã có tài khoản VCN từ trước -> đăng nhập thẳng vào tài khoản đó
                        auth.signInWithCredential(credential)
                            .addOnCompleteListener { signInTask ->
                                if (signInTask.isSuccessful) {
                                    onResult(true, "Đăng nhập Google thành công!", false)
                                } else {
                                    onResult(
                                        false,
                                        signInTask.exception?.localizedMessage ?: "Đăng nhập Google thất bại.",
                                        false
                                    )
                                }
                            }
                    } else {
                        onResult(
                            false,
                            linkTask.exception?.localizedMessage ?: "Không thể liên kết tài khoản Google.",
                            false
                        )
                    }
                }
            return
        }

        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, "Đăng nhập Google thành công!", false)
                } else {
                    onResult(
                        false,
                        task.exception?.localizedMessage ?: "Đăng nhập Google thất bại.",
                        false
                    )
                }
            }
    }

    // 3. Quên mật khẩu
    fun resetPassword(
        email: String,
        onResult: (Boolean, String) -> Unit
    ) {
        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {
                    onResult(
                        true,
                        "Đã gửi email đặt lại mật khẩu thành công!"
                    )
                } else {
                    onResult(
                        false,
                        task.exception?.localizedMessage
                            ?: "Không thể gửi email."
                    )
                }
            }
    }

    // 4. Đăng xuất
    fun logout() {
        auth.signOut()
    }

    // Lấy thông tin UserProfile (OOP)
    fun getUserProfile(): com.example.mymoney.data.model.UserProfile? {
        val user = auth.currentUser ?: return null
        if (!isVerifiedRealUser(user)) {
            return com.example.mymoney.data.model.UserProfile(
                uid = user.uid,
                email = null,
                displayName = null,
                photoUrl = null
            )
        }
        return com.example.mymoney.data.model.UserProfile(
            uid = user.uid,
            email = user.email,
            displayName = user.displayName,
            photoUrl = user.photoUrl?.toString()
        )
    }

    // Kiểm tra đăng nhập (chỉ tính tài khoản thật đã xác minh email hoặc Google, không tính Khách ẩn danh)
    fun isLoggedIn(): Boolean {
        return isVerifiedRealUser(auth.currentUser)
    }

    // Đảm bảo luôn có UID (không tự ý xóa tài khoản khi khởi động để tránh mất dữ liệu Khách hoặc khi ngoại tuyến)
    fun ensureSessionUid(onReady: (String?) -> Unit) {
        val current = auth.currentUser
        if (current != null) {
            if (isGuestOrUnlinked(current) || isVerifiedRealUser(current)) {
                onReady(current.uid)
                return
            }
            // Tài khoản đang chờ xác minh email: chỉ reload để cập nhật trạng thái xác minh, không tự xóa
            current.reload().addOnCompleteListener { _ ->
                onReady(current.uid)
            }
            return
        }
        auth.signInAnonymously()
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onReady(task.result?.user?.uid ?: auth.currentUser?.uid)
                } else {
                    onReady(null)
                }
            }
    }

    // Cập nhật tên hiển thị
    fun updateDisplayName(newName: String, onResult: (Boolean, String) -> Unit) {
        val user = auth.currentUser
        if (user == null || user.isAnonymous) {
            onResult(false, "Vui lòng đăng nhập tài khoản để cập nhật hồ sơ.")
            return
        }
        val cleanName = newName.trim()
        if (cleanName.isBlank()) {
            onResult(false, "Tên hiển thị không được để trống.")
            return
        }
        val request = UserProfileChangeRequest.Builder()
            .setDisplayName(cleanName)
            .build()
        user.updateProfile(request)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(true, "Đã cập nhật tên hiển thị thành $cleanName")
                } else {
                    onResult(false, task.exception?.localizedMessage ?: "Không thể cập nhật hồ sơ.")
                }
            }
    }

    // Gửi email đổi mật khẩu cho tài khoản hiện tại
    fun sendPasswordResetForCurrentUser(onResult: (Boolean, String) -> Unit) {
        val email = auth.currentUser?.email
        if (email.isNullOrBlank()) {
            onResult(false, "Tài khoản hiện tại chưa có email.")
            return
        }
        resetPassword(email, onResult)
    }
}
