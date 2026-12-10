package com.example.ui.screens.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.OrderStatus
import com.example.data.local.OrderWithItems
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.ProductEntity
import com.example.data.local.StoreSettingsEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.StatMetricCard
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerText
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoText
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessText
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningText
import com.example.ui.viewmodel.CustomerSummary
import com.example.ui.viewmodel.DashboardMetrics
import com.example.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOrdersScreen(
  orders: List<OrderWithItems>,
  onUpdateStatus: (orderId: Long, newStatus: OrderStatus) -> Unit,
  onUpdatePaymentStatus: (orderId: Long, newPaymentStatus: PaymentStatus) -> Unit,
) {
  var selectedStatus by rememberSaveable { mutableStateOf<String>("ALL") }
  val filteredOrders =
    remember(orders, selectedStatus) {
      if (selectedStatus == "ALL") orders else orders.filter { it.order.status == selectedStatus }
    }

  Column(modifier = Modifier.fillMaxSize()) {
    LazyRow(
      modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        FilterChip(
          selected = selectedStatus == "ALL",
          onClick = { selectedStatus = "ALL" },
          label = { Text("সব (${orders.size})") },
        )
      }
      items(OrderStatus.entries) { st ->
        val count = orders.count { it.order.status == st.code }
        FilterChip(
          selected = selectedStatus == st.code,
          onClick = { selectedStatus = st.code },
          label = { Text("${st.labelBn} ($count)") },
        )
      }
    }

    if (filteredOrders.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        EmptyStateCard(
          title = "কোনো অর্ডার নেই",
          subtitle = "এই ক্যাটাগরিতে এখনো কোনো ক্রেতার অর্ডার পাওয়া যায়নি।",
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(filteredOrders, key = { it.order.id }) { entry ->
          val order = entry.order
          val status = OrderStatus.fromCode(order.status)
          val payMethod = PaymentMethod.fromCode(order.paymentMethod)
          val payStatus = PaymentStatus.fromCode(order.paymentStatus)

          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = order.orderNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = Formatters.formatDateTime(order.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                OrderStatusPill(status = status)
              }

              Spacer(modifier = Modifier.height(10.dp))
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "ক্রেতা: ${order.customerName} (${order.customerPhone})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "ঠিকানা: ${order.deliveryAddress}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))
              entry.items.forEach { item ->
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${item.productName} × ${item.quantity} ${item.productUnit}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                  )
                  Text(
                    text = Formatters.formatRupees(item.sellingPrice * item.quantity),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }

              HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "মোট: ${Formatters.formatRupees(order.totalAmount)}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "লাভ: ${Formatters.formatRupees(order.totalProfit)}",
                  style = MaterialTheme.typography.labelLarge,
                  color = StatusSuccessText,
                  fontWeight = FontWeight.SemiBold,
                )
              }

              // Payment Info & Verification Section
              Spacer(modifier = Modifier.height(10.dp))
              Surface(
                shape = RoundedCornerShape(12.dp),
                color =
                  if (payStatus == PaymentStatus.PENDING_VERIFICATION) StatusInfoBg.copy(alpha = 0.7f)
                  else MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    PaymentMethodBadge(method = payMethod)
                    PaymentStatusPill(status = payStatus)
                  }
                  if (order.paymentReference.isNotBlank()) {
                    Text(
                      text = "পেমেন্ট রেফারেন্স (UTR): ${order.paymentReference}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  order.paymentVerifiedAt?.let { ts ->
                    Text(
                      text = "যাচাই সময়: ${Formatters.formatDateTime(ts)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    if (payStatus != PaymentStatus.PAID) {
                      Button(
                        onClick = { onUpdatePaymentStatus(order.id, PaymentStatus.PAID) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp).testTag("admin_mark_paid_${order.id}"),
                      ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("পরিশোধিত (Paid)", style = MaterialTheme.typography.labelSmall)
                      }
                    } else {
                      OutlinedButton(
                        onClick = { onUpdatePaymentStatus(order.id, PaymentStatus.PENDING) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp),
                      ) {
                        Text("অপরিশোধিত (Pending)", style = MaterialTheme.typography.labelSmall)
                      }
                      OutlinedButton(
                        onClick = { onUpdatePaymentStatus(order.id, PaymentStatus.REFUNDED) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp),
                      ) {
                        Text("রিফান্ড (Refunded)", style = MaterialTheme.typography.labelSmall)
                      }
                    }
                    if (payStatus != PaymentStatus.FAILED && payStatus != PaymentStatus.PAID) {
                      OutlinedButton(
                        onClick = { onUpdatePaymentStatus(order.id, PaymentStatus.FAILED) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp),
                      ) {
                        Text("ব্যর্থ (Failed)", style = MaterialTheme.typography.labelSmall)
                      }
                    }
                  }
                }
              }

              // Order Fulfillment Controls
              if (status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                  when (status) {
                    OrderStatus.PENDING -> {
                      Button(
                        onClick = { onUpdateStatus(order.id, OrderStatus.ACCEPTED) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("গ্রহণ করুন")
                      }
                      OutlinedButton(
                        onClick = { onUpdateStatus(order.id, OrderStatus.CANCELLED) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("বাতিল")
                      }
                    }
                    OrderStatus.ACCEPTED -> {
                      Button(
                        onClick = { onUpdateStatus(order.id, OrderStatus.PROCESSING) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("প্রস্তুত করুন")
                      }
                      OutlinedButton(
                        onClick = { onUpdateStatus(order.id, OrderStatus.CANCELLED) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                      ) {
                        Text("বাতিল")
                      }
                    }
                    OrderStatus.PROCESSING -> {
                      Button(
                        onClick = { onUpdateStatus(order.id, OrderStatus.SHIPPED) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("শিপ করুন")
                      }
                      OutlinedButton(
                        onClick = { onUpdateStatus(order.id, OrderStatus.CANCELLED) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                      ) {
                        Text("বাতিল")
                      }
                    }
                    OrderStatus.SHIPPED -> {
                      Button(
                        onClick = { onUpdateStatus(order.id, OrderStatus.DELIVERED) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ডেলিভারড হিসেবে চিহ্নিত করুন")
                      }
                    }
                    else -> Unit
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPaymentsScreen(
  orders: List<OrderWithItems>,
  onUpdatePaymentStatus: (orderId: Long, newPaymentStatus: PaymentStatus) -> Unit,
) {
  var selectedPayStatus by rememberSaveable { mutableStateOf("ALL") }

  val paidTotal =
    remember(orders) {
      orders
        .filter { it.order.paymentStatus == PaymentStatus.PAID.code }
        .sumOf { it.order.totalAmount }
    }
  val verificationCount =
    remember(orders) {
      orders.count { it.order.paymentStatus == PaymentStatus.PENDING_VERIFICATION.code }
    }
  val pendingAmount =
    remember(orders) {
      orders
        .filter {
          it.order.status != OrderStatus.CANCELLED.code &&
            (it.order.paymentStatus == PaymentStatus.PENDING.code ||
              it.order.paymentStatus == PaymentStatus.PENDING_VERIFICATION.code)
        }
        .sumOf { it.order.totalAmount }
    }

  val filteredOrders =
    remember(orders, selectedPayStatus) {
      if (selectedPayStatus == "ALL") orders
      else orders.filter { it.order.paymentStatus == selectedPayStatus }
    }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(shape = RoundedCornerShape(12.dp), color = StatusSuccessBg, modifier = Modifier.weight(1f)) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text(
            text = Formatters.formatRupees(paidTotal),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = StatusSuccessText,
          )
          Text("মোট পরিশোধিত", style = MaterialTheme.typography.labelSmall, color = StatusSuccessText)
        }
      }
      Surface(shape = RoundedCornerShape(12.dp), color = StatusInfoBg, modifier = Modifier.weight(1f)) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text(
            text = "$verificationCount",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = StatusInfoText,
          )
          Text("যাচাই অপেক্ষমাণ", style = MaterialTheme.typography.labelSmall, color = StatusInfoText)
        }
      }
      Surface(shape = RoundedCornerShape(12.dp), color = StatusWarningBg, modifier = Modifier.weight(1f)) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text(
            text = Formatters.formatRupees(pendingAmount),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = StatusWarningText,
          )
          Text("বকেয়া / অপেক্ষমাণ", style = MaterialTheme.typography.labelSmall, color = StatusWarningText)
        }
      }
    }

    LazyRow(
      modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        FilterChip(
          selected = selectedPayStatus == "ALL",
          onClick = { selectedPayStatus = "ALL" },
          label = { Text("সব (${orders.size})") },
        )
      }
      items(PaymentStatus.entries) { ps ->
        val count = orders.count { it.order.paymentStatus == ps.code }
        FilterChip(
          selected = selectedPayStatus == ps.code,
          onClick = { selectedPayStatus = ps.code },
          label = { Text("${ps.labelBn} ($count)") },
        )
      }
    }

    if (filteredOrders.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        EmptyStateCard(
          title = "কোনো পেমেন্ট রেকর্ড নেই",
          subtitle = "ক্রেতারা অর্ডার করলে পেমেন্ট ইতিহাস ও যাচাই তালিকা এখানে দেখা যাবে।",
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(filteredOrders, key = { it.order.id }) { entry ->
          val order = entry.order
          val payMethod = PaymentMethod.fromCode(order.paymentMethod)
          val payStatus = PaymentStatus.fromCode(order.paymentStatus)
          val orderStatus = OrderStatus.fromCode(order.status)

          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = "${order.orderNumber} • ${order.customerName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = Formatters.formatDateTime(order.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = Formatters.formatRupees(order.totalAmount),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                PaymentMethodBadge(method = payMethod)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  OrderStatusPill(status = orderStatus)
                  PaymentStatusPill(status = payStatus)
                }
              }

              if (order.paymentReference.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = "রেফারেন্স / UTR নম্বর: ${order.paymentReference}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }

              order.paymentVerifiedAt?.let { ts ->
                Text(
                  text = "যাচাই সম্পন্ন: ${Formatters.formatDateTime(ts)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = StatusSuccessText,
                )
              }

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (payStatus != PaymentStatus.PAID) {
                  Button(
                    onClick = { onUpdatePaymentStatus(order.id, PaymentStatus.PAID) },
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("যাচাই ও Paid করুন")
                  }
                } else {
                  OutlinedButton(
                    onClick = { onUpdatePaymentStatus(order.id, PaymentStatus.PENDING) },
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("অপেক্ষমাণ (Unpaid)")
                  }
                  OutlinedButton(
                    onClick = { onUpdatePaymentStatus(order.id, PaymentStatus.REFUNDED) },
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("রিফান্ড (Refunded)")
                  }
                }
                if (payStatus != PaymentStatus.FAILED && payStatus != PaymentStatus.PAID) {
                  OutlinedButton(
                    onClick = { onUpdatePaymentStatus(order.id, PaymentStatus.FAILED) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Text("ব্যর্থ (Failed)")
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminStockScreen(
  products: List<ProductEntity>,
  onUpdateStock: (productId: Long, newStock: Int) -> Unit,
) {
  var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
  var filterLowOnly by rememberSaveable { mutableStateOf(false) }

  val sortedProducts =
    remember(products, filterLowOnly) {
      val base =
        if (filterLowOnly) products.filter { it.stock <= it.lowStockThreshold }
        else products
      base.sortedBy { it.stock }
    }

  val totalStock = products.sumOf { it.stock }
  val lowCount = products.count { it.stock in 1..it.lowStockThreshold }
  val outCount = products.count { it.stock <= 0 }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = StatusSuccessBg,
        modifier = Modifier.weight(1f),
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text(totalStock.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusSuccessText)
          Text("মোট স্টক", style = MaterialTheme.typography.labelSmall, color = StatusSuccessText)
        }
      }
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = StatusWarningBg,
        modifier = Modifier.weight(1f),
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text(lowCount.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusWarningText)
          Text("কম স্টক", style = MaterialTheme.typography.labelSmall, color = StatusWarningText)
        }
      }
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = StatusDangerBg,
        modifier = Modifier.weight(1f),
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Text(outCount.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusDangerText)
          Text("স্টক শেষ", style = MaterialTheme.typography.labelSmall, color = StatusDangerText)
        }
      }
    }

    Row(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(selected = !filterLowOnly, onClick = { filterLowOnly = false }, label = { Text("সব পণ্য (${products.size})") })
      FilterChip(
        selected = filterLowOnly,
        onClick = { filterLowOnly = true },
        label = { Text("সতর্কতা (${lowCount + outCount})") },
        leadingIcon = { Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(16.dp)) },
      )
    }

    if (sortedProducts.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        EmptyStateCard(
          title = if (products.isEmpty()) "স্টকে কোনো পণ্য নেই" else "সব পণ্যের পর্যাপ্ত স্টক রয়েছে",
          subtitle =
            if (products.isEmpty()) "প্রথমে পণ্য যোগ করুন, তারপর এখান থেকে স্টক নিয়ন্ত্রণ করতে পারবেন।"
            else "এই মুহূর্তে কোনো কম-স্টক সতর্কতা নেই।",
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(sortedProducts, key = { it.id }) { prod ->
          val isOut = prod.stock <= 0
          val isLow = prod.stock in 1..prod.lowStockThreshold
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ProductThumbnail(imagePath = prod.imagePath, contentDescription = prod.name, size = 56.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text =
                    when {
                      isOut -> "স্টক শেষ! দ্রুত যোগ করুন"
                      isLow -> "কম স্টক সতর্কতা (সীমা: ${prod.lowStockThreshold})"
                      else -> "ক্যাটাগরি: ${prod.category}"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    when {
                      isOut -> StatusDangerText
                      isLow -> StatusWarningText
                      else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { if (prod.stock > 0) onUpdateStock(prod.id, prod.stock - 1) },
                  enabled = prod.stock > 0,
                ) {
                  Icon(Icons.Rounded.Remove, contentDescription = "স্টক কমান")
                }
                Text(
                  text = "${prod.stock}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 4.dp),
                )
                IconButton(onClick = { onUpdateStock(prod.id, prod.stock + 1) }) {
                  Icon(Icons.Rounded.Add, contentDescription = "স্টক বাড়ান", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { editingProduct = prod }) {
                  Icon(Icons.Rounded.Edit, contentDescription = "স্টক লিখুন")
                }
              }
            }
          }
        }
      }
    }
  }

  editingProduct?.let { prod ->
    var stockValue by remember(prod.id) { mutableStateOf(prod.stock.toString()) }
    AlertDialog(
      onDismissRequest = { editingProduct = null },
      title = { Text("${prod.name} — স্টক আপডেট", fontWeight = FontWeight.Bold) },
      text = {
        OutlinedTextField(
          value = stockValue,
          onValueChange = { stockValue = it.filter { c -> c.isDigit() } },
          label = { Text("নতুন স্টক পরিমাণ (${prod.unit})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val qty = stockValue.toIntOrNull()
            if (qty != null && qty >= 0) {
              onUpdateStock(prod.id, qty)
              editingProduct = null
            }
          }
        ) {
          Text("সংরক্ষণ")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingProduct = null }) { Text("বাতিল") }
      },
    )
  }
}

