package com.example.ui.screens.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderStatus
import com.example.data.model.OrderWithItems
import com.example.data.model.ProductEntity
import com.example.data.model.StoreCategories
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.StatMetricCard
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.GreenSecondary
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerText
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoText
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessText
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningText
import com.example.ui.viewmodel.DashboardMetrics
import com.example.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun AdminDashboardScreen(
  adminName: String,
  metrics: DashboardMetrics,
  recentOrders: List<OrderWithItems>,
  onNavigateAddProduct: () -> Unit,
  onNavigateOrders: () -> Unit,
  onNavigatePayments: () -> Unit,
  onNavigateStock: () -> Unit,
  onNavigateReports: () -> Unit,
) {
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWide = maxWidth >= 680.dp
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        // Branded Emerald Banner
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(GreenPrimary, GreenSecondary)))
                .padding(18.dp)
          ) {
            Column {
              Text(
                text = "স্বাগতম, ${adminName.ifBlank { "অ্যাডমিন" }}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "ঘরের বাজার | Ghorer Bazar — স্টোর ড্যাশবোর্ড",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
              )
              Spacer(modifier = Modifier.height(14.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = onNavigateAddProduct,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = Color.White,
                      contentColor = GreenPrimary,
                    ),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.testTag("dash_add_product_btn"),
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("নতুন পণ্য যোগ", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                  onClick = onNavigateOrders,
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                  border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text("অর্ডার দেখুন")
                }
              }
            }
          }
        }
      }

      if (metrics.lowStockCount > 0 || metrics.outOfStockCount > 0) {
        item {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = StatusWarningBg),
            onClick = onNavigateStock,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "কম স্টক সতর্কতা",
                tint = StatusWarningText,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "স্টক সতর্কতা!",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = StatusWarningText,
                )
                Text(
                  text = "${metrics.lowStockCount}টি পণ্যের স্টক কম এবং ${metrics.outOfStockCount}টি স্টক শেষ। আপডেট করতে ট্যাপ করুন।",
                  style = MaterialTheme.typography.bodySmall,
                  color = StatusWarningText,
                )
              }
            }
          }
        }
      }

      if (metrics.pendingVerificationPayments > 0) {
        item {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = StatusInfoBg),
            onClick = onNavigatePayments,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = "পেমেন্ট যাচাই",
                tint = StatusInfoText,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "পেমেন্ট যাচাই অপেক্ষমাণ!",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = StatusInfoText,
                )
                Text(
                  text = "${metrics.pendingVerificationPayments}টি অর্ডারের UPI/QR পেমেন্ট যাচাই করতে ট্যাপ করুন।",
                  style = MaterialTheme.typography.bodySmall,
                  color = StatusInfoText,
                )
              }
            }
          }
        }
      }

      item {
        Text(
          text = "স্টোরের সারসংক্ষেপ",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      val cards =
        listOf(
          MetricSpec("মোট পণ্য", metrics.totalProducts.toString(), Icons.Rounded.ShoppingBag, GreenPrimary, StatusSuccessBg, null),
          MetricSpec("মোট অর্ডার", metrics.totalOrders.toString(), Icons.Rounded.ReceiptLong, StatusInfoText, StatusInfoBg, onNavigateOrders),
          MetricSpec("মোট বিক্রি", Formatters.formatRupees(metrics.totalSales), Icons.Rounded.CurrencyRupee, GreenPrimary, StatusSuccessBg, onNavigateReports),
          MetricSpec("মোট লাভ", Formatters.formatRupees(metrics.totalProfit), Icons.Rounded.TrendingUp, StatusSuccessText, StatusSuccessBg, onNavigateReports),
          MetricSpec("অপেক্ষমাণ অর্ডার", metrics.pendingOrders.toString(), Icons.Rounded.HourglassTop, StatusWarningText, StatusWarningBg, onNavigateOrders),
          MetricSpec("সম্পন্ন অর্ডার", metrics.completedOrders.toString(), Icons.Rounded.CheckCircle, StatusSuccessText, StatusSuccessBg, onNavigateOrders),
          MetricSpec("বাতিল অর্ডার", metrics.cancelledOrders.toString(), Icons.Rounded.Cancel, StatusDangerText, StatusDangerBg, onNavigateOrders),
          MetricSpec("উপলব্ধ স্টক", metrics.availableStock.toString(), Icons.Rounded.Inventory2, StatusInfoText, StatusInfoBg, onNavigateStock),
        )

      val chunkSize = if (isWide) 4 else 2
      val rows = cards.chunked(chunkSize)
      items(rows) { rowItems ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          rowItems.forEach { spec ->
            StatMetricCard(
              title = spec.title,
              value = spec.value,
              icon = spec.icon,
              accentColor = spec.accentColor,
              accentBg = spec.accentBg,
              modifier = Modifier.weight(1f),
              onClick = spec.onClick,
            )
          }
          repeat(chunkSize - rowItems.size) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "সাম্প্রতিক অর্ডার",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = onNavigateReports) {
              Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("রিপোর্ট")
            }
          }
        }
      }

      if (recentOrders.isEmpty()) {
        item {
          EmptyStateCard(
            title = "এখনো কোনো অর্ডার আসেনি",
            subtitle = "প্রথমে পণ্য যোগ করুন। ক্রেতারা অর্ডার করলে এখানে দেখতে পাবেন।",
            actionLabel = "পণ্য যোগ করুন",
            onAction = onNavigateAddProduct,
          )
        }
      } else {
        items(recentOrders.take(5), key = { it.order.id }) { entry ->
          val status = OrderStatus.fromCode(entry.order.status)
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            onClick = onNavigateOrders,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${entry.order.orderNumber} • ${entry.order.customerName}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${entry.items.size}টি আইটেম • ${Formatters.formatDateTime(entry.order.createdAt)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = Formatters.formatRupees(entry.order.totalAmount),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                OrderStatusPill(status = status)
              }
            }
          }
        }
      }
    }
  }
}

