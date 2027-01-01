package com.gpaytracker

import com.gpaytracker.domain.CurrencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatterTest {

    @Test
    fun formatsIntegerAmountsWithoutDecimals() {
        assertEquals("₹249", CurrencyFormatter.format(249.0))
        assertEquals("₹1,24,500", CurrencyFormatter.format(124500.0))
        assertEquals("₹1,00,00,000", CurrencyFormatter.format(10000000.0))
    }

    @Test
    fun formatsDecimalAmountsWithTwoDigits() {
        assertEquals("₹180.50", CurrencyFormatter.format(180.5))
        assertEquals("₹1,249.75", CurrencyFormatter.format(1249.75))
    }

    @Test
    fun formatsAlwaysWithTwoDecimalsForSummary() {
        assertEquals("₹0.00", CurrencyFormatter.formatAlwaysDecimals(0.0))
        assertEquals("₹1,24,500.00", CurrencyFormatter.formatAlwaysDecimals(124500.0))
    }
}
