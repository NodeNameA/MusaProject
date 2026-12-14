package com.example.musaproject.ui.categories

import android.database.sqlite.SQLiteConstraintException
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musaproject.R
import com.example.musaproject.data.FinanceRepository
import com.example.musaproject.data.local.CategoryEntity
import com.example.musaproject.ui.SnackbarMessage
import com.example.musaproject.util.AmountResult
import com.example.musaproject.util.Validators
import com.example.musaproject.util.centsToInput
import com.example.musaproject.util.runCatchingSuspend
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryDialogState(
    val editing: CategoryEntity? = null,
    val name: String = "",
    val budget: String = "",
    @StringRes val error: Int? = null,
    @StringRes val budgetError: Int? = null,
)

class CategoriesViewModel(private val repository: FinanceRepository) : ViewModel() {

    val categories: StateFlow<List<CategoryEntity>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _dialog = MutableStateFlow<CategoryDialogState?>(null)
    val dialog: StateFlow<CategoryDialogState?> = _dialog.asStateFlow()

    private val _messages = Channel<SnackbarMessage>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun openAdd() { _dialog.value = CategoryDialogState() }
    fun openEdit(category: CategoryEntity) {
        _dialog.value = CategoryDialogState(
            editing = category,
            name = category.name,
            budget = category.budgetCents?.let(::centsToInput).orEmpty(),
        )
    }
    fun dismissDialog() { _dialog.value = null }
    fun onNameChange(name: String) = _dialog.update { it?.copy(name = name, error = null) }
    fun onBudgetChange(budget: String) = _dialog.update { it?.copy(budget = budget, budgetError = null) }

    fun confirm() {
        val state = _dialog.value ?: return
        val others = categories.value.filter { it.id != state.editing?.id }.map { it.name }
        val error = Validators.validateCategoryName(state.name, others)
        val budget = Validators.parseOptionalAmount(state.budget)
        val budgetError = (budget as? AmountResult.Invalid)?.error
        if (error != null || budgetError != null) {
            _dialog.update { it?.copy(error = error, budgetError = budgetError) }
            return
        }
        val name = state.name.trim()
        val budgetCents = (budget as? AmountResult.Valid)?.cents
        viewModelScope.launch {
            runCatchingSuspend {
                val editing = state.editing
                if (editing != null) repository.updateCategory(editing.id, name, budgetCents)
                else repository.addCategory(name, budgetCents)
            }
                .onSuccess { _dialog.value = null }
                .onFailure { _dialog.update { d -> d?.copy(error = R.string.error_generic) } }
        }
    }

    fun delete(category: CategoryEntity) {
        viewModelScope.launch {
            runCatchingSuspend { repository.deleteCategory(category) }
                .onSuccess { _messages.send(SnackbarMessage(R.string.category_deleted)) }
                .onFailure {
                    val text = if (it is SQLiteConstraintException) R.string.error_category_in_use else R.string.error_generic
                    _messages.send(SnackbarMessage(text))
                }
        }
    }
}
