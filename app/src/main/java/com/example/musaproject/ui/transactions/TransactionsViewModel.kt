package com.example.musaproject.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musaproject.R
import com.example.musaproject.data.FinanceRepository
import com.example.musaproject.data.local.CategoryEntity
import com.example.musaproject.data.local.TransactionEntity
import com.example.musaproject.data.local.TransactionType
import com.example.musaproject.data.local.TransactionWithCategory
import com.example.musaproject.ui.SnackbarMessage
import com.example.musaproject.util.runCatchingSuspend
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth

data class TransactionsUiState(
    val month: YearMonth = YearMonth.now(),
    val items: List<TransactionWithCategory> = emptyList(),
    val incomeCents: Long = 0,
    val expenseCents: Long = 0,
    val isFiltered: Boolean = false,
    val isLoading: Boolean = true,
) {
    val balanceCents: Long get() = incomeCents - expenseCents
}

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsViewModel(private val repository: FinanceRepository) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val _query = MutableStateFlow("")
    private val _categoryFilter = MutableStateFlow<Long?>(null)
    val query: StateFlow<String> = _query.asStateFlow()
    val categoryFilter: StateFlow<Long?> = _categoryFilter.asStateFlow()
    val categories: StateFlow<List<CategoryEntity>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _messages = Channel<SnackbarMessage>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()
    private var lastDeleted: TransactionEntity? = null

    val uiState: StateFlow<TransactionsUiState> = month
        .flatMapLatest { m ->
            combine(repository.observeTransactions(m), _query, _categoryFilter) { list, query, categoryId ->
                val q = query.trim()
                TransactionsUiState(
                    month = m,
                    items = list.filter { item ->
                        (categoryId == null || item.transaction.categoryId == categoryId) &&
                            (q.isEmpty() ||
                                item.categoryName.contains(q, ignoreCase = true) ||
                                item.transaction.note.contains(q, ignoreCase = true))
                    },
                    incomeCents = list.filter { it.transaction.type == TransactionType.INCOME }
                        .sumOf { it.transaction.amountCents },
                    expenseCents = list.filter { it.transaction.type == TransactionType.EXPENSE }
                        .sumOf { it.transaction.amountCents },
                    isFiltered = q.isNotEmpty() || categoryId != null,
                    isLoading = false,
                )
            }
        }
        .catch {
            _messages.send(SnackbarMessage(R.string.error_load_failed))
            emit(TransactionsUiState(month = month.value, isLoading = false))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState(month = month.value))

    fun previousMonth() = month.update { it.minusMonths(1) }
    fun nextMonth() = month.update { it.plusMonths(1) }
    fun onQueryChange(value: String) { _query.value = value }
    fun onCategoryFilterChange(id: Long?) { _categoryFilter.value = id }

    fun delete(item: TransactionWithCategory) {
        viewModelScope.launch {
            runCatchingSuspend { repository.deleteTransaction(item.transaction) }
                .onSuccess {
                    lastDeleted = item.transaction
                    _messages.send(SnackbarMessage(R.string.transaction_deleted, canUndo = true))
                }
                .onFailure { _messages.send(SnackbarMessage(R.string.error_generic)) }
        }
    }

    fun undoDelete() {
        val tx = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch {
            runCatchingSuspend { repository.saveTransaction(tx) }
                .onFailure { _messages.send(SnackbarMessage(R.string.error_generic)) }
        }
    }
}
