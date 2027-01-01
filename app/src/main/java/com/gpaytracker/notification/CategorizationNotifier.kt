package com.gpaytracker.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.gpaytracker.MainActivity
import com.gpaytracker.R
import com.gpaytracker.data.model.ExpenseCategory
import com.gpaytracker.data.model.PendingPayment
import com.gpaytracker.domain.CurrencyFormatter

/**
 * Posts interactive categorization notifications using custom [RemoteViews] for both collapsed
 * (`setCustomContentView`) and expanded (`setCustomBigContentView`) views so all 4 category
 * buttons (Food, Travel, Daily, Others) are directly tappable.
 */
object CategorizationNotifier {

    const val CHANNEL_ID = "gpay_payment_categorization"

    const val ACTION_CATEGORIZE = "com.gpaytracker.ACTION_CATEGORIZE"
    const val ACTION_OPEN_QUICK_PICK = "com.gpaytracker.ACTION_OPEN_QUICK_PICK"
    const val ACTION_DISMISS = "com.gpaytracker.ACTION_DISMISS"

    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_AMOUNT = "extra_amount"
    const val EXTRA_MERCHANT = "extra_merchant"
    const val EXTRA_RAW_TEXT = "extra_raw_text"
    const val EXTRA_TIMESTAMP = "extra_timestamp"
    const val EXTRA_DEDUP_HASH = "extra_dedup_hash"
    const val EXTRA_CATEGORY = "extra_category"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
            enableVibration(true)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasPostNotificationsPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    /**
     * Posts the interactive notification. Returns `true` if posted, `false` if permission is missing.
     */
    fun show(context: Context, payment: PendingPayment): Boolean {
        ensureChannel(context)
        if (!hasPostNotificationsPermission(context)) {
            return false
        }

        val amountFormatted = CurrencyFormatter.format(payment.amount)

        val collapsedViews = RemoteViews(
            context.packageName,
            R.layout.notification_categorize_collapsed
        ).apply {
            setTextViewText(R.id.tv_notif_amount, amountFormatted)
            setTextViewText(R.id.tv_notif_merchant, payment.merchant)
            bindCategoryButtons(context, this, payment)
        }

        val expandedViews = RemoteViews(
            context.packageName,
            R.layout.notification_categorize_expanded
        ).apply {
            setTextViewText(R.id.tv_notif_amount, amountFormatted)
            setTextViewText(R.id.tv_notif_merchant, payment.merchant)
            bindCategoryButtons(context, this, payment)
        }

        // Tapping the notification body opens the in-app Quick-Pick categorization sheet.
        val bodyIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_QUICK_PICK
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putPaymentExtras(this, payment)
        }
        val bodyPendingIntent = PendingIntent.getActivity(
            context,
            payment.notificationId * 10 + 9,
            bodyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, CategoryActionReceiver::class.java).apply {
            action = ACTION_DISMISS
            putPaymentExtras(this, payment)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            payment.notificationId * 10 + 8,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_rupee)
            .setContentTitle("Paid $amountFormatted to ${payment.merchant}")
            .setContentText(context.getString(R.string.notif_tap_hint))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
            .setContentIntent(bodyPendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .build()

        NotificationManagerCompat.from(context).notify(payment.notificationId, notification)
        return true
    }

    fun cancel(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    fun notificationIdForHash(dedupHash: String): Int {
        // Keep positive non-zero 28-bit ID so requestCode = id * 10 + slot never overflows Int.
        return (dedupHash.hashCode() and 0x07FF_FFFF).coerceAtLeast(1)
    }

    private fun bindCategoryButtons(
        context: Context,
        remoteViews: RemoteViews,
        payment: PendingPayment
    ) {
        val mapping = listOf(
            R.id.btn_category_food to ExpenseCategory.FOOD,
            R.id.btn_category_travel to ExpenseCategory.TRAVEL,
            R.id.btn_category_daily to ExpenseCategory.DAILY_EXPENSE,
            R.id.btn_category_others to ExpenseCategory.OTHERS
        )

        mapping.forEachIndexed { index, (viewId, category) ->
            val actionIntent = Intent(context, CategoryActionReceiver::class.java).apply {
                action = ACTION_CATEGORIZE
                putPaymentExtras(this, payment)
                putExtra(EXTRA_CATEGORY, category.storageValue)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                payment.notificationId * 10 + index,
                actionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            remoteViews.setOnClickPendingIntent(viewId, pendingIntent)
        }
    }

    private fun putPaymentExtras(intent: Intent, payment: PendingPayment) {
        intent.putExtra(EXTRA_NOTIFICATION_ID, payment.notificationId)
        intent.putExtra(EXTRA_AMOUNT, payment.amount)
        intent.putExtra(EXTRA_MERCHANT, payment.merchant)
        intent.putExtra(EXTRA_RAW_TEXT, payment.rawText)
        intent.putExtra(EXTRA_TIMESTAMP, payment.timestamp)
        intent.putExtra(EXTRA_DEDUP_HASH, payment.dedupHash)
    }

    fun readPendingPayment(intent: Intent?): PendingPayment? {
        if (intent == null || intent.action != ACTION_OPEN_QUICK_PICK) return null
        val amount = intent.getDoubleExtra(EXTRA_AMOUNT, -1.0)
        val merchant = intent.getStringExtra(EXTRA_MERCHANT)?.takeIf { it.isNotBlank() }
        val dedupHash = intent.getStringExtra(EXTRA_DEDUP_HASH).orEmpty()
        if (amount <= 0.0 || merchant == null) return null

        return PendingPayment(
            notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1),
            amount = amount,
            merchant = merchant,
            rawText = intent.getStringExtra(EXTRA_RAW_TEXT).orEmpty(),
            timestamp = intent.getLongExtra(EXTRA_TIMESTAMP, System.currentTimeMillis()),
            dedupHash = dedupHash
        )
    }
}
