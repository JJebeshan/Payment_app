package com.gpaytracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gpaytracker.data.local.ExpenseEntity
import com.gpaytracker.data.model.ExpenseCategory
import com.gpaytracker.data.model.PendingPayment
import com.gpaytracker.data.repository.ExpenseRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ExpenseUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedCategory: ExpenseCategory? = null,
    val allMonthExpenses: List<ExpenseEntity> = emptyList(),
    val filteredExpenses: List<ExpenseEntity> = emptyList(),
    val monthlyTotal: Double = 0.0,
    val categoryTotals: Map<ExpenseCategory, Double> = emptyMap(),
    val categoryCounts: Map<ExpenseCategory, Int> = emptyMap(),
    val editingExpense: ExpenseEntity? = null,
    val pendingQuickPick: PendingPayment? = null
) {
    val monthLabel: String
        get() = selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))

    val canGoNextMonth: Boolean
        get() = selectedMonth.isBefore(YearMonth.now())
}

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseViewModel(private val repository: ExpenseRepository) : ViewModel() {

    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedCategory = MutableStateFlow<ExpenseCategory?>(null)
    private val editingExpense = MutableStateFlow<ExpenseEntity?>(null)
    private val pendingQuickPick = MutableStateFlow<PendingPayment?>(null)

    private val monthExpensesFlow = selectedMonth.flatMapLatest { month ->
        val (startMillis, endMillis) = monthBounds(month)
        repository.observeByDateRange(startMillis, endMillis)
    }

    val uiState: StateFlow<ExpenseUiState> = combine(
        selectedMonth,
        selectedCategory,
        monthExpensesFlow,
        editingExpense,
        pendingQuickPick
    ) { month, category, expenses, editing, quickPick ->
        val totals = mutableMapOf<ExpenseCategory, Double>()
        val counts = mutableMapOf<ExpenseCategory, Int>()
        var grandTotal = 0.0

        for (expense in expenses) {
            grandTotal += expense.amount
            val cat = ExpenseCategory.fromStorageValue(expense.category)
            totals[cat] = (totals[cat] ?: 0.0) + expense.amount
            counts[cat] = (counts[cat] ?: 0) + 1
        }

        val filtered = if (category == null) {
            expenses
        } else {
            expenses.filter { ExpenseCategory.fromStorageValue(it.category) == category }
        }

        ExpenseUiState(
            selectedMonth = month,
            selectedCategory = category,
            allMonthExpenses = expenses,
            filteredExpenses = filtered,
            monthlyTotal = grandTotal,
            categoryTotals = totals,
            categoryCounts = counts,
            editingExpense = editing,
            pendingQuickPick = quickPick
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpenseUiState()
    )

    fun selectCategory(category: ExpenseCategory?) {
        selectedCategory.value = category
    }

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        val current = selectedMonth.value
        if (current.isBefore(YearMonth.now())) {
            selectedMonth.value = current.plusMonths(1)
        }
    }

    fun startEditing(expense: ExpenseEntity) {
        editingExpense.value = expense
    }

    fun dismissEditing() {
        editingExpense.value = null
    }

    fun updateExpense(
        expense: ExpenseEntity,
        amount: Double,
        merchant: String,
        category: ExpenseCategory,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.updateExpense(
                expense.copy(
                    amount = amount,
                    merchant = merchant.trim(),
                    category = category.storageValue,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            editingExpense.value = null
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            editingExpense.value = null
        }
    }

    fun showQuickPick(payment: PendingPayment) {
        pendingQuickPick.value = payment
    }

    fun dismissQuickPick() {
        pendingQuickPick.value = null
    }

    fun saveQuickPick(
        payment: PendingPayment,
        category: ExpenseCategory,
        notes: String?,
        onSaved: (inserted: Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val rowId = repository.insertExpense(
                amount = payment.amount,
                merchant = payment.merchant,
                category = category.storageValue,
                rawText = payment.rawText,
                timestamp = payment.timestamp,
                notes = notes,
                dedupHash = payment.dedupHash.takeIf { it.isNotEmpty() }
            )
            // Ensure current month shows the newly saved payment.
            val paymentMonth = YearMonth.from(
                java.time.Instant.ofEpochMilli(payment.timestamp).atZone(ZoneId.systemDefault())
            )
            selectedMonth.value = paymentMonth
            pendingQuickPick.value = null
            onSaved(rowId != -1L)
        }
    }

    private fun monthBounds(month: YearMonth): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val start = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    class Factory(private val repository: ExpenseRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExpenseViewModel(repository) as T
        }
    }
}
