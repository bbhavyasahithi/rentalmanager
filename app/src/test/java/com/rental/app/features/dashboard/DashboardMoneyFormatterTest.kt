package com.rental.app.features.dashboard

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardMoneyFormatterTest {
    @Test
    fun formatsRupeesWithIndianDigitGroupingAndTwoDecimalPlaces() {
        assertEquals("₹12,345.67", DashboardMoneyFormatter.format(12345.67))
    }

    @Test
    fun keepsTwoDecimalPlacesForWholeRupeeAmounts() {
        assertEquals("₹1,200.00", DashboardMoneyFormatter.format(1200.0))
    }
}
