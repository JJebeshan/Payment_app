package com.gpaytracker.domain

import java.util.Locale
import kotlin.math.abs

/**
 * Formats INR amounts using deterministic Indian numbering system grouping
 * (e.g., `₹1,24,500.00` or `₹249`), independent of host JVM/OEM CLDR quirks.
 */
object CurrencyFormatter {

    fun format(amount: Double): String {
        val hasPaise = abs(amount - amount.toLong()) > 0.001
        return formatInternal(amount, showDecimals = hasPaise)
    }

    fun formatAlwaysDecimals(amount: Double): String {
        return formatInternal(amount, showDecimals = true)
    }

    private fun formatInternal(amount: Double, showDecimals: Boolean): String {
        val isNegative = amount < 0.0
        val absolute = abs(amount)
        val formatted = String.format(Locale.US, "%.2f", absolute)
        val parts = formatted.split(".")
        val integerPart = parts[0]
        val fractionalPart = parts.getOrElse(1) { "00" }
        val groupedInt = groupIndianDigits(integerPart)
        val sign = if (isNegative) "-" else ""
        return if (showDecimals) {
            "${sign}₹$groupedInt.$fractionalPart"
        } else {
            "${sign}₹$groupedInt"
        }
    }

    private fun groupIndianDigits(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val pairs = remaining
            .reversed()
            .chunked(2)
            .joinToString(",")
            .reversed()
        return "$pairs,$lastThree"
    }
}
