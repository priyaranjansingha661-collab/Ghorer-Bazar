package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CartItemEntity
import com.example.data.model.CartItemWithProduct
import com.example.data.model.CustomerEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemEntity
import com.example.data.model.OrderStatus
import com.example.data.model.OrderWithItems
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.remote.FirestoreErrorHandler
import com.example.data.remote.OperationType
import com.example.data.security.GoogleAuthHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class CloudStoreRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(
    context: Context
  ) : this(FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)))

  private val productsRef = db.collection("products")
  private val settingsDocRef = db.collection("settings").document("store")
  private val usersRef = db.collection("users")
  private val ordersRef = db.collection("orders")

  private fun requireSignedInUid(): String {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank()) {
      throw SecurityException("অনুগ্রহ করে প্রথমে Google অ্যাকাউন্ট দিয়ে লগইন করুন")
    }
    return uid
  }

  private fun requireAuthorizedOwner(): FirebaseUser {
    val user = auth.currentUser
    if (!GoogleAuthHelper.isAuthorizedOwner(user)) {
      throw SecurityException("অনুমতি নেই: শুধুমাত্র অনুমোদিত দোকান মালিক এই কাজটি করতে পারবেন")
    }
    return user!!
  }

  // --- Real-time Streams ---

  fun observeProducts(onError: ((Throwable) -> Unit)? = null): Flow<List<ProductEntity>> =
    productsRef
      .snapshots(MetadataChanges.INCLUDE)
      .map { snap ->
        snap.documents
          .mapNotNull { ProductEntity.fromSnapshot(it) }
          .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        val handled = FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "products", auth)
        onError?.invoke(handled)
        emit(emptyList())
      }

  fun observeStoreSettings(onError: ((Throwable) -> Unit)? = null): Flow<StoreSettingsEntity> =
    settingsDocRef
      .snapshots(MetadataChanges.INCLUDE)
      .map { doc -> StoreSettingsEntity.fromSnapshot(doc) }
      .catch { e ->
        if (e is CancellationException) throw e
        val handled = FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, "settings/store", auth)
        onError?.invoke(handled)
        emit(StoreSettingsEntity())
      }

  fun observeCustomer(uid: String): Flow<CustomerEntity?> =
    usersRef
      .document(uid)
      .snapshots(MetadataChanges.INCLUDE)
      .map { doc -> CustomerEntity.fromSnapshot(doc) }
      .catch { e ->
        if (e is CancellationException) throw e
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, "users/$uid", auth)
        emit(null)
      }

  fun observeCart(uid: String): Flow<List<CartItemWithProduct>> {
    val rawCartFlow =
      usersRef
        .document(uid)
        .collection("cart")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap -> snap.documents.mapNotNull { CartItemEntity.fromSnapshot(it) } }
        .catch { e ->
          if (e is CancellationException) throw e
          FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "users/$uid/cart", auth)
          emit(emptyList())
        }

    return combine(rawCartFlow, observeProducts()) { cartItems, products ->
      val productMap = products.associateBy { it.id }
      cartItems
        .mapNotNull { item ->
          val prod = productMap[item.productId] ?: return@mapNotNull null
          CartItemWithProduct(cartItem = item, product = prod)
        }
        .sortedByDescending { it.cartItem.addedAt?.toDate()?.time ?: 0L }
    }
  }

  fun observeCustomerOrders(uid: String): Flow<List<OrderWithItems>> =
    ordersRef
      .whereEqualTo("customerId", uid)
      .snapshots(MetadataChanges.INCLUDE)
      .map { snap ->
        snap.documents
          .mapNotNull { OrderEntity.fromSnapshot(it) }
          .sortedByDescending { it.order.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "orders", auth)
        emit(emptyList())
      }

  fun observeAllOrders(): Flow<List<OrderWithItems>> =
    ordersRef
      .snapshots(MetadataChanges.INCLUDE)
      .map { snap ->
        snap.documents
          .mapNotNull { OrderEntity.fromSnapshot(it) }
          .sortedByDescending { it.order.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "orders", auth)
        emit(emptyList())
      }

  fun observeAllCustomers(): Flow<List<CustomerEntity>> =
    usersRef
      .snapshots(MetadataChanges.INCLUDE)
      .map { snap ->
        snap.documents
          .mapNotNull { CustomerEntity.fromSnapshot(it) }
          .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "users", auth)
        emit(emptyList())
      }

  // --- User Profile Sync ---

  suspend fun upsertSignedInUser(user: FirebaseUser): Result<Unit> {
    val uid = user.uid
    val path = "users/$uid"
    return try {
      db.runTransaction { tx ->
        val docRef = usersRef.document(uid)
        val snap = tx.get(docRef)
        val cleanEmail = user.email?.trim()?.lowercase().orEmpty()
        val displayName =
          user.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: cleanEmail.substringBefore("@").ifBlank { "ক্রেতা" }

        if (!snap.exists()) {
          tx.set(
            docRef,
            mapOf(
              "userId" to uid,
              "name" to displayName,
              "phone" to "",
              "email" to cleanEmail,
              "address" to "",
              "authMethod" to "GOOGLE",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        } else {
          val existingName = (snap.getString("name")).orEmpty()
          val updatedName = if (existingName.isBlank()) displayName else existingName
          tx.update(
            docRef,
            mapOf(
              "name" to updatedName,
              "email" to cleanEmail.ifBlank { snap.getString("email").orEmpty() },
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path, auth))
    }
  }

  suspend fun updateCustomerProfile(name: String, phone: String, address: String): Result<Unit> {
    val uid =
      try {
        requireSignedInUid()
      } catch (e: Exception) {
        return Result.failure(e)
      }
    val cleanName = name.trim()
    if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("আপনার নাম দিন"))
    val digits = phone.filter { it.isDigit() }.takeLast(10)
    if (digits.isNotEmpty() && digits.length != 10) {
      return Result.failure(IllegalArgumentException("১০ সংখ্যার মোবাইল নম্বর দিন"))
    }
    val path = "users/$uid"
    return try {
      db.runTransaction { tx ->
        val docRef = usersRef.document(uid)
        val snap = tx.get(docRef)
        if (snap.exists()) {
          val existingPhone = snap.getString("phone").orEmpty()
          tx.update(
            docRef,
            mapOf(
              "name" to cleanName,
              "phone" to digits.ifBlank { existingPhone },
              "address" to address.trim(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        } else {
          val email = auth.currentUser?.email?.trim()?.lowercase().orEmpty()
          tx.set(
            docRef,
            mapOf(
              "userId" to uid,
              "name" to cleanName,
              "phone" to digits,
              "email" to email,
              "address" to address.trim(),
              "authMethod" to "GOOGLE",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth))
    }
  }

  // --- Admin Product & Stock Operations ---

  suspend fun saveProduct(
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
  ): Result<Unit> {
    try {
      requireAuthorizedOwner()
      require(name.trim().isNotBlank()) { "পণ্যের নাম দিন" }
      require(purchasePrice >= 0.0) { "ক্রয় মূল্য ০ বা তার বেশি হতে হবে" }
      require(sellingPrice > 0.0) { "বিক্রয় মূল্য ০ এর বেশি হতে হবে" }
      require(stock >= 0) { "স্টক ০ বা তার বেশি হতে হবে" }
    } catch (e: Exception) {
      return Result.failure(e)
    }

    val docRef = if (existingId.isNullOrBlank()) productsRef.document() else productsRef.document(existingId)
    val isNew = existingId.isNullOrBlank()
    val path = "products/${docRef.id}"
    return try {
      if (isNew) {
        docRef
          .set(
            mapOf(
              "name" to name.trim(),
              "category" to category.trim(),
              "unit" to unit.trim(),
              "purchasePrice" to purchasePrice,
              "sellingPrice" to sellingPrice,
              "stock" to stock,
              "lowStockThreshold" to lowStockThreshold.coerceAtLeast(1),
              "description" to description.trim(),
              "imagePath" to imagePath,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "name" to name.trim(),
              "category" to category.trim(),
              "unit" to unit.trim(),
              "purchasePrice" to purchasePrice,
              "sellingPrice" to sellingPrice,
              "stock" to stock,
              "lowStockThreshold" to lowStockThreshold.coerceAtLeast(1),
              "description" to description.trim(),
              "imagePath" to imagePath,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(
          e,
          if (isNew) OperationType.CREATE else OperationType.UPDATE,
          path,
          auth,
        )
      )
    }
  }

  suspend fun deleteProduct(productId: String): Result<Unit> {
    try {
      requireAuthorizedOwner()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val path = "products/$productId"
    return try {
      productsRef.document(productId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path, auth))
    }
  }

  suspend fun updateStock(productId: String, newStock: Int): Result<Unit> {
    try {
      requireAuthorizedOwner()
      require(newStock >= 0) { "স্টক সংখ্যা ০ এর কম হতে পারবে না" }
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val path = "products/$productId"
    return try {
      productsRef
        .document(productId)
        .update(
          mapOf(
            "stock" to newStock,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth))
    }
  }

  // --- Admin Settings Operations ---

  private fun settingsToFirestoreMap(s: StoreSettingsEntity): Map<String, Any> =
    mapOf(
      "storeNameBn" to s.storeNameBn.ifBlank { "ঘরের বাজার" },
      "storeNameEn" to s.storeNameEn.ifBlank { "Ghorer Bazar" },
      "storePhone" to s.storePhone,
      "storeAddress" to s.storeAddress,
      "deliveryCharge" to s.deliveryCharge.coerceAtLeast(0.0),
      "freeDeliveryAbove" to s.freeDeliveryAbove.coerceAtLeast(0.0),
      "defaultLowStockThreshold" to s.defaultLowStockThreshold.coerceAtLeast(1),
      "upiId" to s.upiId,
      "upiPayeeName" to s.upiPayeeName.ifBlank { "Ghorer Bazar" },
      "qrCodeImagePath" to s.qrCodeImagePath,
      "promoBannerTitle" to s.promoBannerTitle,
      "promoBannerSubtitle" to s.promoBannerSubtitle,
      "promoBannerEnabled" to s.promoBannerEnabled,
      "updatedAt" to FieldValue.serverTimestamp(),
    )

  suspend fun saveStoreSettings(settings: StoreSettingsEntity): Result<Unit> {
    try {
      requireAuthorizedOwner()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    return try {
      db.runTransaction { tx ->
        val existingSnap = tx.get(settingsDocRef)
        val existing = StoreSettingsEntity.fromSnapshot(existingSnap)
        val merged =
          existing.copy(
            storePhone = settings.storePhone,
            storeAddress = settings.storeAddress,
            deliveryCharge = settings.deliveryCharge,
            freeDeliveryAbove = settings.freeDeliveryAbove,
            defaultLowStockThreshold = settings.defaultLowStockThreshold,
          )
        tx.set(settingsDocRef, settingsToFirestoreMap(merged))
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "settings/store", auth)
      )
    }
  }

  suspend fun savePaymentSettings(
    upiId: String,
    upiPayeeName: String,
    qrCodeImagePath: String,
  ): Result<Unit> {
    try {
      requireAuthorizedOwner()
      val cleanUpi = upiId.trim()
      if (cleanUpi.isNotEmpty()) {
        require(cleanUpi.contains("@") && !cleanUpi.contains(" ")) {
          "সঠিক UPI আইডি দিন (যেমন: shopname@okicici)"
        }
      }
    } catch (e: Exception) {
      return Result.failure(e)
    }
    return try {
      db.runTransaction { tx ->
        val existingSnap = tx.get(settingsDocRef)
        val existing = StoreSettingsEntity.fromSnapshot(existingSnap)
        val updated =
          existing.copy(
            upiId = upiId.trim(),
            upiPayeeName = upiPayeeName.trim().ifBlank { "Ghorer Bazar" },
            qrCodeImagePath = qrCodeImagePath,
          )
        tx.set(settingsDocRef, settingsToFirestoreMap(updated))
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "settings/store", auth)
      )
    }
  }

  suspend fun savePromoBannerSettings(
    title: String,
    subtitle: String,
    enabled: Boolean,
  ): Result<Unit> {
    try {
      requireAuthorizedOwner()
      val cleanTitle = title.trim()
      if (enabled) {
        require(cleanTitle.isNotBlank()) { "ব্যানার অফারের শিরোনাম লিখুন" }
      }
    } catch (e: Exception) {
      return Result.failure(e)
    }
    return try {
      db.runTransaction { tx ->
        val existingSnap = tx.get(settingsDocRef)
        val existing = StoreSettingsEntity.fromSnapshot(existingSnap)
        val cleanTitle = title.trim()
        val updated =
          existing.copy(
            promoBannerTitle = cleanTitle.ifBlank { existing.promoBannerTitle },
            promoBannerSubtitle = subtitle.trim(),
            promoBannerEnabled = enabled,
          )
        tx.set(settingsDocRef, settingsToFirestoreMap(updated))
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "settings/store", auth)
      )
    }
  }

  // --- Admin Order Fulfillment & Payment Verification ---

  suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
    try {
      requireAuthorizedOwner()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val path = "orders/$orderId"
    return try {
      db.runTransaction { tx ->
        val orderDocRef = ordersRef.document(orderId)
        val orderSnap = tx.get(orderDocRef)
        val orderWithItems =
          OrderEntity.fromSnapshot(orderSnap) ?: throw IllegalStateException("অর্ডার পাওয়া যায়নি")
        val order = orderWithItems.order

        if (newStatus == OrderStatus.CANCELLED && order.stockDeducted) {
          // Read all product snapshots before performing any writes in the transaction
          val productSnapshots =
            orderWithItems.items.mapNotNull { item ->
              val prodRef = productsRef.document(item.productId)
              val prodSnap = tx.get(prodRef)
              if (prodSnap.exists()) Triple(prodRef, ProductEntity.fromSnapshot(prodSnap), item.quantity)
              else null
            }
          productSnapshots.forEach { (prodRef, prod, qty) ->
            if (prod != null) {
              tx.update(
                prodRef,
                mapOf(
                  "stock" to (prod.stock + qty),
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
            }
          }
          tx.update(
            orderDocRef,
            mapOf(
              "status" to newStatus.code,
              "stockDeducted" to false,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        } else {
          tx.update(
            orderDocRef,
            mapOf(
              "status" to newStatus.code,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth))
    }
  }

  suspend fun updateOrderPaymentStatus(
    orderId: String,
    paymentStatus: PaymentStatus,
  ): Result<Unit> {
    try {
      requireAuthorizedOwner()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val path = "orders/$orderId"
    return try {
      val updates = mutableMapOf<String, Any?>(
        "paymentStatus" to paymentStatus.code,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (paymentStatus == PaymentStatus.PAID) {
        updates["paymentVerifiedAt"] = FieldValue.serverTimestamp()
      }
      ordersRef.document(orderId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth))
    }
  }

  // --- Customer Cart & Checkout Operations ---

  suspend fun addToCart(product: ProductEntity, delta: Int = 1): Result<Unit> {
    val uid =
      try {
        requireSignedInUid()
      } catch (e: Exception) {
        return Result.failure(e)
      }
    val cartDocRef = usersRef.document(uid).collection("cart").document(product.id)
    val path = "users/$uid/cart/${product.id}"
    return try {
      val prodSnap = productsRef.document(product.id).get().await()
      val freshProduct =
        ProductEntity.fromSnapshot(prodSnap)
          ?: throw IllegalStateException("পণ্যটি আর পাওয়া যাচ্ছে না")
      if (freshProduct.stock <= 0 && delta > 0) {
        throw IllegalStateException("দুঃখিত, এই পণ্যের স্টক শেষ!")
      }
      val existingSnap = cartDocRef.get().await()
      val existingQty = (existingSnap.get("quantity") as? Number)?.toInt() ?: 0
      val targetQty = existingQty + delta
      if (targetQty <= 0) {
        if (existingSnap.exists()) {
          cartDocRef.delete().await()
        }
        return Result.success(Unit)
      }
      if (targetQty > freshProduct.stock) {
        throw IllegalStateException(
          "সর্বোচ্চ ${freshProduct.stock} ${freshProduct.unit} অর্ডার করা যাবে"
        )
      }
      if (!existingSnap.exists()) {
        cartDocRef
          .set(
            mapOf(
              "productId" to freshProduct.id,
              "quantity" to targetQty,
              "addedAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        cartDocRef
          .update(
            mapOf(
              "quantity" to targetQty,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path, auth))
    }
  }

  suspend fun removeCartItem(productId: String): Result<Unit> {
    val uid =
      try {
        requireSignedInUid()
      } catch (e: Exception) {
        return Result.failure(e)
      }
    val path = "users/$uid/cart/$productId"
    return try {
      usersRef.document(uid).collection("cart").document(productId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path, auth))
    }
  }

  suspend fun placeOrder(
    customerName: String,
    customerPhone: String,
    deliveryAddress: String,
    paymentMethod: PaymentMethod,
    paymentReference: String,
  ): Result<String> {
    val uid =
      try {
        requireSignedInUid()
      } catch (e: Exception) {
        return Result.failure(e)
      }
    val cleanName = customerName.trim()
    val digits = customerPhone.filter { it.isDigit() }.takeLast(10)
    val cleanAddress = deliveryAddress.trim()
    val cleanRef = paymentReference.trim()

    if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("গ্রাহকের নাম দিন"))
    if (digits.length != 10) {
      return Result.failure(IllegalArgumentException("১০ সংখ্যার সঠিক মোবাইল নম্বর দিন"))
    }
    if (cleanAddress.length < 6) {
      return Result.failure(IllegalArgumentException("সম্পূর্ণ ডেলিভারি ঠিকানা দিন"))
    }
    if (paymentMethod == PaymentMethod.QR_CODE && cleanRef.length < 6) {
      return Result.failure(
        IllegalArgumentException("কমপক্ষে ৬ অক্ষরের পেমেন্ট রেফারেন্স (UTR) নম্বর দিন")
      )
    }

    return try {
      val cartSnapshot = usersRef.document(uid).collection("cart").get().await()
      val cartEntries = cartSnapshot.documents.mapNotNull { CartItemEntity.fromSnapshot(it) }
      if (cartEntries.isEmpty()) {
        return Result.failure(IllegalStateException("আপনার কার্ট খালি"))
      }

      val newOrderRef = ordersRef.document()
      val suffix = (System.currentTimeMillis() % 100000L).toString().padStart(5, '0')
      val orderNumber = "GB-$suffix"

      db.runTransaction { tx ->
        // 1. Perform ALL reads before ANY writes
        val settings = StoreSettingsEntity.fromSnapshot(tx.get(settingsDocRef))
        val userDocRef = usersRef.document(uid)
        val userSnap = tx.get(userDocRef)

        if (paymentMethod == PaymentMethod.UPI && settings.upiId.isBlank()) {
          throw IllegalStateException(
            "দোকানের UPI আইডি এখনো সেট করা হয়নি। অনুগ্রহ করে অন্য পেমেন্ট পদ্ধতি বাছুন।"
          )
        }
        if (paymentMethod == PaymentMethod.QR_CODE && settings.qrCodeImagePath.isBlank()) {
          throw IllegalStateException(
            "দোকানের QR কোড এখনো আপলোড করা হয়নি। অনুগ্রহ করে অন্য পেমেন্ট পদ্ধতি বাছুন।"
          )
        }

        val productPairs =
          cartEntries.map { cartItem ->
            val prodRef = productsRef.document(cartItem.productId)
            val prodSnap = tx.get(prodRef)
            val prod =
              ProductEntity.fromSnapshot(prodSnap)
                ?: throw IllegalStateException("একটি পণ্য আর পাওয়া যাচ্ছে না")
            if (prod.stock < cartItem.quantity) {
              throw IllegalStateException(
                "${prod.name} পর্যাপ্ত স্টক নেই (উপলব্ধ: ${prod.stock})"
              )
            }
            Triple(prodRef, prod, cartItem)
          }

        var subtotal = 0.0
        var totalCost = 0.0
        val orderItemsMaps = mutableListOf<Map<String, Any>>()

        productPairs.forEach { (prodRef, prod, cartItem) ->
          val qty = cartItem.quantity
          subtotal += prod.sellingPrice * qty
          totalCost += prod.purchasePrice * qty
          orderItemsMaps.add(
            OrderItemEntity(
              productId = prod.id,
              productName = prod.name,
              productUnit = prod.unit,
              productImagePath = prod.imagePath,
              quantity = qty,
              purchasePrice = prod.purchasePrice,
              sellingPrice = prod.sellingPrice,
            ).toMap()
          )
          // 2. Decrement product stock atomically (permitted by rules for signed-in checkout)
          tx.update(
            prodRef,
            mapOf(
              "stock" to (prod.stock - qty),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        val deliveryFee =
          if (subtotal >= settings.freeDeliveryAbove || settings.deliveryCharge <= 0.0) 0.0
          else settings.deliveryCharge
        val grandTotal = subtotal + deliveryFee
        val totalProfit = subtotal - totalCost

        val initialPaymentStatus =
          if (paymentMethod == PaymentMethod.QR_CODE) PaymentStatus.PENDING_VERIFICATION.code
          else PaymentStatus.PENDING.code

        val orderPayload =
          mapOf(
            "orderNumber" to orderNumber,
            "customerId" to uid,
            "customerName" to cleanName,
            "customerPhone" to digits,
            "deliveryAddress" to cleanAddress,
            "items" to orderItemsMaps,
            "totalAmount" to grandTotal,
            "totalCost" to totalCost,
            "totalProfit" to totalProfit,
            "status" to OrderStatus.PENDING.code,
            "stockDeducted" to true,
            "paymentMethod" to paymentMethod.code,
            "paymentStatus" to initialPaymentStatus,
            "paymentReference" to cleanRef,
            "paymentVerifiedAt" to null,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        tx.set(newOrderRef, orderPayload)

        // Clear customer cart items inside the transaction
        cartEntries.forEach { cartItem ->
          tx.delete(usersRef.document(uid).collection("cart").document(cartItem.productId))
        }

        // Save customer phone & delivery address cleanly
        if (userSnap.exists()) {
          tx.update(
            userDocRef,
            mapOf(
              "name" to cleanName,
              "phone" to digits,
              "address" to cleanAddress,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        } else {
          val email = auth.currentUser?.email?.trim()?.lowercase(Locale.US).orEmpty()
          tx.set(
            userDocRef,
            mapOf(
              "userId" to uid,
              "name" to cleanName,
              "phone" to digits,
              "email" to email,
              "address" to cleanAddress,
              "authMethod" to "GOOGLE",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()

      Result.success(orderNumber)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "orders", auth))
    }
  }

  suspend fun cancelCustomerOrder(orderId: String): Result<Unit> {
    val uid =
      try {
        requireSignedInUid()
      } catch (e: Exception) {
        return Result.failure(e)
      }
    val path = "orders/$orderId"
    return try {
      val docRef = ordersRef.document(orderId)
      val snap = docRef.get().await()
      val order = OrderEntity.fromSnapshot(snap)?.order
        ?: return Result.failure(IllegalStateException("অর্ডার পাওয়া যায়নি"))
      if (order.customerId != uid) {
        return Result.failure(SecurityException("আপনি এই অর্ডারটি বাতিল করতে পারবেন না"))
      }
      if (order.status != OrderStatus.PENDING.code) {
        return Result.failure(IllegalStateException("শুধুমাত্র অপেক্ষমাণ অর্ডার বাতিল করা যাবে"))
      }
      docRef
        .update(
          mapOf(
            "status" to OrderStatus.CANCELLED.code,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth))
    }
  }
}
