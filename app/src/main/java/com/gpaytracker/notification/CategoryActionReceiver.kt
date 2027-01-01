package com.gpaytracker.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gpaytracker.GPayTrackerApp
import com.gpaytracker.data.model.ExpenseCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles clicks on the 4 category buttons in the custom RemoteViews notification as well as
 * notification swipe-dismissals.
 */
class CategoryActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        intent ?: return
        val notificationId = intent.getIntExtra(CategorizationNotifier.EXTRA_NOTIFICATION_ID, -1)
        val dedupHash = intent.getStringExtra(CategorizationNotifier.EXTRA_DEDUP_HASH).orEmpty()

        when (intent.action) {
            CategorizationNotifier.ACTION_DISMISS -> {
                PendingPaymentCache.remove(context, dedupHash)
                return
            }

            CategorizationNotifier.ACTION_CATEGORIZE -> {
                // Dismiss immediately for instant user feedback.
                if (notificationId != -1) {
                    CategorizationNotifier.cancel(context, notificationId)
                }

                val amount = intent.getDoubleExtra(CategorizationNotifier.EXTRA_AMOUNT, -1.0)
                val merchant = intent.getStringExtra(CategorizationNotifier.EXTRA_MERCHANT)
                    ?.takeIf { it.isNotBlank() } ?: return
                if (amount <= 0.0) return

                val rawText = intent.getStringExtra(CategorizationNotifier.EXTRA_RAW_TEXT).orEmpty()
                val timestamp = intent.getLongExtra(
                    CategorizationNotifier.EXTRA_TIMESTAMP,
                    System.currentTimeMillis()
                )
                val category = ExpenseCategory.fromStorageValue(
                    intent.getStringExtra(CategorizationNotifier.EXTRA_CATEGORY)
                ).storageValue

                val app = context.applicationContext as? GPayTrackerApp ?: return
                val pendingResult = goAsync()

                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        app.repository.insertExpense(
                            amount = amount,
                            merchant = merchant,
                            category = category,
                            rawText = rawText,
                            timestamp = timestamp,
                            dedupHash = dedupHash.takeIf { it.isNotEmpty() }
                        )
                        PendingPaymentCache.remove(context.applicationContext, dedupHash)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
