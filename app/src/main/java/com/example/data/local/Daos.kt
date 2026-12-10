package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AdminDao {
  @Query("SELECT COUNT(*) FROM admin_accounts")
  fun observeAdminCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM admin_accounts")
  suspend fun getAdminCount(): Int

  @Query("SELECT * FROM admin_accounts WHERE email = :email LIMIT 1")
  suspend fun findByEmail(email: String): AdminAccountEntity?

  @Query("SELECT * FROM admin_accounts LIMIT 1")
  fun observePrimaryAdmin(): Flow<AdminAccountEntity?>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAdmin(admin: AdminAccountEntity)

  @Update
  suspend fun updateAdmin(admin: AdminAccountEntity)
}

@Dao
interface CustomerDao {
  @Query("SELECT * FROM customers ORDER BY createdAt DESC")
  fun observeAllCustomers(): Flow<List<CustomerEntity>>

  @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
  fun observeCustomerById(id: String): Flow<CustomerEntity?>

  @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
  suspend fun getCustomerById(id: String): CustomerEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomer(customer: CustomerEntity)
}

@Dao
interface ProductDao {
  @Query("SELECT * FROM products ORDER BY createdAt DESC")
  fun observeAllProducts(): Flow<List<ProductEntity>>

  @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
  suspend fun getProductById(id: Long): ProductEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertProduct(product: ProductEntity): Long

  @Update
  suspend fun updateProduct(product: ProductEntity)

  @Query("DELETE FROM products WHERE id = :productId")
  suspend fun deleteProductById(productId: Long)

  @Query("UPDATE products SET stock = :newStock, updatedAt = :updatedAt WHERE id = :productId")
  suspend fun updateStock(productId: Long, newStock: Int, updatedAt: Long = System.currentTimeMillis())

  @Query("UPDATE products SET stock = stock - :qty, updatedAt = :updatedAt WHERE id = :productId AND stock >= :qty")
  suspend fun decrementStockIfAvailable(
    productId: Long,
    qty: Int,
    updatedAt: Long = System.currentTimeMillis(),
  ): Int

  @Query("UPDATE products SET stock = stock + :qty, updatedAt = :updatedAt WHERE id = :productId")
  suspend fun incrementStock(
    productId: Long,
    qty: Int,
    updatedAt: Long = System.currentTimeMillis(),
  )
}

@Dao
interface CartDao {
  @Transaction
  @Query("SELECT * FROM cart_items WHERE customerId = :customerId ORDER BY addedAt DESC")
  fun observeCartWithProducts(customerId: String): Flow<List<CartItemWithProduct>>

  @Query("SELECT * FROM cart_items WHERE customerId = :customerId AND productId = :productId LIMIT 1")
  suspend fun getCartItem(customerId: String, productId: Long): CartItemEntity?

  @Transaction
  @Query("SELECT * FROM cart_items WHERE customerId = :customerId")
  suspend fun getCartWithProductsOnce(customerId: String): List<CartItemWithProduct>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCartItem(item: CartItemEntity)

  @Query("UPDATE cart_items SET quantity = :quantity WHERE id = :cartItemId")
  suspend fun updateQuantity(cartItemId: Long, quantity: Int)

  @Query("DELETE FROM cart_items WHERE id = :cartItemId")
  suspend fun deleteCartItem(cartItemId: Long)

  @Query("DELETE FROM cart_items WHERE customerId = :customerId")
  suspend fun clearCart(customerId: String)
}

@Dao
interface OrderDao {
  @Transaction
  @Query("SELECT * FROM orders ORDER BY createdAt DESC")
  fun observeAllOrders(): Flow<List<OrderWithItems>>

  @Transaction
  @Query("SELECT * FROM orders WHERE customerId = :customerId ORDER BY createdAt DESC")
  fun observeCustomerOrders(customerId: String): Flow<List<OrderWithItems>>

  @Transaction
  @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
  suspend fun getOrderWithItemsById(orderId: Long): OrderWithItems?

  @Insert
  suspend fun insertOrder(order: OrderEntity): Long

  @Insert
  suspend fun insertOrderItems(items: List<OrderItemEntity>)

