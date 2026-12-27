package com.example.data.cloud

import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleAuthResult {
    data class Success(val user: FirebaseUser) : GoogleAuthResult
    data object Cancelled : GoogleAuthResult
    data object NoSavedAccount : GoogleAuthResult
    data class Error(
        val message: String,
        val sha1Fingerprint: String? = null
    ) : GoogleAuthResult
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
    private const val INSTANT_DISMISS_THRESHOLD_MS = 850L

    private fun resolveWebClientId(context: Context): String? {
        return runCatching { context.getString(R.string.default_web_client_id) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    @Suppress("DEPRECATION")
    fun getAppSigningSha1(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = info.signingInfo ?: return null
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
            }
            val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrNull()
    }

    private fun isConfigOrPlayServicesCancellation(
        exception: GetCredentialCancellationException,
        elapsedMs: Long
    ): Boolean {
        val raw = "${exception.errorMessage ?: ""} ${exception.message ?: ""}".lowercase()
        val hasConfigSignal = listOf(
            "28444",
            "28436",
            "developer console",
            "not set up",
            "whitelisted",
            "temporarily blocked",
            "cannot find",
            "signature",
            "12500",
            "reauth"
        ).any { raw.contains(it) }
        return hasConfigSignal || elapsedMs < INSTANT_DISMISS_THRESHOLD_MS
    }

    suspend fun attemptAutoSignIn(context: Context): GoogleAuthResult {
        val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (existing != null) return GoogleAuthResult.Success(existing)

        // Recover any pending browser OAuth sign-in result if Android recreated the Activity
        val pendingTask = runCatching { Firebase.auth.pendingAuthResult }.getOrNull()
        if (pendingTask != null) {
            val pendingUser = runCatching { pendingTask.await().user }.getOrNull()
            if (pendingUser != null) return GoogleAuthResult.Success(pendingUser)
        }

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
            Log.w(TAG, "Auto sign-in cancelled or dismissed: ${e.message}", e)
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
            ?: return signInWithGoogleBrowser(activity)

        val credentialManager = CredentialManager.create(activity)
        val startMs = SystemClock.elapsedRealtime()

        // Step 1: Official Jetpack Credential Manager interactive button flow (single option per request)
        val primaryResult: GoogleAuthResult? = try {
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            signInWithGoogleCredential(result.credential)
        } catch (e: GetCredentialCancellationException) {
            val elapsedMs = SystemClock.elapsedRealtime() - startMs
            Log.w(TAG, "Google Sign-In cancelled or dismissed (${elapsedMs}ms): ${e.errorMessage ?: e.message}", e)
            if (isConfigOrPlayServicesCancellation(e, elapsedMs)) {
                null // Trigger automatic fallbacks below (SHA-1 / OEM Play Services issue)
            } else {
                GoogleAuthResult.Cancelled
            }
        } catch (e: NoCredentialException) {
            Log.w(TAG, "GetSignInWithGoogleOption returned NoCredentialException; trying fallbacks", e)
            null
        } catch (e: GetCredentialException) {
            Log.w(TAG, "GetSignInWithGoogleOption failed (${e.type}): ${e.errorMessage ?: e.message}; trying fallbacks", e)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Primary Google Sign-In threw exception; trying fallbacks", e)
            null
        }

        if (primaryResult != null) return primaryResult

        // Step 2: Separate single-option GetGoogleIdOption(filterByAuthorizedAccounts = false)
        val secondaryStartMs = SystemClock.elapsedRealtime()
        val secondaryResult: GoogleAuthResult? = try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .setServerClientId(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            signInWithGoogleCredential(result.credential)
        } catch (e: GetCredentialCancellationException) {
            val elapsedMs = SystemClock.elapsedRealtime() - secondaryStartMs
            Log.w(TAG, "Secondary GoogleIdOption cancelled or dismissed (${elapsedMs}ms): ${e.errorMessage ?: e.message}", e)
            if (isConfigOrPlayServicesCancellation(e, elapsedMs)) {
                null // Fall through to browser OAuth fallback
            } else {
                GoogleAuthResult.Cancelled
            }
        } catch (e: NoCredentialException) {
            Log.w(TAG, "Secondary GoogleIdOption returned NoCredentialException; falling back to browser OAuth", e)
            null
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Secondary GoogleIdOption failed: ${e.errorMessage ?: e.message}; falling back to browser OAuth", e)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Secondary GoogleIdOption threw exception; falling back to browser OAuth", e)
            null
        }

        if (secondaryResult != null) return secondaryResult

        // Step 3: Browser-based Firebase Google OAuth fallback (works even on Release/GitHub APKs or SHA-1 mismatch)
        return signInWithGoogleBrowser(activity)
    }

    suspend fun signInWithGoogleBrowser(context: Context): GoogleAuthResult {
        val activity = context.findActivity()
            ?: return GoogleAuthResult.Error("تعذر الوصول إلى واجهة النشاط لفتح نافذة تسجيل الدخول")

        return try {
            val provider = OAuthProvider.newBuilder("google.com")
                .addCustomParameter("prompt", "select_account")
                .build()

            val authResult = Firebase.auth
                .startActivityForSignInWithProvider(activity, provider)
                .await()
            val user = authResult.user
            if (user != null) {
                GoogleAuthResult.Success(user)
            } else {
                GoogleAuthResult.Error(
                    message = "تعذر تفعيل جلسة حساب Google في السحابة. يرجى المحاولة مرة أخرى.",
                    sha1Fingerprint = getAppSigningSha1(activity)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val rawMsg = e.localizedMessage.orEmpty()
            Log.e(TAG, "Browser Google OAuth sign-in failed: $rawMsg", e)
            if (rawMsg.contains("canceled", ignoreCase = true) ||
                rawMsg.contains("cancelled", ignoreCase = true)
            ) {
                GoogleAuthResult.Cancelled
            } else {
                val sha1 = getAppSigningSha1(activity)
                GoogleAuthResult.Error(
                    message = "تعذر إتمام المزامنة السحابية عبر Google (${rawMsg.ifBlank { "تحقق من الاتصال بالإنترنت أو إعدادات Firebase" }})",
                    sha1Fingerprint = sha1
                )
            }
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
                    GoogleAuthResult.Error("تعذر تفعيل جلسة المستخدم في السحابة")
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
