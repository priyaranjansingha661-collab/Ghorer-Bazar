package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CartItemWithProduct
import com.example.data.model.CustomerEntity
import com.example.data.model.OrderStatus
import com.example.data.model.OrderWithItems
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.repository.CloudStoreRepository
import com.example.data.security.GoogleAuthHelper
import com.example.data.security.ImageStorageHelper
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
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

class StoreViewModel(
  application: Application,
  private val repo: CloudStoreRepository,
  val currentUser: FirebaseUser,
) : AndroidViewModel(application) {

  val uid: String = currentUser.uid
  val userEmail: String = currentUser.email.orEmpty()
  val userDisplayName: String =
    currentUser.displayName?.takeIf { it.isNotBlank() }
      ?: userEmail.substringBefore("@").ifBlank { "অ্যাডমিন" }
  val isAuthorizedOwner: Boolean = GoogleAuthHelper.isAuthorizedOwner(currentUser)

  init {
    viewModelScope.launch {
      repo.upsertSignedInUser(currentUser)
    }
  }

  private val _uiMessage = MutableStateFlow<String?>(null)
  val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  val allProducts: StateFlow<List<ProductEntity>> =
    repo
      .observeProducts(
        onError = { err ->
          _uiMessage.value = err.message ?: "পণ্য লোড করা যায়নি, ইন্টারনেট সংযোগ পরীক্ষা করুন"
        }
      )
      .catch { e ->
        if (e is CancellationException) throw e
        _uiMessage.value = e.message ?: "পণ্য লোড করা যায়নি"
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val storeSettings: StateFlow<StoreSettingsEntity> =
    repo
      .observeStoreSettings(
        onError = { err ->
          if (_uiMessage.value == null) {
            _uiMessage.value = err.message ?: "স্টোর তথ্য লোড করা যায়নি"
          }
        }
      )
      .catch { e ->
        if (e is CancellationException) throw e
        emit(StoreSettingsEntity())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreSettingsEntity())

  val allOrders: StateFlow<List<OrderWithItems>> =
    (if (isAuthorizedOwner) repo.observeAllOrders() else flowOf(emptyList()))
      .catch { e ->
        if (e is CancellationException) throw e
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allCustomers: StateFlow<List<CustomerEntity>> =
    (if (isAuthorizedOwner) repo.observeAllCustomers() else flowOf(emptyList()))
      .catch { e ->
        if (e is CancellationException) throw e
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val currentCustomer: StateFlow<CustomerEntity?> =
    repo
      .observeCustomer(uid)
      .catch { e ->
        if (e is CancellationException) throw e
        emit(null)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val customerCart: StateFlow<List<CartItemWithProduct>> =
    repo
      .observeCart(uid)
      .catch { e ->
        if (e is CancellationException) throw e
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val customerOrders: StateFlow<List<OrderWithItems>> =
    repo
      .observeCustomerOrders(uid)
      .catch { e ->
        if (e is CancellationException) throw e
        emit(emptyList())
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
      customers
        .filter { !it.email.equals(GoogleAuthHelper.AUTHORIZED_OWNER_EMAIL, ignoreCase = true) }
        .map { cust ->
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

  fun clearMessage() {
    _uiMessage.value = null
  }

  fun postMessage(msg: String) {
    _uiMessage.value = msg
  }

  fun logout(context: Context) {
    viewModelScope.launch {
      _isBusy.value = true
      GoogleAuthHelper.signOut(context)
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

  suspend fun importPickedImage(uri: Uri): Result<String> =
    ImageStorageHelper.encodePickedImageAsDataUri(getApplication(), uri)

  suspend fun importQrImage(uri: Uri): Result<String> =
    ImageStorageHelper.encodePickedImageAsDataUri(getApplication(), uri)

  fun saveProduct(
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
          _uiMessage.value =
            if (existingId.isNullOrBlank()) "নতুন পণ্য যোগ করা হয়েছে" else "পণ্য আপডেট করা হয়েছে"
          onSuccess()
        }
        .onFailure { _uiMessage.value = it.message ?: "পণ্য সংরক্ষণ করা যায়নি" }
      _isBusy.value = false
    }
  }

  fun deleteProduct(product: ProductEntity) {
    viewModelScope.launch {
      repo
        .deleteProduct(product.id)
        .onSuccess { _uiMessage.value = "${product.name} মুছে ফেলা হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "পণ্য মোছা যায়নি" }
    }
  }

  fun updateStock(productId: String, newStock: Int) {
    viewModelScope.launch {
      repo
        .updateStock(productId, newStock)
        .onSuccess { _uiMessage.value = "স্টক আপডেট হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "স্টক আপডেট ব্যর্থ" }
    }
  }

  fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
    viewModelScope.launch {
      repo
        .updateOrderStatus(orderId, newStatus)
        .onSuccess { _uiMessage.value = "অর্ডার স্ট্যাটাস '${newStatus.labelBn}' করা হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "স্ট্যাটাস আপডেট করা যায়নি" }
    }
  }

  fun updateOrderPaymentStatus(orderId: String, newPaymentStatus: PaymentStatus) {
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

  fun removeCartItem(productId: String) {
    viewModelScope.launch {
      repo
        .removeCartItem(productId)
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

  fun cancelCustomerOrder(orderId: String) {
    viewModelScope.launch {
      repo
        .cancelCustomerOrder(orderId)
        .onSuccess { _uiMessage.value = "অর্ডার বাতিল করা হয়েছে" }
        .onFailure { _uiMessage.value = it.message ?: "অর্ডার বাতিল করা যায়নি" }
    }
  }
}
