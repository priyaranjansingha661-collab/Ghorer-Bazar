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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ShoppingBag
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
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.StoreViewModel

enum class CustomerTab(val labelBn: String, val icon: ImageVector) {
  BAZAR("বাজার", Icons.Rounded.ShoppingBag),
  MY_ORDERS("আমার অর্ডার", Icons.AutoMirrored.Rounded.ReceiptLong),
  CONTACT("যোগাযোগ", Icons.Rounded.Call),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerShell(
  viewModel: StoreViewModel,
  isGuest: Boolean = false,
  onRequireLogin: () -> Unit = {},
) {
  val context = LocalContext.current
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

  var currentTab by rememberSaveable { mutableStateOf(CustomerTab.BAZAR) }
  var selectedCategory by rememberSaveable { mutableStateOf("সব পণ্য") }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var isViewingCart by rememberSaveable { mutableStateOf(false) }
  var isCheckingOut by rememberSaveable { mutableStateOf(false) }
  var confirmedOrderNum by rememberSaveable { mutableStateOf<String?>(null) }

  BackHandler(enabled = isCheckingOut || isViewingCart || currentTab != CustomerTab.BAZAR || isGuest) {
    when {
      isCheckingOut -> isCheckingOut = false
      isViewingCart -> isViewingCart = false
      currentTab != CustomerTab.BAZAR -> currentTab = CustomerTab.BAZAR
      isGuest -> onRequireLogin()
    }
  }

  fun openCartOrPromptLogin() {
    if (isGuest) {
      viewModel.postMessage("কার্ট ব্যবহার করতে অনুগ্রহ করে লগইন করুন")
      onRequireLogin()
    } else {
      isCheckingOut = false
      isViewingCart = true
    }
  }

  val cartMap = remember(cartItems) { cartItems.associate { it.product.id to it.cartItem.quantity } }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (isExpanded) {
        NavigationRail(modifier = Modifier.fillMaxHeight()) {
          Spacer(modifier = Modifier.height(12.dp))
          CustomerTab.entries.forEach { tab ->
            NavigationRailItem(
              selected = !isViewingCart && !isCheckingOut && currentTab == tab,
              onClick = {
                isCheckingOut = false
                isViewingCart = false
                currentTab = tab
              },
              icon = { Icon(tab.icon, contentDescription = tab.labelBn) },
              label = { Text(tab.labelBn) },
            )
          }
          Spacer(modifier = Modifier.weight(1f))
          NavigationRailItem(
            selected = isViewingCart || isCheckingOut,
            onClick = { openCartOrPromptLogin() },
            icon = {
              BadgedBox(
                badge = {
                  if (cartCount > 0) Badge { Text(cartCount.toString()) }
                }
              ) {
                Icon(Icons.Rounded.ShoppingCart, contentDescription = "কার্ট")
              }
            },
            label = { Text("কার্ট") },
          )
        }
      }

      Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
          if (isCheckingOut || isViewingCart || currentTab != CustomerTab.BAZAR) {
            TopAppBar(
              title = {
                Text(
                  text =
                    when {
                      isCheckingOut -> "চেকআউট ও পেমেন্ট"
                      isViewingCart -> "আমার শপিং কার্ট"
                      else -> currentTab.labelBn
                    },
                  fontWeight = FontWeight.Bold,
                  color = PureWhite,
                )
              },
              navigationIcon = {
                if (isCheckingOut || isViewingCart) {
                  IconButton(
                    onClick = {
                      if (isCheckingOut) isCheckingOut = false
                      else isViewingCart = false
                    }
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                      contentDescription = "ফিরে যান",
                      tint = PureWhite,
                    )
                  }
                }
              },
              actions = {
                if (!isViewingCart && !isCheckingOut) {
                  IconButton(
                    onClick = { openCartOrPromptLogin() },
                    modifier = Modifier.testTag("top_cart_button"),
                  ) {
                    BadgedBox(
                      badge = {
                        if (cartCount > 0) {
                          Badge(
                            containerColor = Color(0xFFFFD54F),
                            contentColor = Color(0xFF10241A),
                          ) {
                            Text(cartCount.toString(), fontWeight = FontWeight.Bold)
                          }
                        }
                      }
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.ShoppingCart,
                        contentDescription = "কার্ট",
                        tint = PureWhite,
                      )
                    }
                  }
                }
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = GreenPrimary,
                  titleContentColor = PureWhite,
                ),
            )
          }
        },
        bottomBar = {
          if (!isExpanded && !isCheckingOut && !isViewingCart) {
            NavigationBar(
              containerColor = PureWhite,
              tonalElevation = 4.dp,
            ) {
              CustomerTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = tab.icon,
                      contentDescription = tab.labelBn,
                    )
                  },
                  label = {
                    Text(
                      text = tab.labelBn,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      maxLines = 1,
                    )
                  },
                  colors =
                    NavigationBarItemDefaults.colors(
                      selectedIconColor = PureWhite,
                      selectedTextColor = GreenPrimary,
                      indicatorColor = GreenPrimary,
                      unselectedIconColor = Color(0xFF424A44),
                      unselectedTextColor = Color(0xFF424A44),
                    ),
                  modifier = Modifier.testTag("bottom_tab_${tab.name.lowercase()}"),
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
            when {
              isCheckingOut ->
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
                    isViewingCart = false
                    confirmedOrderNum = orderNum
                  },
                )
              isViewingCart ->
                CustomerCartScreen(
                  cartItems = cartItems,
                  settings = settings,
                  isBusy = isBusy,
                  onAdjustCart = { prod, delta -> viewModel.addToCart(prod, delta) },
                  onRemoveItem = { viewModel.removeCartItem(it) },
                  onProceedToCheckout = { isCheckingOut = true },
                  onBrowseShop = {
                    isViewingCart = false
                    currentTab = CustomerTab.BAZAR
                  },
                )
              currentTab == CustomerTab.BAZAR ->
                CustomerHomeScreen(
                  products = products,
                  cartMap = cartMap,
                  cartCount = cartCount,
                  settings = settings,
                  selectedCategory = selectedCategory,
                  searchQuery = searchQuery,
                  onSelectCategory = { selectedCategory = it },
                  onSearchQueryChange = { searchQuery = it },
                  onAdjustCart = { prod, delta ->
                    if (isGuest) {
                      viewModel.postMessage("কার্টে পণ্য যোগ করতে অনুগ্রহ করে লগইন করুন")
                      onRequireLogin()
                    } else {
                      viewModel.addToCart(prod, delta)
                    }
                  },
                  onOpenCart = { openCartOrPromptLogin() },
                )
              currentTab == CustomerTab.MY_ORDERS ->
                CustomerOrdersScreen(
                  orders = orders,
                  onCancelOrder = { viewModel.cancelCustomerOrder(it) },
                  onBrowseShop = { currentTab = CustomerTab.BAZAR },
                  isGuest = isGuest,
                  onRequireLogin = onRequireLogin,
                )
              currentTab == CustomerTab.CONTACT ->
                CustomerContactScreen(
                  customer = customer,
                  settings = settings,
                  orderCount = orders.size,
                  onSaveProfile = { name, phone, address ->
                    viewModel.updateCustomerProfile(name, phone, address)
                  },
                  onGoToOrders = { currentTab = CustomerTab.MY_ORDERS },
                  onLogout = { viewModel.logout(context) },
                  isGuest = isGuest,
                  onRequireLogin = onRequireLogin,
                )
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
            currentTab = CustomerTab.MY_ORDERS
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
