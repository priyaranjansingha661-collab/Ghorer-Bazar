package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.security.GoogleAuthHelper
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.GreenSecondary
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerText
import kotlinx.coroutines.launch

/**
 * Public Google Sign-In screen.
 * Shows ZERO admin buttons, hints, or admin links.
 */
@Composable
fun AuthScreen(
  uiMessage: String?,
  onClearMessage: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isSigningIn by remember { mutableStateOf(false) }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(uiMessage) {
    if (!uiMessage.isNullOrBlank()) {
      snackbarHostState.showSnackbar(uiMessage)
      onClearMessage()
    }
  }

  Scaffold(
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding()),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 560.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
              .background(
                Brush.verticalGradient(colors = listOf(Color(0xFF064E31), GreenPrimary, GreenSecondary))
              )
              .statusBarsPadding()
              .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(64.dp)) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Storefront,
                  contentDescription = "ঘরের বাজার",
                  tint = GreenPrimary,
                  modifier = Modifier.size(34.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "ঘরের বাজার | Ghorer Bazar",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "তাজা শাকসবজি, ফল ও নিত্যপ্রয়োজনীয় বাজার সরাসরি ঘরে",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.92f),
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Image(
              painter = painterResource(id = R.drawable.img_hero_grocery),
              contentDescription = "তাজা শাকসবজি ও গ্রোসারি",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.fillMaxWidth()
                  .height(130.dp)
                  .clip(RoundedCornerShape(16.dp)),
            )
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(22.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Text(
                text = "স্বাগতম! বাজার শুরু করুন",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "সর্বশেষ পণ্যের দাম, স্টক ও আপনার অর্ডার দেখতে নিরাপদ Google অ্যাকাউন্ট দিয়ে লগইন করুন।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AuthHighlightRow(
                  icon = Icons.Rounded.CloudDone,
                  text = "লাইভ পণ্য তালিকা, অফার ও রিয়েল-টাইম আপডেট",
                )
                AuthHighlightRow(
                  icon = Icons.Rounded.LocalShipping,
                  text = "সহজ অর্ডার ট্র্যাকিং ও ঘরে ডেলিভারি",
                )
                AuthHighlightRow(
                  icon = Icons.Rounded.VerifiedUser,
                  text = "এক ক্লিকে নিরাপদ Google লগইন (কোনো OTP ঝামেলা নেই)",
                )
              }

              Spacer(modifier = Modifier.height(4.dp))

              Button(
                onClick = {
                  if (!isSigningIn) {
                    isSigningIn = true
                    scope.launch {
                      GoogleAuthHelper.signInWithGoogle(context)
                        .onFailure { err ->
                          onShowMessage(err.message ?: "Google লগইন সম্পন্ন করা যায়নি")
                        }
                      isSigningIn = false
                    }
                  }
                },
                enabled = !isSigningIn,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("google_sign_in_button"),
              ) {
                if (isSigningIn) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                  )
                } else {
                  Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(20.dp))
                  Spacer(modifier = Modifier.width(10.dp))
                  Text(
                    text = "Google অ্যাকাউন্ট দিয়ে লগইন করুন",
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(24.dp))
        }
      }
    }
  }
}

@Composable
private fun AuthHighlightRow(icon: ImageVector, text: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier.size(32.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = GreenPrimary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
      fontWeight = FontWeight.Medium,
    )
  }
}

/**
 * Private Admin Access Gate (reachable only via ghorerbazar://private-admin).
 * Strictly enforces real verified Google Sign-In for priyaranjansingha661@gmail.com.
 */
@Composable
fun PrivateAdminGateScreen(
  isCustomerSignedIn: Boolean,
  uiMessage: String?,
  onClearMessage: () -> Unit,
  onShowMessage: (String) -> Unit,
  onBackToCustomerApp: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isBusy by remember { mutableStateOf(false) }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(uiMessage) {
    if (!uiMessage.isNullOrBlank()) {
      snackbarHostState.showSnackbar(uiMessage)
      onClearMessage()
    }
  }

  Scaffold(
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp),
      contentAlignment = Alignment.Center,
    ) {
      if (isCustomerSignedIn) {
        Card(
          modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Surface(shape = CircleShape, color = StatusDangerBg, modifier = Modifier.size(64.dp)) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Block,
                  contentDescription = "অনুমতি নেই",
                  tint = StatusDangerText,
                  modifier = Modifier.size(34.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = "অ্যাক্সেস অনুমোদিত নয়",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = StatusDangerText,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text =
                "শুধুমাত্র অনুমোদিত দোকান মালিক এই প্রাইভেট অ্যাডমিন রুটে প্রবেশ করতে পারবেন। ক্রেতা অ্যাকাউন্ট থেকে অ্যাডমিন প্যানেলে প্রবেশ করা যাবে না।",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
              onClick = onBackToCustomerApp,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("access_denied_back_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("দোকানে ফিরে যান", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = {
                scope.launch { GoogleAuthHelper.signOut(context) }
              },
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDangerText),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("লগআউট করুন")
            }
          }
        }
      } else {
        Column(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackToCustomerApp) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "ফিরে যান")
            }
            Text(
              text = "ঘরের বাজার | Ghorer Bazar",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(22.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(42.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.AdminPanelSettings,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = "প্রাইভেট দোকান মালিক যাচাই",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "শুধুমাত্র অনুমোদিত মালিকের Google অ্যাকাউন্ট অনুমোদিত",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Button(
                onClick = {
                  if (!isBusy) {
                    isBusy = true
                    scope.launch {
                      val res = GoogleAuthHelper.signInWithGoogle(context)
                      res.onSuccess { user ->
                        if (!GoogleAuthHelper.isAuthorizedOwner(user)) {
                          GoogleAuthHelper.signOut(context)
                          onShowMessage("অ্যাক্সেস অনুমোদিত নয়: শুধুমাত্র অনুমোদিত দোকান মালিক অনুমোদিত")
                        }
                      }.onFailure { err ->
                        onShowMessage(err.message ?: "মালিক যাচাই ব্যর্থ হয়েছে")
                      }
                      isBusy = false
                    }
                  }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_google_button"),
              ) {
                if (isBusy) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                  )
                } else {
                  Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Google দিয়ে মালিক লগইন করুন", fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }
    }
  }
}
