package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CustomerEntity(
  val id: String = "",
  val userId: String = "",
  val name: String = "",
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  val authMethod: String = "GOOGLE",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  companion object {
    fun fromSnapshot(doc: DocumentSnapshot): CustomerEntity? {
      if (!doc.exists()) return null
      val data = doc.data ?: return null
      return CustomerEntity(
        id = doc.id,
        userId = (data["userId"] as? String) ?: doc.id,
        name = (data["name"] as? String).orEmpty(),
        phone = (data["phone"] as? String).orEmpty(),
        email = (data["email"] as? String).orEmpty(),
        address = (data["address"] as? String).orEmpty(),
        authMethod = (data["authMethod"] as? String) ?: "GOOGLE",
        createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      )
    }
  }
}

@Keep
@IgnoreExtraProperties
data class ProductEntity(
  val id: String = "",
  val name: String = "",
  val category: String = "",
  val unit: String = "",
  val purchasePrice: Double = 0.0,
  val sellingPrice: Double = 0.0,
  val stock: Int = 0,
  val lowStockThreshold: Int = 5,
  val description: String = "",
  val imagePath: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  companion object {
    fun fromSnapshot(doc: DocumentSnapshot): ProductEntity? {
      if (!doc.exists()) return null
      val data = doc.data ?: return null
      return ProductEntity(
        id = doc.id,
        name = (data["name"] as? String).orEmpty(),
        category = (data["category"] as? String).orEmpty(),
        unit = (data["unit"] as? String).orEmpty(),
        purchasePrice = (data["purchasePrice"] as? Number)?.toDouble() ?: 0.0,
        sellingPrice = (data["sellingPrice"] as? Number)?.toDouble() ?: 0.0,
        stock = (data["stock"] as? Number)?.toInt() ?: 0,
        lowStockThreshold = (data["lowStockThreshold"] as? Number)?.toInt() ?: 5,
        description = (data["description"] as? String).orEmpty(),
        imagePath = (data["imagePath"] as? String).orEmpty(),
        createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      )
    }
  }
}

