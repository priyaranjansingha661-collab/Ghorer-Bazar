package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.OrderStatus
import com.example.data.local.PaymentMethod
import com.example.data.local.PaymentStatus
import com.example.data.repository.StoreRepository
import com.example.data.security.SessionPreferences
import com.example.data.security.UserRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: AppDatabase
  private lateinit var sessionPrefs: SessionPreferences
  private lateinit var repo: StoreRepository

  private val ownerEmail = StoreRepository.AUTHORIZED_OWNER_EMAIL

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    sessionPrefs = SessionPreferences(context)
    runBlocking { sessionPrefs.clearSession() }
    repo = StoreRepository(db, sessionPrefs)
  }

  @After
  fun tearDown() {
    runBlocking { sessionPrefs.clearSession() }
    db.close()
  }

  @Test
  fun `app name matches Ghorer Bazar Bengali branding`() {
    val appName = context.getString(R.string.app_name)
    assertEquals("ঘরের বাজার", appName)
  }

  @Test
  fun `initial database is completely empty and zeroed`() = runTest {
    assertEquals(0, repo.allProducts.first().size)
    assertEquals(0, repo.allOrders.first().size)
    assertEquals(0, repo.allCustomers.first().size)
    assertEquals(false, repo.hasAdminAccount.first())
  }

  @Test
  fun `only authorized owner Google account gets admin access and other Google accounts remain customers`() =
    runTest {
      // 1. Unauthorized account cannot register as initial owner admin
      val nonOwnerSetup = repo.setupOwnerAdmin("Other User", "other@gmail.com", "secret123")
      assertTrue(nonOwnerSetup.isFailure)
      assertTrue(nonOwnerSetup.exceptionOrNull() is SecurityException)

      // 2. Unauthorized Google account cannot use private admin Google login
      val nonOwnerAdminGoogle = repo.loginAdminWithGoogle("Other User", "other@gmail.com")
      assertTrue(nonOwnerAdminGoogle.isFailure)
      assertTrue(nonOwnerAdminGoogle.exceptionOrNull() is SecurityException)

      // 3. Regular Google account signing in via standard Google button gets CUSTOMER only
      val otherGoogleLogin = repo.loginWithGoogle("রাহুল", "rahul@gmail.com")
      assertTrue(otherGoogleLogin.isSuccess)
      assertEquals(UserRole.CUSTOMER, otherGoogleLogin.getOrThrow())
      assertEquals(UserRole.CUSTOMER, repo.sessionFlow.first().role)

      // 4. Customer is strictly denied all admin actions and escalation
      assertTrue(
        repo.saveProduct(null, "চাল", "চাল ও ডাল", "কেজি", 50.0, 60.0, 5, 2, "", "").exceptionOrNull()
          is SecurityException
      )
      assertTrue(repo.loginAdminWithGoogle("Owner", ownerEmail).exceptionOrNull() is SecurityException)
      assertTrue(repo.loginWithGoogle("Owner", ownerEmail).exceptionOrNull() is SecurityException)

      // 5. After logout, authorized owner Google account logs in seamlessly as ADMIN
      repo.logout()
      val ownerGoogleLogin = repo.loginWithGoogle("Priyaranjan", "  PRIYARANJANSINGHA661@GMAIL.COM ")
      assertTrue(ownerGoogleLogin.isSuccess)
      assertEquals(UserRole.ADMIN, ownerGoogleLogin.getOrThrow())
      assertEquals(UserRole.ADMIN, repo.sessionFlow.first().role)
      assertEquals(ownerEmail, repo.sessionFlow.first().userId)
      assertEquals(true, repo.hasAdminAccount.first())

      // 6. Owner can set an optional backup password from Admin Settings and later log in with it
      assertTrue(repo.changeAdminPassword("", "ownerPass123").isSuccess)
      repo.logout()
      assertTrue(repo.loginAdmin(ownerEmail, "ownerPass123").isSuccess)
      assertEquals(UserRole.ADMIN, repo.sessionFlow.first().role)
    }

  @Test
  fun `admin full product, photo, price, stock, and order management works and persists`() =
    runTest {
      // Owner signs in via authorized Google account on private gate
      assertTrue(repo.loginAdminWithGoogle("Priyaranjan", ownerEmail).isSuccess)

      // Add product with image path, purchase price, selling price, stock
      assertTrue(
        repo.saveProduct(
          existingId = null,
          name = "বাসমতী চাল",
          category = "চাল ও ডাল",
          unit = "কেজি",
          purchasePrice = 80.0,
          sellingPrice = 110.0,
          stock = 15,
          lowStockThreshold = 4,
          description = "প্রিমিয়াম বাসমতী চাল",
          imagePath = "/tmp/basmati_v1.jpg",
        ).isSuccess
      )
      val created = repo.allProducts.first().single()
      assertEquals(110.0, created.sellingPrice, 0.01)
      assertEquals(15, created.stock)

      // Edit product: update photo, prices, stock
      assertTrue(
        repo.saveProduct(
          existingId = created.id,
          name = "বাসমতী চাল (স্পেশাল)",
          category = "চাল ও ডাল",
          unit = "কেজি",
          purchasePrice = 85.0,
          sellingPrice = 120.0,
          stock = 20,
          lowStockThreshold = 4,
          description = "আপডেটেড চাল",
          imagePath = "/tmp/basmati_v2.jpg",
        ).isSuccess
      )
      val updated = repo.allProducts.first().single()
      assertEquals("বাসমতী চাল (স্পেশাল)", updated.name)
      assertEquals(120.0, updated.sellingPrice, 0.01)
      assertEquals("/tmp/basmati_v2.jpg", updated.imagePath)

      // Direct stock update
      assertTrue(repo.updateStock(updated.id, 12).isSuccess)
      assertEquals(12, repo.allProducts.first().single().stock)

      // Customer places an order
      repo.logout()
      assertTrue(repo.loginWithGoogle("অমিত", "amit@gmail.com").isSuccess)
      assertTrue(repo.addToCart(updated, 2).isSuccess)
      val orderRes = repo.placeOrder("অমিত", "9876543210", "কলকাতা ৭০০০২৯", PaymentMethod.COD, "")
      assertTrue(orderRes.isSuccess)
      assertEquals(10, repo.allProducts.first().single().stock)

      // Owner accepts -> processes -> ships -> delivers & marks COD Paid
      repo.logout()
      assertTrue(repo.loginWithGoogle("Priyaranjan", ownerEmail).isSuccess)
      val orderId = repo.allOrders.first().single().order.id
      assertTrue(repo.updateOrderStatus(orderId, OrderStatus.ACCEPTED).isSuccess)
      assertTrue(repo.updateOrderStatus(orderId, OrderStatus.PROCESSING).isSuccess)
      assertTrue(repo.updateOrderStatus(orderId, OrderStatus.SHIPPED).isSuccess)
      assertTrue(repo.updateOrderStatus(orderId, OrderStatus.DELIVERED).isSuccess)
      assertTrue(repo.updateOrderPaymentStatus(orderId, PaymentStatus.PAID).isSuccess)

      val deliveredOrder = repo.allOrders.first().single().order
      assertEquals(OrderStatus.DELIVERED.code, deliveredOrder.status)
      assertEquals(PaymentStatus.PAID.code, deliveredOrder.paymentStatus)
      assertEquals(70.0, deliveredOrder.totalProfit, 0.01) // (120 - 85) * 2 = 70

      // Delete product
      assertTrue(repo.deleteProduct(updated).isSuccess)
      assertEquals(0, repo.allProducts.first().size)
    }

  @Test
  fun `admin product creation, customer order stock deduction, and cancel restoration work atomically`() =
    runTest {
      // 1. Setup owner admin with authorized owner email
      val adminSetup = repo.setupOwnerAdmin("Store Owner", ownerEmail, "secret123")
      assertTrue(adminSetup.isSuccess)

      // 2. Admin adds product (stock = 10)
      val addProd =
        repo.saveProduct(
          existingId = null,
          name = "মিনিকেট চাল",
          category = "চাল ও ডাল",
          unit = "কেজি",
          purchasePrice = 52.0,
          sellingPrice = 65.0,
          stock = 10,
          lowStockThreshold = 3,
          description = "তাজা মিনিকেট চাল",
          imagePath = "",
        )
      assertTrue(addProd.isSuccess)
      val product = repo.allProducts.first().single()
      assertEquals(10, product.stock)

      // 3. Switch to customer session
      repo.logout()
      val custLogin = repo.loginCustomerWithPhone("রহিম", "9876543210")
      assertTrue(custLogin.isSuccess)

      // 4. Customer cannot perform admin operations or escalate role
      val forbiddenProd =
        repo.saveProduct(null, "Test", "অন্যান্য", "পিস", 10.0, 20.0, 5, 2, "", "")
      assertTrue(forbiddenProd.isFailure)
      assertTrue(forbiddenProd.exceptionOrNull() is SecurityException)

      val forbiddenAdminLogin = repo.loginAdmin(ownerEmail, "secret123")
      assertTrue(forbiddenAdminLogin.isFailure)
      assertTrue(forbiddenAdminLogin.exceptionOrNull() is SecurityException)

      val forbiddenPaySettings = repo.savePaymentSettings("hack@upi", "Hacker", "")
      assertTrue(forbiddenPaySettings.isFailure)
      assertTrue(forbiddenPaySettings.exceptionOrNull() is SecurityException)

      // 5. Customer adds 3 units to cart and places COD order
      assertTrue(repo.addToCart(product, 3).isSuccess)
      val orderRes = repo.placeOrder("রহিম", "9876543210", "কলকাতা ৭০০০০১", PaymentMethod.COD, "")
      assertTrue(orderRes.isSuccess)

      // Stock automatically deducted from 10 -> 7, COD payment starts PENDING (not PAID)
      assertEquals(7, repo.allProducts.first().single().stock)
      val orders = repo.allOrders.first()
      assertEquals(1, orders.size)
      assertEquals(OrderStatus.PENDING.code, orders.single().order.status)
      assertEquals(PaymentMethod.COD.code, orders.single().order.paymentMethod)
      assertEquals(PaymentStatus.PENDING.code, orders.single().order.paymentStatus)

      // Customer cannot mark their own order Paid
      val forbiddenPayVerify = repo.updateOrderPaymentStatus(orders.single().order.id, PaymentStatus.PAID)
      assertTrue(forbiddenPayVerify.isFailure)
      assertTrue(forbiddenPayVerify.exceptionOrNull() is SecurityException)

      // 6. Customer cancels pending order -> stock restored 7 -> 10
      assertTrue(repo.cancelCustomerOrder(orders.single().order.id).isSuccess)
      assertEquals(10, repo.allProducts.first().single().stock)
      assertEquals(OrderStatus.CANCELLED.code, repo.allOrders.first().single().order.status)
    }

  @Test
  fun `UPI and QR Code payments never auto-mark Paid and require Admin verification`() = runTest {
    assertTrue(repo.setupOwnerAdmin("Owner", ownerEmail, "secret123").isSuccess)
    assertTrue(
      repo.savePaymentSettings(
        upiId = "ghorerbazar@okicici",
        upiPayeeName = "Ghorer Bazar",
        qrCodeImagePath = "/tmp/shop_qr.png",
      ).isSuccess
    )
    assertTrue(
      repo.saveProduct(null, "সরিষার তেল", "তেল ও মসলা", "লিটার", 120.0, 150.0, 20, 5, "", "").isSuccess
    )
    val product = repo.allProducts.first().single()

    repo.logout()
    assertTrue(repo.loginCustomerWithGoogle("সুমন", "suman@gmail.com").isSuccess)

    // QR Code payment requires UTR and starts PENDING_VERIFICATION
    assertTrue(repo.addToCart(product, 1).isSuccess)
    val missingUtr = repo.placeOrder("সুমন", "9123456789", "হাওড়া ৭১১১০১", PaymentMethod.QR_CODE, "123")
    assertTrue(missingUtr.isFailure)

    val qrOrder = repo.placeOrder("সুমন", "9123456789", "হাওড়া ৭১১১০১", PaymentMethod.QR_CODE, "UTR408912345")
    assertTrue(qrOrder.isSuccess)
    val savedQr = repo.allOrders.first().single().order
    assertEquals(PaymentMethod.QR_CODE.code, savedQr.paymentMethod)
    assertEquals(PaymentStatus.PENDING_VERIFICATION.code, savedQr.paymentStatus)
    assertEquals("UTR408912345", savedQr.paymentReference)
    assertNull(savedQr.paymentVerifiedAt)

    // UPI payment without reference stays PENDING, never auto-PAID
    assertTrue(repo.addToCart(product, 1).isSuccess)
    val upiOrder = repo.placeOrder("সুমন", "9123456789", "হাওড়া ৭১১১০১", PaymentMethod.UPI, "")
    assertTrue(upiOrder.isSuccess)
    val savedUpi = repo.allOrders.first().first { it.order.id != savedQr.id }.order
    assertEquals(PaymentMethod.UPI.code, savedUpi.paymentMethod)
    assertEquals(PaymentStatus.PENDING.code, savedUpi.paymentStatus)

    // Admin logs in to accept order and verify QR payment
    repo.logout()
    assertTrue(repo.loginAdmin(ownerEmail, "secret123").isSuccess)
    assertTrue(repo.updateOrderStatus(savedQr.id, OrderStatus.ACCEPTED).isSuccess)
    assertTrue(repo.updateOrderPaymentStatus(savedQr.id, PaymentStatus.PAID).isSuccess)

    val verifiedOrder = repo.allOrders.first().first { it.order.id == savedQr.id }.order
    assertEquals(OrderStatus.ACCEPTED.code, verifiedOrder.status)
    assertEquals(PaymentStatus.PAID.code, verifiedOrder.paymentStatus)
    assertNotNull(verifiedOrder.paymentVerifiedAt)
  }

  @Test
  fun `admin can customize promotional banner and home categories filter products accurately`() =
    runTest {
      // Default banner values
      val initialSettings = repo.storeSettings.first()
      assertEquals("আজকে ২০ টাকার ধনেপাতা ফ্রী", initialSettings.promoBannerTitle)
      assertEquals("২৯৯ টাকার অর্ডার করলে", initialSettings.promoBannerSubtitle)
      assertTrue(initialSettings.promoBannerEnabled)

      // Customer cannot edit promotional banner
      assertTrue(repo.loginWithGoogle("ক্রেতা", "buyer@gmail.com").isSuccess)
      val forbiddenBanner = repo.savePromoBannerSettings("Hacked", "Free", true)
      assertTrue(forbiddenBanner.isFailure)
      assertTrue(forbiddenBanner.exceptionOrNull() is SecurityException)

      // Authorized owner can edit promotional banner and add products in home categories
      repo.logout()
      assertTrue(repo.loginWithGoogle("Owner", ownerEmail).isSuccess)
      assertTrue(
        repo.savePromoBannerSettings(
          title = "সকল শাকসবজিতে ১০% ছাড়",
          subtitle = "৩৯৯ টাকার অর্ডার করলে",
          enabled = true,
        ).isSuccess
      )
      val updatedSettings = repo.storeSettings.first()
      assertEquals("সকল শাকসবজিতে ১০% ছাড়", updatedSettings.promoBannerTitle)
      assertEquals("৩৯৯ টাকার অর্ডার করলে", updatedSettings.promoBannerSubtitle)

      assertTrue(repo.saveProduct(null, "জ্যোতি আলু", "আলু", "১ কেজি", 20.0, 28.0, 30, 5, "", "").isSuccess)
      assertTrue(repo.saveProduct(null, "পালং শাক", "শাক", "৫০০ গ্রাম", 12.0, 20.0, 15, 5, "", "").isSuccess)
      assertTrue(repo.saveProduct(null, "পাকা আম", "ফল", "১ কেজি", 80.0, 110.0, 10, 3, "", "").isSuccess)
      assertTrue(repo.saveProduct(null, "মিনিকেট চাল", "চাল ও ডাল", "১ কেজি", 50.0, 62.0, 25, 5, "", "").isSuccess)

      val products = repo.allProducts.first()
      assertEquals(4, products.count { com.example.data.local.StoreCategories.matchesHomeCategory(it, "সব পণ্য") })
      assertEquals(1, products.count { com.example.data.local.StoreCategories.matchesHomeCategory(it, "আলু") })
      assertEquals(1, products.count { com.example.data.local.StoreCategories.matchesHomeCategory(it, "শাক") })
      assertEquals(1, products.count { com.example.data.local.StoreCategories.matchesHomeCategory(it, "ফল") })
      assertEquals(1, products.count { com.example.data.local.StoreCategories.matchesHomeCategory(it, "অন্যান্য") })
    }

  @Test
  fun `mobile login accepts 10 digit, 11 digit, and prefixed country code numbers`() = runTest {
    assertTrue(repo.loginCustomerWithPhone("সুমনা", "+91 9876543210").isSuccess)
    assertEquals(UserRole.CUSTOMER, repo.sessionFlow.first().role)
    assertEquals("phone:9876543210", repo.sessionFlow.first().userId)

    repo.logout()
    assertTrue(repo.loginCustomerWithPhone("তানভীর", "01712345678").isSuccess)
    assertEquals(UserRole.CUSTOMER, repo.sessionFlow.first().role)
    assertEquals("1712345678", repo.observeCustomer(repo.sessionFlow.first().userId).first()!!.phone)
  }
}
