package com.example.service.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.example.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

sealed class AuthUiState {
  object Unauthenticated : AuthUiState()
  object Loading : AuthUiState()
  data class Authenticated(
    val uid: String,
    val email: String?,
    val phoneNumber: String?,
    val displayName: String?,
    val isGoogleLinked: Boolean = false,
    val isPhoneLinked: Boolean = false
  ) : AuthUiState()
  data class OtpCodeSent(val verificationId: String, val phoneNumber: String) : AuthUiState()
  data class Error(val message: String) : AuthUiState()
}

class FirebaseAuthManager(private val context: Context) {

  private val auth: FirebaseAuth? by lazy {
    try {
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
      }
      FirebaseAuth.getInstance()
    } catch (e: Exception) {
      Log.e("FirebaseAuthManager", "Firebase Auth init failed: ${e.message}")
      null
    }
  }

  private val credentialManager: CredentialManager by lazy {
    CredentialManager.create(context)
  }

  private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Unauthenticated)
  val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

  init {
    checkCurrentAuth()
  }

  fun checkCurrentAuth() {
    val firebaseAuth = auth
    if (firebaseAuth == null) {
      _uiState.value = AuthUiState.Unauthenticated
      return
    }

    val user = firebaseAuth.currentUser
    if (user != null) {
      val providers = user.providerData.map { it.providerId }
      val hasGoogle = providers.contains(GoogleAuthProvider.PROVIDER_ID) || !user.email.isNullOrBlank()
      val hasPhone = providers.contains(PhoneAuthProvider.PROVIDER_ID) || !user.phoneNumber.isNullOrBlank()
      _uiState.value = AuthUiState.Authenticated(
        uid = user.uid,
        email = user.email,
        phoneNumber = user.phoneNumber,
        displayName = user.displayName ?: user.email?.substringBefore("@") ?: user.phoneNumber ?: "User",
        isGoogleLinked = hasGoogle,
        isPhoneLinked = hasPhone
      )
    } else {
      _uiState.value = AuthUiState.Unauthenticated
    }
  }

  fun getCurrentUserId(): String? {
    return auth?.currentUser?.uid
  }

  fun getCurrentUser(): FirebaseUser? {
    return auth?.currentUser
  }

  fun isUserAuthenticated(): Boolean {
    return auth?.currentUser != null
  }

  suspend fun signInWithGoogle(activity: Activity): Result<FirebaseUser> {
    val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase Auth not initialized"))
    _uiState.value = AuthUiState.Loading

    return try {
      // Default Web Client ID (from BuildConfig or standard OAuth)
      val serverClientId = BuildConfig.APPLICATION_ID // Or injected via google-services
      val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(serverClientId)
        .setAutoSelectEnabled(false)
        .build()

      val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

      val result = credentialManager.getCredential(request = request, context = activity)
      val credential = result.credential

      if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        val authResult = firebaseAuth.signInWithCredential(authCredential).await()
        val user = authResult.user ?: throw IllegalStateException("Google sign-in user was null")

        _uiState.value = AuthUiState.Authenticated(
          uid = user.uid,
          email = user.email,
          phoneNumber = user.phoneNumber,
          displayName = user.displayName ?: user.email?.substringBefore("@") ?: "User"
        )
        Result.success(user)
      } else {
        throw IllegalStateException("Unexpected credential type returned")
      }
    } catch (e: GetCredentialException) {
      Log.e("FirebaseAuthManager", "Credential Manager error: ${e.message}")
      _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Google Sign-In canceled or failed")
      Result.failure(e)
    } catch (e: Exception) {
      Log.e("FirebaseAuthManager", "Google sign-in exception: ${e.message}")
      _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Failed to authenticate with Google")
      Result.failure(e)
    }
  }

  fun sendPhoneOtp(
    phoneNumber: String,
    activity: Activity,
    onCodeSent: (verificationId: String) -> Unit,
    onError: (String) -> Unit
  ) {
    val firebaseAuth = auth
    if (firebaseAuth == null) {
      onError("Firebase Auth not available")
      return
    }

    _uiState.value = AuthUiState.Loading

    val options = PhoneAuthOptions.newBuilder(firebaseAuth)
      .setPhoneNumber(phoneNumber)
      .setTimeout(60L, TimeUnit.SECONDS)
      .setActivity(activity)
      .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
          // Auto-retrieval
          firebaseAuth.signInWithCredential(credential)
            .addOnSuccessListener { res ->
              val user = res.user
              if (user != null) {
                _uiState.value = AuthUiState.Authenticated(
                  uid = user.uid,
                  email = user.email,
                  phoneNumber = user.phoneNumber,
                  displayName = user.displayName ?: user.phoneNumber
                )
              }
            }
            .addOnFailureListener { err ->
              _uiState.value = AuthUiState.Error(err.localizedMessage ?: "Verification failed")
              onError(err.localizedMessage ?: "Verification failed")
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
          Log.e("FirebaseAuthManager", "Phone verification failed: ${e.message}")
          _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Phone verification failed")
          onError(e.localizedMessage ?: "Phone verification failed")
        }

        override fun onCodeSent(
          verificationId: String,
          token: PhoneAuthProvider.ForceResendingToken
        ) {
          _uiState.value = AuthUiState.OtpCodeSent(verificationId, phoneNumber)
          onCodeSent(verificationId)
        }
      })
      .build()

    PhoneAuthProvider.verifyPhoneNumber(options)
  }

  suspend fun verifyOtpCode(verificationId: String, code: String): Result<FirebaseUser> {
    val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase Auth not initialized"))
    _uiState.value = AuthUiState.Loading

    return try {
      val credential = PhoneAuthProvider.getCredential(verificationId, code)
      val authResult = firebaseAuth.signInWithCredential(credential).await()
      val user = authResult.user ?: throw IllegalStateException("User null after OTP verification")

      _uiState.value = AuthUiState.Authenticated(
        uid = user.uid,
        email = user.email,
        phoneNumber = user.phoneNumber,
        displayName = user.displayName ?: user.phoneNumber ?: "User"
      )
      Result.success(user)
    } catch (e: Exception) {
      Log.e("FirebaseAuthManager", "OTP verification failed: ${e.message}")
      _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Invalid OTP code entered")
      Result.failure(e)
    }
  }

  suspend fun linkWithGoogle(activity: Activity): Result<FirebaseUser> {
    val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase Auth not initialized"))
    val currentUser = firebaseAuth.currentUser ?: return Result.failure(IllegalStateException("No authenticated user to link"))
    _uiState.value = AuthUiState.Loading

    return try {
      val serverClientId = BuildConfig.APPLICATION_ID
      val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(serverClientId)
        .setAutoSelectEnabled(false)
        .build()

      val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

      val result = credentialManager.getCredential(request = request, context = activity)
      val credential = result.credential

      if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val authCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        val authResult = currentUser.linkWithCredential(authCredential).await()
        val user = authResult.user ?: currentUser

        checkCurrentAuth()
        Result.success(user)
      } else {
        throw IllegalStateException("Unexpected credential type returned")
      }
    } catch (e: Exception) {
      Log.e("FirebaseAuthManager", "Link with Google error: ${e.message}")
      checkCurrentAuth()
      Result.failure(e)
    }
  }

  suspend fun linkPhoneCredential(verificationId: String, code: String): Result<FirebaseUser> {
    val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase Auth not initialized"))
    val currentUser = firebaseAuth.currentUser ?: return Result.failure(IllegalStateException("No authenticated user to link"))
    _uiState.value = AuthUiState.Loading

    return try {
      val credential = PhoneAuthProvider.getCredential(verificationId, code)
      val authResult = currentUser.linkWithCredential(credential).await()
      val user = authResult.user ?: currentUser

      checkCurrentAuth()
      Result.success(user)
    } catch (e: Exception) {
      Log.e("FirebaseAuthManager", "Link Phone error: ${e.message}")
      checkCurrentAuth()
      Result.failure(e)
    }
  }

  fun signOut() {
    try {
      auth?.signOut()
    } catch (e: Exception) {
      Log.e("FirebaseAuthManager", "Sign out error: ${e.message}")
    }
    _uiState.value = AuthUiState.Unauthenticated
  }

  suspend fun deleteAccount(): Result<Unit> {
    val user = auth?.currentUser ?: return Result.failure(IllegalStateException("No authenticated user"))
    return try {
      user.delete().await()
      _uiState.value = AuthUiState.Unauthenticated
      Result.success(Unit)
    } catch (e: Exception) {
      Log.e("FirebaseAuthManager", "Account deletion error: ${e.message}")
      Result.failure(e)
    }
  }
}
