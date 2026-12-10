package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductEntity
import com.example.data.model.StoreCategories
import com.example.data.model.StoreSettingsEntity
import com.example.data.security.GoogleAuthHelper
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun `app name matches Ghorer Bazar Bengali branding and firestore config exists`() {
    assertEquals("ঘরের বাজার", context.getString(R.string.app_name))
    assertEquals(
      "ai-studio-android-dc3bdc54-efb4-4d33-a027-4e2728005a54",
      context.getString(R.string.firestore_database_id),
    )
    assertFalse(context.getString(R.string.default_web_client_id).isBlank())
  }

  @Test
  fun `authorized owner email matches store owner strictly`() {
    assertEquals("priyaranjansingha661@gmail.com", GoogleAuthHelper.AUTHORIZED_OWNER_EMAIL)
    assertFalse(GoogleAuthHelper.isAuthorizedOwner(null))
  }

  @Test
  fun `default store settings and promo banner match specification`() {
    val settings = StoreSettingsEntity()
    assertEquals("আজকে ২০ টাকার ধনেপাতা ফ্রী", settings.promoBannerTitle)
    assertEquals("২৯৯ টাকার অর্ডার করলে", settings.promoBannerSubtitle)
    assertTrue(settings.promoBannerEnabled)
  }

  @Test
  fun `home category filtering classifies vegetables leafy greens potatoes fruits and others`() {
    val potato = ProductEntity(id = "p1", name = "জ্যোতি আলু", category = "আলু", unit = "১ কেজি", sellingPrice = 28.0)
    val greens = ProductEntity(id = "p2", name = "পালং শাক", category = "শাক", unit = "৫০০ গ্রাম", sellingPrice = 20.0)
    val fruit = ProductEntity(id = "p3", name = "পাকা আম", category = "ফল", unit = "১ কেজি", sellingPrice = 110.0)
    val rice = ProductEntity(id = "p4", name = "মিনিকেট চাল", category = "চাল ও ডাল", unit = "১ কেজি", sellingPrice = 62.0)

    val all = listOf(potato, greens, fruit, rice)
    assertEquals(4, all.count { StoreCategories.matchesHomeCategory(it, "সব পণ্য") })
    assertEquals(1, all.count { StoreCategories.matchesHomeCategory(it, "আলু") })
    assertEquals(1, all.count { StoreCategories.matchesHomeCategory(it, "শাক") })
    assertEquals(1, all.count { StoreCategories.matchesHomeCategory(it, "ফল") })
    assertEquals(1, all.count { StoreCategories.matchesHomeCategory(it, "অন্যান্য") })
  }

  @Test
  fun `enum fallback parsing handles unknown codes safely without throwing`() {
    assertEquals(OrderStatus.PENDING, OrderStatus.fromCode("UNKNOWN_STATUS"))
    assertEquals(PaymentMethod.COD, PaymentMethod.fromCode("UNKNOWN_METHOD"))
    assertEquals(PaymentStatus.PENDING, PaymentStatus.fromCode("UNKNOWN_PAYMENT"))
    assertEquals("₹250", Formatters.formatRupees(250.0))
  }
}
