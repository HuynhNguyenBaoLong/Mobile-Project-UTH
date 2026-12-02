package com.example.mymoney.util

import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

sealed class GoogleSignInResult {
    data class Success(val idToken: String) : GoogleSignInResult()
    data object Cancelled : GoogleSignInResult()
    data class Error(val message: String) : GoogleSignInResult()
}

/**
 * Trợ lý đăng nhập nhanh Google bằng Android Credential Manager:
 * Chạm vào sẽ mở ngay bảng chọn tài khoản Gmail trên thiết bị và trả về Google ID Token cho Firebase Auth.
 */
object GoogleAuthHelper {

    fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    suspend fun requestGoogleIdToken(context: Context): GoogleSignInResult {
        val webClientId = resolveWebClientId(context)
            ?: return GoogleSignInResult.Error(
                "Google Sign-In chưa được bật trên Firebase Console (thiếu default_web_client_id trong google-services.json). Hãy bật Google trong Authentication và tải lại file google-services.json."
            )

        val activityContext = findActivityContext(context)
        val credentialManager = CredentialManager.create(activityContext)

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val result = credentialManager.getCredential(
                context = activityContext,
                request = request
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleSignInResult.Success(googleCredential.idToken)
            } else {
                GoogleSignInResult.Error("Không nhận được thông tin tài khoản Google hợp lệ.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.Error(
                "Không tìm thấy tài khoản Gmail trên thiết bị. Hãy đăng nhập tài khoản Google trong Cài đặt máy rồi thử lại."
            )
        } catch (_: GoogleIdTokenParsingException) {
            GoogleSignInResult.Error("Không thể đọc mã xác thực từ Google. Vui lòng thử lại.")
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Error(
                e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: "Không thể mở bảng chọn tài khoản Google. Hãy kiểm tra SHA-1 và Google Play Services."
            )
        } catch (e: Exception) {
            GoogleSignInResult.Error(e.localizedMessage ?: "Đăng nhập Google thất bại.")
        }
    }

    private fun findActivityContext(context: Context): Context {
        var current = context
        while (current is ContextWrapper) {
            if (current is android.app.Activity) return current
            current = current.baseContext
        }
        return context
    }
}