@Keep
@IgnoreExtraProperties
data class CartItemEntity(
  val id: String = "",
  val productId: String = "",
  val quantity: Int = 1,
  @ServerTimestamp val addedAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  companion object {
    fun fromSnapshot(doc: DocumentSnapshot): CartItemEntity? {
      if (!doc.exists()) return null
      val data = doc.data ?: return null
      return CartItemEntity(
        id = doc.id,
        productId = (data["productId"] as? String) ?: doc.id,
        quantity = ((data["quantity"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
        addedAt = doc.getTimestamp("addedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      )
    }
  }
}

data class CartItemWithProduct(
  val cartItem: CartItemEntity,
  val product: ProductEntity,
)

@Keep
@IgnoreExtraProperties
data class OrderItemEntity(
  val productId: String = "",
  val productName: String = "",
  val productUnit: String = "",
  val productImagePath: String = "",
  val quantity: Int = 1,
  val purchasePrice: Double = 0.0,
  val sellingPrice: Double = 0.0,
) {
  fun toMap(): Map<String, Any> =
    mapOf(
      "productId" to productId,
      "productName" to productName,
      "productUnit" to productUnit,
      "productImagePath" to productImagePath,
      "quantity" to quantity,
      "purchasePrice" to purchasePrice,
      "sellingPrice" to sellingPrice,
    )

  companion object {
    fun fromMap(map: Map<*, *>): OrderItemEntity =
      OrderItemEntity(
        productId = (map["productId"] as? String).orEmpty(),
        productName = (map["productName"] as? String).orEmpty(),
        productUnit = (map["productUnit"] as? String).orEmpty(),
        productImagePath = (map["productImagePath"] as? String).orEmpty(),
        quantity = (map["quantity"] as? Number)?.toInt() ?: 1,
        purchasePrice = (map["purchasePrice"] as? Number)?.toDouble() ?: 0.0,
        sellingPrice = (map["sellingPrice"] as? Number)?.toDouble() ?: 0.0,
      )
  }
}

@Keep
@IgnoreExtraProperties
data class OrderEntity(
  val id: String = "",
  val orderNumber: String = "",
  val customerId: String = "",
  val customerName: String = "",
  val customerPhone: String = "",
  val deliveryAddress: String = "",
  val totalAmount: Double = 0.0,
  val totalCost: Double = 0.0,
  val totalProfit: Double = 0.0,
  val status: String = OrderStatus.PENDING.code,
  val stockDeducted: Boolean = true,
  val paymentMethod: String = PaymentMethod.COD.code,
  val paymentStatus: String = PaymentStatus.PENDING.code,
  val paymentReference: String = "",
  val paymentVerifiedAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  companion object {
    fun fromSnapshot(doc: DocumentSnapshot): OrderWithItems? {
      if (!doc.exists()) return null
      val data = doc.data ?: return null
      val rawItems = (data["items"] as? List<*>)?.mapNotNull { entry ->
        (entry as? Map<*, *>)?.let { OrderItemEntity.fromMap(it) }
      } ?: emptyList()

      val order =
        OrderEntity(
          id = doc.id,
          orderNumber = (data["orderNumber"] as? String).orEmpty(),
          customerId = (data["customerId"] as? String).orEmpty(),
          customerName = (data["customerName"] as? String).orEmpty(),
          customerPhone = (data["customerPhone"] as? String).orEmpty(),
          deliveryAddress = (data["deliveryAddress"] as? String).orEmpty(),
          totalAmount = (data["totalAmount"] as? Number)?.toDouble() ?: 0.0,
          totalCost = (data["totalCost"] as? Number)?.toDouble() ?: 0.0,
          totalProfit = (data["totalProfit"] as? Number)?.toDouble() ?: 0.0,
          status = OrderStatus.fromCode((data["status"] as? String).orEmpty()).code,
          stockDeducted = (data["stockDeducted"] as? Boolean) ?: true,
          paymentMethod = PaymentMethod.fromCode((data["paymentMethod"] as? String).orEmpty()).code,
          paymentStatus = PaymentStatus.fromCode((data["paymentStatus"] as? String).orEmpty()).code,
          paymentReference = (data["paymentReference"] as? String).orEmpty(),
          paymentVerifiedAt =
            doc.getTimestamp("paymentVerifiedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
          createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
          updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        )
      return OrderWithItems(order = order, items = rawItems)
    }
  }
}

data class OrderWithItems(
  val order: OrderEntity,
  val items: List<OrderItemEntity> = emptyList(),
)

@Keep
@IgnoreExtraProperties
data class StoreSettingsEntity(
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
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  companion object {
    fun fromSnapshot(doc: DocumentSnapshot): StoreSettingsEntity {
      if (!doc.exists()) return StoreSettingsEntity()
      val data = doc.data ?: return StoreSettingsEntity()
      return StoreSettingsEntity(
        storeNameBn = (data["storeNameBn"] as? String)?.ifBlank { "ঘরের বাজার" } ?: "ঘরের বাজার",
        storeNameEn = (data["storeNameEn"] as? String)?.ifBlank { "Ghorer Bazar" } ?: "Ghorer Bazar",
        storePhone = (data["storePhone"] as? String).orEmpty(),
        storeAddress = (data["storeAddress"] as? String).orEmpty(),
        deliveryCharge = (data["deliveryCharge"] as? Number)?.toDouble() ?: 0.0,
        freeDeliveryAbove = (data["freeDeliveryAbove"] as? Number)?.toDouble() ?: 499.0,
        defaultLowStockThreshold = (data["defaultLowStockThreshold"] as? Number)?.toInt() ?: 5,
        upiId = (data["upiId"] as? String).orEmpty(),
        upiPayeeName = (data["upiPayeeName"] as? String)?.ifBlank { "Ghorer Bazar" } ?: "Ghorer Bazar",
        qrCodeImagePath = (data["qrCodeImagePath"] as? String).orEmpty(),
        promoBannerTitle = (data["promoBannerTitle"] as? String) ?: "আজকে ২০ টাকার ধনেপাতা ফ্রী",
        promoBannerSubtitle = (data["promoBannerSubtitle"] as? String) ?: "২৯৯ টাকার অর্ডার করলে",
        promoBannerEnabled = (data["promoBannerEnabled"] as? Boolean) ?: true,
        updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      )
    }
  }
}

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
