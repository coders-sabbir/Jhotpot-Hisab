package com.cavelen.jhotpothisab.viewmodel

import androidx.lifecycle.AbstractSavedStateViewModelFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.savedstate.SavedStateRegistryOwner
import com.cavelen.jhotpothisab.JhotpotHisabApp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class JhotpotHisabViewModelFactory(
    private val app: JhotpotHisabApp,
    owner: SavedStateRegistryOwner
) : AbstractSavedStateViewModelFactory(owner, null) {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        key: String,
        modelClass: Class<T>,
        handle: SavedStateHandle
    ): T {
        return when {
            modelClass.isAssignableFrom(CalculatorViewModel::class.java) -> {
                CalculatorViewModel(
                    storage = app.billRepository,
                    savedStateHandle = handle
                ) as T
            }
            modelClass.isAssignableFrom(HistoryViewModel::class.java) -> {
                app.historyViewModel() as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(
                    preferencesDataStore = app.preferencesDataStore,
                    topicManager = app.appUpdateTopicManager
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        fun simpleFactory(app: JhotpotHisabApp): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return when {
                        modelClass.isAssignableFrom(HistoryViewModel::class.java) -> {
                            app.historyViewModel() as T
                        }
                        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                            SettingsViewModel(
                                preferencesDataStore = app.preferencesDataStore,
                                topicManager = app.appUpdateTopicManager
                            ) as T
                        }
                        modelClass.isAssignableFrom(CustomerLedgerViewModel::class.java) -> {
                            CustomerLedgerViewModel(
                                storage = app.billRepository,
                                selectedCurrency = app.selectedCurrency()
                            ) as T
                        }
                        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                    }
                }
            }
    }
}

private fun JhotpotHisabApp.selectedCurrency() =
    preferencesDataStore.preferencesFlow.map { it.currency }.distinctUntilChanged()

private fun JhotpotHisabApp.historyViewModel() = HistoryViewModel(
    storage = billRepository,
    selectedCurrency = selectedCurrency()
)
