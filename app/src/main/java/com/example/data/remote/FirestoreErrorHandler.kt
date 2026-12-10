package com.example.data.remote

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
  CREATE,
  UPDATE,
  DELETE,
  GET,
  LIST,
  WRITE,
}

object FirestoreErrorHandler {
  fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String,
    auth: FirebaseAuth = FirebaseAuth.getInstance(),
  ): Exception {
    val currentUser = auth.currentUser
    val providerArray = JSONArray()
    currentUser?.providerData?.forEach { info ->
      providerArray.put(
        JSONObject().apply {
          put("providerId", info.providerId)
          put("displayName", info.displayName)
          put("email", info.email)
          put("photoUrl", info.photoUrl?.toString())
        }
      )
    }

    val payload =
      JSONObject().apply {
        put("error", error.message ?: error.javaClass.simpleName)
        put("operationType", operationType.name.lowercase())
        put("path", path)
        put(
          "authInfo",
          JSONObject().apply {
            put("userId", currentUser?.uid)
            put("email", currentUser?.email)
            put("emailVerified", currentUser?.isEmailVerified ?: false)
            put("isAnonymous", currentUser?.isAnonymous ?: false)
            put("tenantId", currentUser?.tenantId)
            put("providerInfo", providerArray)
          },
        )
      }

    Log.e("FirestoreError", "Firestore Error: $payload")

    if (error is FirebaseFirestoreException) {
      val messageBn =
        when (error.code) {
          FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "অনুমতি নেই: অনুমোদিত অ্যাকাউন্ট দিয়ে চেষ্টা করুন"
          FirebaseFirestoreException.Code.UNAVAILABLE ->
            "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। অনুগ্রহ করে পরে আবার চেষ্টা করুন"
          FirebaseFirestoreException.Code.ABORTED ->
            "একই সময়ে পরিবর্তনের কারণে ব্যর্থ হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন"
          else -> error.message ?: "সার্ভারের সাথে সংযোগে সমস্যা হয়েছে"
        }
      return IllegalStateException(messageBn, error)
    }
    return if (error is Exception) error else IllegalStateException(error.message, error)
  }
}
