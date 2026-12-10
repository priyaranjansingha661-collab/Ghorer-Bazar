package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.GreenSecondary
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerText
import kotlin.random.Random

/**
 * Public Customer-only Login Screen.
 * Contains ZERO admin login buttons, tabs, links, or admin registration options.
 */
@Composable
fun AuthScreen(
  isBusy: Boolean,
  uiMessage: String?,
  onClearMessage: () -> Unit,
  onShowMessage: (String) -> Unit,
  onLoginCustomerPhone: (name: String, phone: String) -> Unit,
  onLoginCustomerGoogle: (name: String, email: String) -> Unit,
) {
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
                  .height(124.dp)
                  .clip(RoundedCornerShape(16.dp)),
            )
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          CustomerAuthCard(
            isBusy = isBusy,
            onShowMessage = onShowMessage,
            onLoginCustomerPhone = onLoginCustomerPhone,
            onLoginCustomerGoogle = onLoginCustomerGoogle,
          )
          Spacer(modifier = Modifier.height(24.dp))
        }
      }
    }
  }
}

@Composable
private fun CustomerAuthCard(
  isBusy: Boolean,
  onShowMessage: (String) -> Unit,
  onLoginCustomerPhone: (name: String, phone: String) -> Unit,
  onLoginCustomerGoogle: (name: String, email: String) -> Unit,
) {
  val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
  val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

  var name by rememberSaveable { mutableStateOf("") }
  var phone by rememberSaveable { mutableStateOf("") }
  var phoneError by rememberSaveable { mutableStateOf<String?>(null) }
  var generatedOtp by rememberSaveable { mutableStateOf<String?>(null) }
  var enteredOtp by rememberSaveable { mutableStateOf("") }
  var otpError by rememberSaveable { mutableStateOf<String?>(null) }
  var showOtpDialog by rememberSaveable { mutableStateOf(false) }
  var showGoogleDialog by rememberSaveable { mutableStateOf(false) }

  fun triggerOtpGeneration() {
    val cleanDigits = phone.filter { it.isDigit() }
    if (cleanDigits.length < 10) {
      phoneError = "কমপক্ষে ১০ সংখ্যার সঠিক মোবাইল নম্বর দিন"
      return
    }
    focusManager.clearFocus()
    keyboardController?.hide()
    val code = Random.nextInt(100000, 999999).toString()
    generatedOtp = code
    enteredOtp = ""
    otpError = null
    phoneError = null
    showOtpDialog = true
    onShowMessage("আপনার যাচাইকরণ OTP: $code")
  }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
      Text(
        text = "মোবাইল ও OTP দিয়ে লগইন",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "আপনার মোবাইল নম্বর দিয়ে ঝটপট বাজার শুরু করুন",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("আপনার নাম (ঐচ্ছিক)") },
        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("customer_name_input"),
      )
      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = phone,
        onValueChange = { input ->
          phone = input.filter { it.isDigit() }.take(13)
          phoneError = null
          otpError = null
        },
        label = { Text("মোবাইল নম্বর") },
        placeholder = { Text("১০ বা ১১ সংখ্যার মোবাইল নম্বর") },
        leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        isError = phoneError != null,
        supportingText = phoneError?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("customer_phone_input"),
      )

      AnimatedVisibility(visible = generatedOtp != null) {
        Column {
          Spacer(modifier = Modifier.height(12.dp))
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.Sms,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "আপনার OTP কোড: ${generatedOtp.orEmpty()}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Text(
                text = "SMS সার্ভার ছাড়া ইন-অ্যাপ যাচাই সক্রিয় — এই ৬ সংখ্যার কোডটি নিচে লিখুন অথবা অটো-ফিল চাপুন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              TextButton(
                onClick = {
                  enteredOtp = generatedOtp.orEmpty()
                  otpError = null
                },
                modifier = Modifier.align(Alignment.End),
              ) {
                Text("OTP অটো-ফিল করুন", fontWeight = FontWeight.Bold)
              }
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = enteredOtp,
            onValueChange = {
              enteredOtp = it.filter { ch -> ch.isDigit() }.take(6)
              otpError = null
            },
            label = { Text("৬ সংখ্যার OTP কোড লিখুন") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            isError = otpError != null,
            supportingText = otpError?.let { { Text(it) } },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("customer_otp_input"),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (generatedOtp == null) {
        Button(
          onClick = { triggerOtpGeneration() },
          enabled = !isBusy,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("send_otp_button"),
        ) {
          Text("OTP পাঠান", fontWeight = FontWeight.SemiBold)
        }
      } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = { triggerOtpGeneration() },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(50.dp),
          ) {
            Text("পুনরায়")
          }
          Button(
            onClick = {
              if (enteredOtp == generatedOtp) {
                onLoginCustomerPhone(name, phone)
              } else {
                otpError = "সঠিক ৬ সংখ্যার OTP কোড দিন"
              }
            },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(50.dp).testTag("verify_otp_button"),
          ) {
            if (isBusy) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
              Text("যাচাই ও লগইন করুন", fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
          text = "  অথবা  ",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
      }
      Spacer(modifier = Modifier.height(16.dp))

      OutlinedButton(
        onClick = { showGoogleDialog = true },
        enabled = !isBusy,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("google_customer_button"),
      ) {
        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Google অ্যাকাউন্ট দিয়ে লগইন", fontWeight = FontWeight.SemiBold)
      }
    }
  }

  if (showOtpDialog && generatedOtp != null) {
    AlertDialog(
      onDismissRequest = { showOtpDialog = false },
      icon = {
        Icon(
          imageVector = Icons.Rounded.Sms,
          contentDescription = null,
          tint = GreenPrimary,
          modifier = Modifier.size(34.dp),
        )
      },
      title = {
        Text(
          text = "OTP: ${generatedOtp.orEmpty()}",
          fontWeight = FontWeight.Bold,
          color = GreenPrimary,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "SMS গেটওয়ে অফলাইন থাকায় আপনার যাচাইকরণ OTP সরাসরি এখানে দেখানো হয়েছে।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = enteredOtp,
            onValueChange = {
              enteredOtp = it.filter { ch -> ch.isDigit() }.take(6)
              otpError = null
            },
            label = { Text("উপরের ৬ সংখ্যার OTP লিখুন") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = otpError != null,
            supportingText = otpError?.let { { Text(it) } },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val code = generatedOtp.orEmpty()
            enteredOtp = code
            showOtpDialog = false
            onLoginCustomerPhone(name, phone)
          }
        ) {
          Text("OTP বসিয়ে লগইন করুন", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            if (enteredOtp == generatedOtp) {
              showOtpDialog = false
              onLoginCustomerPhone(name, phone)
            } else {
              showOtpDialog = false
            }
          }
        ) {
          Text("বন্ধ করুন")
        }
      },
    )
  }

  if (showGoogleDialog) {
    var googleName by rememberSaveable { mutableStateOf("") }
    var googleEmail by rememberSaveable { mutableStateOf("") }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showGoogleDialog = false },
      title = { Text("Google অ্যাকাউন্ট লগইন", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "শুরু করতে আপনার নাম ও Gmail ঠিকানা দিন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = googleName,
            onValueChange = { googleName = it },
            label = { Text("পূর্ণ নাম") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = googleEmail,
            onValueChange = {
              googleEmail = it
              emailError = null
            },
            label = { Text("Google ইমেইল (Gmail)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = emailError != null,
            supportingText = emailError?.let { { Text(it) } },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (!googleEmail.contains("@") || !googleEmail.contains(".")) {
              emailError = "সঠিক ইমেইল দিন"
            } else {
              showGoogleDialog = false
              onLoginCustomerGoogle(googleName, googleEmail)
            }
          }
        ) {
          Text("লগইন করুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { showGoogleDialog = false }) { Text("বাতিল") }
      },
    )
  }
}

/**
 * Private Admin Access Gate (only reachable via unlinked private route ghorerbazar://private-admin).
 * Strictly denies access if a customer is signed in.
 */
@Composable
fun PrivateAdminGateScreen(
  isCustomerSignedIn: Boolean,
  hasAdminAccount: Boolean,
  isBusy: Boolean,
  uiMessage: String?,
  onClearMessage: () -> Unit,
  onSetupOwnerAdmin: (name: String, email: String, password: String) -> Unit,
  onLoginAdmin: (email: String, password: String) -> Unit,
  onLoginAdminWithGoogle: (name: String, email: String) -> Unit,
  onBackToCustomerApp: () -> Unit,
) {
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
              text = "শুধুমাত্র অনুমোদিত দোকান মালিক এই প্রাইভেট অ্যাডমিন রুটে প্রবেশ করতে পারবেন। ক্রেতা অ্যাকাউন্ট থেকে অ্যাডমিন প্যানেলে প্রবেশ করা যাবে না।",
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
          }
        }
      } else {
        Column(modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState())) {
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
          PrivateOwnerAuthCard(
            hasAdminAccount = hasAdminAccount,
            isBusy = isBusy,
            onSetupOwnerAdmin = onSetupOwnerAdmin,
            onLoginAdmin = onLoginAdmin,
            onLoginAdminWithGoogle = onLoginAdminWithGoogle,
          )
        }
      }
    }
  }
}