@Composable
fun AdminCustomersScreen(customerSummaries: List<CustomerSummary>) {
  if (customerSummaries.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      EmptyStateCard(
        title = "কোনো ক্রেতা এখনো নিবন্ধিত হননি",
        subtitle = "ক্রেতারা মোবাইল OTP বা Google দিয়ে লগইন করলে এখানে তাদের তথ্য দেখা যাবে।",
      )
    }
  } else {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(customerSummaries, key = { it.customer.id }) { item ->
        val cust = item.customer
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(44.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(cust.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              if (cust.phone.isNotBlank()) {
                Text("মোবাইল: +91 ${cust.phone}", style = MaterialTheme.typography.bodySmall)
              }
              if (cust.email.isNotBlank()) {
                Text("ইমেইল: ${cust.email}", style = MaterialTheme.typography.bodySmall)
              }
              if (cust.address.isNotBlank()) {
                Text(
                  text = "ঠিকানা: ${cust.address}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = Formatters.formatRupees(item.totalSpent),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "${item.orderCount}টি অর্ডার",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminSalesReportScreen(
  metrics: DashboardMetrics,
  orders: List<OrderWithItems>,
) {
  val confirmedOrders =
    remember(orders) {
      orders.filter { it.order.status != OrderStatus.CANCELLED.code && it.order.status != OrderStatus.PENDING.code }
    }
  val totalCost = confirmedOrders.sumOf { it.order.totalCost }
  val marginPct = if (metrics.totalSales > 0) (metrics.totalProfit / metrics.totalSales) * 100.0 else 0.0

  val topProducts =
    remember(confirmedOrders) {
      confirmedOrders
        .flatMap { it.items }
        .groupBy { it.productName }
        .map { (name, items) ->
          Triple(
            name,
            items.sumOf { it.quantity },
            items.sumOf { it.sellingPrice * it.quantity },
          )
        }
        .sortedByDescending { it.third }
        .take(5)
    }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "বিক্রয় ও লাভের রিপোর্ট",
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Bold,
    )

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
      StatMetricCard(
        title = "মোট বিক্রি",
        value = Formatters.formatRupees(metrics.totalSales),
        icon = Icons.Rounded.Check,
        modifier = Modifier.weight(1f),
      )
      StatMetricCard(
        title = "মোট লাভ (${String.format("%.1f", marginPct)}%)",
        value = Formatters.formatRupees(metrics.totalProfit),
        icon = Icons.Rounded.Add,
        accentColor = StatusSuccessText,
        accentBg = StatusSuccessBg,
        modifier = Modifier.weight(1f),
      )
    }

    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("অর্ডার অবস্থা বিশ্লেষণ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val total = orders.size.coerceAtLeast(1)
        ReportBarRow("অপেক্ষমাণ", metrics.pendingOrders, total, StatusWarningText)
        ReportBarRow("সম্পন্ন", metrics.completedOrders, total, GreenPrimary)
        ReportBarRow("বাতিল", metrics.cancelledOrders, total, StatusDangerText)
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("মোট ক্রয় খরচ", style = MaterialTheme.typography.bodyMedium)
          Text(Formatters.formatRupees(totalCost), fontWeight = FontWeight.SemiBold)
        }
      }
    }

    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("সর্বাধিক বিক্রিত পণ্য", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (topProducts.isEmpty()) {
          Text(
            text = "এখনো কোনো বিক্রয় সম্পন্ন হয়নি (₹0)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          topProducts.forEachIndexed { idx, (name, qty, rev) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${idx + 1}. $name ($qty পিস)", style = MaterialTheme.typography.bodyMedium)
              Text(Formatters.formatRupees(rev), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReportBarRow(label: String, count: Int, total: Int, barColor: Color) {
  val fraction = if (total <= 0) 0f else (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.bodySmall)
      Text("$count", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
      drawRoundRect(
        color = barColor.copy(alpha = 0.16f),
        size = size,
        cornerRadius = CornerRadius(12f, 12f),
      )
      if (fraction > 0f) {
        drawRoundRect(
          color = barColor,
          size = Size(width = size.width * fraction, height = size.height),
          cornerRadius = CornerRadius(12f, 12f),
        )
      }
    }
  }
}

@Composable
fun AdminSettingsScreen(
  settings: StoreSettingsEntity,
  adminEmail: String,
  hasPassword: Boolean,
  onImportQrImage: suspend (android.net.Uri) -> Result<String>,
  onSavePaymentSettings: (upiId: String, upiPayeeName: String, qrCodeImagePath: String) -> Unit,
  onSavePromoBanner: (title: String, subtitle: String, enabled: Boolean) -> Unit,
  onSaveSettings: (StoreSettingsEntity) -> Unit,
  onChangePassword: (current: String, newPass: String, onSuccess: () -> Unit) -> Unit,
) {
  val scope = rememberCoroutineScope()
  var promoTitle by rememberSaveable(settings.promoBannerTitle) { mutableStateOf(settings.promoBannerTitle) }
  var promoSubtitle by rememberSaveable(settings.promoBannerSubtitle) { mutableStateOf(settings.promoBannerSubtitle) }
  var promoEnabled by rememberSaveable(settings.promoBannerEnabled) { mutableStateOf(settings.promoBannerEnabled) }

  var upiId by rememberSaveable(settings.upiId) { mutableStateOf(settings.upiId) }
  var upiPayeeName by rememberSaveable(settings.upiPayeeName) { mutableStateOf(settings.upiPayeeName) }
  var qrImagePath by rememberSaveable(settings.qrCodeImagePath) { mutableStateOf(settings.qrCodeImagePath) }
  var qrLoading by remember { mutableStateOf(false) }
  var paymentError by remember { mutableStateOf<String?>(null) }

  val qrPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          qrLoading = true
          onImportQrImage(uri)
            .onSuccess { path ->
              qrImagePath = path
              paymentError = null
            }
            .onFailure { paymentError = it.message ?: "QR কোড ছবি যোগ করা যায়নি" }
          qrLoading = false
        }
      }
    }

  var storePhone by rememberSaveable(settings.storePhone) { mutableStateOf(settings.storePhone) }
  var storeAddress by rememberSaveable(settings.storeAddress) { mutableStateOf(settings.storeAddress) }
  var deliveryCharge by rememberSaveable(settings.deliveryCharge) {
    mutableStateOf(settings.deliveryCharge.toInt().toString())
  }
  var freeAbove by rememberSaveable(settings.freeDeliveryAbove) {
    mutableStateOf(settings.freeDeliveryAbove.toInt().toString())
  }
  var lowThreshold by rememberSaveable(settings.defaultLowStockThreshold) {
    mutableStateOf(settings.defaultLowStockThreshold.toString())
  }

  var currentPass by remember { mutableStateOf("") }
  var newPass by remember { mutableStateOf("") }
  var passError by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Promotional Offer Banner Card
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.LocalOffer,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "অফার ব্যানার সেটিংস",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          Switch(
            checked = promoEnabled,
            onCheckedChange = { promoEnabled = it },
          )
        }
        Text(
          text = "ক্রেতাদের হোম পেজের ক্যাটাগরির নিচে সবুজ অফার ব্যানার পরিবর্তন করুন।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = promoTitle,
          onValueChange = { promoTitle = it },
          label = { Text("অফার শিরোনাম") },
          placeholder = { Text("যেমন: আজকে ২০ টাকার ধনেপাতা ফ্রী") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("admin_promo_title_input"),
        )
        OutlinedTextField(
          value = promoSubtitle,
          onValueChange = { promoSubtitle = it },
          label = { Text("শর্ত / উপ-শিরোনাম") },
          placeholder = { Text("যেমন: ২৯৯ টাকার অর্ডার করলে") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("admin_promo_subtitle_input"),
        )
        Button(
          onClick = { onSavePromoBanner(promoTitle, promoSubtitle, promoEnabled) },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("save_promo_banner_button"),
        ) {
          Text("অফার ব্যানার সংরক্ষণ করুন")
        }
      }
    }

    // Admin Payment Settings Card (UPI ID + Shop QR Code)
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "পেমেন্ট সেটিংস (UPI ও QR কোড)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "শুধুমাত্র দোকান মালিক এই পেমেন্ট তথ্য পরিবর্তন করতে পারবেন।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = upiId,
          onValueChange = {
            upiId = it
            paymentError = null
          },
          label = { Text("দোকানের UPI আইডি") },
          placeholder = { Text("যেমন: ghorerbazar@okicici") },
          leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("admin_upi_id_input"),
        )

        OutlinedTextField(
          value = upiPayeeName,
          onValueChange = { upiPayeeName = it },
          label = { Text("UPI প্রাপকের নাম (Payee Name)") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (qrImagePath.isNotBlank()) {
              ProductThumbnail(
                imagePath = qrImagePath,
                contentDescription = "দোকানের পেমেন্ট QR কোড",
                size = 84.dp,
                contentScale = ContentScale.Fit,
              )
            } else {
              Box(
                modifier = Modifier.size(84.dp).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
              ) {
                if (qrLoading) {
                  CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                  Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                  )
                }
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = if (qrImagePath.isBlank()) "পেমেন্ট QR কোড আপলোড করুন" else "আপলোড করা QR কোড",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = {
                    qrPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("upload_qr_button"),
                ) {
                  Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(if (qrImagePath.isBlank()) "ছবি বাছুন" else "পরিবর্তন")
                }
                if (qrImagePath.isNotBlank()) {
                  TextButton(onClick = { qrImagePath = "" }) {
                    Text("সরান", color = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }

        if (!paymentError.isNullOrBlank()) {
          Text(
            text = paymentError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        Button(
          onClick = {
            val cleanUpi = upiId.trim()
            if (cleanUpi.isNotEmpty() && (!cleanUpi.contains("@") || cleanUpi.contains(" "))) {
              paymentError = "সঠিক UPI আইডি দিন (যেমন: shopname@okicici)"
            } else {
              onSavePaymentSettings(cleanUpi, upiPayeeName, qrImagePath)
            }
          },
          enabled = !qrLoading,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("save_payment_settings_button"),
        ) {
          Text("পেমেন্ট সেটিংস সংরক্ষণ করুন")
        }
      }
    }

    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("দোকানের তথ্য ও ডেলিভারি সেটিংস", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("অ্যাডমিন ইমেইল: $adminEmail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        OutlinedTextField(
          value = storePhone,
          onValueChange = { storePhone = it.filter { ch -> ch.isDigit() }.take(10) },
          label = { Text("দোকানের ফোন নম্বর") },
          leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = storeAddress,
          onValueChange = { storeAddress = it },
          label = { Text("দোকানের ঠিকানা") },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = deliveryCharge,
            onValueChange = { deliveryCharge = it.filter { c -> c.isDigit() } },
            label = { Text("ডেলিভারি চার্জ (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = freeAbove,
            onValueChange = { freeAbove = it.filter { c -> c.isDigit() } },
            label = { Text("ফ্রি ডেলিভারি (₹+)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = lowThreshold,
          onValueChange = { lowThreshold = it.filter { c -> c.isDigit() } },
          label = { Text("ডিফল্ট কম স্টক সীমা") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = {
            onSaveSettings(
              settings.copy(
                storePhone = storePhone,
                storeAddress = storeAddress,
                deliveryCharge = (deliveryCharge.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                freeDeliveryAbove = (freeAbove.toDoubleOrNull() ?: 499.0).coerceAtLeast(0.0),
                defaultLowStockThreshold = (lowThreshold.toIntOrNull() ?: 5).coerceAtLeast(1),
              )
            )
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("সেটিংস সংরক্ষণ করুন")
        }
      }
    }

    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (hasPassword) "অ্যাডমিন পাসওয়ার্ড পরিবর্তন" else "ব্যাকআপ পাসওয়ার্ড সেট করুন",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "প্রাইভেট অ্যাডমিন রুট: ghorerbazar://private-admin (শুধুমাত্র অনুমোদিত মালিকের জন্য)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (hasPassword) {
          OutlinedTextField(
            value = currentPass,
            onValueChange = {
              currentPass = it
              passError = null
            },
            label = { Text("বর্তমান পাসওয়ার্ড") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        OutlinedTextField(
          value = newPass,
          onValueChange = {
            newPass = it
            passError = null
          },
          label = { Text("নতুন পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)") },
          leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        if (!passError.isNullOrBlank()) {
          Text(passError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        OutlinedButton(
          onClick = {
            if ((hasPassword && currentPass.isBlank()) || newPass.length < 6) {
              passError =
                if (hasPassword) "বর্তমান পাসওয়ার্ড ও কমপক্ষে ৬ অক্ষরের নতুন পাসওয়ার্ড দিন"
                else "কমপক্ষে ৬ অক্ষরের নতুন পাসওয়ার্ড দিন"
            } else {
              onChangePassword(currentPass, newPass) {
                currentPass = ""
                newPass = ""
              }
            }
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(if (hasPassword) "পাসওয়ার্ড আপডেট করুন" else "পাসওয়ার্ড সংরক্ষণ করুন")
        }
      }
    }
  }
}
