package com.example.musaproject.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musaproject.data.FinanceRepository
import com.example.musaproject.data.local.TransactionType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth

data class CategoryTotal(val name: String, val cents: Long, val budgetCents: Long? = null) {
    val overBudget: Boolean get() = budgetCents != null && cents > budgetCents
}

data class StatsUiState(
    val month: YearMonth = YearMonth.now(),
    val expensesByCategory: List<CategoryTotal> = emptyList(),
) {
    val totalCents: Long get() = expensesByCategory.sumOf { it.cents }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(private val repository: FinanceRepository) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<StatsUiState> = month
        .flatMapLatest { m ->
            combine(repository.observeTransactions(m), repository.observeCategories()) { list, categories ->
                val budgets = categories.associate { it.name to it.budgetCents }
                StatsUiState(
                    month = m,
                    expensesByCategory = list
                        .filter { it.transaction.type == TransactionType.EXPENSE }
                        .groupBy { it.categoryName }
                        .map { (name, items) ->
                            CategoryTotal(name, items.sumOf { it.transaction.amountCents }, budgets[name])
                        }
                        .sortedByDescending { it.cents },
                )
            }
        }
        .catch { emit(StatsUiState(month = month.value)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState(month = month.value))

    fun previousMonth() = month.update { it.minusMonths(1) }
    fun nextMonth() = month.update { it.plusMonths(1) }
}
