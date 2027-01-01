package com.gpaytracker

import android.app.Application
import com.gpaytracker.data.local.GPayTrackerDatabase
import com.gpaytracker.data.repository.ExpenseRepository
import com.gpaytracker.notification.CategorizationNotifier

class GPayTrackerApp : Application() {

    val database: GPayTrackerDatabase by lazy {
        GPayTrackerDatabase.getInstance(this)
    }

    val repository: ExpenseRepository by lazy {
        ExpenseRepository(database.expenseDao())
    }

    override fun onCreate() {
        super.onCreate()
        CategorizationNotifier.ensureChannel(this)
    }
}
