package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "admin_accounts")
data class AdminAccountEntity(
  @PrimaryKey val email: String,
  val name: String,
  val passwordHash: String,
  val salt: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "customers")
data class CustomerEntity(
  @PrimaryKey val id: String,
  val name: String,
  val phone: String,
  val email: String = "",
  val address: String = "",
  val authMethod: String, // "PHONE_OTP" or "GOOGLE"
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "products")
data class ProductEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val category: String,
  val unit: String,
  val purchasePrice: Double,
  val sellingPrice: Double,
  val stock: Int,
  val lowStockThreshold: Int = 5,
  val description: String = "",
  val imagePath: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "cart_items",
  foreignKeys = [
    ForeignKey(
      entity = ProductEntity::class,
      parentColumns = ["id"],
      childColumns = ["productId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["customerId", "productId"], unique = true), Index(value = ["productId"])],
)
data class CartItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val customerId: String,
  val productId: Long,
  val quantity: Int,
  val addedAt: Long = System.currentTimeMillis(),
)

data class CartItemWithProduct(
  @Embedded val cartItem: CartItemEntity,
  @Relation(parentColumn = "productId", entityColumn = "id")
  val product: ProductEntity,
)

@Entity(tableName = "orders")
data class OrderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val orderNumber: String,
  val customerId: String,
  val customerName: String,
  val customerPhone: String,
  val deliveryAddress: String,
  val totalAmount: Double,
  val totalCost: Double,
  val totalProfit: Double,
  val status: String, // PENDING, ACCEPTED, PROCESSING, SHIPPED, DELIVERED, CANCELLED
  val stockDeducted: Boolean = true,
  val paymentMethod: String = PaymentMethod.COD.code, // COD, UPI, QR_CODE
  val paymentStatus: String = PaymentStatus.PENDING.code, // PENDING, PENDING_VERIFICATION, PAID, FAILED, REFUNDED
  val paymentReference: String = "",
  val paymentVerifiedAt: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "order_items",
  foreignKeys = [
    ForeignKey(
      entity = OrderEntity::class,
      parentColumns = ["id"],
      childColumns = ["orderId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["orderId"])],
)
data class OrderItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val orderId: Long,
  val productId: Long,
  val productName: String,
  val productUnit: String,
  val productImagePath: String,
  val quantity: Int,
  val purchasePrice: Double,
  val sellingPrice: Double,
)

data class OrderWithItems(
  @Embedded val order: OrderEntity,
  @Relation(parentColumn = "id", entityColumn = "orderId")
  val items: List<OrderItemEntity>,
)

@Entity(tableName = "store_settings")
data class StoreSettingsEntity(
  @PrimaryKey val id: Int = 1,
  val storeNameBn: String = "ঘরের বাজার",
  val storeNameEn: String = "Ghorer Bazar",
  val storePhone: String = "",
  val storeAddress: String = "",
  val deliveryCharge: Double = 0.0,
  val freeDeliveryAbove: Double = 499.0,
  val defaultLowStockThreshold: Int = 5,
  val upiId: String = "",
  val upiPayeeName: String = "Ghorer Bazar",
  val qrCodeImagePath: String = "",
  val promoBannerTitle: String = "আজকে ২০ টাকার ধনেপাতা ফ্রী",
  val promoBannerSubtitle: String = "২৯৯ টাকার অর্ডার করলে",
  val promoBannerEnabled: Boolean = true,
)

enum class OrderStatus(val code: String, val labelBn: String, val labelEn: String) {
  PENDING("PENDING", "অপেক্ষমাণ", "Pending"),
  ACCEPTED("ACCEPTED", "গৃহীত", "Accepted"),
  PROCESSING("PROCESSING", "প্রস্তুত হচ্ছে", "Processing"),
  SHIPPED("SHIPPED", "পথে আছে", "Shipped"),
  DELIVERED("DELIVERED", "ডেলিভারড", "Delivered"),
  CANCELLED("CANCELLED", "বাতিল", "Cancelled");

  companion object {
    fun fromCode(code: String): OrderStatus =
      entries.firstOrNull { it.code == code } ?: PENDING
  }
}

enum class PaymentMethod(val code: String, val labelBn: String, val labelEn: String) {
  COD("COD", "ক্যাশ অন ডেলিভারি", "Cash on Delivery"),
  UPI("UPI", "ইউপিআই পেমেন্ট", "UPI Payment"),
  QR_CODE("QR_CODE", "কিউআর কোড পেমেন্ট", "QR Code Payment");

  companion object {
    fun fromCode(code: String): PaymentMethod =
      entries.firstOrNull { it.code == code } ?: COD
  }
}

enum class PaymentStatus(val code: String, val labelBn: String, val labelEn: String) {
  PENDING("PENDING", "অপেক্ষমাণ", "Pending"),
  PENDING_VERIFICATION("PENDING_VERIFICATION", "যাচাই অপেক্ষমাণ", "Pending Verification"),
  PAID("PAID", "পরিশোধিত", "Paid"),
  FAILED("FAILED", "ব্যর্থ", "Failed"),
  REFUNDED("REFUNDED", "রিফান্ডেড", "Refunded");

  companion object {
    fun fromCode(code: String): PaymentStatus =
      entries.firstOrNull { it.code == code } ?: PENDING
  }
}

object StoreCategories {
  val homeCategories: List<String> =
    listOf("সব পণ্য", "আলু", "সবজি", "শাক", "ফল", "অন্যান্য")

  val all: List<String> =
    listOf(
      "আলু",
      "সবজি",
      "শাক",
      "ফল",
      "চাল ও ডাল",
      "তেল ও মসলা",
      "দুগ্ধজাত ও ডিম",
      "পানীয় ও চা",
      "স্ন্যাকস ও বেকারি",
      "গৃহস্থালী সামগ্রী",
      "অন্যান্য",
    )

  fun matchesHomeCategory(product: ProductEntity, selectedCategory: String): Boolean {
    return when (selectedCategory) {
      "সব পণ্য", "সব" -> true
      "আলু" -> product.category == "আলু" || product.name.contains("আলু", ignoreCase = true)
      "সবজি" -> product.category == "সবজি" || product.category == "শাকসবজি"
      "শাক" -> product.category == "শাক"
      "ফল" -> product.category == "ফল" || product.category == "ফলমূল"
      "অন্যান্য" ->
        product.category !in listOf("আলু", "সবজি", "শাকসবজি", "শাক", "ফল", "ফলমূল")
      else -> product.category == selectedCategory
    }
  }

  val units: List<String> = listOf("কেজি", "গ্রাম", "লিটার", "মিলি", "পিস", "প্যাকেট", "ডজন")
}
