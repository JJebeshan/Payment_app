package com.gpaytracker.data.model

/**
 * Represents a parsed, uncategorized GPay debit payment carried through notifications,
 * BroadcastReceiver intents, and the in-app quick-pick categorization sheet.
 */
data class PendingPayment(
    val notificationId: Int,
    val amount: Double,
    val merchant: String,
    val rawText: String,
    val timestamp: Long,
    val dedupHash: String
)
