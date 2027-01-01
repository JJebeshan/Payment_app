package com.gpaytracker.notification

import android.content.Context
import com.gpaytracker.data.model.PendingPayment
import com.gpaytracker.domain.GPayPaymentParser
import com.gpaytracker.domain.PaymentDeduplicator
import java.util.concurrent.atomic.AtomicInteger

data class SimulationResult(
    val posted: Boolean,
    val rawMessage: String,
    val reason: String? = null
)

/**
 * Debug helper that runs realistic Google Pay India payment strings through the exact same
 * parser, deduplicator, and custom RemoteViews notifier used by [GPayNotificationListenerService].
 */
object PaymentSimulator {

    private data class SampleNotification(val title: String, val text: String)

    private val samples = listOf(
        SampleNotification("Google Pay", "Paid ₹249 to Swiggy"),
        SampleNotification("Google Pay", "Sent ₹180.50 to Uber India"),
        SampleNotification("Google Pay", "You paid ₹65 to Chai Point"),
        SampleNotification("Google Pay", "Payment of Rs. 1,499 to Amazon Pay successful"),
        SampleNotification("Google Pay", "Paid INR 320 to Zomato"),
        SampleNotification("Metro Rail", "You paid ₹45"),
        SampleNotification("Google Pay", "₹890 paid to BigBasket")
    )

    private val cursor = AtomicInteger(0)

    fun simulateNextPayment(context: Context): SimulationResult {
        val index = cursor.getAndIncrement()
        val sample = samples[index % samples.size]
        val parsed = GPayPaymentParser.parse(title = sample.title, text = sample.text)
            ?: return SimulationResult(
                posted = false,
                rawMessage = sample.text,
                reason = "Sample message did not match payment regex."
            )

        // Advance synthetic minute offset slightly only for debug re-testing so repeated taps
        // in the same minute don't silently swallow the sample notification.
        val timestamp = System.currentTimeMillis()
        val dedupHash = PaymentDeduplicator.computeHash(
            amount = parsed.amount,
            merchant = parsed.merchant,
            timestampMillis = timestamp + (index * 60_000L)
        )
        val notificationId = CategorizationNotifier.notificationIdForHash(dedupHash)

        val pending = PendingPayment(
            notificationId = notificationId,
            amount = parsed.amount,
            merchant = parsed.merchant,
            rawText = parsed.rawText,
            timestamp = timestamp,
            dedupHash = dedupHash
        )

        val posted = CategorizationNotifier.show(context, pending)
        return if (posted) {
            SimulationResult(posted = true, rawMessage = parsed.rawText)
        } else {
            SimulationResult(
                posted = false,
                rawMessage = parsed.rawText,
                reason = "Grant Post Notifications permission to display the test alert."
            )
        }
    }
}
