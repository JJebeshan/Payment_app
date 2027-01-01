package com.gpaytracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query(
        """
        SELECT * FROM expenses
        WHERE timestamp >= :startMillis AND timestamp < :endMillis
        ORDER BY timestamp DESC
        """
    )
    fun observeByDateRange(startMillis: Long, endMillis: Long): Flow<List<ExpenseEntity>>

    @Query(
        """
        SELECT * FROM expenses
        WHERE timestamp >= :startMillis AND timestamp < :endMillis
          AND category = :category
        ORDER BY timestamp DESC
        """
    )
    fun observeByDateRangeAndCategory(
        startMillis: Long,
        endMillis: Long,
        category: String
    ): Flow<List<ExpenseEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0) FROM expenses
        WHERE timestamp >= :startMillis AND timestamp < :endMillis
        """
    )
    fun observeTotalInRange(startMillis: Long, endMillis: Long): Flow<Double>

    @Query("SELECT EXISTS(SELECT 1 FROM expenses WHERE dedupHash = :hash)")
    suspend fun existsByDedupHash(hash: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)
}
