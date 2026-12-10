package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ProductEntity
import com.example.ui.components.BrandHeaderTitle
import com.example.ui.viewmodel.StoreViewModel
import kotlinx.coroutines.launch

enum class AdminDest(val labelBn: String, val icon: ImageVector) {
  DASHBOARD("ড্যাশবোর্ড", Icons.Rounded.Dashboard),
  PRODUCTS("পণ্য তালিকা", Icons.Rounded.ShoppingBag),
  ADD_PRODUCT("পণ্য যোগ", Icons.Rounded.AddBox),
  ORDERS("অর্ডার", Icons.Rounded.ReceiptLong),
  PAYMENTS("পেমেন্ট", Icons.Rounded.AccountBalanceWallet),
  STOCK("স্টক", Icons.Rounded.Inventory),
  CUSTOMERS("ক্রেতা", Icons.Rounded.Group),
  REPORTS("বিক্রয় রিপোর্ট", Icons.Rounded.Assessment),
  SETTINGS("সেটিংস", Icons.Rounded.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShell(viewModel: StoreViewModel) {
  val admin by viewModel.primaryAdmin.collectAsStateWithLifecycle()
  val products by viewModel.allProducts.collectAsStateWithLifecycle()
  val orders by viewModel.allOrders.collectAsStateWithLifecycle()
  val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
  val customerSummaries by viewModel.customerSummaries.collectAsStateWithLifecycle()
  val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
  val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(uiMessage) {
    if (!uiMessage.isNullOrBlank()) {
      snackbarHostState.showSnackbar(uiMessage.orEmpty())
      viewModel.clearMessage()
    }
  }

  var currentDest by rememberSaveable { mutableStateOf(AdminDest.DASHBOARD) }
  var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }

  BackHandler(enabled = currentDest != AdminDest.DASHBOARD) {
    editingProduct = null
    currentDest = AdminDest.DASHBOARD
  }

  val drawerState = rememberDrawerState(DrawerValue.Closed)
  val scope = rememberCoroutineScope()

  fun navigateTo(dest: AdminDest) {
    if (dest != AdminDest.ADD_PRODUCT) {
      editingProduct = null
    }
    currentDest = dest
    scope.launch { drawerState.close() }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp

    val drawerContent: @Composable () -> Unit = {
      ModalDrawerSheet(modifier = Modifier.widthIn(max = 300.dp)) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
          Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
            BrandHeaderTitle(subtitle = "অ্যাডমিন প্যানেল")
          }
          HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
          AdminDest.entries.forEach { dest ->
            val badgeCount =
              when (dest) {
                AdminDest.ORDERS -> metrics.pendingOrders
                AdminDest.PAYMENTS -> metrics.pendingVerificationPayments
                AdminDest.STOCK -> metrics.lowStockCount + metrics.outOfStockCount
                else -> 0
              }
            NavigationDrawerItem(
              selected = currentDest == dest,
              onClick = { navigateTo(dest) },
              icon = { Icon(dest.icon, contentDescription = dest.labelBn) },
              label = { Text(dest.labelBn, fontWeight = FontWeight.Medium) },
              badge =
                if (badgeCount > 0) {
                  { Badge { Text(badgeCount.toString()) } }
                } else null,
              modifier = Modifier.padding(vertical = 2.dp),
            )
          }
          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
          NavigationDrawerItem(
            selected = false,
            onClick = { viewModel.logout() },
            icon = {
              Icon(
                Icons.AutoMirrored.Rounded.Logout,
                contentDescription = "লগআউট",
                tint = MaterialTheme.colorScheme.error,
              )
            },
            label = { Text("লগআউট", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) },
          )
        }
      }
    }

    ModalNavigationDrawer(
      drawerState = drawerState,
      gesturesEnabled = !isExpanded,
      drawerContent = drawerContent,
    ) {
      Row(modifier = Modifier.fillMaxSize()) {
        if (isExpanded) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            Spacer(modifier = Modifier.height(12.dp))
            AdminDest.entries.forEach { dest ->
              NavigationRailItem(
                selected = currentDest == dest,
                onClick = { navigateTo(dest) },
                icon = { Icon(dest.icon, contentDescription = dest.labelBn) },
                label = { Text(dest.labelBn) },
              )
            }
            Spacer(modifier = Modifier.weight(1f))
            NavigationRailItem(
              selected = false,
              onClick = { viewModel.logout() },
              icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "লগআউট") },
              label = { Text("লগআউট") },
            )
          }
        }

        Scaffold(
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets(0),
          topBar = {
            TopAppBar(
              title = { BrandHeaderTitle(subtitle = currentDest.labelBn) },
              navigationIcon = {
                if (!isExpanded) {
                  IconButton(
                    onClick = { scope.launch { drawerState.open() } },
                    modifier = Modifier.testTag("admin_menu_button"),
                  ) {
                    Icon(Icons.Rounded.Menu, contentDescription = "মেনু খুলুন")
                  }
                }
              },
              actions = {
                IconButton(
                  onClick = { viewModel.logout() },
                  modifier = Modifier.testTag("admin_logout_button"),
                ) {
                  Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "লগআউট")
                }
              },
              colors =
                TopAppBarDefaults.topAppBarColors(
                  containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
          },
          floatingActionButton = {
            if (currentDest == AdminDest.PRODUCTS || currentDest == AdminDest.DASHBOARD) {
              FloatingActionButton(
                onClick = {
                  editingProduct = null
                  currentDest = AdminDest.ADD_PRODUCT
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("admin_fab_add_product"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "নতুন পণ্য যোগ")
              }
            }
          },
          bottomBar = {
            if (!isExpanded) {
              NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                val primaryTabs =
                  listOf(
                    AdminDest.DASHBOARD,
                    AdminDest.PRODUCTS,
                    AdminDest.ORDERS,
                    AdminDest.PAYMENTS,
                  )
                primaryTabs.forEach { dest ->
                  val badge =
                    when (dest) {
                      AdminDest.ORDERS -> metrics.pendingOrders
                      AdminDest.PAYMENTS -> metrics.pendingVerificationPayments
                      else -> 0
                    }
                  NavigationBarItem(
                    selected = currentDest == dest,
                    onClick = { navigateTo(dest) },
                    icon = {
                      BadgedBox(
                        badge = {
                          if (badge > 0) Badge { Text(badge.toString()) }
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
              when (currentDest) {
                AdminDest.DASHBOARD ->
                  AdminDashboardScreen(
                    adminName = admin?.name ?: "অ্যাডমিন",
                    metrics = metrics,
                    recentOrders = orders,
                    onNavigateAddProduct = {
                      editingProduct = null
                      currentDest = AdminDest.ADD_PRODUCT
                    },
                    onNavigateOrders = { currentDest = AdminDest.ORDERS },
                    onNavigatePayments = { currentDest = AdminDest.PAYMENTS },
                    onNavigateStock = { currentDest = AdminDest.STOCK },
                    onNavigateReports = { currentDest = AdminDest.REPORTS },
                  )
                AdminDest.PRODUCTS ->
                  AdminProductsScreen(
                    products = products,
                    onAddProduct = {
                      editingProduct = null
                      currentDest = AdminDest.ADD_PRODUCT
                    },
                    onEditProduct = { prod ->
                      editingProduct = prod
                      currentDest = AdminDest.ADD_PRODUCT
                    },
                    onDeleteProduct = { prod -> viewModel.deleteProduct(prod) },
                  )
                AdminDest.ADD_PRODUCT ->
                  AddEditProductScreen(
                    existingProduct = editingProduct,
                    defaultLowStockThreshold = settings.defaultLowStockThreshold,
                    isBusy = isBusy,
                    onImportImage = { uri -> viewModel.importPickedImage(uri) },
                    onSaveProduct = { id, name, cat, unit, buy, sell, stock, low, desc, img ->
                      viewModel.saveProduct(id, name, cat, unit, buy, sell, stock, low, desc, img) {
                        editingProduct = null
                        currentDest = AdminDest.PRODUCTS
                      }
                    },
                    onCancel = {
                      editingProduct = null
                      currentDest = AdminDest.PRODUCTS
                    },
                  )
                AdminDest.ORDERS ->
                  AdminOrdersScreen(
                    orders = orders,
                    onUpdateStatus = { id, status -> viewModel.updateOrderStatus(id, status) },
                    onUpdatePaymentStatus = { id, payStatus ->
                      viewModel.updateOrderPaymentStatus(id, payStatus)
                    },
                  )
                AdminDest.PAYMENTS ->
                  AdminPaymentsScreen(
                    orders = orders,
                    onUpdatePaymentStatus = { id, payStatus ->
                      viewModel.updateOrderPaymentStatus(id, payStatus)
                    },
                  )
                AdminDest.STOCK ->
                  AdminStockScreen(
                    products = products,
                    onUpdateStock = { id, qty -> viewModel.updateStock(id, qty) },
                  )
                AdminDest.CUSTOMERS -> AdminCustomersScreen(customerSummaries = customerSummaries)
                AdminDest.REPORTS -> AdminSalesReportScreen(metrics = metrics, orders = orders)
                AdminDest.SETTINGS ->
                  AdminSettingsScreen(
                    settings = settings,
                    adminEmail = admin?.email ?: "",
                    hasPassword = !admin?.passwordHash.isNullOrBlank(),
                    onImportQrImage = { uri -> viewModel.importQrImage(uri) },
                    onSavePaymentSettings = { upiId, payeeName, qrPath ->
                      viewModel.savePaymentSettings(upiId, payeeName, qrPath)
                    },
                    onSavePromoBanner = { title, subtitle, enabled ->
                      viewModel.savePromoBannerSettings(title, subtitle, enabled)
                    },
                    onSaveSettings = { viewModel.saveStoreSettings(it) },
                    onChangePassword = { curr, newP, onDone ->
                      viewModel.changeAdminPassword(curr, newP, onDone)
                    },
                  )
              }
            }
          }
        }
      }
    }
  }
}
