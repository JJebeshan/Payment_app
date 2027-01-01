package com.gpaytracker.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "expenses",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["category"]),
        Index(value = ["dedupHash"], unique = true)
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val amount: Double,
    val merchant: String,
    val category: String,
    val rawText: String,
    val timestamp: Long,
    val notes: String? = null,
    val dedupHash: String = ""
)
