package com.travelpilot.app.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.travelpilot.app.R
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

object GoogleAuthHelper {
    private const val TAG = "GoogleAuthHelper"

    tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun resolveWebClientId(context: Context): String {
        val id = context.getString(R.string.default_web_client_id).trim()
        require(id.isNotBlank()) { "Google 로그인 Web Client ID 설정이 비어 있습니다." }
        return id
    }

    suspend fun attemptAutoSignIn(
        activity: Activity,
        onSuccess: (FirebaseUser) -> Unit,
        onNoSavedCredential: () -> Unit,
        onError: (String) -> Unit
    ) {
        val credentialManager = CredentialManager.create(activity)
        val request = try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(resolveWebClientId(activity))
                .setAutoSelectEnabled(true)
                .build()
            GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Google 로그인 구성을 초기화하지 못했습니다.")
            return
        }

        try {
            val result = credentialManager.getCredential(context = activity, request = request)
            val user = exchangeGoogleCredentialForFirebaseUser(result.credential)
            if (user != null) {
                onSuccess(user)
            } else {
                onNoSavedCredential()
            }
        } catch (e: NoCredentialException) {
            Log.d(TAG, "No previously authorized Google credential found: ${e.message}")
            onNoSavedCredential()
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Auto sign-in cancelled by user: ${e.message}")
            onNoSavedCredential()
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Auto sign-in failed (${e.type}): ${e.errorMessage}")
            onNoSavedCredential()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during auto sign-in", e)
            onNoSavedCredential()
        }
    }

    suspend fun signInWithGoogleButton(
        activity: Activity,
        onLoading: (Boolean) -> Unit,
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit
    ) {
        onLoading(true)
        val credentialManager = CredentialManager.create(activity)
        val request = try {
            val signInWithGoogleOption = GetSignInWithGoogleOption
                .Builder(serverClientId = resolveWebClientId(activity))
                .build()
            GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()
        } catch (e: Exception) {
            onLoading(false)
            onError(e.localizedMessage ?: "Google 로그인 구성을 불러오지 못했습니다.")
            return
        }

        try {
            val result = credentialManager.getCredential(context = activity, request = request)
            val user = exchangeGoogleCredentialForFirebaseUser(result.credential)
            onLoading(false)
            if (user != null) {
                onSuccess(user)
            } else {
                onError("Google 인증 정보를 확인할 수 없습니다. 다시 시도해 주세요.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "User cancelled Google sign-in: ${e.message}")
            onLoading(false)
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available on device: ${e.message}")
            onLoading(false)
            onError("기기에 등록된 Google 계정이 없습니다. 설정에서 Google 계정을 추가한 뒤 다시 시도해 주세요.")
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager sign-in error (${e.type}): ${e.errorMessage}", e)
            onLoading(false)
            onError(e.errorMessage?.toString() ?: "Google 로그인 중 오류가 발생했습니다.")
        } catch (e: CancellationException) {
            onLoading(false)
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during Google sign-in", e)
            onLoading(false)
            onError(e.localizedMessage ?: "Google 로그인에 실패했습니다. 잠시 후 다시 시도해 주세요.")
        }
    }

    private suspend fun exchangeGoogleCredentialForFirebaseUser(credential: Credential): FirebaseUser? {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = try {
                GoogleIdTokenCredential.createFrom(credential.data)
            } catch (e: GoogleIdTokenParsingException) {
                Log.e(TAG, "Invalid Google ID token response", e)
                throw IllegalStateException("잘못된 Google ID 토큰 형식입니다.", e)
            }
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
            return authResult.user
        }
        Log.w(TAG, "Unsupported credential type returned: ${credential.type}")
        return null
    }

    suspend fun signOutWithCredentialClear(context: Context) {
        withContext(NonCancellable) {
            val credentialManager = CredentialManager.create(context)
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: ClearCredentialException) {
                Log.w(TAG, "Couldn't clear Credential Manager state: ${e.localizedMessage}")
            }
            Firebase.auth.signOut()
        }
    }
}
