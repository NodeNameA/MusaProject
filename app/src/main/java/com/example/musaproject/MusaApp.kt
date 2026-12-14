package com.example.musaproject

import android.app.Application
import com.example.musaproject.data.FinanceRepository
import com.example.musaproject.data.SettingsRepository
import com.example.musaproject.data.local.AppDatabase

class MusaApp : Application() {
    val settings: SettingsRepository by lazy { SettingsRepository(this) }
    val repository: FinanceRepository by lazy {
        val db = AppDatabase.create(this)
        FinanceRepository(db.transactionDao(), db.categoryDao())
    }
}
