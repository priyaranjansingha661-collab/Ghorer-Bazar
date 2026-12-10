package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.security.UserRole
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PrivateAdminGateScreen
import com.example.ui.screens.admin.AdminShell
import com.example.ui.screens.customer.CustomerShell
import com.example.ui.theme.GhorerBazarTheme
import com.example.ui.viewmodel.StoreViewModel

class MainActivity : ComponentActivity() {
  private var privateAdminRequested by mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    privateAdminRequested = isPrivateAdminIntent(intent)
    enableEdgeToEdge()
    setContent {
      GhorerBazarTheme {
        val viewModel: StoreViewModel = viewModel()
        val session by viewModel.session.collectAsStateWithLifecycle()
        val hasAdminAccount by viewModel.hasAdminAccount.collectAsStateWithLifecycle()
        val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
        val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()

        val isAuthorizedAdmin =
          session.role == UserRole.ADMIN &&
            session.userId.equals(
              com.example.data.repository.StoreRepository.AUTHORIZED_OWNER_EMAIL,
              ignoreCase = true,
            )

        // Ensure logging in as Admin clears any pending private route flag
        LaunchedEffect(isAuthorizedAdmin) {
          if (isAuthorizedAdmin) {
            privateAdminRequested = false
          }
        }

        when {
          isAuthorizedAdmin -> AdminShell(viewModel = viewModel)
          privateAdminRequested ->
            PrivateAdminGateScreen(
              isCustomerSignedIn = session.role == UserRole.CUSTOMER,
              hasAdminAccount = hasAdminAccount,
              isBusy = isBusy,
              uiMessage = uiMessage,
              onClearMessage = { viewModel.clearMessage() },
              onSetupOwnerAdmin = { name, email, pass ->
                viewModel.setupOwnerAdmin(name, email, pass) {
                  privateAdminRequested = false
                }
              },
              onLoginAdmin = { email, pass ->
                viewModel.loginAdmin(email, pass) {
                  privateAdminRequested = false
                }
              },
              onLoginAdminWithGoogle = { name, email ->
                viewModel.loginAdminWithGoogle(name, email) {
                  privateAdminRequested = false
                }
              },
              onBackToCustomerApp = { privateAdminRequested = false },
            )
          session.role == UserRole.CUSTOMER -> CustomerShell(viewModel = viewModel)
          else ->
            AuthScreen(
              isBusy = isBusy,
              uiMessage = uiMessage,
              onClearMessage = { viewModel.clearMessage() },
              onShowMessage = { viewModel.postMessage(it) },
              onLoginCustomerPhone = { name, phone ->
                viewModel.loginCustomerWithPhone(name, phone)
              },
              onLoginCustomerGoogle = { name, email ->
                viewModel.loginCustomerWithGoogle(name, email)
              },
            )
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