@Composable
private fun PrivateOwnerAuthCard(
  hasAdminAccount: Boolean,
  isBusy: Boolean,
  onSetupOwnerAdmin: (name: String, email: String, password: String) -> Unit,
  onLoginAdmin: (email: String, password: String) -> Unit,
  onLoginAdminWithGoogle: (name: String, email: String) -> Unit,
) {
  var ownerName by rememberSaveable { mutableStateOf("") }
  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var confirmPassword by rememberSaveable { mutableStateOf("") }
  var showPassword by rememberSaveable { mutableStateOf(false) }
  var showOwnerGoogleDialog by rememberSaveable { mutableStateOf(false) }
  var validationError by rememberSaveable { mutableStateOf<String?>(null) }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(38.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.AdminPanelSettings,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = if (hasAdminAccount) "প্রাইভেট মালিক লগইন" else "মালিক অ্যাকাউন্ট সংরক্ষণ",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "শুধুমাত্র অনুমোদিত দোকান মালিকের জন্য",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      if (!hasAdminAccount) {
        OutlinedTextField(
          value = ownerName,
          onValueChange = {
            ownerName = it
            validationError = null
          },
          label = { Text("মালিকের নাম") },
          leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("admin_setup_name_input"),
        )
        Spacer(modifier = Modifier.height(10.dp))
      }

      OutlinedTextField(
        value = email,
        onValueChange = {
          email = it
          validationError = null
        },
        label = { Text("মালিকের ইমেইল") },
        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_email_input"),
      )
      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = password,
        onValueChange = {
          password = it
          validationError = null
        },
        label = { Text("পাসওয়ার্ড") },
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        trailingIcon = {
          IconButton(onClick = { showPassword = !showPassword }) {
            Icon(
              imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
              contentDescription = if (showPassword) "পাসওয়ার্ড লুকান" else "পাসওয়ার্ড দেখুন",
            )
          }
        },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_password_input"),
      )

      if (!hasAdminAccount) {
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = confirmPassword,
          onValueChange = {
            confirmPassword = it
            validationError = null
          },
          label = { Text("পাসওয়ার্ড নিশ্চিত করুন") },
          leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("admin_confirm_password_input"),
        )
      }

      if (!validationError.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = validationError.orEmpty(),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = {
          if (hasAdminAccount) {
            if (email.isBlank() || password.isBlank()) {
              validationError = "ইমেইল এবং পাসওয়ার্ড দিন"
            } else {
              onLoginAdmin(email, password)
            }
          } else {
            when {
              ownerName.isBlank() -> validationError = "দোকান মালিকের নাম দিন"
              !email.contains("@") || !email.contains(".") -> validationError = "সঠিক ইমেইল দিন"
              password.length < 6 -> validationError = "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে"
              password != confirmPassword -> validationError = "পাসওয়ার্ড দুটি মিলছে না"
              else -> onSetupOwnerAdmin(ownerName, email, password)
            }
          }
        },
        enabled = !isBusy,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_submit_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
          Text(
            text = if (hasAdminAccount) "অ্যাডমিন প্যানেলে প্রবেশ করুন" else "অ্যাকাউন্ট তৈরি ও প্রবেশ করুন",
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
          text = "  অথবা  ",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
      }
      Spacer(modifier = Modifier.height(14.dp))

      OutlinedButton(
        onClick = { showOwnerGoogleDialog = true },
        enabled = !isBusy,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_google_button"),
      ) {
        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("অনুমোদিত Google অ্যাকাউন্ট দিয়ে প্রবেশ", fontWeight = FontWeight.SemiBold)
      }
    }
  }

  if (showOwnerGoogleDialog) {
    var googleName by rememberSaveable { mutableStateOf("") }
    var googleEmail by rememberSaveable { mutableStateOf("") }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showOwnerGoogleDialog = false },
      title = { Text("মালিকের Google যাচাই", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "অ্যাডমিন ড্যাশবোর্ডে প্রবেশের জন্য শুধুমাত্র অনুমোদিত মালিকের Gmail ঠিকানা দিন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = googleName,
            onValueChange = { googleName = it },
            label = { Text("মালিকের নাম (ঐচ্ছিক)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = googleEmail,
            onValueChange = {
              googleEmail = it
              emailError = null
            },
            label = { Text("মালিকের Google ইমেইল") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = emailError != null,
            supportingText = emailError?.let { { Text(it) } },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("admin_google_email_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (!googleEmail.contains("@") || !googleEmail.contains(".")) {
              emailError = "সঠিক ইমেইল দিন"
            } else {
              showOwnerGoogleDialog = false
              onLoginAdminWithGoogle(googleName, googleEmail)
            }
          }
        ) {
          Text("যাচাই করুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { showOwnerGoogleDialog = false }) { Text("বাতিল") }
      },
    )
  }
}
