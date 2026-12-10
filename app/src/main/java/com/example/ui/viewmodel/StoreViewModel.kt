package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AdminAccountEntity
import com.example.data.local.AppDatabase
import com.example.data.local.CartItemWithProduct
import com.example.data.local.CustomerEntity
import com.example.data.local.OrderStatus
import com.example.data.local.OrderWithItems
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.ProductEntity
import com.example.data.local.StoreSettingsEntity
import com.example.data.repository.StoreRepository
import com.example.data.security.ImageStorageHelper
import com.example.data.security.SessionPreferences
import com.example.data.security.SessionState
import com.example.data.security.UserRole
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
  val totalProducts: Int = 0,
  val totalOrders: Int = 0,
  val totalSales: Double = 0.0,
  val totalProfit: Double = 0.0,
  val pendingOrders: Int = 0,
  val completedOrders: Int = 0,
  val cancelledOrders: Int = 0,
  val availableStock: Int = 0,
  val lowStockCount: Int = 0,
  val outOfStockCount: Int = 0,
  val pendingVerificationPayments: Int = 0,
)

data class CustomerSummary(
  val customer: CustomerEntity,
  val orderCount: Int,
  val totalSpent: Double,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(application: Application) : AndroidViewModel(application) {
  private val db = AppDatabase.getInstance(application)
  private val sessionPrefs = SessionPreferences(application)
  private val repo = StoreRepository(db, sessionPrefs)

  val session: StateFlow<SessionState> =
    repo.sessionFlow.stateIn(viewModelScope, SharingStarted.Eagerly, SessionState())

  val hasAdminAccount: StateFlow<Boolean> =
    repo.hasAdminAccount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

  val primaryAdmin: StateFlow<AdminAccountEntity?> =
    repo.primaryAdmin.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val allProducts: StateFlow<List<ProductEntity>> =
    repo.allProducts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allOrders: StateFlow<List<OrderWithItems>> =
    repo.allOrders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allCustomers: StateFlow<List<CustomerEntity>> =
    repo.allCustomers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val storeSettings: StateFlow<StoreSettingsEntity> =
    repo.storeSettings.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      StoreSettingsEntity(),
    )

  val currentCustomer: StateFlow<CustomerEntity?> =
    session
      .flatMapLatest { s ->
        if (s.role == UserRole.CUSTOMER && s.userId.isNotBlank()) {
          repo.observeCustomer(s.userId)
        } else {
          flowOf(null)
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val customerCart: StateFlow<List<CartItemWithProduct>> =
    session
      .flatMapLatest { s ->
        if (s.role == UserRole.CUSTOMER && s.userId.isNotBlank()) {
          repo.observeCart(s.userId)
        } else {
          flowOf(emptyList())
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val customerOrders: StateFlow<List<OrderWithItems>> =
    session
      .flatMapLatest { s ->
        if (s.role == UserRole.CUSTOMER && s.userId.isNotBlank()) {
          repo.observeCustomerOrders(s.userId)
        } else {
          flowOf(emptyList())
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val dashboardMetrics: StateFlow<DashboardMetrics> =
    combine(allProducts, allOrders) { products, orders ->
      val activeSalesOrders =
        orders.filter {
          it.order.status == OrderStatus.ACCEPTED.code ||
            it.order.status == OrderStatus.PROCESSING.code ||
            it.order.status == OrderStatus.SHIPPED.code ||
            it.order.status == OrderStatus.DELIVERED.code
        }
      DashboardMetrics(
        totalProducts = products.size,
        totalOrders = orders.size,
        totalSales = activeSalesOrders.sumOf { it.order.totalAmount },
        totalProfit = activeSalesOrders.sumOf { it.order.totalProfit },
        pendingOrders = orders.count { it.order.status == OrderStatus.PENDING.code },
        completedOrders = orders.count { it.order.status == OrderStatus.DELIVERED.code },
        cancelledOrders = orders.count { it.order.status == OrderStatus.CANCELLED.code },
        availableStock = products.sumOf { it.stock },
        lowStockCount = products.count { it.stock in 1..it.lowStockThreshold },
        outOfStockCount = products.count { it.stock <= 0 },
        pendingVerificationPayments =
          orders.count { it.order.paymentStatus == PaymentStatus.PENDING_VERIFICATION.code },
      )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

  val customerSummaries: StateFlow<List<CustomerSummary>> =
    combine(allCustomers, allOrders) { customers, orders ->
      val ordersByCustomer = orders.groupBy { it.order.customerId }
      customers.map { cust ->
        val custOrders = ordersByCustomer[cust.id].orEmpty()
        val nonCancelled = custOrders.filter { it.order.status != OrderStatus.CANCELLED.code }
        CustomerSummary(
          customer = cust,
          orderCount = custOrders.size,
          totalSpent = nonCancelled.sumOf { it.order.totalAmount },
        )
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val cartItemCount: StateFlow<Int> =
    customerCart
      .map { list -> list.sumOf { it.cartItem.quantity } }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  private val _uiMessage = MutableStateFlow<String?>(null)
  val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  fun clearMessage() {
    _uiMessage.value = null
  }

  fun postMessage(msg: String) {
    _uiMessage.value = msg
  }

  fun setupOwnerAdmin(name: String, email: String, password: String, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      repo
        .setupOwnerAdmin(name, email, password)
        .onSuccess {
          _uiMessage.value = "অ্যাডমিন অ্যাকাউন্ট তৈরি হয়েছে এবং লগইন সম্পন্ন!"
          onSuccess()
        }
        .onFailure { _uiMessage.value = it.message ?: "অ্যাডমিন সেটআপ ব্যর্থ হয়েছে" }
      _isBusy.value = false
    }
  }

  fun loginAdmin(email: String, password: String, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      repo
        .loginAdmin(email, password)
        .onSuccess {
          _uiMessage.value = "অ্যাডমিন প্যানেলে স্বাগতম!"
          onSuccess()
        }
        .onFailure { _uiMessage.value = it.message ?: "লগইন ব্যর্থ হয়েছে" }
      _isBusy.value = false
    }
  }

  fun loginAdminWithGoogle(name: String, email: String, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      repo
        .loginAdminWithGoogle(name, email)
        .onSuccess {
          _uiMessage.value = "মালিক অ্যাকাউন্ট যাচাই সম্পন্ন! অ্যাডমিন ড্যাশবোর্ডে স্বাগতম"
          onSuccess()
        }
        .onFailure { _uiMessage.value = it.message ?: "অ্যাডমিন লগইন ব্যর্থ হয়েছে" }
      _isBusy.value = false
    }
  }

  fun changeAdminPassword(
    currentPassword: String,
    newPassword: String,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repo
        .changeAdminPassword(currentPassword, newPassword)
        .onSuccess {
          _uiMessage.value = "পাসওয়ার্ড সফলভাবে সংরক্ষণ করা হয়েছে"
          onSuccess()
        }
        .onFailure { _uiMessage.value = it.message ?: "পাসওয়ার্ড পরিবর্তন করা যায়নি" }
      _isBusy.value = false
    }
  }

  fun loginCustomerWithPhone(name: String, phone: String) {
    viewModelScope.launch {
      _isBusy.value = true
      repo
        .loginCustomerWithPhone(name, phone)
        .onSuccess { _uiMessage.value = "স্বাগতম! ঘরের বাজারে লগইন সম্পন্ন" }
        .onFailure { _uiMessage.value = it.message ?: "লগইন ব্যর্থ হয়েছে" }
      _isBusy.value = false
    }
  }

  fun loginCustomerWithGoogle(name: String, email: String) {
    viewModelScope.launch {
      _isBusy.value = true
      repo
        .loginWithGoogle(name, email)
        .onSuccess { role ->
          _uiMessage.value =
            if (role == UserRole.ADMIN) {
              "মালিক অ্যাকাউন্ট যাচাই সম্পন্ন! অ্যাডমিন ড্যাশবোর্ডে স্বাগতম"
            } else {
              "Google অ্যাকাউন্টে লগইন সম্পন্ন!"
            }
        }
        .onFailure { _uiMessage.value = it.message ?: "লগইন ব্যর্থ হয়েছে" }
      _isBusy.value = false
    }
  }

  fun updateCustomerProfile(name: String, phone: String, address: String) {
    viewModelScope.launch {
      _isBusy.value = true
      repo
        .updateCustomerProfile(name, phone, address)
        .onSuccess { _uiMessage.value = "প্রোফাইল আপডেট করা হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "আপডেট ব্যর্থ হয়েছে" }
      _isBusy.value = false
    }
  }

  fun logout() {
    viewModelScope.launch {
      repo.logout()
    }
  }

  suspend fun importPickedImage(uri: Uri): Result<String> =
    ImageStorageHelper.savePickedImageToInternalStorage(getApplication(), uri, "product_images")

  suspend fun importQrImage(uri: Uri): Result<String> =
    ImageStorageHelper.savePickedImageToInternalStorage(getApplication(), uri, "payment_qr")

  fun saveProduct(
    existingId: Long?,
    name: String,
    category: String,
    unit: String,
    purchasePrice: Double,
    sellingPrice: Double,
    stock: Int,
    lowStockThreshold: Int,
    description: String,
    imagePath: String,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repo
        .saveProduct(
          existingId = existingId,
          name = name,
          category = category,
          unit = unit,
          purchasePrice = purchasePrice,
          sellingPrice = sellingPrice,
          stock = stock,
          lowStockThreshold = lowStockThreshold,
          description = description,
          imagePath = imagePath,
        )
        .onSuccess {
          _uiMessage.value = if (existingId == null) "নতুন পণ্য যোগ করা হয়েছে" else "পণ্য আপডেট করা হয়েছে"
          onSuccess()
        }
        .onFailure { _uiMessage.value = it.message ?: "পণ্য সংরক্ষণ করা যায়নি" }
      _isBusy.value = false
    }
  }

  fun deleteProduct(product: ProductEntity) {
    viewModelScope.launch {
      repo
        .deleteProduct(product)
        .onSuccess { _uiMessage.value = "${product.name} মুছে ফেলা হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "পণ্য মোছা যায়নি" }
    }
  }

  fun updateStock(productId: Long, newStock: Int) {
    viewModelScope.launch {
      repo
        .updateStock(productId, newStock)
        .onSuccess { _uiMessage.value = "স্টক আপডেট হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "স্টক আপডেট ব্যর্থ" }
    }
  }

  fun updateOrderStatus(orderId: Long, newStatus: OrderStatus) {
    viewModelScope.launch {
      repo
        .updateOrderStatus(orderId, newStatus)
        .onSuccess { _uiMessage.value = "অর্ডার স্ট্যাটাস '${newStatus.labelBn}' করা হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "স্ট্যাটাস আপডেট করা যায়নি" }
    }
  }

  fun updateOrderPaymentStatus(orderId: Long, newPaymentStatus: PaymentStatus) {
    viewModelScope.launch {
      repo
        .updateOrderPaymentStatus(orderId, newPaymentStatus)
        .onSuccess { _uiMessage.value = "পেমেন্ট স্ট্যাটাস '${newPaymentStatus.labelBn}' করা হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "পেমেন্ট স্ট্যাটাস আপডেট করা যায়নি" }
    }
  }

  fun saveStoreSettings(settings: StoreSettingsEntity) {
    viewModelScope.launch {
      repo
        .saveStoreSettings(settings)
        .onSuccess { _uiMessage.value = "দোকানের সেটিংস সংরক্ষিত হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "সেটিংস সংরক্ষণ ব্যর্থ" }
    }
  }

  fun savePaymentSettings(upiId: String, upiPayeeName: String, qrCodeImagePath: String) {
    viewModelScope.launch {
      repo
        .savePaymentSettings(upiId, upiPayeeName, qrCodeImagePath)
        .onSuccess { _uiMessage.value = "পেমেন্ট সেটিংস সংরক্ষিত হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "পেমেন্ট সেটিংস সংরক্ষণ ব্যর্থ" }
    }
  }

  fun savePromoBannerSettings(title: String, subtitle: String, enabled: Boolean) {
    viewModelScope.launch {
      repo
        .savePromoBannerSettings(title, subtitle, enabled)
        .onSuccess { _uiMessage.value = "অফার ব্যানার সংরক্ষিত হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "ব্যানার সংরক্ষণ ব্যর্থ" }
    }
  }

  fun addToCart(product: ProductEntity, delta: Int = 1) {
    viewModelScope.launch {
      repo
        .addToCart(product, delta)
        .onSuccess {
          if (delta > 0) _uiMessage.value = "${product.name} কার্টে যোগ হয়েছে"
        }
        .onFailure { _uiMessage.value = it.message ?: "কার্টে যোগ করা যায়নি" }
    }
  }

  fun removeCartItem(cartItemId: Long) {
    viewModelScope.launch {
      repo
        .removeCartItem(cartItemId)
        .onFailure { _uiMessage.value = it.message ?: "সরিয়ে ফেলা যায়নি" }
    }
  }

  fun placeOrder(
    customerName: String,
    customerPhone: String,
    deliveryAddress: String,
    paymentMethod: PaymentMethod,
    paymentReference: String,
    onSuccess: (String) -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repo
        .placeOrder(customerName, customerPhone, deliveryAddress, paymentMethod, paymentReference)
        .onSuccess { orderNum ->
          _uiMessage.value = "অর্ডার #$orderNum সফলভাবে সম্পন্ন হয়েছে!"
          onSuccess(orderNum)
        }
        .onFailure { _uiMessage.value = it.message ?: "অর্ডার সম্পন্ন করা যায়নি" }
      _isBusy.value = false
    }
  }

  fun cancelCustomerOrder(orderId: Long) {
    viewModelScope.launch {
      repo
        .cancelCustomerOrder(orderId)
        .onSuccess { _uiMessage.value = "অর্ডার বাতিল করা হয়েছে এবং স্টক ফিরিয়ে আনা হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "অর্ডার বাতিল করা যায়নি" }
    }
  }
}
