package com.gpaytracker.notification

import android.content.Context

/**
 * Tracks recently posted (not yet categorized) notification dedup hashes in SharedPreferences
 * so GPay notification updates within the same minute do not spawn duplicate prompts.
 */
object PendingPaymentCache {

    private const val PREFS_NAME = "gpay_pending_hashes"
    private const val MAX_ENTRIES = 100
    private const val TTL_MS = 5 * 60_000L // 5 minutes

    @Synchronized
    fun markPostedIfAbsent(context: Context, dedupHash: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val all = prefs.all
        val editor = prefs.edit()

        // Evict expired hashes.
        for ((key, value) in all) {
            val savedAt = (value as? Long) ?: 0L
            if (nowMillis - savedAt > TTL_MS) {
                editor.remove(key)
            }
        }

        val existing = prefs.getLong(dedupHash, -1L)
        if (existing > 0L && nowMillis - existing <= TTL_MS) {
            editor.apply()
            return false
        }

        if (all.size >= MAX_ENTRIES) {
            val oldestKey = all.entries
                .minByOrNull { (it.value as? Long) ?: 0L }
                ?.key
            if (oldestKey != null) {
                editor.remove(oldestKey)
            }
        }

        editor.putLong(dedupHash, nowMillis).apply()
        return true
    }

    @Synchronized
    fun remove(context: Context, dedupHash: String) {
        if (dedupHash.isEmpty()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(dedupHash)
            .apply()
    }
}