private data class MetricSpec(
  val title: String,
  val value: String,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val accentColor: Color,
  val accentBg: Color,
  val onClick: (() -> Unit)?,
)

@Composable
fun AdminProductsScreen(
  products: List<ProductEntity>,
  onAddProduct: () -> Unit,
  onEditProduct: (ProductEntity) -> Unit,
  onDeleteProduct: (ProductEntity) -> Unit,
) {
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedCategory by rememberSaveable { mutableStateOf("সব") }
  var productToDelete by remember { mutableStateOf<ProductEntity?>(null) }

  val filteredProducts =
    remember(products, searchQuery, selectedCategory) {
      products.filter { prod ->
        val matchesCat = selectedCategory == "সব" || prod.category == selectedCategory
        val matchesQuery =
          searchQuery.isBlank() ||
            prod.name.contains(searchQuery, ignoreCase = true) ||
            prod.category.contains(searchQuery, ignoreCase = true)
        matchesCat && matchesQuery
      }
    }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface)
          .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("পণ্যের নাম বা ক্যাটাগরি খুঁজুন...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = "পরিষ্কার করুন")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_product_search"),
      )
      Spacer(modifier = Modifier.height(10.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val cats = listOf("সব") + StoreCategories.all
        items(cats) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            label = { Text(cat) },
          )
        }
      }
    }

    if (filteredProducts.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        EmptyStateCard(
          title = if (products.isEmpty()) "কোনো পণ্য যোগ করা হয়নি" else "কোনো পণ্য পাওয়া যায়নি",
          subtitle =
            if (products.isEmpty()) "আপনার দোকানে বিক্রির জন্য প্রথম পণ্যটি যোগ করুন।"
            else "অন্য নাম বা ক্যাটাগরি দিয়ে খুঁজে দেখুন।",
          actionLabel = if (products.isEmpty()) "পণ্য যোগ করুন" else null,
          onAction = if (products.isEmpty()) onAddProduct else null,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(filteredProducts, key = { it.id }) { prod ->
          val profit = prod.sellingPrice - prod.purchasePrice
          val isLow = prod.stock in 1..prod.lowStockThreshold
          val isOut = prod.stock <= 0

          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ProductThumbnail(
                imagePath = prod.imagePath,
                contentDescription = prod.name,
                size = 76.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = prod.name,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${prod.category} • ${prod.unit}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text(
                    text = "বিক্রয়: ${Formatters.formatRupees(prod.sellingPrice)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "ক্রয়: ${Formatters.formatRupees(prod.purchasePrice)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  val (bg, fg, label) =
                    when {
                      isOut -> Triple(StatusDangerBg, StatusDangerText, "স্টক শেষ (0)")
                      isLow -> Triple(StatusWarningBg, StatusWarningText, "কম স্টক (${prod.stock})")
                      else -> Triple(StatusSuccessBg, StatusSuccessText, "স্টক: ${prod.stock}")
                    }
                  Surface(shape = RoundedCornerShape(50), color = bg) {
                    Text(
                      text = label,
                      color = fg,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                  Text(
                    text = "লাভ: ${Formatters.formatRupees(profit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                }
              }
              Column {
                IconButton(onClick = { onEditProduct(prod) }) {
                  Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "সম্পাদনা করুন",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                IconButton(onClick = { productToDelete = prod }) {
                  Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "মুছুন",
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  productToDelete?.let { prod ->
    AlertDialog(
      onDismissRequest = { productToDelete = null },
      title = { Text("পণ্য মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
      text = { Text("আপনি কি নিশ্চিত যে '${prod.name}' পণ্যটি তালিকা থেকে মুছে ফেলতে চান?") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteProduct(prod)
            productToDelete = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("মুছুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { productToDelete = null }) { Text("বাতিল") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
  existingProduct: ProductEntity?,
  defaultLowStockThreshold: Int,
  isBusy: Boolean,
  onImportImage: suspend (android.net.Uri) -> Result<String>,
  onSaveProduct: (
    existingId: String?,
    name: String,
    category: String,
    unit: String,
    purchasePrice: Double,
    sellingPrice: Double,
    stock: Int,
    lowStockThreshold: Int,
    description: String,
    imagePath: String,
  ) -> Unit,
  onCancel: () -> Unit,
) {
  val scope = rememberCoroutineScope()
  var name by rememberSaveable(existingProduct?.id) { mutableStateOf(existingProduct?.name ?: "") }
  var category by rememberSaveable(existingProduct?.id) {
    mutableStateOf(existingProduct?.category ?: StoreCategories.all.first())
  }
  var unit by rememberSaveable(existingProduct?.id) {
    mutableStateOf(existingProduct?.unit ?: StoreCategories.units.first())
  }
  var purchasePriceText by rememberSaveable(existingProduct?.id) {
    mutableStateOf(existingProduct?.purchasePrice?.let { if (it == 0.0) "" else it.toString() } ?: "")
  }
  var sellingPriceText by rememberSaveable(existingProduct?.id) {
    mutableStateOf(existingProduct?.sellingPrice?.let { if (it == 0.0) "" else it.toString() } ?: "")
  }
  var stockText by rememberSaveable(existingProduct?.id) {
    mutableStateOf(existingProduct?.stock?.toString() ?: "")
  }
  var lowStockText by rememberSaveable(existingProduct?.id) {
    mutableStateOf((existingProduct?.lowStockThreshold ?: defaultLowStockThreshold).toString())
  }
  var description by rememberSaveable(existingProduct?.id) {
    mutableStateOf(existingProduct?.description ?: "")
  }
  var imagePath by rememberSaveable(existingProduct?.id) {
    mutableStateOf(existingProduct?.imagePath ?: "")
  }
  var imageLoading by remember { mutableStateOf(false) }
  var formError by remember { mutableStateOf<String?>(null) }

  var categoryExpanded by remember { mutableStateOf(false) }
  var unitExpanded by remember { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          imageLoading = true
          onImportImage(uri)
            .onSuccess { savedPath -> imagePath = savedPath }
            .onFailure { formError = it.message ?: "ছবি যোগ করা যায়নি" }
          imageLoading = false
        }
      }
    }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = if (existingProduct == null) "নতুন পণ্য যোগ করুন" else "পণ্য সম্পাদনা করুন",
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Bold,
    )

    // Image Picker Card
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier =
        Modifier.fillMaxWidth().clickable {
          photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (imagePath.isNotBlank()) {
          ProductThumbnail(
            imagePath = imagePath,
            contentDescription = "নির্বাচিত পণ্যের ছবি",
            size = 84.dp,
          )
        } else {
          Box(
            modifier =
              Modifier.size(84.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center,
          ) {
            if (imageLoading) {
              CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else {
              Icon(
                imageVector = Icons.Rounded.AddPhotoAlternate,
                contentDescription = "ছবি আপলোড",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
              )
            }
          }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (imagePath.isBlank()) "পণ্যের ছবি আপলোড করুন" else "ছবি পরিবর্তন করুন",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "গ্যালারি থেকে পরিষ্কার পণ্যের ছবি বেছে নিন",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (imagePath.isNotBlank()) {
            TextButton(
              onClick = { imagePath = "" },
              contentPadding = PaddingValues(0.dp),
            ) {
              Text("ছবি সরান", color = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }

    OutlinedTextField(
      value = name,
      onValueChange = {
        name = it
        formError = null
      },
      label = { Text("পণ্যের নাম *") },
      placeholder = { Text("যেমন: মিনিকেট চাল / তাজা আলু") },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().testTag("product_name_input"),
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      ExposedDropdownMenuBox(
        expanded = categoryExpanded,
        onExpandedChange = { categoryExpanded = !categoryExpanded },
        modifier = Modifier.weight(1.3f),
      ) {
        OutlinedTextField(
          value = category,
          onValueChange = {},
          readOnly = true,
          label = { Text("ক্যাটাগরি") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = categoryExpanded,
          onDismissRequest = { categoryExpanded = false },
        ) {
          StoreCategories.all.forEach { cat ->
            DropdownMenuItem(
              text = { Text(cat) },
              onClick = {
                category = cat
                categoryExpanded = false
              },
            )
          }
        }
      }

      ExposedDropdownMenuBox(
        expanded = unitExpanded,
        onExpandedChange = { unitExpanded = !unitExpanded },
        modifier = Modifier.weight(1f),
      ) {
        OutlinedTextField(
          value = unit,
          onValueChange = {},
          readOnly = true,
          label = { Text("একক") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(
          expanded = unitExpanded,
          onDismissRequest = { unitExpanded = false },
        ) {
          StoreCategories.units.forEach { u ->
            DropdownMenuItem(
              text = { Text(u) },
              onClick = {
                unit = u
                unitExpanded = false
              },
            )
          }
        }
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(
        value = purchasePriceText,
        onValueChange = {
          purchasePriceText = it.filter { ch -> ch.isDigit() || ch == '.' }
          formError = null
        },
        label = { Text("ক্রয় মূল্য (₹) *") },
        prefix = { Text("₹") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1f).testTag("product_purchase_price_input"),
      )
      OutlinedTextField(
        value = sellingPriceText,
        onValueChange = {
          sellingPriceText = it.filter { ch -> ch.isDigit() || ch == '.' }
          formError = null
        },
        label = { Text("বিক্রয় মূল্য (₹) *") },
        prefix = { Text("₹") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1f).testTag("product_selling_price_input"),
      )
    }

    val pPrice = purchasePriceText.toDoubleOrNull() ?: 0.0
    val sPrice = sellingPriceText.toDoubleOrNull() ?: 0.0
    if (sPrice > 0) {
      val unitProfit = sPrice - pPrice
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (unitProfit >= 0) StatusSuccessBg else StatusDangerBg,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "প্রতি $unit লাভ: ${Formatters.formatRupees(unitProfit)}",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = if (unitProfit >= 0) StatusSuccessText else StatusDangerText,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(
        value = stockText,
        onValueChange = {
          stockText = it.filter { ch -> ch.isDigit() }
          formError = null
        },
        label = { Text("উপলব্ধ স্টক *") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1f).testTag("product_stock_input"),
      )
      OutlinedTextField(
        value = lowStockText,
        onValueChange = { lowStockText = it.filter { ch -> ch.isDigit() } },
        label = { Text("কম স্টক সীমা") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1f),
      )
    }

    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text("পণ্যের বিবরণ (ঐচ্ছিক)") },
      minLines = 2,
      maxLines = 4,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth(),
    )

    if (!formError.isNullOrBlank()) {
      Text(
        text = formError.orEmpty(),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedButton(
        onClick = onCancel,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1f).height(50.dp),
      ) {
        Text("বাতিল")
      }
      Button(
        onClick = {
          val purchase = purchasePriceText.toDoubleOrNull()
          val selling = sellingPriceText.toDoubleOrNull()
          val stock = stockText.toIntOrNull()
          val lowStock = lowStockText.toIntOrNull() ?: defaultLowStockThreshold
          when {
            name.isBlank() -> formError = "পণ্যের নাম দিন"
            purchase == null || purchase < 0 -> formError = "সঠিক ক্রয় মূল্য দিন"
            selling == null || selling <= 0 -> formError = "সঠিক বিক্রয় মূল্য দিন"
            stock == null || stock < 0 -> formError = "সঠিক স্টক সংখ্যা দিন"
            else ->
              onSaveProduct(
                existingProduct?.id,
                name,
                category,
                unit,
                purchase,
                selling,
                stock,
                lowStock,
                description,
                imagePath,
              )
          }
        },
        enabled = !isBusy && !imageLoading,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(1.5f).height(50.dp).testTag("save_product_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
          Text(
            text = if (existingProduct == null) "পণ্য সংরক্ষণ করুন" else "আপডেট করুন",
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}
