package com.gpaytracker.data.repository

import com.gpaytracker.data.local.ExpenseDao
import com.gpaytracker.data.local.ExpenseEntity
import com.gpaytracker.domain.PaymentDeduplicator
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(private val dao: ExpenseDao) {

    fun observeByDateRange(startMillis: Long, endMillis: Long): Flow<List<ExpenseEntity>> {
        return dao.observeByDateRange(startMillis, endMillis)
    }

    fun observeByDateRangeAndCategory(
        startMillis: Long,
        endMillis: Long,
        category: String
    ): Flow<List<ExpenseEntity>> {
        return dao.observeByDateRangeAndCategory(startMillis, endMillis, category)
    }

    fun observeTotalInRange(startMillis: Long, endMillis: Long): Flow<Double> {
        return dao.observeTotalInRange(startMillis, endMillis)
    }

    suspend fun existsByDedupHash(hash: String): Boolean {
        return dao.existsByDedupHash(hash)
    }

    /**
     * Inserts a new expense with deduplication. Returns the inserted row ID, or `-1L` if ignored
     * because an identical `(amount, merchant, minute)` record already exists.
     */
    suspend fun insertExpense(
        amount: Double,
        merchant: String,
        category: String,
        rawText: String,
        timestamp: Long,
        notes: String? = null,
        dedupHash: String? = null
    ): Long {
        val hash = dedupHash?.takeIf { it.isNotEmpty() }
            ?: PaymentDeduplicator.computeHash(amount, merchant, timestamp)
        val entity = ExpenseEntity(
            amount = amount,
            merchant = merchant.trim(),
            category = category,
            rawText = rawText,
            timestamp = timestamp,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            dedupHash = hash
        )
        return dao.insert(entity)
    }

    suspend fun updateExpense(expense: ExpenseEntity) {
        val cleanNotes = expense.notes?.trim()?.takeIf { it.isNotEmpty() }
        val hash = expense.dedupHash.ifEmpty {
            PaymentDeduplicator.computeHash(expense.amount, expense.merchant, expense.timestamp)
        }
        dao.update(
            expense.copy(
                merchant = expense.merchant.trim(),
                notes = cleanNotes,
                dedupHash = hash
            )
        )
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        dao.delete(expense)
    }
}
