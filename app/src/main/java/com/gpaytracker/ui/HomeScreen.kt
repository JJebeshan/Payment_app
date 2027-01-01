package com.gpaytracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gpaytracker.data.local.ExpenseEntity
import com.gpaytracker.data.model.ExpenseCategory
import com.gpaytracker.data.model.PendingPayment
import com.gpaytracker.ui.components.CategoryFilterRow
import com.gpaytracker.ui.components.EditExpenseSheet
import com.gpaytracker.ui.components.MonthlySummaryCard
import com.gpaytracker.ui.components.PermissionsBanner
import com.gpaytracker.ui.components.QuickPickCategorySheet
import com.gpaytracker.ui.components.TransactionItemCard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: ExpenseUiState,
    hasNotificationListenerAccess: Boolean,
    hasPostNotificationPermission: Boolean,
    snackbarHostState: SnackbarHostState,
    onRequestListenerAccess: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onSimulatePayment: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectCategory: (ExpenseCategory?) -> Unit,
    onExpenseClick: (ExpenseEntity) -> Unit,
    onDismissEdit: () -> Unit,
    onSaveEdit: (ExpenseEntity, Double, String, ExpenseCategory, String?) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onDismissQuickPick: () -> Unit,
    onSaveQuickPick: (PendingPayment, ExpenseCategory, String?) -> Unit
) {
    val groupedExpenses = remember(uiState.filteredExpenses) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val yesterday = today.minusDays(1)
        val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

        uiState.filteredExpenses.groupBy { expense ->
            val date = Instant.ofEpochMilli(expense.timestamp).atZone(zone).toLocalDate()
            when (date) {
                today -> "Today"
                yesterday -> "Yesterday"
                else -> date.format(dateFormatter)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "GPayTracker",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Google Pay India expenses",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    val ready = hasNotificationListenerAccess && hasPostNotificationPermission
                    Surface(
                        shape = RoundedCornerShape(100),
                        color = if (ready) {
                            Color(0xFF10B981).copy(alpha = 0.14f)
                        } else {
                            Color(0xFFF59E0B).copy(alpha = 0.16f)
                        },
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (ready) Color(0xFF10B981) else Color(0xFFF59E0B))
                            )
                            Text(
                                text = if (ready) "Active" else "Setup",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ready) Color(0xFF047857) else Color(0xFFB45309)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "permissions_banner") {
                PermissionsBanner(
                    hasNotificationListenerAccess = hasNotificationListenerAccess,
                    hasPostNotificationPermission = hasPostNotificationPermission,
                    onRequestListenerAccess = onRequestListenerAccess,
                    onRequestPostNotifications = onRequestPostNotifications,
                    onSimulatePayment = onSimulatePayment,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }

            item(key = "monthly_summary") {
                MonthlySummaryCard(
                    monthLabel = uiState.monthLabel,
                    monthlyTotal = uiState.monthlyTotal,
                    transactionCount = uiState.allMonthExpenses.size,
                    categoryTotals = uiState.categoryTotals,
                    canGoNextMonth = uiState.canGoNextMonth,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item(key = "filter_chips") {
                Spacer(modifier = Modifier.height(2.dp))
                CategoryFilterRow(
                    selectedCategory = uiState.selectedCategory,
                    totalCount = uiState.allMonthExpenses.size,
                    categoryCounts = uiState.categoryCounts,
                    onSelectCategory = onSelectCategory
                )
            }

            if (uiState.filteredExpenses.isEmpty()) {
                item(key = "empty_state") {
                    EmptyTransactionsState(
                        hasFilter = uiState.selectedCategory != null,
                        filterName = uiState.selectedCategory?.storageValue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp)
                    )
                }
            } else {
                groupedExpenses.forEach { (dateLabel, itemsForDate) ->
                    item(key = "header_$dateLabel") {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp)
                        )
                    }
                    items(
                        items = itemsForDate,
                        key = { it.id }
                    ) { expense ->
                        TransactionItemCard(
                            expense = expense,
                            onClick = { onExpenseClick(expense) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    uiState.editingExpense?.let { expense ->
        EditExpenseSheet(
            expense = expense,
            onDismiss = onDismissEdit,
            onSave = { amount, merchant, category, notes ->
                onSaveEdit(expense, amount, merchant, category, notes)
            },
            onDelete = { onDeleteExpense(expense) }
        )
    }

    uiState.pendingQuickPick?.let { pending ->
        QuickPickCategorySheet(
            payment = pending,
            onDismiss = onDismissQuickPick,
            onCategoryPicked = { category, notes ->
                onSaveQuickPick(pending, category, notes)
            }
        )
    }
}

@Composable
private fun EmptyTransactionsState(
    hasFilter: Boolean,
    filterName: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = if (hasFilter) "No $filterName expenses" else "No GPay payments yet",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = if (hasFilter) {
                "Switch category filters or pick another month to view more transactions."
            } else {
                "Tap \"Simulate GPay Payment\" above to preview the 4-button categorization notification."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
