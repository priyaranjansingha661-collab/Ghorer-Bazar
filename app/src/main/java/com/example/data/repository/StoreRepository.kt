package com.example.data.repository

import com.example.data.local.AdminAccountEntity
import com.example.data.local.AppDatabase
import com.example.data.local.CartItemEntity
import com.example.data.local.CartItemWithProduct
import com.example.data.local.CustomerEntity
import com.example.data.local.OrderStatus
import com.example.data.local.OrderWithItems
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.local.ProductEntity
import com.example.data.local.StoreSettingsEntity
import com.example.data.security.ImageStorageHelper
import com.example.data.security.PasswordHasher
import com.example.data.security.SessionPreferences
import com.example.data.security.SessionState
import com.example.data.security.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class StoreRepository(
  private val db: AppDatabase,
  private val sessionPrefs: SessionPreferences,
) {
  private val adminDao = db.adminDao()
  private val customerDao = db.customerDao()
  private val productDao = db.productDao()
  private val cartDao = db.cartDao()
  private val orderDao = db.orderDao()
  private val settingsDao = db.settingsDao()

  val sessionFlow: Flow<SessionState> = sessionPrefs.sessionFlow
  val hasAdminAccount: Flow<Boolean> = adminDao.observeAdminCount().map { it > 0 }
  val primaryAdmin: Flow<AdminAccountEntity?> = adminDao.observePrimaryAdmin()

  val allProducts: Flow<List<ProductEntity>> = productDao.observeAllProducts()
  val allOrders: Flow<List<OrderWithItems>> = orderDao.observeAllOrders()
  val allCustomers: Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()
  val storeSettings: Flow<StoreSettingsEntity> =
    settingsDao.observeSettings().map { it ?: StoreSettingsEntity() }

  fun observeCustomer(customerId: String): Flow<CustomerEntity?> =
    customerDao.observeCustomerById(customerId)

  fun observeCart(customerId: String): Flow<List<CartItemWithProduct>> =
    cartDao.observeCartWithProducts(customerId)

  fun observeCustomerOrders(customerId: String): Flow<List<OrderWithItems>> =
    orderDao.observeCustomerOrders(customerId)

  companion object {
    const val AUTHORIZED_OWNER_EMAIL = "priyaranjansingha661@gmail.com"
  }

  private suspend fun requireAdminSession() {
    val session = sessionPrefs.sessionFlow.first()
    if (session.role != UserRole.ADMIN || session.userId.isBlank()) {
      throw SecurityException("অনুমতি নেই: শুধুমাত্র অনুমোদিত মালিক এই কাজটি করতে পারবেন")
    }
    if (session.userId.trim().lowercase() != AUTHORIZED_OWNER_EMAIL) {
      sessionPrefs.clearSession()
      throw SecurityException("অনুমতি নেই: শুধুমাত্র অনুমোদিত মালিক অ্যাকাউন্ট অনুমোদিত")
    }
    val admin = adminDao.findByEmail(session.userId)
    if (admin == null) {
      sessionPrefs.clearSession()
      throw SecurityException("অ্যাডমিন অ্যাকাউন্ট যাচাই করা যায়নি")
    }
  }

  private suspend fun requireCustomerSession(): String {
    val session = sessionPrefs.sessionFlow.first()
    if (session.role != UserRole.CUSTOMER || session.userId.isBlank()) {
      throw SecurityException("অনুগ্রহ করে ক্রেতা হিসেবে লগইন করুন")
    }
    return session.userId
  }

  private suspend fun ensureAuthorizedOwnerAdmin(name: String, cleanEmail: String) {
    val existing = adminDao.findByEmail(cleanEmail)
    if (existing == null) {
      if (adminDao.getAdminCount() > 0) {
        throw SecurityException("অ্যাডমিন অ্যাকাউন্ট ইতিমধ্যেই অনুমোদিত মালিকের জন্য নির্ধারিত")
      }
      val displayName = name.trim().ifBlank { "দোকান মালিক" }
      adminDao.insertAdmin(
        AdminAccountEntity(
          email = cleanEmail,
          name = displayName,
          passwordHash = "",
          salt = "",
        )
      )
    } else if (name.trim().isNotBlank() && existing.name == "দোকান মালিক") {
      adminDao.updateAdmin(existing.copy(name = name.trim()))
    }
    if (settingsDao.getSettings() == null) {
      settingsDao.saveSettings(StoreSettingsEntity())
    }
    sessionPrefs.saveSession(UserRole.ADMIN, cleanEmail)
  }

  // --- Private Admin Authentication (never exposed in customer UI) ---

  suspend fun setupOwnerAdmin(name: String, email: String, password: String): Result<Unit> =
    runCatching {
      val currentSession = sessionPrefs.sessionFlow.first()
      if (currentSession.role == UserRole.CUSTOMER) {
        throw SecurityException("ক্রেতা অ্যাকাউন্ট কখনো অ্যাডমিন হিসেবে নিবন্ধন করতে পারবে না")
      }
      val cleanEmail = email.trim().lowercase()
      val cleanName = name.trim()
      require(cleanName.isNotBlank()) { "দোকানের মালিকের নাম দিন" }
      require(cleanEmail.contains("@") && cleanEmail.contains(".")) { "সঠিক ইমেইল ঠিকানা দিন" }
      if (cleanEmail != AUTHORIZED_OWNER_EMAIL) {
        throw SecurityException("শুধুমাত্র অনুমোদিত মালিক অ্যাকাউন্টই অ্যাডমিন হিসেবে অনুমোদিত")
      }
      require(password.length >= 6) { "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে" }
      if (adminDao.getAdminCount() > 0) {
        throw IllegalStateException("অ্যাডমিন অ্যাকাউন্ট ইতিমধ্যেই তৈরি করা হয়েছে")
      }
      val salt = PasswordHasher.generateSalt()
      val hash = PasswordHasher.hashPassword(password, salt)
      adminDao.insertAdmin(
        AdminAccountEntity(
          email = cleanEmail,
          name = cleanName,
          passwordHash = hash,
          salt = salt,
        )
      )
      if (settingsDao.getSettings() == null) {
        settingsDao.saveSettings(StoreSettingsEntity())
      }
      sessionPrefs.saveSession(UserRole.ADMIN, cleanEmail)
    }

  suspend fun loginAdmin(email: String, password: String): Result<Unit> =
    runCatching {
      val currentSession = sessionPrefs.sessionFlow.first()
      if (currentSession.role == UserRole.CUSTOMER) {
        throw SecurityException("ক্রেতা অ্যাকাউন্ট দিয়ে অ্যাডমিন প্যানেলে প্রবেশ করা যাবে না")
      }
      val cleanEmail = email.trim().lowercase()
      require(cleanEmail.isNotBlank() && password.isNotBlank()) {
        "ইমেইল এবং পাসওয়ার্ড দিন"
      }
      if (cleanEmail != AUTHORIZED_OWNER_EMAIL) {
        throw SecurityException("অনুমোদিত মালিক অ্যাকাউন্ট পাওয়া যায়নি")
      }
      val admin =
        adminDao.findByEmail(cleanEmail)
          ?: throw IllegalArgumentException("অনুমোদিত মালিক অ্যাকাউন্ট পাওয়া যায়নি")
      if (admin.passwordHash.isBlank() || admin.salt.isBlank()) {
        throw IllegalArgumentException(
          "এই অ্যাকাউন্টে পাসওয়ার্ড সেট করা নেই। অনুমোদিত Google অ্যাকাউন্ট দিয়ে লগইন করুন।"
        )
      }
      val valid = PasswordHasher.verifyPassword(password, admin.salt, admin.passwordHash)
      if (!valid) {
        throw IllegalArgumentException("ভুল পাসওয়ার্ড! আবার চেষ্টা করুন")
      }
      sessionPrefs.saveSession(UserRole.ADMIN, admin.email)
    }

  suspend fun loginAdminWithGoogle(name: String, email: String): Result<Unit> =
    runCatching {
      val currentSession = sessionPrefs.sessionFlow.first()
      if (currentSession.role == UserRole.CUSTOMER) {
        throw SecurityException("ক্রেতা অ্যাকাউন্ট দিয়ে অ্যাডমিন প্যানেলে প্রবেশ করা যাবে না")
      }
      val cleanEmail = email.trim().lowercase()
      require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
        "সঠিক Google ইমেইল ঠিকানা দিন"
      }
      if (cleanEmail != AUTHORIZED_OWNER_EMAIL) {
        throw SecurityException("অ্যাক্সেস অনুমোদিত নয়: শুধুমাত্র অনুমোদিত মালিকের Google অ্যাকাউন্ট অনুমোদিত")
      }
      ensureAuthorizedOwnerAdmin(name, cleanEmail)
    }

  suspend fun changeAdminPassword(
    currentPassword: String,
    newPassword: String,
  ): Result<Unit> =
    runCatching {
      requireAdminSession()
      val email = sessionPrefs.sessionFlow.first().userId
      val admin = adminDao.findByEmail(email) ?: throw IllegalStateException("অ্যাডমিন পাওয়া যায়নি")
      if (admin.passwordHash.isNotBlank() && admin.salt.isNotBlank()) {
        if (!PasswordHasher.verifyPassword(currentPassword, admin.salt, admin.passwordHash)) {
          throw IllegalArgumentException("বর্তমান পাসওয়ার্ডটি সঠিক নয়")
        }
      }
      require(newPassword.length >= 6) { "নতুন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে" }
      val newSalt = PasswordHasher.generateSalt()
      val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
      adminDao.updateAdmin(admin.copy(passwordHash = newHash, salt = newSalt))
    }

  // --- Customer & Google Authentication ---

  suspend fun loginCustomerWithPhone(name: String, phone: String): Result<Unit> =
    runCatching {
      val digits = phone.filter { it.isDigit() }.takeLast(10)
      require(digits.length == 10) { "১০ সংখ্যার সঠিক মোবাইল নম্বর দিন" }
      val id = "phone:$digits"
      val existing = customerDao.getCustomerById(id)
      val displayName = name.trim().ifBlank { existing?.name ?: "ক্রেতা ($digits)" }
      val entity =
        CustomerEntity(
          id = id,
          name = displayName,
          phone = digits,
          email = existing?.email ?: "",
          address = existing?.address ?: "",
          authMethod = "PHONE_OTP",
          createdAt = existing?.createdAt ?: System.currentTimeMillis(),
        )
      customerDao.upsertCustomer(entity)
      sessionPrefs.saveSession(UserRole.CUSTOMER, id)
    }

  suspend fun loginWithGoogle(name: String, email: String): Result<UserRole> =
    runCatching {
      val cleanEmail = email.trim().lowercase()
      require(cleanEmail.contains("@") && cleanEmail.contains(".")) {
        "সঠিক Google ইমেইল ঠিকানা দিন"
      }
      if (cleanEmail == AUTHORIZED_OWNER_EMAIL) {
        val currentSession = sessionPrefs.sessionFlow.first()
        if (currentSession.role == UserRole.CUSTOMER) {
          throw SecurityException("ক্রেতা সেশন থেকে সরাসরি অ্যাডমিনে পরিবর্তন করা যাবে না")
        }
        ensureAuthorizedOwnerAdmin(name, cleanEmail)
        return@runCatching UserRole.ADMIN
      }

      val id = "google:$cleanEmail"
      val existing = customerDao.getCustomerById(id)
      val displayName = name.trim().ifBlank { existing?.name ?: cleanEmail.substringBefore("@") }
      val entity =
        CustomerEntity(
          id = id,
          name = displayName,
          phone = existing?.phone ?: "",
          email = cleanEmail,
          address = existing?.address ?: "",
          authMethod = "GOOGLE",
          createdAt = existing?.createdAt ?: System.currentTimeMillis(),
        )
      customerDao.upsertCustomer(entity)
      sessionPrefs.saveSession(UserRole.CUSTOMER, id)
      UserRole.CUSTOMER
    }

  suspend fun loginCustomerWithGoogle(name: String, email: String): Result<Unit> =
    loginWithGoogle(name, email).map {}

  suspend fun updateCustomerProfile(name: String, phone: String, address: String): Result<Unit> =
    runCatching {
      val customerId = requireCustomerSession()
      val existing =
        customerDao.getCustomerById(customerId)
          ?: throw IllegalStateException("ক্রেতা প্রোফাইল পাওয়া যায়নি")
      require(name.trim().isNotBlank()) { "আপনার নাম দিন" }
      val digits = phone.filter { it.isDigit() }.takeLast(10)
      if (digits.isNotEmpty()) {
        require(digits.length == 10) { "১০ সংখ্যার মোবাইল নম্বর দিন" }
      }
      customerDao.upsertCustomer(
        existing.copy(
          name = name.trim(),
          phone = digits.ifBlank { existing.phone },
          address = address.trim(),
        )
      )
    }

  suspend fun logout() {
    sessionPrefs.clearSession()
  }

  // --- Admin Product & Stock Operations ---

  suspend fun saveProduct(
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
  ): Result<Unit> =
    runCatching {
      requireAdminSession()
      require(name.trim().isNotBlank()) { "পণ্যের নাম দিন" }
      require(purchasePrice >= 0.0) { "ক্রয় মূল্য ০ বা তার বেশি হতে হবে" }
      require(sellingPrice > 0.0) { "বিক্রয় মূল্য ০ এর বেশি হতে হবে" }
      require(stock >= 0) { "স্টক ০ বা তার বেশি হতে হবে" }
      val now = System.currentTimeMillis()
      if (existingId != null && existingId > 0L) {
        val old = productDao.getProductById(existingId)
        if (old != null && old.imagePath.isNotBlank() && old.imagePath != imagePath) {
          ImageStorageHelper.deleteImageFileIfLocal(old.imagePath)
        }
        productDao.updateProduct(
          ProductEntity(
            id = existingId,
            name = name.trim(),
            category = category.trim(),
            unit = unit.trim(),
            purchasePrice = purchasePrice,
            sellingPrice = sellingPrice,
            stock = stock,
            lowStockThreshold = lowStockThreshold.coerceAtLeast(1),
            description = description.trim(),
            imagePath = imagePath,
            createdAt = old?.createdAt ?: now,
            updatedAt = now,
          )
        )
      } else {
        productDao.insertProduct(
          ProductEntity(
            name = name.trim(),
            category = category.trim(),
            unit = unit.trim(),
            purchasePrice = purchasePrice,
            sellingPrice = sellingPrice,
            stock = stock,
            lowStockThreshold = lowStockThreshold.coerceAtLeast(1),
            description = description.trim(),
            imagePath = imagePath,
            createdAt = now,
            updatedAt = now,
          )
        )
      }
    }

  suspend fun deleteProduct(product: ProductEntity): Result<Unit> =
    runCatching {
      requireAdminSession()
      ImageStorageHelper.deleteImageFileIfLocal(product.imagePath)
      productDao.deleteProductById(product.id)
    }

  suspend fun updateStock(productId: Long, newStock: Int): Result<Unit> =
    runCatching {
      requireAdminSession()
      require(newStock >= 0) { "স্টক সংখ্যা ০ এর কম হতে পারবে না" }
      productDao.updateStock(productId, newStock)
    }

  // --- Admin Order, Payment & Settings Operations ---

  suspend fun updateOrderStatus(orderId: Long, status: OrderStatus): Result<Unit> =
    runCatching {
      requireAdminSession()
      orderDao.updateOrderStatusAtomic(orderId, status, productDao).getOrThrow()
    }

  suspend fun updateOrderPaymentStatus(
    orderId: Long,
    paymentStatus: PaymentStatus,
  ): Result<Unit> =
    runCatching {
      requireAdminSession()
      val existing = orderDao.getOrderWithItemsById(orderId)
        ?: throw IllegalStateException("অর্ডার পাওয়া যায়নি")
      val verifiedAt =
        if (paymentStatus == PaymentStatus.PAID) System.currentTimeMillis()
        else existing.order.paymentVerifiedAt
      orderDao.updatePaymentStatus(orderId, paymentStatus.code, verifiedAt)
    }

  suspend fun saveStoreSettings(settings: StoreSettingsEntity): Result<Unit> =
    runCatching {
      requireAdminSession()
      settingsDao.saveSettings(settings.copy(id = 1))
    }

  suspend fun savePaymentSettings(
    upiId: String,
    upiPayeeName: String,
    qrCodeImagePath: String,
  ): Result<Unit> =
    runCatching {
      requireAdminSession()
      val cleanUpi = upiId.trim()
      if (cleanUpi.isNotEmpty()) {
        require(cleanUpi.contains("@") && !cleanUpi.contains(" ")) {
          "সঠিক UPI আইডি দিন (যেমন: shopname@okicici)"
        }
      }
      val existing = settingsDao.getSettings() ?: StoreSettingsEntity()
      if (existing.qrCodeImagePath.isNotBlank() && existing.qrCodeImagePath != qrCodeImagePath) {
        ImageStorageHelper.deleteImageFileIfLocal(existing.qrCodeImagePath)
      }
      settingsDao.saveSettings(
        existing.copy(
          id = 1,
          upiId = cleanUpi,
          upiPayeeName = upiPayeeName.trim().ifBlank { "Ghorer Bazar" },
          qrCodeImagePath = qrCodeImagePath,
        )
      )
    }

  suspend fun savePromoBannerSettings(
    title: String,
    subtitle: String,
    enabled: Boolean,
  ): Result<Unit> =
    runCatching {
      requireAdminSession()
      val cleanTitle = title.trim()
      if (enabled) {
        require(cleanTitle.isNotBlank()) { "ব্যানার অফারের শিরোনাম লিখুন" }
      }
      val existing = settingsDao.getSettings() ?: StoreSettingsEntity()
      settingsDao.saveSettings(
        existing.copy(
          id = 1,
          promoBannerTitle = cleanTitle.ifBlank { existing.promoBannerTitle },
          promoBannerSubtitle = subtitle.trim(),
          promoBannerEnabled = enabled,
        )
      )
    }

  // --- Customer Cart & Order Operations ---

  suspend fun addToCart(product: ProductEntity, delta: Int = 1): Result<Unit> =
    runCatching {
      val customerId = requireCustomerSession()
      val freshProduct = productDao.getProductById(product.id)
        ?: throw IllegalStateException("পণ্যটি আর পাওয়া যাচ্ছে না")
      if (freshProduct.stock <= 0) {
        throw IllegalStateException("দুঃখিত, এই পণ্যের স্টক শেষ!")
      }
      val existing = cartDao.getCartItem(customerId, freshProduct.id)
      val currentQty = existing?.quantity ?: 0
      val targetQty = currentQty + delta
      if (targetQty <= 0) {
        if (existing != null) cartDao.deleteCartItem(existing.id)
        return@runCatching
      }
      if (targetQty > freshProduct.stock) {
        throw IllegalStateException(
          "সর্বোচ্চ ${freshProduct.stock} ${freshProduct.unit} অর্ডার করা যাবে"
        )
      }
      cartDao.upsertCartItem(
        CartItemEntity(
          id = existing?.id ?: 0,
          customerId = customerId,
          productId = freshProduct.id,
          quantity = targetQty,
          addedAt = existing?.addedAt ?: System.currentTimeMillis(),
        )
      )
    }

  suspend fun removeCartItem(cartItemId: Long): Result<Unit> =
    runCatching {
      requireCustomerSession()
      cartDao.deleteCartItem(cartItemId)
    }

  suspend fun placeOrder(
    customerName: String,
    customerPhone: String,
    deliveryAddress: String,
    paymentMethod: PaymentMethod,
    paymentReference: String,
  ): Result<String> =
    runCatching {
      val customerId = requireCustomerSession()
      require(customerName.trim().isNotBlank()) { "গ্রাহকের নাম দিন" }
      val digits = customerPhone.filter { it.isDigit() }.takeLast(10)
      require(digits.length == 10) { "১০ সংখ্যার সঠিক মোবাইল নম্বর দিন" }
      require(deliveryAddress.trim().length >= 6) { "সম্পূর্ণ ডেলিভারি ঠিকানা দিন" }

      val settings = settingsDao.getSettings() ?: StoreSettingsEntity()
      if (paymentMethod == PaymentMethod.UPI) {
        require(settings.upiId.isNotBlank()) {
          "দোকানের UPI আইডি এখনো সেট করা হয়নি। অনুগ্রহ করে অন্য পেমেন্ট পদ্ধতি বাছুন।"
        }
      }
      if (paymentMethod == PaymentMethod.QR_CODE) {
        require(settings.qrCodeImagePath.isNotBlank()) {
          "দোকানের QR কোড এখনো আপলোড করা হয়নি। অনুগ্রহ করে অন্য পেমেন্ট পদ্ধতি বাছুন।"
        }
        require(paymentReference.trim().length >= 6) {
          "কমপক্ষে ৬ অক্ষরের পেমেন্ট রেফারেন্স (UTR) নম্বর দিন"
        }
      }

      val orderNumber =
        orderDao
          .placeOrderAtomic(
            customerId = customerId,
            customerName = customerName,
            customerPhone = digits,
            deliveryAddress = deliveryAddress,
            paymentMethod = paymentMethod,
            paymentReference = paymentReference,
            deliveryCharge = settings.deliveryCharge,
            freeDeliveryAbove = settings.freeDeliveryAbove,
            productDao = productDao,
            cartDao = cartDao,
          )
          .getOrThrow()

      val customer = customerDao.getCustomerById(customerId)
      if (customer != null) {
        customerDao.upsertCustomer(
          customer.copy(
            name = customerName.trim(),
            phone = digits,
            address = deliveryAddress.trim(),
          )
        )
      }
      orderNumber
    }

  suspend fun cancelCustomerOrder(orderId: Long): Result<Unit> =
    runCatching {
      val customerId = requireCustomerSession()
      val order = orderDao.getOrderWithItemsById(orderId)
        ?: throw IllegalStateException("অর্ডার পাওয়া যায়নি")
      if (order.order.customerId != customerId) {
        throw SecurityException("আপনি এই অর্ডারটি বাতিল করতে পারবেন না")
      }
      if (order.order.status != OrderStatus.PENDING.code) {
        throw IllegalStateException("শুধুমাত্র অপেক্ষমাণ অর্ডার বাতিল করা যাবে")
      }
      orderDao.updateOrderStatusAtomic(orderId, OrderStatus.CANCELLED, productDao).getOrThrow()
    }
}
