package com.example.data.security

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "ghorer_bazar_session")

enum class UserRole {
  NONE,
  ADMIN,
  CUSTOMER,
}

data class SessionState(
  val role: UserRole = UserRole.NONE,
  val userId: String = "",
)

class SessionPreferences(private val context: Context) {
  private val keyRole = stringPreferencesKey("session_role")
  private val keyUserId = stringPreferencesKey("session_user_id")

  val sessionFlow: Flow<SessionState> =
    context.sessionDataStore.data.map { prefs ->
      val roleStr = prefs[keyRole] ?: UserRole.NONE.name
      val role = runCatching { UserRole.valueOf(roleStr) }.getOrDefault(UserRole.NONE)
      val userId = prefs[keyUserId] ?: ""
      if (userId.isBlank()) SessionState(UserRole.NONE, "") else SessionState(role, userId)
    }

  suspend fun saveSession(role: UserRole, userId: String) {
    context.sessionDataStore.edit { prefs ->
      prefs[keyRole] = role.name
      prefs[keyUserId] = userId
    }
  }

  suspend fun clearSession() {
    context.sessionDataStore.edit { prefs ->
      prefs[keyRole] = UserRole.NONE.name
      prefs[keyUserId] = ""
    }
  }
}
