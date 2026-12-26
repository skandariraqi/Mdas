package com.example.data.cloud

import android.annotation.SuppressLint
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleAuthResult {
    data class Success(val user: FirebaseUser) : GoogleAuthResult
    data object Cancelled : GoogleAuthResult
    data object NoSavedAccount : GoogleAuthResult
    data class Error(val message: String) : GoogleAuthResult
}

fun Context?.findActivity(): ComponentActivity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return null
}

object GoogleAuthManager {

    private const val TAG = "Auth"

    @SuppressLint("DiscouragedApi")
    private fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    suspend fun attemptAutoSignIn(context: Context): GoogleAuthResult {
        val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (existing != null) return GoogleAuthResult.Success(existing)

        val activity = context.findActivity() ?: return GoogleAuthResult.NoSavedAccount
        val serverClientId = resolveWebClientId(activity) ?: return GoogleAuthResult.NoSavedAccount
        val credentialManager = CredentialManager.create(activity)

        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .setServerClientId(serverClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            signInWithGoogleCredential(result.credential)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Auto sign-in cancelled by user", e)
            GoogleAuthResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.i(TAG, "No authorized Google account found for silent sign-in")
            GoogleAuthResult.NoSavedAccount
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Silent auto sign-in unavailable: ${e.message}")
            GoogleAuthResult.NoSavedAccount
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Silent auto sign-in failed", e)
            GoogleAuthResult.NoSavedAccount
        }
    }

    suspend fun signInWithGoogle(context: Context): GoogleAuthResult {
        val activity = context.findActivity()
            ?: return GoogleAuthResult.Error("تعذر الوصول إلى واجهة النشاط لإتمام تسجيل الدخول")

        val serverClientId = resolveWebClientId(activity)
            ?: return GoogleAuthResult.Error(
                "ملف إعدادات Firebase السحابي (google-services.json) غير مرفق في هذه النسخة. يمكنك تسجيل الدخول عبر البريد أو الهاتف أو كضيف، أو إضافة سر GOOGLE_SERVICES_JSON في GitHub."
            )
        val credentialManager = CredentialManager.create(activity)

        return try {
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            signInWithGoogleCredential(result.credential)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "User cancelled Google Sign-In", e)
            GoogleAuthResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google accounts available on device", e)
            GoogleAuthResult.Error("لم يتم العثور على حساب Google على هذا الجهاز. يرجى إضافة حساب Google في إعدادات الجهاز ثم المحاولة مجدداً.")
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager sign-in failed", e)
            GoogleAuthResult.Error("تعذر إتمام تسجيل الدخول عبر Google (${e.localizedMessage ?: "خطأ غير متوقع"})")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during Google Sign-In", e)
            GoogleAuthResult.Error("حدث خطأ أثناء تسجيل الدخول: ${e.localizedMessage ?: "يرجى المحاولة مجدداً"}")
        }
    }

    private suspend fun signInWithGoogleCredential(
        credential: androidx.credentials.Credential
    ): GoogleAuthResult {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return try {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                if (user != null) {
                    GoogleAuthResult.Success(user)
                } else {
                    GoogleAuthResult.Error("تعذر تفعيل جلسة المستخدم في Firebase")
                }
            } catch (e: GoogleIdTokenParsingException) {
                Log.e(TAG, "Invalid Google ID token", e)
                GoogleAuthResult.Error("تعذر قراءة رمز هوية Google بشكل صحيح")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase signInWithCredential failed", e)
                GoogleAuthResult.Error("فشل ربط حساب Google مع قاعدة البيانات السحابية")
            }
        }
        return GoogleAuthResult.Error("نوع بيانات الاعتماد غير مدعوم لتسجيل الدخول")
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            runCatching { Firebase.auth.signOut() }
                .onFailure { Log.w(TAG, "Firebase signOut warning", it) }

            runCatching {
                val credentialManager = CredentialManager.create(context.applicationContext)
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            }.onFailure {
                Log.w(TAG, "CredentialManager clearCredentialState warning", it)
            }
        }
    }
}
