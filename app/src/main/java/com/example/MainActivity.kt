package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.repository.CloudStoreRepository
import com.example.data.security.GoogleAuthHelper
import com.example.data.security.GoogleAuthHelper.authStateFlow
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PrivateAdminGateScreen
import com.example.ui.screens.admin.AdminShell
import com.example.ui.screens.customer.CustomerShell
import com.example.ui.theme.GhorerBazarTheme
import com.example.ui.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
  private var privateAdminRequested by mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    privateAdminRequested = isPrivateAdminIntent(intent)
    enableEdgeToEdge()
    setContent {
      GhorerBazarTheme {
        val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
          initialValue = Firebase.auth.currentUser
        )
        var authMessage by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(Unit) {
          GoogleAuthHelper.attemptSilentGoogleSignIn(this@MainActivity)
        }

        val user = currentUser
        val isAuthorizedOwner = GoogleAuthHelper.isAuthorizedOwner(user)

        LaunchedEffect(isAuthorizedOwner) {
          if (isAuthorizedOwner) {
            privateAdminRequested = false
          }
        }

        when {
          user == null -> {
            if (privateAdminRequested) {
              PrivateAdminGateScreen(
                isCustomerSignedIn = false,
                uiMessage = authMessage,
                onClearMessage = { authMessage = null },
                onShowMessage = { authMessage = it },
                onBackToCustomerApp = { privateAdminRequested = false },
              )
            } else {
              AuthScreen(
                uiMessage = authMessage,
                onClearMessage = { authMessage = null },
                onShowMessage = { authMessage = it },
              )
            }
          }
          isAuthorizedOwner -> {
            key(user.uid) {
              val storeViewModel: StoreViewModel =
                viewModel(
                  key = user.uid,
                  factory =
                    viewModelFactory {
                      initializer {
                        StoreViewModel(
                          application = application,
                          repo = CloudStoreRepository(application),
                          currentUser = user,
                        )
                      }
                    },
                )
              AdminShell(viewModel = storeViewModel)
            }
          }
          privateAdminRequested -> {
            PrivateAdminGateScreen(
              isCustomerSignedIn = true,
              uiMessage = authMessage,
              onClearMessage = { authMessage = null },
              onShowMessage = { authMessage = it },
              onBackToCustomerApp = { privateAdminRequested = false },
            )
          }
          else -> {
            key(user.uid) {
              val storeViewModel: StoreViewModel =
                viewModel(
                  key = user.uid,
                  factory =
                    viewModelFactory {
                      initializer {
                        StoreViewModel(
                          application = application,
                          repo = CloudStoreRepository(application),
                          currentUser = user,
                        )
                      }
                    },
                )
              CustomerShell(viewModel = storeViewModel)
            }
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    if (isPrivateAdminIntent(intent)) {
      privateAdminRequested = true
    }
  }

  private fun isPrivateAdminIntent(intent: Intent?): Boolean {
    val uri = intent?.data ?: return false
    return uri.scheme == "ghorerbazar" && uri.host == "private-admin"
  }
}
