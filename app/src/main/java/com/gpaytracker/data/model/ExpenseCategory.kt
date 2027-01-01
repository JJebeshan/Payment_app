package com.gpaytracker.data.model

/**
 * Supported expense categories stored in Room ([com.gpaytracker.data.local.ExpenseEntity.category]).
 * Notification button labels use compact text (e.g. "Daily") while Room stores the full value
 * ("Daily Expense").
 */
enum class ExpenseCategory(
    val storageValue: String,
    val buttonLabel: String,
    val shortLabel: String
) {
    FOOD(
        storageValue = "Food",
        buttonLabel = "Food",
        shortLabel = "Food"
    ),
    TRAVEL(
        storageValue = "Travel",
        buttonLabel = "Travel",
        shortLabel = "Travel"
    ),
    DAILY_EXPENSE(
        storageValue = "Daily Expense",
        buttonLabel = "Daily",
        shortLabel = "Daily"
    ),
    OTHERS(
        storageValue = "Others",
        buttonLabel = "Others",
        shortLabel = "Others"
    );

    companion object {
        fun fromStorageValue(value: String?): ExpenseCategory {
            return entries.firstOrNull {
                it.storageValue.equals(value?.trim(), ignoreCase = true) ||
                    it.buttonLabel.equals(value?.trim(), ignoreCase = true)
            } ?: OTHERS
        }
    }
}
