package com.example.musaproject.ui.transactions

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.musaproject.R
import com.example.musaproject.data.FinanceRepository
import com.example.musaproject.data.local.CategoryEntity
import com.example.musaproject.data.local.TransactionEntity
import com.example.musaproject.data.local.TransactionType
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
import java.time.LocalDate

data class EditFormState(
    val type: TransactionType = TransactionType.EXPENSE,
    val amount: String = "",
    val categoryId: Long? = null,
    val date: LocalDate = LocalDate.now(),
    val note: String = "",
    @StringRes val amountError: Int? = null,
    @StringRes val categoryError: Int? = null,
    @StringRes val noteError: Int? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
)

sealed interface EditEvent {
    data object Saved : EditEvent
    data class Message(@StringRes val text: Int) : EditEvent
}

class EditTransactionViewModel(
    private val repository: FinanceRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val transactionId: Long? = savedStateHandle.get<Long>(TRANSACTION_ID_ARG)?.takeIf { it >= 0 }
    val isEditing = transactionId != null

    private val _form = MutableStateFlow(EditFormState(isLoading = isEditing))
    val form: StateFlow<EditFormState> = _form.asStateFlow()

    val categories: StateFlow<List<CategoryEntity>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = Channel<EditEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        if (transactionId != null) loadExisting(transactionId)
    }

    private fun loadExisting(id: Long) {
        viewModelScope.launch {
            val result = runCatchingSuspend { repository.getTransaction(id) }
            val tx = result.getOrNull()
            if (tx == null) {
                val message = if (result.isFailure) R.string.error_load_failed else R.string.error_not_found
                _events.send(EditEvent.Message(message))
                _events.send(EditEvent.Saved)
                return@launch
            }
            _form.value = EditFormState(
                type = tx.type,
                amount = centsToInput(tx.amountCents),
                categoryId = tx.categoryId,
                date = LocalDate.ofEpochDay(tx.date),
                note = tx.note,
            )
        }
    }

    fun onTypeChange(type: TransactionType) = _form.update { it.copy(type = type) }
    fun onAmountChange(value: String) = _form.update { it.copy(amount = value, amountError = null) }
    fun onCategoryChange(id: Long) = _form.update { it.copy(categoryId = id, categoryError = null) }
    fun onDateChange(date: LocalDate) = _form.update { it.copy(date = date) }
    fun onNoteChange(value: String) = _form.update { it.copy(note = value, noteError = null) }

    fun save() {
        val state = _form.value
        if (state.isSaving || state.isLoading) return

        val amount = Validators.parseAmount(state.amount)
        val amountError = (amount as? AmountResult.Invalid)?.error
        val categoryError = if (state.categoryId == null) R.string.error_category_required else null
        val noteError = if (state.note.length > Validators.MAX_NOTE_LENGTH) R.string.error_note_too_long else null
        if (amountError != null || categoryError != null || noteError != null) {
            _form.update { it.copy(amountError = amountError, categoryError = categoryError, noteError = noteError) }
            return
        }

        _form.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val entity = TransactionEntity(
                id = transactionId ?: 0,
                type = state.type,
                amountCents = (amount as AmountResult.Valid).cents,
                categoryId = state.categoryId!!,
                date = state.date.toEpochDay(),
                note = state.note.trim(),
            )
            runCatchingSuspend { repository.saveTransaction(entity) }
                .onSuccess { _events.send(EditEvent.Saved) }
                .onFailure {
                    _form.update { it.copy(isSaving = false) }
                    _events.send(EditEvent.Message(R.string.error_save_failed))
                }
        }
    }

    companion object {
        const val TRANSACTION_ID_ARG = "transactionId"
    }
}
