package com.example.data

import android.content.Context
import com.example.domain.CalculatorEngine

/**
 * Lightweight manual dependency container keeping object creation centralized
 * for easier maintenance and testing.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: CalculatorDatabase by lazy {
        CalculatorDatabase.getInstance(appContext)
    }

    val historyRepository: HistoryRepository by lazy {
        HistoryRepository(database.historyDao())
    }

    val chainsRepository: ChainsRepository by lazy {
        ChainsRepository(database.chainsDao())
    }

    val financialRepository: com.example.data.modes.FinancialRepository by lazy {
        com.example.data.modes.FinancialRepository(database.financialDao())
    }

    val currencyRepository: com.example.data.modes.CurrencyRepository by lazy {
        com.example.data.modes.CurrencyRepository(database.currencyDao())
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(appContext)
    }

    val calculatorEngine: CalculatorEngine by lazy {
        CalculatorEngine()
    }

    companion object {
        @Volatile
        private var INSTANCE: AppContainer? = null

        fun getInstance(context: Context): AppContainer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppContainer(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
