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
  fun `admin product creation, customer order stock deduction, and cancel restoration work atomically`() =
    runTest {
      // 1. Setup owner admin
      val adminSetup = repo.setupOwnerAdmin("Store Owner", "owner@ghorerbazar.in", "secret123")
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

      val forbiddenAdminLogin = repo.loginAdmin("owner@ghorerbazar.in", "secret123")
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
    assertTrue(repo.setupOwnerAdmin("Owner", "owner@ghorerbazar.in", "secret123").isSuccess)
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
    assertTrue(repo.loginAdmin("owner@ghorerbazar.in", "secret123").isSuccess)
    assertTrue(repo.updateOrderStatus(savedQr.id, OrderStatus.ACCEPTED).isSuccess)
    assertTrue(repo.updateOrderPaymentStatus(savedQr.id, PaymentStatus.PAID).isSuccess)

    val verifiedOrder = repo.allOrders.first().first { it.order.id == savedQr.id }.order
    assertEquals(OrderStatus.ACCEPTED.code, verifiedOrder.status)
    assertEquals(PaymentStatus.PAID.code, verifiedOrder.paymentStatus)
    assertNotNull(verifiedOrder.paymentVerifiedAt)
  }
}
