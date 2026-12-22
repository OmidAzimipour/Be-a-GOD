package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "AuthHelper"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

suspend fun attemptAutoSignIn(context: Context): Boolean {
    if (Firebase.auth.currentUser != null) return true
    val activity = context.findActivity() ?: return false
    val webClientId = context.getString(R.string.default_web_client_id)
    val credentialManager = CredentialManager.create(context)

    return try {
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        val response = credentialManager.getCredential(activity, request)
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
            Firebase.auth.signInWithCredential(firebaseCredential).await()
            true
        } else {
            false
        }
    } catch (e: NoCredentialException) {
        Log.d(TAG, "No authorized Google credential available for auto sign-in.")
        false
    } catch (e: GetCredentialCancellationException) {
        Log.w(TAG, "Auto sign-in cancelled.", e)
        false
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Auto sign-in skipped: ${e.message}")
        false
    }
}

suspend fun signInWithGoogle(context: Context): Result<String> {
    val activity = context.findActivity()
        ?: return Result.failure(IllegalStateException("عدم دسترسی به صفحه فعال برای ورود با گوگل."))
    val webClientId = context.getString(R.string.default_web_client_id)
    val credentialManager = CredentialManager.create(context)

    return try {
        val option = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        val response = credentialManager.getCredential(activity, request)
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
            val uid = authResult.user?.uid
                ?: return Result.failure(IllegalStateException("شناسه کاربری دریافت نشد."))
            Result.success(uid)
        } else {
            Result.failure(IllegalStateException("نوع اعتبارنامه گوگل پشتیبانی نمی‌شود."))
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w(TAG, "Google sign-in cancelled by user.", e)
        Result.failure(CancellationException("ورود با حساب گوگل لغو شد."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Google sign-in failed", e)
        Result.failure(Exception("ورود با گوگل ناموفق بود. لطفاً دوباره تلاش کنید.", e))
    }
}

suspend fun signOutUser(context: Context) {
    withContext(NonCancellable) {
        try {
            CredentialManager.create(context)
                .clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "Failed to clear credential state", e)
        }
        Firebase.auth.signOut()
    }
}

suspend fun deleteCurrentUserAccount(context: Context): Result<Unit> {
    return withContext(NonCancellable) {
        val user = Firebase.auth.currentUser
            ?: return@withContext Result.failure(IllegalStateException("کاربر وارد حساب نشده است."))
        try {
            user.delete().await()
            try {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state after account deletion", e)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
            Log.w(TAG, "Recent login required to delete account", e)
            Result.failure(
                Exception("برای حذف نهایی حساب گوگل، لطفاً یک‌بار خارج شوید، دوباره وارد شوید و سپس حذف حساب را بزنید.", e)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete Firebase Auth user", e)
            Result.failure(Exception("حذف حساب کاربری ناموفق بود. لطفاً اتصال اینترنت را بررسی کرده و دوباره تلاش کنید.", e))
        }
    }
}

