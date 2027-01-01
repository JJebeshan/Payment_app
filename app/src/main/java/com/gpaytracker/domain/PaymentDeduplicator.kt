package com.gpaytracker.domain

import java.security.MessageDigest
import java.util.Locale

/**
 * Generates deterministic SHA-256 deduplication keys from
 * `(normalized amount, normalized merchant, timestamp rounded to 1 minute)`.
 */
object PaymentDeduplicator {

    private const val ONE_MINUTE_MS = 60_000L

    fun roundToMinute(timestampMillis: Long): Long {
        return Math.floorDiv(timestampMillis, ONE_MINUTE_MS)
    }

    fun computeHash(amount: Double, merchant: String, timestampMillis: Long): String {
        val normalizedAmount = String.format(Locale.US, "%.2f", amount)
        val normalizedMerchant = merchant
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
        val minuteBucket = roundToMinute(timestampMillis)
        val payload = "$normalizedAmount|$normalizedMerchant|$minuteBucket"

        val digest = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (byte in digest) {
                val hex = (byte.toInt() and 0xFF).toString(16)
                if (hex.length == 1) append('0')
                append(hex)
            }
        }
    }
}