  @Query("UPDATE orders SET status = :status, stockDeducted = :stockDeducted, updatedAt = :updatedAt WHERE id = :orderId")
  suspend fun updateOrderStatusAndStockFlag(
    orderId: Long,
    status: String,
    stockDeducted: Boolean,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query(
    "UPDATE orders SET paymentStatus = :paymentStatus, paymentVerifiedAt = :verifiedAt, updatedAt = :updatedAt WHERE id = :orderId"
  )
  suspend fun updatePaymentStatus(
    orderId: Long,
    paymentStatus: String,
    verifiedAt: Long?,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Transaction
  suspend fun placeOrderAtomic(
    customerId: String,
    customerName: String,
    customerPhone: String,
    deliveryAddress: String,
    paymentMethod: PaymentMethod,
    paymentReference: String,
    deliveryCharge: Double,
    freeDeliveryAbove: Double,
    productDao: ProductDao,
    cartDao: CartDao,
  ): Result<String> {
    val cartItems = cartDao.getCartWithProductsOnce(customerId)
    if (cartItems.isEmpty()) {
      return Result.failure(IllegalStateException("কার্ট খালি আছে"))
    }

    for (entry in cartItems) {
      val currentProduct = productDao.getProductById(entry.product.id)
        ?: return Result.failure(IllegalStateException("${entry.product.name} আর পাওয়া যাচ্ছে না"))
      if (currentProduct.stock < entry.cartItem.quantity) {
        return Result.failure(
          IllegalStateException(
            "${currentProduct.name} এর স্টক যথেষ্ট নেই (উপলব্ধ: ${currentProduct.stock} ${currentProduct.unit})"
          )
        )
      }
      val updatedRows = productDao.decrementStockIfAvailable(currentProduct.id, entry.cartItem.quantity)
      if (updatedRows == 0) {
        return Result.failure(
          IllegalStateException("${currentProduct.name} এর স্টক শেষ হয়ে গেছে")
        )
      }
    }

    val subtotal = cartItems.sumOf { it.product.sellingPrice * it.cartItem.quantity }
    val appliedDelivery = if (subtotal >= freeDeliveryAbove || deliveryCharge <= 0.0) 0.0 else deliveryCharge
    val totalAmount = subtotal + appliedDelivery
    val totalCost = cartItems.sumOf { it.product.purchasePrice * it.cartItem.quantity }
    val totalProfit = subtotal - totalCost
    val now = System.currentTimeMillis()
    val orderNum = "GB-${(now % 1000000).toString().padStart(6, '0')}"

    val cleanRef = paymentReference.trim()
    // Payment is NEVER marked PAID automatically on client checkout; requires Admin verification
    val initialPaymentStatus =
      when (paymentMethod) {
        PaymentMethod.COD -> PaymentStatus.PENDING.code
        PaymentMethod.UPI ->
          if (cleanRef.isNotBlank()) PaymentStatus.PENDING_VERIFICATION.code
          else PaymentStatus.PENDING.code
        PaymentMethod.QR_CODE -> PaymentStatus.PENDING_VERIFICATION.code
      }

    val orderId =
      insertOrder(
        OrderEntity(
          orderNumber = orderNum,
          customerId = customerId,
          customerName = customerName.trim(),
          customerPhone = customerPhone.trim(),
          deliveryAddress = deliveryAddress.trim(),
          totalAmount = totalAmount,
          totalCost = totalCost,
          totalProfit = totalProfit,
          status = OrderStatus.PENDING.code,
          stockDeducted = true,
          paymentMethod = paymentMethod.code,
          paymentStatus = initialPaymentStatus,
          paymentReference = cleanRef,
          paymentVerifiedAt = null,
          createdAt = now,
          updatedAt = now,
        )
      )

    val orderItems =
      cartItems.map { entry ->
        OrderItemEntity(
          orderId = orderId,
          productId = entry.product.id,
          productName = entry.product.name,
          productUnit = entry.product.unit,
          productImagePath = entry.product.imagePath,
          quantity = entry.cartItem.quantity,
          purchasePrice = entry.product.purchasePrice,
          sellingPrice = entry.product.sellingPrice,
        )
      }
    insertOrderItems(orderItems)
    cartDao.clearCart(customerId)
    return Result.success(orderNum)
  }

  @Transaction
  suspend fun updateOrderStatusAtomic(
    orderId: Long,
    newStatus: OrderStatus,
    productDao: ProductDao,
  ): Result<Unit> {
    val existing = getOrderWithItemsById(orderId)
      ?: return Result.failure(IllegalStateException("অর্ডার পাওয়া যায়নি"))
    val order = existing.order

    if (newStatus == OrderStatus.CANCELLED && order.stockDeducted) {
      for (item in existing.items) {
        productDao.incrementStock(item.productId, item.quantity)
      }
      updateOrderStatusAndStockFlag(orderId, newStatus.code, stockDeducted = false)
      return Result.success(Unit)
    }

    if (newStatus != OrderStatus.CANCELLED && !order.stockDeducted) {
      for (item in existing.items) {
        val rows = productDao.decrementStockIfAvailable(item.productId, item.quantity)
        if (rows == 0) {
          return Result.failure(
            IllegalStateException("${item.productName} এর পর্যাপ্ত স্টক নেই")
          )
        }
      }
      updateOrderStatusAndStockFlag(orderId, newStatus.code, stockDeducted = true)
      return Result.success(Unit)
    }

    updateOrderStatusAndStockFlag(orderId, newStatus.code, stockDeducted = order.stockDeducted)
    return Result.success(Unit)
  }
}

@Dao
interface SettingsDao {
  @Query("SELECT * FROM store_settings WHERE id = 1 LIMIT 1")
  fun observeSettings(): Flow<StoreSettingsEntity?>

  @Query("SELECT * FROM store_settings WHERE id = 1 LIMIT 1")
  suspend fun getSettings(): StoreSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun saveSettings(settings: StoreSettingsEntity)
}
