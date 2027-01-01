package com.gpaytracker

import com.gpaytracker.domain.GPayPaymentParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GPayPaymentParserTest {

    @Test
    fun parsesStandardPaidRupeeSymbol() {
        val result = GPayPaymentParser.parse(
            title = "Google Pay",
            text = "Paid ₹249 to Swiggy"
        )
        assertNotNull(result)
        assertEquals(249.0, result!!.amount, 0.001)
        assertEquals("Swiggy", result.merchant)
    }

    @Test
    fun parsesRsWithDotCommasAndDecimals() {
        val result = GPayPaymentParser.parse(
            title = "Google Pay",
            text = "Paid Rs. 1,249.50 to Uber India"
        )
        assertNotNull(result)
        assertEquals(1249.50, result!!.amount, 0.001)
        assertEquals("Uber India", result.merchant)
    }

    @Test
    fun parsesInrSentFormat() {
        val result = GPayPaymentParser.parse(
            title = "Google Pay",
            text = "Sent INR 500 to Rahul Sharma"
        )
        assertNotNull(result)
        assertEquals(500.0, result!!.amount, 0.001)
        assertEquals("Rahul Sharma", result.merchant)
    }

    @Test
    fun parsesYouPaidMerchantBeforeAmount() {
        val result = GPayPaymentParser.parse(
            title = "Google Pay",
            text = "You paid Zomato ₹320.75"
        )
        assertNotNull(result)
        assertEquals(320.75, result!!.amount, 0.001)
        assertEquals("Zomato", result.merchant)
    }

    @Test
    fun parsesPaymentOfAndStripsTrailingNoise() {
        val result = GPayPaymentParser.parse(
            title = "Google Pay",
            text = "Payment of ₹450 to BigBasket successful"
        )
        assertNotNull(result)
        assertEquals(450.0, result!!.amount, 0.001)
        assertEquals("BigBasket", result.merchant)
    }

    @Test
    fun parsesAmountFirstFormat() {
        val result = GPayPaymentParser.parse(
            title = "Google Pay",
            text = "₹890 paid to Chai Point"
        )
        assertNotNull(result)
        assertEquals(890.0, result!!.amount, 0.001)
        assertEquals("Chai Point", result.merchant)
    }

    @Test
    fun parsesMerchantFromTitleWhenBodyOmitsPayee() {
        val result = GPayPaymentParser.parse(
            title = "Metro Rail",
            text = "You paid ₹45"
        )
        assertNotNull(result)
        assertEquals(45.0, result!!.amount, 0.001)
        assertEquals("Metro Rail", result.merchant)
    }

    @Test
    fun parsesIndianLakhAmount() {
        val result = GPayPaymentParser.parse(
            title = "Google Pay",
            text = "Paid ₹1,25,000.00 to Landlord"
        )
        assertNotNull(result)
        assertEquals(125000.0, result!!.amount, 0.001)
        assertEquals("Landlord", result.merchant)
    }

    @Test
    fun ignoresPromotionalAndNonPaymentNotifications() {
        val nonPayments = listOf(
            "Google Pay" to "You received ₹500 from Priya",
            "Google Pay" to "You earned a scratch card worth up to ₹100!",
            "Google Pay" to "Get flat ₹50 cashback on your next recharge",
            "Google Pay" to "Win up to ₹1,000 rewards this week",
            "Google Pay" to "Refer & earn ₹201 when you invite friends",
            "Google Pay" to "Amit requested ₹350 from you",
            "Google Pay" to "Payment of ₹450 to Swiggy failed",
            "Google Pay" to "Payment declined by your bank",
            "Google Pay" to "Your electricity bill due on 15 Jan",
            "Google Pay" to "Reminder: Pay credit card bill ₹8,400",
            "Google Pay" to "Refund of ₹199 credited to your account",
            "Google Pay" to "20% off offer on Blinkit orders",
            "Google Pay" to "Set up AutoPay mandate for Spotify"
        )

        for ((title, text) in nonPayments) {
            val result = GPayPaymentParser.parse(title = title, text = text)
            assertNull("Expected null for: $text", result)
        }
    }

    @Test
    fun ignoresZeroOrEmptyNotifications() {
        assertNull(GPayPaymentParser.parse(title = "", text = ""))
        assertNull(GPayPaymentParser.parse(title = "Google Pay", text = "Paid ₹0 to Swiggy"))
        assertNull(GPayPaymentParser.parse(title = "Google Pay", text = "Paid ₹0.00 to Swiggy"))
    }
}
