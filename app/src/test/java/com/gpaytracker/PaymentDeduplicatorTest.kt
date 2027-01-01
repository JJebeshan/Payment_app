package com.gpaytracker

import com.gpaytracker.domain.PaymentDeduplicator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PaymentDeduplicatorTest {

    @Test
    fun sameMinuteBucketProducesIdenticalHash() {
        val baseMinute = 1_767_240_000_000L // exact minute boundary
        val hash1 = PaymentDeduplicator.computeHash(250.0, "Swiggy", baseMinute + 5_000L)
        val hash2 = PaymentDeduplicator.computeHash(250.0, "Swiggy", baseMinute + 55_000L)

        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
    }

    @Test
    fun differentMinuteBucketProducesDifferentHash() {
        val baseMinute = 1_767_240_000_000L
        val hash1 = PaymentDeduplicator.computeHash(250.0, "Swiggy", baseMinute + 59_000L)
        val hash2 = PaymentDeduplicator.computeHash(250.0, "Swiggy", baseMinute + 60_000L)

        assertNotEquals(hash1, hash2)
    }

    @Test
    fun normalizesMerchantCaseWhitespaceAndAmountPrecision() {
        val ts = 1_767_240_010_000L
        val hash1 = PaymentDeduplicator.computeHash(250.0, "  Uber   India ", ts)
        val hash2 = PaymentDeduplicator.computeHash(250.00, "uber india", ts)

        assertEquals(hash1, hash2)
    }

    @Test
    fun differentAmountOrMerchantProducesDifferentHash() {
        val ts = 1_767_240_010_000L
        val base = PaymentDeduplicator.computeHash(250.0, "Swiggy", ts)
        val diffAmount = PaymentDeduplicator.computeHash(250.5, "Swiggy", ts)
        val diffMerchant = PaymentDeduplicator.computeHash(250.0, "Zomato", ts)

        assertNotEquals(base, diffAmount)
        assertNotEquals(base, diffMerchant)
    }
}
