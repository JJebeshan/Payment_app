package com.gpaytracker.notification

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.gpaytracker.GPayTrackerApp
import com.gpaytracker.data.model.PendingPayment
import com.gpaytracker.domain.GPayPaymentParser
import com.gpaytracker.domain.PaymentDeduplicator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Listens strictly to Google Pay India (`com.google.android.apps.nbu.paisa.user`) notifications,
 * extracts outgoing debit payments, deduplicates by SHA-256 `(amount, merchant, 1-min bucket)`,
 * and posts an interactive 4-button categorization notification.
 */
class GPayNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        // Filter strictly by Google Pay India package name.
        if (sbn.packageName != GPayPaymentParser.GPAY_PACKAGE_NAME) return

        val notification = sbn.notification ?: return

        // Ignore ongoing notifications and group summaries to prevent duplicates.
        if (sbn.isOngoing) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()

        val parsed = GPayPaymentParser.parse(
            title = title,
            text = text,
            bigText = bigText,
            subText = subText
        ) ?: return

        val timestamp = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        val dedupHash = PaymentDeduplicator.computeHash(
            amount = parsed.amount,
            merchant = parsed.merchant,
            timestampMillis = timestamp
        )

        val app = applicationContext as? GPayTrackerApp ?: return
        serviceScope.launch {
            if (app.repository.existsByDedupHash(dedupHash)) return@launch
            if (!PendingPaymentCache.markPostedIfAbsent(applicationContext, dedupHash, timestamp)) {
                return@launch
            }

            val pendingPayment = PendingPayment(
                notificationId = CategorizationNotifier.notificationIdForHash(dedupHash),
                amount = parsed.amount,
                merchant = parsed.merchant,
                rawText = parsed.rawText,
                timestamp = timestamp,
                dedupHash = dedupHash
            )
            val posted = CategorizationNotifier.show(applicationContext, pendingPayment)
            if (!posted) {
                PendingPaymentCache.remove(applicationContext, dedupHash)
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
