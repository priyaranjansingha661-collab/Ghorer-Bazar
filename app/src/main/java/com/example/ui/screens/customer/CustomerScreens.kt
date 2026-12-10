package com.example.ui.screens.customer

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CartItemWithProduct
import com.example.data.local.CustomerEntity
import com.example.data.local.OrderStatus
import com.example.data.local.OrderWithItems
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.ProductEntity
import com.example.data.local.StoreCategories
import com.example.data.local.StoreSettingsEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.GreenSecondary
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerText
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessText
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningText
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeScreen(
  products: List<ProductEntity>,
  cartMap: Map<Long, Int>,
  settings: StoreSettingsEntity,
  selectedCategory: String,
  onSelectCategory: (String) -> Unit,
  onOpenSearch: () -> Unit,
  onAdjustCart: (ProductEntity, Int) -> Unit,
  onOpenCart: () -> Unit,
) {
  var detailProduct by remember { mutableStateOf<ProductEntity?>(null) }

  val filteredProducts =
    remember(products, selectedCategory) {
      if (selectedCategory == "সব") products
      else products.filter { it.category == selectedCategory }
    }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val columns = if (maxWidth >= 680.dp) 3 else 2

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        // Clickable search bar opening dedicated Search tab
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          shadowElevation = 1.dp,
          modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSearch).testTag("home_search_bar"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = "পণ্য খুঁজুন",
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "তাজা সবজি, চাল, ডাল, মসলা খুঁজুন...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      item {
        // Fresh Grocery Hero Card
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(GreenPrimary, GreenSecondary)))
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1.2f)) {
                Text(
                  text = "ঘরের বাজার",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = "প্রতিদিন তাজা বাজার সরাসরি আপনার দোরগোড়ায়",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.92f),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.2f)) {
                  Text(
                    text =
                      if (settings.deliveryCharge <= 0) "ফ্রি ডেলিভারি উপলব্ধ"
                      else "${Formatters.formatRupees(settings.freeDeliveryAbove)}+ অর্ডারে ফ্রি ডেলিভারি",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(10.dp))
              Image(
                painter = painterResource(id = R.drawable.img_hero_grocery),
                contentDescription = "ঘরের বাজার ব্যানার",
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier.weight(1f)
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp)),
              )
            }
          }
        }
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val categories = listOf("সব") + StoreCategories.all
          items(categories) { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { onSelectCategory(cat) },
              label = { Text(cat) },
            )
          }
        }
      }

      if (filteredProducts.isEmpty()) {
        item {
          EmptyStateCard(
            title =
              if (products.isEmpty()) "দোকানে এখনো কোনো পণ্য যোগ করা হয়নি"
              else "'$selectedCategory' ক্যাটাগরিতে কোনো পণ্য নেই",
            subtitle =
              if (products.isEmpty()) "দোকান মালিক (অ্যাডমিন) পণ্য যোগ করলেই সেগুলো এখানে দেখতে পাবেন।"
              else "অন্য ক্যাটাগরি বেছে দেখুন।",
          )
        }
      } else {
        val rows = filteredProducts.chunked(columns)
        items(rows) { rowProducts ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            rowProducts.forEach { product ->
              CustomerProductCard(
                product = product,
                qtyInCart = cartMap[product.id] ?: 0,
                onClickCard = { detailProduct = product },
                onAdd = { onAdjustCart(product, 1) },
                onRemove = { onAdjustCart(product, -1) },
                modifier = Modifier.weight(1f),
              )
            }
            repeat(columns - rowProducts.size) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }
  }

  detailProduct?.let { prod ->
    val qtyInCart = cartMap[prod.id] ?: 0
    ModalBottomSheet(onDismissRequest = { detailProduct = null }) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ProductThumbnail(
          imagePath = prod.imagePath,
          contentDescription = prod.name,
          modifier = Modifier.fillMaxWidth().height(200.dp),
        )
        Text(prod.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
          text = "${prod.category} • প্রতি ${prod.unit}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = Formatters.formatRupees(prod.sellingPrice),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          StockBadge(stock = prod.stock, lowThreshold = prod.lowStockThreshold, unit = prod.unit)
        }
        if (prod.description.isNotBlank()) {
          Text(prod.description, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          Button(
            onClick = { onAdjustCart(prod, 1) },
            enabled = prod.stock > 0 && qtyInCart < prod.stock,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(50.dp),
          ) {
            Text(
              text =
                when {
                  prod.stock <= 0 -> "স্টক শেষ"
                  qtyInCart == 0 -> "কার্টে যোগ করুন"
                  else -> "কার্টে আরও ১টি যোগ করুন ($qtyInCart)"
                },
              fontWeight = FontWeight.SemiBold,
            )
          }
          if (qtyInCart > 0) {
            OutlinedButton(
              onClick = {
                detailProduct = null
                onOpenCart()
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.height(50.dp),
            ) {
              Text("কার্ট দেখুন")
            }
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }
}

@Composable
fun CustomerProductCard(
  product: ProductEntity,
  qtyInCart: Int,
  onClickCard: () -> Unit,
  onAdd: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
    onClick = onClickCard,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
      Box {
        ProductThumbnail(
          imagePath = product.imagePath,
          contentDescription = product.name,
          modifier = Modifier.fillMaxWidth().height(118.dp),
        )
        if (product.stock <= 0) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = StatusDangerBg,
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
          ) {
            Text(
              text = "স্টক শেষ",
              color = StatusDangerText,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        } else if (product.stock <= product.lowStockThreshold) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = StatusWarningBg,
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
          ) {
            Text(
              text = "মাত্র ${product.stock}টি",
              color = StatusWarningText,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = product.name,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${product.category} • ${product.unit}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = Formatters.formatRupees(product.sellingPrice),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )

        if (qtyInCart <= 0) {
          Button(
            onClick = onAdd,
            enabled = product.stock > 0,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.height(34.dp).testTag("add_to_cart_${product.id}"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "কার্টে যোগ", modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(2.dp))
            Text("যোগ", style = MaterialTheme.typography.labelMedium)
          }
        } else {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = "কমান", tint = Color.White, modifier = Modifier.size(16.dp))
              }
              Text(
                text = qtyInCart.toString(),
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              IconButton(
                onClick = onAdd,
                enabled = qtyInCart < product.stock,
                modifier = Modifier.size(32.dp),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "বাড়ান", tint = Color.White, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StockBadge(stock: Int, lowThreshold: Int, unit: String) {
  val (bg, fg, label) =
    when {
      stock <= 0 -> Triple(StatusDangerBg, StatusDangerText, "স্টক শেষ")
      stock <= lowThreshold -> Triple(StatusWarningBg, StatusWarningText, "মাত্র $stock $unit বাকি")
      else -> Triple(StatusSuccessBg, StatusSuccessText, "উপলব্ধ ($stock $unit)")
    }
  Surface(shape = RoundedCornerShape(50), color = bg) {
    Text(
      text = label,
      color = fg,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun CustomerCategoriesScreen(
  products: List<ProductEntity>,
  onPickCategory: (String) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Text(
        text = "পণ্যের ক্যাটাগরি",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "পছন্দের ক্যাটাগরি বেছে কেনাকাটা করুন",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(6.dp))
    }

    val rows = StoreCategories.all.chunked(2)
    items(rows) { pair ->
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        pair.forEach { cat ->
          val count = products.count { it.category == cat }
          Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            onClick = { onPickCategory(cat) },
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Icons.Rounded.Category, contentDescription = cat, tint = MaterialTheme.colorScheme.primary)
                }
              }
              Spacer(modifier = Modifier.height(10.dp))
              Text(cat, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(
                text = "$count টি পণ্য",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
      }
    }
  }
}

@Composable
fun CustomerSearchScreen(
  products: List<ProductEntity>,
  cartMap: Map<Long, Int>,
  onAdjustCart: (ProductEntity, Int) -> Unit,
) {
  var query by rememberSaveable { mutableStateOf("") }
  var inStockOnly by rememberSaveable { mutableStateOf(false) }

  val matches =
    remember(products, query, inStockOnly) {
      products.filter { prod ->
        val qOk =
          query.isBlank() ||
            prod.name.contains(query, ignoreCase = true) ||
            prod.category.contains(query, ignoreCase = true) ||
            prod.description.contains(query, ignoreCase = true)
        val stockOk = !inStockOnly || prod.stock > 0
        qOk && stockOk
      }
    }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("পণ্যের নাম লিখুন...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { query = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = "পরিষ্কার")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("customer_search_input"),
      )
      FilterChip(
        selected = inStockOnly,
        onClick = { inStockOnly = !inStockOnly },
        label = { Text("শুধুমাত্র স্টকে থাকা পণ্য") },
      )
    }

    if (matches.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        EmptyStateCard(
          title = "কোনো পণ্য পাওয়া যায়নি",
          subtitle = "অন্য নাম বা শব্দ দিয়ে আবার খুঁজে দেখুন।",
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(matches, key = { it.id }) { prod ->
          val qty = cartMap[prod.id] ?: 0
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ProductThumbnail(imagePath = prod.imagePath, contentDescription = prod.name, size = 64.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = "${prod.category} • ${prod.unit}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = Formatters.formatRupees(prod.sellingPrice),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              if (qty <= 0) {
                Button(
                  onClick = { onAdjustCart(prod, 1) },
                  enabled = prod.stock > 0,
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text(if (prod.stock > 0) "যোগ" else "শেষ")
                }
              } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(onClick = { onAdjustCart(prod, -1) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "কমান")
                  }
                  Text("$qty", fontWeight = FontWeight.Bold)
                  IconButton(
                    onClick = { onAdjustCart(prod, 1) },
                    enabled = qty < prod.stock,
                  ) {
                    Icon(Icons.Rounded.Add, contentDescription = "বাড়ান", tint = MaterialTheme.colorScheme.primary)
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
fun CustomerCartScreen(
  cartItems: List<CartItemWithProduct>,
  settings: StoreSettingsEntity,
  isBusy: Boolean,
  onAdjustCart: (ProductEntity, Int) -> Unit,
  onRemoveItem: (Long) -> Unit,
  onProceedToCheckout: () -> Unit,
  onBrowseShop: () -> Unit,
) {
  if (cartItems.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      EmptyStateCard(
        title = "আপনার কার্ট খালি",
        subtitle = "তাজা গ্রোসারি ও নিত্যপ্রয়োজনীয় পণ্য কার্টে যোগ করুন।",
        actionLabel = "বাজার দেখুন",
        onAction = onBrowseShop,
      )
    }
    return
  }

  val subtotal = cartItems.sumOf { it.product.sellingPrice * it.cartItem.quantity }
  val deliveryFee =
    if (subtotal >= settings.freeDeliveryAbove || settings.deliveryCharge <= 0.0) 0.0
    else settings.deliveryCharge
  val grandTotal = subtotal + deliveryFee

  Column(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(cartItems, key = { it.cartItem.id }) { entry ->
        val prod = entry.product
        val qty = entry.cartItem.quantity
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ProductThumbnail(imagePath = prod.imagePath, contentDescription = prod.name, size = 64.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(
                text = "${Formatters.formatRupees(prod.sellingPrice)} / ${prod.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = Formatters.formatRupees(prod.sellingPrice * qty),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { onAdjustCart(prod, -1) }) {
                Icon(Icons.Rounded.Remove, contentDescription = "কমান")
              }
              Text("$qty", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              IconButton(
                onClick = { onAdjustCart(prod, 1) },
                enabled = qty < prod.stock,
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "বাড়ান", tint = MaterialTheme.colorScheme.primary)
              }
              IconButton(onClick = { onRemoveItem(entry.cartItem.id) }) {
                Icon(Icons.Rounded.Delete, contentDescription = "সরান", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }

    // Bottom Checkout Bar
    Surface(
      shadowElevation = 8.dp,
      color = MaterialTheme.colorScheme.surface,
      shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("পণ্যের মূল্য", style = MaterialTheme.typography.bodyMedium)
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("সর্বমোট", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = Formatters.formatRupees(grandTotal),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Button(
          onClick = onProceedToCheckout,
          enabled = !isBusy,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("proceed_checkout_button"),
        ) {
          Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("চেকআউট করুন (${Formatters.formatRupees(grandTotal)})", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@Composable
fun CustomerOrdersScreen(
  orders: List<OrderWithItems>,
  onCancelOrder: (Long) -> Unit,
  onBrowseShop: () -> Unit,
) {
  if (orders.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      EmptyStateCard(
        title = "এখনো কোনো অর্ডার নেই",
        subtitle = "আপনার প্রথম গ্রোসারি অর্ডার দিন এবং এখান থেকে লাইভ স্ট্যাটাস ট্র্যাক করুন।",
        actionLabel = "বাজার দেখুন",
        onAction = onBrowseShop,
      )
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    items(orders, key = { it.order.id }) { entry ->
      val order = entry.order
      val status = OrderStatus.fromCode(order.status)
      val payMethod = PaymentMethod.fromCode(order.paymentMethod)
      val payStatus = PaymentStatus.fromCode(order.paymentStatus)

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(order.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(
                text = Formatters.formatDateTime(order.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OrderStatusPill(status = status)
          }

          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PaymentMethodBadge(method = payMethod)
            PaymentStatusPill(status = payStatus)
          }
          if (order.paymentReference.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "পেমেন্ট রেফারেন্স (UTR): ${order.paymentReference}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(modifier = Modifier.height(10.dp))
          OrderProgressStepper(status = status)
          Spacer(modifier = Modifier.height(10.dp))

          entry.items.forEach { item ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${item.productName} × ${item.quantity} ${item.productUnit}", style = MaterialTheme.typography.bodySmall)
              Text(Formatters.formatRupees(item.sellingPrice * item.quantity), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
          }

          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ঠিকানা: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = Formatters.formatRupees(order.totalAmount),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          if (status == OrderStatus.PENDING) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = { onCancelOrder(order.id) },
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("অর্ডার বাতিল করুন")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OrderProgressStepper(status: OrderStatus) {
  if (status == OrderStatus.CANCELLED) {
    Surface(shape = RoundedCornerShape(10.dp), color = StatusDangerBg, modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "এই অর্ডারটি বাতিল করা হয়েছে",
        color = StatusDangerText,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      )
    }
    return
  }
  val steps =
    listOf(
      OrderStatus.PENDING,
      OrderStatus.ACCEPTED,
      OrderStatus.PROCESSING,
      OrderStatus.SHIPPED,
      OrderStatus.DELIVERED,
    )
  val activeIndex = steps.indexOf(status).coerceAtLeast(0)
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    steps.forEachIndexed { idx, step ->
      val reached = idx <= activeIndex
      Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(5.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(
                if (reached) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
              )
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = step.labelBn,
          style = MaterialTheme.typography.labelSmall,
          color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun CustomerAccountScreen(
  customer: CustomerEntity?,
  orderCount: Int,
  onSaveProfile: (name: String, phone: String, address: String) -> Unit,
  onGoToOrders: () -> Unit,
  onLogout: () -> Unit,
) {
  var name by rememberSaveable(customer?.id, customer?.name) { mutableStateOf(customer?.name ?: "") }
  var phone by rememberSaveable(customer?.id, customer?.phone) { mutableStateOf(customer?.phone ?: "") }
  var address by rememberSaveable(customer?.id, customer?.address) { mutableStateOf(customer?.address ?: "") }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(54.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(customer?.name ?: "ক্রেতা", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text =
              if (customer?.authMethod == "GOOGLE") "Google অ্যাকাউন্ট (${customer.email})"
              else "মোবাইল OTP (+91 ${customer?.phone.orEmpty()})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
          Text(
            text = "$orderCount অর্ডার",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("প্রোফাইল ও ডেলিভারি ঠিকানা", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("পূর্ণ নাম") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
          label = { Text("মোবাইল নম্বর") },
          prefix = { Text("+91 ") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          label = { Text("ডিফল্ট ডেলিভারি ঠিকানা") },
          minLines = 2,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = { onSaveProfile(name, phone, address) },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("প্রোফাইল সংরক্ষণ করুন")
        }
      }
    }

    OutlinedButton(
      onClick = onGoToOrders,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
      Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text("আমার অর্ডার ইতিহাস দেখুন")
    }

    Button(
      onClick = onLogout,
      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("customer_logout_button"),
    ) {
      Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text("লগআউট করুন", fontWeight = FontWeight.SemiBold)
    }
  }
}
