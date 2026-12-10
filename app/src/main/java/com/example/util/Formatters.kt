package com.example.util

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object Formatters {
  private val inrLocale = Locale("en", "IN")

  fun formatRupees(amount: Double): String {
    val rounded = amount.roundToLong()
    return if (kotlin.math.abs(amount - rounded) < 0.01) {
      "₹${NumberFormat.getNumberInstance(inrLocale).format(rounded)}"
    } else {
      "₹${String.format(inrLocale, "%.2f", amount)}"
    }
  }

  fun formatDateTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("bn", "IN"))
    return sdf.format(Date(timestamp))
  }

  fun formatDateTime(timestamp: Timestamp?): String {
    val millis = timestamp?.toDate()?.time ?: System.currentTimeMillis()
    return formatDateTime(millis)
  }

  fun formatShortDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM", Locale("bn", "IN"))
    return sdf.format(Date(timestamp))
  }
}
