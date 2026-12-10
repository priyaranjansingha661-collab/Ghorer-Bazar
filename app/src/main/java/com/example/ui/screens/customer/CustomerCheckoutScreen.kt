package com.example.ui.screens.customer

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalAtm
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CartItemWithProduct
import com.example.data.model.CustomerEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.StoreSettingsEntity
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoText
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessText
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningText
import com.example.util.Formatters

@Composable
fun CustomerCheckoutScreen(
  cartItems: List<CartItemWithProduct>,
  customer: CustomerEntity?,
  settings: StoreSettingsEntity,
  isBusy: Boolean,
  onShowMessage: (String) -> Unit,
  onPlaceOrder: (
    name: String,
    phone: String,
    address: String,
    paymentMethod: PaymentMethod,
    paymentReference: String,
    onSuccess: (String) -> Unit,
  ) -> Unit,
  onBackToCart: () -> Unit,
  onOrderSuccess: (String) -> Unit,
) {
  BackHandler { onBackToCart() }

  val context = LocalContext.current
  val subtotal = cartItems.sumOf { it.product.sellingPrice * it.cartItem.quantity }
  val deliveryFee =
    if (subtotal >= settings.freeDeliveryAbove || settings.deliveryCharge <= 0.0) 0.0
    else settings.deliveryCharge
  val grandTotal = subtotal + deliveryFee

  var name by rememberSaveable(customer?.id) { mutableStateOf(customer?.name ?: "") }
  var phone by rememberSaveable(customer?.id) { mutableStateOf(customer?.phone ?: "") }
  var address by rememberSaveable(customer?.id) { mutableStateOf(customer?.address ?: "") }
  var selectedMethod by rememberSaveable { mutableStateOf(PaymentMethod.COD) }
  var upiReference by rememberSaveable { mutableStateOf("") }
  var qrReference by rememberSaveable { mutableStateOf("") }
  var formError by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onBackToCart) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "কার্টে ফিরে যান")
      }
      Text(
        text = "চেকআউট ও পেমেন্ট",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
    }

    // Order Amount Summary Card (clear final amount before payment)
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("মোট পণ্য (${cartItems.sumOf { it.cartItem.quantity }}টি)", style = MaterialTheme.typography.bodyMedium)
          Text(Formatters.formatRupees(subtotal), fontWeight = FontWeight.SemiBold)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("ডেলিভারি চার্জ", style = MaterialTheme.typography.bodyMedium)
          Text(
            text = if (deliveryFee == 0.0) "ফ্রি" else Formatters.formatRupees(deliveryFee),
            fontWeight = FontWeight.SemiBold,
            color = if (deliveryFee == 0.0) StatusSuccessText else MaterialTheme.colorScheme.onSurface,
          )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("সর্বমোট মূল্য", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = Formatters.formatRupees(grandTotal),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = GreenPrimary,
          )
        }
      }
    }

    // Delivery Address Card
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("ডেলিভারি ঠিকানা", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            formError = null
          },
          label = { Text("গ্রাহকের নাম *") },
          leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("checkout_name_input"),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = {
            phone = it.filter { c -> c.isDigit() }.take(13)
            formError = null
          },
          label = { Text("মোবাইল নম্বর *") },
          prefix = { Text("+91 ") },
          leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input"),
        )
        OutlinedTextField(
          value = address,
          onValueChange = {
            address = it
            formError = null
          },
          label = { Text("সম্পূর্ণ ডেলিভারি ঠিকানা *") },
          leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
          minLines = 2,
          maxLines = 3,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("checkout_address_input"),
        )
      }
    }

    // Required Bengali Heading
    Text(
      text = "পেমেন্ট পদ্ধতি নির্বাচন করুন",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )

    // 1. Cash on Delivery
    PaymentOptionCard(
      selected = selectedMethod == PaymentMethod.COD,
      titleBn = "ক্যাশ অন ডেলিভারি",
      subtitleEn = "Cash on Delivery (COD)",
      description = "পণ্য হাতে পাওয়ার পর নগদ টাকা প্রদান করবেন। ডেলিভারির পর অ্যাডমিন পেমেন্ট নিশ্চিত করবেন।",
      icon = Icons.Rounded.LocalAtm,
      onClick = {
        selectedMethod = PaymentMethod.COD
        formError = null
      },
      testTag = "payment_option_cod",
    )

    // 2. UPI Payment
    PaymentOptionCard(
      selected = selectedMethod == PaymentMethod.UPI,
      titleBn = "ইউপিআই পেমেন্ট",
      subtitleEn = "UPI Payment",
      description = "যেকোনো UPI অ্যাপ (GPay, PhonePe, Paytm, BHIM) দিয়ে পেমেন্ট করুন।",
      icon = Icons.Rounded.AccountBalanceWallet,
      onClick = {
        selectedMethod = PaymentMethod.UPI
        formError = null
      },
      testTag = "payment_option_upi",
    ) {
      AnimatedVisibility(visible = selectedMethod == PaymentMethod.UPI) {
        Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (settings.upiId.isBlank()) {
            Surface(shape = RoundedCornerShape(12.dp), color = StatusWarningBg, modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "দোকান মালিক এখনো UPI আইডি সেট করেননি। অনুগ্রহ করে অন্য পেমেন্ট পদ্ধতি বেছে নিন।",
                style = MaterialTheme.typography.bodySmall,
                color = StatusWarningText,
                modifier = Modifier.padding(10.dp),
              )
            }
          } else {
            Surface(shape = RoundedCornerShape(12.dp), color = StatusInfoBg, modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(
                  text = "দোকানের UPI আইডি: ${settings.upiId}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = StatusInfoText,
                )
                Text(
                  text = "প্রাপক: ${settings.upiPayeeName} • পরিমাণ: ${Formatters.formatRupees(grandTotal)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = StatusInfoText,
                )
              }
            }

            OutlinedButton(
              onClick = {
                val upiUri =
                  Uri.Builder()
                    .scheme("upi")
                    .authority("pay")
                    .appendQueryParameter("pa", settings.upiId)
                    .appendQueryParameter("pn", settings.upiPayeeName)
                    .appendQueryParameter("am", String.format(java.util.Locale.US, "%.2f", grandTotal))
                    .appendQueryParameter("cu", "INR")
                    .appendQueryParameter("tn", "Ghorer Bazar Order")
                    .build()
                val intent = Intent(Intent.ACTION_VIEW, upiUri)
                try {
                  context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                  onShowMessage("এই ডিভাইসে কোনো UPI অ্যাপ পাওয়া যায়নি। পেমেন্ট করে UTR নম্বর দিন অথবা অন্য মাধ্যম ব্যবহার করুন।")
                }
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("launch_upi_app_button"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("UPI অ্যাপে পেমেন্ট করুন (${Formatters.formatRupees(grandTotal)})")
            }

            OutlinedTextField(
              value = upiReference,
              onValueChange = { upiReference = it },
              label = { Text("UPI ট্রানজাকশন / UTR নম্বর (ঐচ্ছিক)") },
              placeholder = { Text("পেমেন্টের পর ১২ সংখ্যার UTR লিখুন") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("upi_reference_input"),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "অ্যাডমিন পেমেন্ট যাচাই করার পরেই 'পরিশোধিত' হিসেবে আপডেট হবে।",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // 3. QR Code Payment
    PaymentOptionCard(
      selected = selectedMethod == PaymentMethod.QR_CODE,
      titleBn = "কিউআর কোড পেমেন্ট",
      subtitleEn = "QR Code Payment",
      description = "দোকানের UPI QR কোড স্ক্যান করে পেমেন্ট রেফারেন্স নম্বর জমা দিন।",
      icon = Icons.Rounded.QrCode2,
      onClick = {
        selectedMethod = PaymentMethod.QR_CODE
        formError = null
      },
      testTag = "payment_option_qr",
    ) {
      AnimatedVisibility(visible = selectedMethod == PaymentMethod.QR_CODE) {
        Column(
          modifier = Modifier.padding(top = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (settings.qrCodeImagePath.isBlank()) {
            Surface(shape = RoundedCornerShape(12.dp), color = StatusWarningBg, modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "অ্যাডমিন এখনো পেমেন্ট QR কোড আপলোড করেননি। অনুগ্রহ করে অন্য পেমেন্ট পদ্ধতি বেছে নিন।",
                style = MaterialTheme.typography.bodySmall,
                color = StatusWarningText,
                modifier = Modifier.padding(10.dp),
              )
            }
          } else {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = StatusSuccessBg,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "পরিশোধযোগ্য সঠিক পরিমাণ: ${Formatters.formatRupees(grandTotal)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = StatusSuccessText,
                modifier = Modifier.padding(10.dp),
              )
            }
            ProductThumbnail(
              imagePath = settings.qrCodeImagePath,
              contentDescription = "দোকানের পেমেন্ট QR কোড",
              size = 220.dp,
              cornerRadius = 16.dp,
              contentScale = ContentScale.Fit,
            )
            OutlinedTextField(
              value = qrReference,
              onValueChange = {
                qrReference = it
                formError = null
              },
              label = { Text("পেমেন্ট রেফারেন্স নম্বর (UTR) *") },
              placeholder = { Text("উদাঃ 412345678901") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().testTag("qr_reference_input"),
            )
            Text(
              text = "পেমেন্ট রেফারেন্স জমা দেওয়ার পর স্ট্যাটাস 'যাচাই অপেক্ষমাণ' থাকবে যতক্ষণ না অ্যাডমিন তা যাচাই করেন।",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    if (!formError.isNullOrBlank()) {
      Text(
        text = formError.orEmpty(),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }

    Button(
      onClick = {
        val chosenRef =
          when (selectedMethod) {
            PaymentMethod.COD -> ""
            PaymentMethod.UPI -> upiReference.trim()
            PaymentMethod.QR_CODE -> qrReference.trim()
          }
        when {
          name.isBlank() -> formError = "গ্রাহকের নাম দিন"
          phone.filter { it.isDigit() }.length < 10 -> formError = "কমপক্ষে ১০ সংখ্যার সঠিক মোবাইল নম্বর দিন"
          address.trim().length < 6 -> formError = "সম্পূর্ণ ডেলিভারি ঠিকানা দিন"
          selectedMethod == PaymentMethod.UPI && settings.upiId.isBlank() ->
            formError = "দোকানের UPI আইডি সেট করা নেই"
          selectedMethod == PaymentMethod.QR_CODE && settings.qrCodeImagePath.isBlank() ->
            formError = "দোকানের QR কোড আপলোড করা নেই"
          selectedMethod == PaymentMethod.QR_CODE && chosenRef.length < 6 ->
            formError = "কমপক্ষে ৬ অক্ষরের পেমেন্ট রেফারেন্স (UTR) নম্বর দিন"
          else ->
            onPlaceOrder(name, phone, address, selectedMethod, chosenRef) { orderNum ->
              onOrderSuccess(orderNum)
            }
        }
      },
      enabled = !isBusy && cartItems.isNotEmpty(),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_order_button"),
    ) {
      if (isBusy) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
      } else {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "অর্ডার কনফার্ম করুন (${Formatters.formatRupees(grandTotal)})",
          fontWeight = FontWeight.Bold,
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

@Composable
private fun PaymentOptionCard(
  selected: Boolean,
  titleBn: String,
  subtitleEn: String,
  description: String,
  icon: ImageVector,
  onClick: () -> Unit,
  testTag: String,
  expandedContent: @Composable () -> Unit = {},
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
          else MaterialTheme.colorScheme.surface
      ),
    border =
      BorderStroke(
        width = if (selected) 2.dp else 1.dp,
        color = if (selected) GreenPrimary else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (selected) GreenPrimary else MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = titleBn,
              tint = if (selected) Color.White else GreenPrimary,
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(titleBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = subtitleEn,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
          imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
          contentDescription = null,
          tint = if (selected) GreenPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      expandedContent()
    }
  }
}
