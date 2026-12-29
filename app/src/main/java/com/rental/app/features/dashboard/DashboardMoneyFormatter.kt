package com.rental.app.features.dashboard

import java.text.NumberFormat
import java.util.Locale

internal object DashboardMoneyFormatter {
    fun format(value: Double): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return formatter.format(value)
    }
}
