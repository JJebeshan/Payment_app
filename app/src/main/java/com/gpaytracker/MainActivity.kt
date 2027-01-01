package com.gpaytracker

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gpaytracker.notification.CategorizationNotifier
import com.gpaytracker.notification.PaymentSimulator
import com.gpaytracker.notification.PendingPaymentCache
import com.gpaytracker.ui.ExpenseViewModel
import com.gpaytracker.ui.HomeScreen
import com.gpaytracker.ui.theme.GPayTrackerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: ExpenseViewModel by viewModels {
        ExpenseViewModel.Factory((application as GPayTrackerApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleQuickPickIntent(intent)

        setContent {
            GPayTrackerTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                var hasListenerAccess by remember {
                    mutableStateOf(isNotificationListenerEnabled())
                }
                var hasPostPermission by remember {
                    mutableStateOf(CategorizationNotifier.hasPostNotificationsPermission(context))
                }

                val postNotificationsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasPostPermission = granted
                    if (!granted) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Notification permission denied. Enable it in Settings to see quick-categorize alerts."
                            )
                        }
                    }
                }

                // Re-check both permissions whenever the user returns from system Settings.
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            hasListenerAccess = isNotificationListenerEnabled()
                            hasPostPermission =
                                CategorizationNotifier.hasPostNotificationsPermission(context)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                HomeScreen(
                    uiState = uiState,
                    hasNotificationListenerAccess = hasListenerAccess,
                    hasPostNotificationPermission = hasPostPermission,
                    snackbarHostState = snackbarHostState,
                    onRequestListenerAccess = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onRequestPostNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openAppNotificationSettings()
                        }
                    },
                    onSimulatePayment = {
                        val result = PaymentSimulator.simulateNextPayment(context)
                        scope.launch {
                            if (result.posted) {
                                snackbarHostState.showSnackbar(
                                    "Simulated: \"${result.rawMessage}\" — pull down your notification shade!"
                                )
                            } else {
                                snackbarHostState.showSnackbar(
                                    result.reason ?: "Unable to post simulated notification."
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !CategorizationNotifier.hasPostNotificationsPermission(context)
                                ) {
                                    postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        }
                    },
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onSelectCategory = viewModel::selectCategory,
                    onExpenseClick = viewModel::startEditing,
                    onDismissEdit = viewModel::dismissEditing,
                    onSaveEdit = { expense, amount, merchant, category, notes ->
                        viewModel.updateExpense(expense, amount, merchant, category, notes)
                        scope.launch {
                            snackbarHostState.showSnackbar("Transaction updated")
                        }
                    },
                    onDeleteExpense = { expense ->
                        viewModel.deleteExpense(expense)
                        scope.launch {
                            snackbarHostState.showSnackbar("Deleted ${expense.merchant}")
                        }
                    },
                    onDismissQuickPick = viewModel::dismissQuickPick,
                    onSaveQuickPick = { payment, category, notes ->
                        viewModel.saveQuickPick(payment, category, notes) { inserted ->
                            if (payment.notificationId != -1) {
                                CategorizationNotifier.cancel(context, payment.notificationId)
                            }
                            PendingPaymentCache.remove(context, payment.dedupHash)
                            scope.launch {
                                val msg = if (inserted) {
                                    "Saved ${payment.merchant} under ${category.storageValue}"
                                } else {
                                    "Duplicate payment ignored"
                                }
                                snackbarHostState.showSnackbar(msg)
                            }
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleQuickPickIntent(intent)
    }

    private fun handleQuickPickIntent(intent: Intent?) {
        val payment = CategorizationNotifier.readPendingPayment(intent) ?: return
        viewModel.showQuickPick(payment)
        // Clear action so configuration changes don't re-open the sheet unexpectedly.
        intent?.action = null
    }

    private fun isNotificationListenerEnabled(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(this)
            .contains(packageName)
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        startActivity(intent)
    }
}
