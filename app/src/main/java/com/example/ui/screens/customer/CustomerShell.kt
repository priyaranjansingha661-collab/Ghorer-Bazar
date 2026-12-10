package com.example.ui.screens.customer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BrandHeaderTitle
import com.example.ui.viewmodel.StoreViewModel

enum class CustomerDest(val labelBn: String, val icon: ImageVector) {
  HOME("হোম", Icons.Rounded.Home),
  CATEGORIES("ক্যাটাগরি", Icons.Rounded.Category),
  SEARCH("খুঁজুন", Icons.Rounded.Search),
  CART("কার্ট", Icons.Rounded.ShoppingCart),
  ORDERS("অর্ডার", Icons.Rounded.ReceiptLong),
  ACCOUNT("অ্যাকাউন্ট", Icons.Rounded.AccountCircle),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerShell(viewModel: StoreViewModel) {
  val products by viewModel.allProducts.collectAsStateWithLifecycle()
  val cartItems by viewModel.customerCart.collectAsStateWithLifecycle()
  val orders by viewModel.customerOrders.collectAsStateWithLifecycle()
  val customer by viewModel.currentCustomer.collectAsStateWithLifecycle()
  val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
  val cartCount by viewModel.cartItemCount.collectAsStateWithLifecycle()
  val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(uiMessage) {
    if (!uiMessage.isNullOrBlank()) {
      snackbarHostState.showSnackbar(uiMessage.orEmpty())
      viewModel.clearMessage()
    }
  }

  var currentDest by rememberSaveable { mutableStateOf(CustomerDest.HOME) }
  var selectedCategory by rememberSaveable { mutableStateOf("সব") }
  var isCheckingOut by rememberSaveable { mutableStateOf(false) }
  var confirmedOrderNum by rememberSaveable { mutableStateOf<String?>(null) }

  BackHandler(enabled = isCheckingOut || currentDest != CustomerDest.HOME) {
    if (isCheckingOut) {
      isCheckingOut = false
    } else {
      currentDest = CustomerDest.HOME
    }
  }

  val cartMap = remember(cartItems) { cartItems.associate { it.product.id to it.cartItem.quantity } }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (isExpanded) {
        NavigationRail(modifier = Modifier.fillMaxHeight()) {
          Spacer(modifier = Modifier.height(12.dp))
          CustomerDest.entries.forEach { dest ->
            NavigationRailItem(
              selected = currentDest == dest,
              onClick = {
                isCheckingOut = false
                currentDest = dest
              },
              icon = {
                BadgedBox(
                  badge = {
                    if (dest == CustomerDest.CART && cartCount > 0) {
                      Badge { Text(cartCount.toString()) }
                    }
                  }
                ) {
                  Icon(dest.icon, contentDescription = dest.labelBn)
                }
              },
              label = { Text(dest.labelBn) },
            )
          }
        }
      }

      Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
          TopAppBar(
            title = {
              BrandHeaderTitle(
                subtitle = if (isCheckingOut) "চেকআউট ও পেমেন্ট" else currentDest.labelBn
              )
            },
            actions = {
              IconButton(
                onClick = {
                  isCheckingOut = false
                  currentDest = CustomerDest.SEARCH
                },
                modifier = Modifier.testTag("top_search_button"),
              ) {
                Icon(Icons.Rounded.Search, contentDescription = "পণ্য খুঁজুন")
              }
              IconButton(
                onClick = {
                  isCheckingOut = false
                  currentDest = CustomerDest.CART
                },
                modifier = Modifier.testTag("top_cart_button"),
              ) {
                BadgedBox(
                  badge = {
                    if (cartCount > 0) {
                      Badge { Text(cartCount.toString()) }
                    }
                  }
                ) {
                  Icon(Icons.Rounded.ShoppingCart, contentDescription = "কার্ট")
                }
              }
            },
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
              ),
          )
        },
        bottomBar = {
          if (!isExpanded && !isCheckingOut) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
              val bottomTabs =
                listOf(
                  CustomerDest.HOME,
                  CustomerDest.CATEGORIES,
                  CustomerDest.CART,
                  CustomerDest.ORDERS,
                  CustomerDest.ACCOUNT,
                )
              bottomTabs.forEach { dest ->
                NavigationBarItem(
                  selected = currentDest == dest,
                  onClick = {
                    isCheckingOut = false
                    currentDest = dest
                  },
                  icon = {
                    BadgedBox(
                      badge = {
                        if (dest == CustomerDest.CART && cartCount > 0) {
                          Badge { Text(cartCount.toString()) }
                        }
                      }
                    ) {
                      Icon(dest.icon, contentDescription = dest.labelBn)
                    }
                  },
                  label = { Text(dest.labelBn, maxLines = 1) },
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentAlignment = Alignment.TopCenter,
        ) {
          Box(modifier = Modifier.fillMaxSize().widthIn(max = 980.dp)) {
            if (isCheckingOut) {
              CustomerCheckoutScreen(
                cartItems = cartItems,
                customer = customer,
                settings = settings,
                isBusy = isBusy,
                onShowMessage = { viewModel.postMessage(it) },
                onPlaceOrder = { name, phone, address, method, ref, onSuccess ->
                  viewModel.placeOrder(name, phone, address, method, ref, onSuccess)
                },
                onBackToCart = { isCheckingOut = false },
                onOrderSuccess = { orderNum ->
                  isCheckingOut = false
                  confirmedOrderNum = orderNum
                },
              )
            } else {
              when (currentDest) {
                CustomerDest.HOME ->
                  CustomerHomeScreen(
                    products = products,
                    cartMap = cartMap,
                    settings = settings,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    onOpenSearch = { currentDest = CustomerDest.SEARCH },
                    onAdjustCart = { prod, delta -> viewModel.addToCart(prod, delta) },
                    onOpenCart = { currentDest = CustomerDest.CART },
                  )
                CustomerDest.CATEGORIES ->
                  CustomerCategoriesScreen(
                    products = products,
                    onPickCategory = { cat ->
                      selectedCategory = cat
                      currentDest = CustomerDest.HOME
                    },
                  )
                CustomerDest.SEARCH ->
                  CustomerSearchScreen(
                    products = products,
                    cartMap = cartMap,
                    onAdjustCart = { prod, delta -> viewModel.addToCart(prod, delta) },
                  )
                CustomerDest.CART ->
                  CustomerCartScreen(
                    cartItems = cartItems,
                    settings = settings,
                    isBusy = isBusy,
                    onAdjustCart = { prod, delta -> viewModel.addToCart(prod, delta) },
                    onRemoveItem = { viewModel.removeCartItem(it) },
                    onProceedToCheckout = { isCheckingOut = true },
                    onBrowseShop = { currentDest = CustomerDest.HOME },
                  )
                CustomerDest.ORDERS ->
                  CustomerOrdersScreen(
                    orders = orders,
                    onCancelOrder = { viewModel.cancelCustomerOrder(it) },
                    onBrowseShop = { currentDest = CustomerDest.HOME },
                  )
                CustomerDest.ACCOUNT ->
                  CustomerAccountScreen(
                    customer = customer,
                    orderCount = orders.size,
                    onSaveProfile = { name, phone, address ->
                      viewModel.updateCustomerProfile(name, phone, address)
                    },
                    onGoToOrders = { currentDest = CustomerDest.ORDERS },
                    onLogout = { viewModel.logout() },
                  )
              }
            }
          }
        }
      }
    }
  }

  confirmedOrderNum?.let { orderNum ->
    AlertDialog(
      onDismissRequest = { confirmedOrderNum = null },
      icon = {
        Icon(
          Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(44.dp),
        )
      },
      title = { Text("অর্ডার সফল হয়েছে!", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "আপনার অর্ডার নম্বর #$orderNum। পেমেন্ট ও অর্ডার যাচাইয়ের পর দ্রুত ডেলিভারি করা হবে।"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            confirmedOrderNum = null
            currentDest = CustomerDest.ORDERS
          }
        ) {
          Text("আমার অর্ডার দেখুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmedOrderNum = null }) { Text("ঠিক আছে") }
      },
    )
  }
}
