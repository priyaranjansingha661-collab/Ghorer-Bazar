package com.example.ui.screens.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerText
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessText
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningText
import com.example.util.Formatters

private data class HomeCategorySpec(
  val label: String,
  val drawableRes: Int? = null,
)

private val HomeCategoryItems =
  listOf(
    HomeCategorySpec("সব পণ্য", drawableRes = null),
    HomeCategorySpec("আলু", R.drawable.img_cat_potato_1796869479339),
    HomeCategorySpec("সবজি", R.drawable.img_cat_vegetables_1796869479421),
    HomeCategorySpec("শাক", R.drawable.img_cat_leafy_greens_1796869480871),
    HomeCategorySpec("ফল", R.drawable.img_cat_fruits_1796869482369),
    HomeCategorySpec("অন্যান্য", R.drawable.img_cat_others_1796869481209),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeScreen(
  products: List<ProductEntity>,
  cartMap: Map<Long, Int>,
  cartCount: Int,
  settings: StoreSettingsEntity,
  selectedCategory: String,
  searchQuery: String,
  onSelectCategory: (String) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onAdjustCart: (ProductEntity, Int) -> Unit,
  onOpenCart: () -> Unit,
) {
  var detailProduct by remember { mutableStateOf<ProductEntity?>(null) }

  val filteredProducts =
    remember(products, selectedCategory, searchQuery) {
      val cleanQuery = searchQuery.trim()
      products.filter { prod ->
        val matchesCategory = StoreCategories.matchesHomeCategory(prod, selectedCategory)
        val matchesQuery =
          cleanQuery.isBlank() ||
            prod.name.contains(cleanQuery, ignoreCase = true) ||
            prod.category.contains(cleanQuery, ignoreCase = true) ||
            prod.description.contains(cleanQuery, ignoreCase = true)
        matchesCategory && matchesQuery
      }
    }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    val columns = if (maxWidth >= 680.dp) 3 else 2

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      // 1. Dark Green Header Bar ("ঘরের বাজার" + Top-Right Cart Icon)
      item {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(GreenPrimary)
              .statusBarsPadding()
              .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "ঘরের বাজার",
              fontSize = 22.sp,
              fontWeight = FontWeight.Bold,
              color = PureWhite,
            )

            IconButton(
              onClick = onOpenCart,
              modifier = Modifier.size(48.dp).testTag("top_cart_button"),
            ) {
              BadgedBox(
                badge = {
                  if (cartCount > 0) {
                    Badge(
                      containerColor = Color(0xFFFDD835),
                      contentColor = Color(0xFF10241A),
                    ) {
                      Text(cartCount.toString(), fontWeight = FontWeight.Bold)
                    }
                  }
                }
              ) {
                Icon(
                  imageVector = Icons.Rounded.ShoppingCart,
                  contentDescription = "কার্ট দেখুন",
                  tint = PureWhite,
                  modifier = Modifier.size(26.dp),
                )
              }
            }
          }
        }
      }

      // 2. White Top Strip: Rounded Search Bar + Horizontal Scrollable Category Circles
      item {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(PureWhite)
              .padding(top = 12.dp, bottom = 10.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(28.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, Color(0xFFE0E4E1)),
            shadowElevation = 1.dp,
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(min = 52.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "খুঁজুন",
                tint = Color(0xFF4B554E),
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (searchQuery.isEmpty()) {
                  Text(
                    text = "সবজি বা ফলের নাম খুঁজুন",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF6B746E),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                BasicTextField(
                  value = searchQuery,
                  onValueChange = onSearchQueryChange,
                  singleLine = true,
                  textStyle =
                    TextStyle(
                      color = Color(0xFF1A211C),
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Medium,
                    ),
                  cursorBrush = SolidColor(GreenPrimary),
                  modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
                )
              }
              if (searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { onSearchQueryChange("") },
                  modifier = Modifier.size(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "খোঁজা পরিষ্কার করুন",
                    tint = Color(0xFF4B554E),
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            items(HomeCategoryItems, key = { it.label }) { item ->
              val isSelected = selectedCategory == item.label
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier =
                  Modifier.width(68.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectCategory(item.label) }
                    .padding(vertical = 2.dp)
                    .testTag("home_category_${item.label}"),
              ) {
                if (item.drawableRes == null) {
                  Box(
                    modifier =
                      Modifier.size(60.dp)
                        .clip(CircleShape)
                        .background(GreenPrimary)
                        .border(
                          width = if (isSelected) 2.5.dp else 0.dp,
                          color = if (isSelected) Color(0xFFA5D6A7) else Color.Transparent,
                          shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.GridView,
                      contentDescription = item.label,
                      tint = PureWhite,
                      modifier = Modifier.size(28.dp),
                    )
                  }
                } else {
                  Box(
                    modifier =
                      Modifier.size(60.dp)
                        .clip(CircleShape)
                        .background(PureWhite)
                        .border(
                          width = if (isSelected) 2.dp else 1.dp,
                          color = if (isSelected) GreenPrimary else Color(0xFFDCE3DD),
                          shape = CircleShape,
                        )
                        .padding(3.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Image(
                      painter = painterResource(id = item.drawableRes),
                      contentDescription = item.label,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                  }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = item.label,
                  fontSize = 13.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  color = if (isSelected) GreenPrimary else Color(0xFF262D28),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }
      }

      // 3. Editable Green Promotional Banner + Pager Dots
      if (settings.promoBannerEnabled && settings.promoBannerTitle.isNotBlank()) {
        item {
          Column(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            PromotionalOfferBanner(
              title = settings.promoBannerTitle,
              subtitle = settings.promoBannerSubtitle,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFC5CCC7))
              )
              Box(
                modifier =
                  Modifier.width(18.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(GreenPrimary)
              )
            }
          }
        }
      } else {
        item { Spacer(modifier = Modifier.height(8.dp)) }
      }

      // 4. Section Header Row ("সব পণ্য" on left, "0টি পণ্য" / count on right)
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = selectedCategory,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1A211C),
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (selectedCategory != "সব পণ্য" || searchQuery.isNotBlank()) {
              TextButton(
                onClick = {
                  onSelectCategory("সব পণ্য")
                  onSearchQueryChange("")
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
              ) {
                Text("সব দেখুন", fontWeight = FontWeight.SemiBold)
              }
              Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
              text = "${filteredProducts.size}টি পণ্য",
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
              color = Color(0xFF6B746E),
              modifier = Modifier.testTag("home_product_count"),
            )
          }
        }
      }

      // 5. Two-Column Product Grid or Clean Empty State
      if (products.isEmpty()) {
        item {
          EmptyStateCard(
            title = "এখনও কোনো পণ্য যোগ করা হয়নি।",
            subtitle = "নতুন তাজা পণ্য যোগ হলে এখানে দেখা যাবে।",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          )
        }
      } else if (filteredProducts.isEmpty()) {
        item {
          EmptyStateCard(
            title = "কোনো পণ্য পাওয়া যায়নি",
            subtitle = "অন্য নাম বা ক্যাটাগরি দিয়ে আবার খুঁজে দেখুন।",
            actionLabel = "সব পণ্য দেখুন",
            onAction = {
              onSelectCategory("সব পণ্য")
              onSearchQueryChange("")
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          )
        }
      } else {
        val rows = filteredProducts.chunked(columns)
        items(rows) { rowProducts ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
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
          modifier = Modifier.fillMaxWidth().height(210.dp),
        )
        Text(prod.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
          text = "${prod.category} • ${prod.unit}",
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
                  else -> "আরও ১টি যোগ করুন ($qtyInCart)"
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
private fun PromotionalOfferBanner(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth().testTag("promo_offer_banner"),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, Color(0xFFB4C834).copy(alpha = 0.7f)),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.horizontalGradient(
              colors = listOf(Color(0xFF1E6524), Color(0xFF2E7D32))
            )
          )
    ) {
      Canvas(modifier = Modifier.matchParentSize()) {
        drawCircle(
          color = Color.White.copy(alpha = 0.05f),
          radius = size.height * 0.8f,
          center = Offset(size.width * 0.9f, size.height * 0.25f),
        )
      }

      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.LocalOffer,
            contentDescription = "বিশেষ অফার",
            tint = Color(0xFFFDD835),
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFDD835),
          )
        }
        if (subtitle.isNotBlank()) {
          Text(
            text = subtitle,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = PureWhite,
          )
        }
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
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = PureWhite),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, Color(0xFFEAEFEA)),
    onClick = onClickCard,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
      Box {
        ProductThumbnail(
          imagePath = product.imagePath,
          contentDescription = product.name,
          modifier = Modifier.fillMaxWidth().height(124.dp),
          cornerRadius = 10.dp,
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

      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = product.name,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF1A211C),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = product.unit,
        fontSize = 13.sp,
        color = Color(0xFF6B746E),
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(10.dp))

      if (qtyInCart <= 0) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = Formatters.formatRupees(product.sellingPrice),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1A211C),
          )
          OutlinedButton(
            onClick = onAdd,
            enabled = product.stock > 0,
            shape = RoundedCornerShape(8.dp),
            border =
              BorderStroke(
                width = 1.5.dp,
                color = if (product.stock > 0) GreenPrimary else Color(0xFFC5CCC7),
              ),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor = PureWhite,
                contentColor = GreenPrimary,
              ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier.height(34.dp).testTag("add_to_cart_${product.id}"),
          ) {
            Text(
              text = if (product.stock > 0) "যোগ করুন" else "স্টক শেষ",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = Formatters.formatRupees(product.sellingPrice),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = GreenPrimary,
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = GreenPrimary,
            modifier = Modifier.height(34.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = "কমান", tint = PureWhite, modifier = Modifier.size(16.dp))
              }
              Text(
                text = qtyInCart.toString(),
                color = PureWhite,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
              IconButton(
                onClick = onAdd,
                enabled = qtyInCart < product.stock,
                modifier = Modifier.size(28.dp),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "বাড়ান", tint = PureWhite, modifier = Modifier.size(16.dp))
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
  isGuest: Boolean = false,
  onRequireLogin: () -> Unit = {},
) {
  if (isGuest) {
    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      EmptyStateCard(
        title = "আপনার অর্ডার দেখতে লগইন করুন",
        subtitle = "মোবাইল OTP বা Google অ্যাকাউন্ট দিয়ে লগইন করলে আপনার সব অর্ডার ও লাইভ ডেলিভারি স্ট্যাটাস দেখতে পাবেন।",
        actionLabel = "লগইন করুন",
        onAction = onRequireLogin,
      )
    }
    return
  }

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
fun CustomerContactScreen(
  customer: CustomerEntity?,
  settings: StoreSettingsEntity,
  orderCount: Int,
  onSaveProfile: (name: String, phone: String, address: String) -> Unit,
  onGoToOrders: () -> Unit,
  onLogout: () -> Unit,
  isGuest: Boolean = false,
  onRequireLogin: () -> Unit = {},
) {
  var name by rememberSaveable(customer?.id, customer?.name) { mutableStateOf(customer?.name ?: "") }
  var phone by rememberSaveable(customer?.id, customer?.phone) { mutableStateOf(customer?.phone ?: "") }
  var address by rememberSaveable(customer?.id, customer?.address) { mutableStateOf(customer?.address ?: "") }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Store Contact Information Card
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "দোকানের সাথে যোগাযোগ",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(36.dp)) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Rounded.Phone, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(18.dp))
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text("সহায়তা ও অর্ডার ফোন", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = if (settings.storePhone.isNotBlank()) "+91 ${settings.storePhone}" else "ঘরের বাজার কাস্টমার কেয়ার",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(36.dp)) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(18.dp))
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text("দোকানের ঠিকানা", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = settings.storeAddress.ifBlank { "ঘরের বাজার, তাজা গ্রোসারি স্টোর" },
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(36.dp)) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = GreenPrimary, modifier = Modifier.size(18.dp))
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text("ডেলিভারি তথ্য", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text =
                if (settings.deliveryCharge <= 0.0) "সম্পূর্ণ ফ্রি হোম ডেলিভারি"
                else "${Formatters.formatRupees(settings.freeDeliveryAbove)}+ অর্ডারে ফ্রি ডেলিভারি (চার্জ ${Formatters.formatRupees(settings.deliveryCharge)})",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    if (isGuest) {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("ক্রেতা অ্যাকাউন্ট", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = "অর্ডার দিতে, কার্টে পণ্য রাখতে এবং ডেলিভারি ঠিকানা সংরক্ষণ করতে মোবাইল OTP বা Google অ্যাকাউন্ট দিয়ে লগইন করুন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = onRequireLogin,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("guest_login_button"),
          ) {
            Text("লগইন / অ্যাকাউন্ট খুলুন", fontWeight = FontWeight.Bold)
          }
        }
      }
      return@Column
    }

    // Customer Account Summary Card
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

    // Customer Profile & Default Address Editor
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("আমার প্রোফাইল ও ডেলিভারি ঠিকানা", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
          onValueChange = { phone = it.filter { c -> c.isDigit() }.take(13) },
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
