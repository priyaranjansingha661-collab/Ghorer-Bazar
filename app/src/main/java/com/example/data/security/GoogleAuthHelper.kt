package com.example.data.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleAuthHelper {
  const val AUTHORIZED_OWNER_EMAIL = "priyaranjansingha661@gmail.com"

  fun isAuthorizedOwner(user: FirebaseUser?): Boolean {
    if (user == null) return false
    val cleanEmail = user.email?.trim()?.lowercase() ?: return false
    return user.isEmailVerified && cleanEmail == AUTHORIZED_OWNER_EMAIL
  }

  fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    trySend(currentUser)
    awaitClose { removeAuthStateListener(listener) }
  }

  private tailrec fun Context?.findActivity(): Activity? =
    when (this) {
      is Activity -> this
      is ContextWrapper -> baseContext.findActivity()
      else -> null
    }

  suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
    return try {
      val hostContext = activityContext.findActivity() ?: activityContext
      val serverClientId = hostContext.getString(R.string.default_web_client_id)
      val option = GetSignInWithGoogleOption.Builder(serverClientId).build()
      val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
      val result = CredentialManager.create(hostContext).getCredential(hostContext, request)
      val credential = result.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
        val user = authResult.user
          ?: return Result.failure(IllegalStateException("Google লগইন সম্পন্ন করা যায়নি"))
        Result.success(user)
      } else {
        Result.failure(IllegalStateException("অসমর্থিত Google অ্যাকাউন্ট ক্রেডেনশিয়াল"))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Log.w("GoogleAuth", "Google sign-in cancelled or certificate mismatch", e)
      Result.failure(IllegalStateException("Google লগইন বাতিল করা হয়েছে"))
    } catch (e: NoCredentialException) {
      Log.w("GoogleAuth", "No Google credentials found on device", e)
      Result.failure(
        IllegalStateException(
          "এই ডিভাইসে কোনো Google অ্যাকাউন্ট লগইন করা নেই বা Play Services কনফিগার নেই"
        )
      )
    } catch (e: GoogleIdTokenParsingException) {
      Log.e("GoogleAuth", "Google ID token parsing failed", e)
      Result.failure(IllegalStateException("Google অ্যাকাউন্ট যাচাই করা যায়নি"))
    } catch (e: GetCredentialException) {
      Log.e("GoogleAuth", "CredentialManager failed", e)
      Result.failure(IllegalStateException("Google সাইন-ইন ব্যর্থ হয়েছে: ${e.message ?: "আবার চেষ্টা করুন"}"))
    } catch (e: Exception) {
      Log.e("GoogleAuth", "Firebase Google signIn failed", e)
      Result.failure(IllegalStateException("লগইন ব্যর্থ হয়েছে: ${e.message ?: "আবার চেষ্টা করুন"}"))
    }
  }

  suspend fun attemptSilentGoogleSignIn(activityContext: Context): FirebaseUser? {
    if (Firebase.auth.currentUser != null) return Firebase.auth.currentUser
    return try {
      val hostContext = activityContext.findActivity() ?: return null
      val serverClientId = hostContext.getString(R.string.default_web_client_id)
      val googleIdOption =
        GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(true)
          .setServerClientId(serverClientId)
          .setAutoSelectEnabled(true)
          .build()
      val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
      val result = CredentialManager.create(hostContext).getCredential(hostContext, request)
      val credential = result.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        Firebase.auth.signInWithCredential(firebaseCred).await().user
      } else {
        null
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: NoCredentialException) {
      null
    } catch (_: GetCredentialCancellationException) {
      null
    } catch (_: Exception) {
      null
    }
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      runCatching {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      }
      Firebase.auth.signOut()
    }
  }
}
