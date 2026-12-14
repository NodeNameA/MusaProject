package com.example.musaproject

import androidx.lifecycle.SavedStateHandle
import com.example.musaproject.data.FinanceRepository
import com.example.musaproject.data.local.CategoryEntity
import com.example.musaproject.data.local.TransactionEntity
import com.example.musaproject.data.local.TransactionType
import com.example.musaproject.ui.stats.StatsViewModel
import com.example.musaproject.ui.transactions.EditEvent
import com.example.musaproject.ui.transactions.EditTransactionViewModel
import com.example.musaproject.ui.transactions.TransactionsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTest {

    private val today = LocalDate.now().toEpochDay()
    private lateinit var categories: FakeCategoryDao
    private lateinit var transactions: FakeTransactionDao
    private lateinit var repository: FinanceRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        categories = FakeCategoryDao(
            listOf(CategoryEntity(1, "Jedzenie", budgetCents = 10_000), CategoryEntity(2, "Transport")),
        )
        transactions = FakeTransactionDao(categories)
        repository = FinanceRepository(transactions, categories)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun tx(id: Long, type: TransactionType, cents: Long, categoryId: Long, note: String = "") =
        TransactionEntity(id, type, cents, categoryId, today, note)

    @Test
    fun `edit form shows errors and does not save invalid data`() = runTest {
        val vm = EditTransactionViewModel(repository, SavedStateHandle())
        vm.save()
        val form = vm.form.value
        assertEquals(R.string.error_amount_empty, form.amountError)
        assertEquals(R.string.error_category_required, form.categoryError)
        assertEquals(0, transactions.items.value.size)
    }

    @Test
    fun `edit form saves valid transaction and emits Saved`() = runTest {
        val vm = EditTransactionViewModel(repository, SavedStateHandle())
        vm.onAmountChange("45,50")
        vm.onCategoryChange(1)
        vm.onNoteChange("  obiad ")
        vm.save()

        assertEquals(EditEvent.Saved, vm.events.first())
        val saved = transactions.items.value.single()
        assertEquals(4550, saved.amountCents)
        assertEquals("obiad", saved.note)
        assertEquals(TransactionType.EXPENSE, saved.type)
    }

    @Test
    fun `edit form reports database failure and allows retry`() = runTest {
        transactions.failOnUpsert = true
        val vm = EditTransactionViewModel(repository, SavedStateHandle())
        vm.onAmountChange("10")
        vm.onCategoryChange(2)
        vm.save()

        assertEquals(EditEvent.Message(R.string.error_save_failed), vm.events.first())
        assertEquals(false, vm.form.value.isSaving)
    }

    @Test
    fun `edit mode loads existing transaction`() = runTest {
        transactions.upsert(tx(0, TransactionType.INCOME, 250_000, 2, "pensja"))
        val vm = EditTransactionViewModel(repository, SavedStateHandle(mapOf("transactionId" to 1L)))
        val form = vm.form.value
        assertEquals("2500.00", form.amount)
        assertEquals(TransactionType.INCOME, form.type)
        assertEquals(2L, form.categoryId)
    }

    @Test
    fun `transactions list computes totals and applies filters`() = runTest {
        transactions.upsert(tx(0, TransactionType.INCOME, 100_000, 2, "pensja"))
        transactions.upsert(tx(0, TransactionType.EXPENSE, 3_000, 1, "pizza"))
        transactions.upsert(tx(0, TransactionType.EXPENSE, 2_000, 2, "bilet"))
        val vm = TransactionsViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        var state = vm.uiState.value
        assertEquals(3, state.items.size)
        assertEquals(100_000, state.incomeCents)
        assertEquals(5_000, state.expenseCents)
        assertEquals(95_000, state.balanceCents)

        vm.onQueryChange("PIZ")
        state = vm.uiState.value
        assertEquals(listOf("pizza"), state.items.map { it.transaction.note })
        assertEquals(5_000, state.expenseCents)

        vm.onQueryChange("")
        vm.onCategoryFilterChange(2)
        assertEquals(2, vm.uiState.value.items.size)
    }

    @Test
    fun `delete can be undone`() = runTest {
        transactions.upsert(tx(0, TransactionType.EXPENSE, 3_000, 1))
        val vm = TransactionsViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.delete(vm.uiState.value.items.single())
        assertEquals(0, transactions.items.value.size)
        vm.undoDelete()
        assertEquals(1, transactions.items.value.size)
    }

    @Test
    fun `stats groups expenses by category with budget`() = runTest {
        transactions.upsert(tx(0, TransactionType.EXPENSE, 7_000, 1))
        transactions.upsert(tx(0, TransactionType.EXPENSE, 6_000, 1))
        transactions.upsert(tx(0, TransactionType.EXPENSE, 1_000, 2))
        transactions.upsert(tx(0, TransactionType.INCOME, 99_000, 2))
        val vm = StatsViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val rows = vm.uiState.value.expensesByCategory
        assertEquals(listOf("Jedzenie", "Transport"), rows.map { it.name })
        assertEquals(13_000, rows[0].cents)
        assertEquals(true, rows[0].overBudget)
        assertNull(rows[1].budgetCents)
        assertEquals(14_000, vm.uiState.value.totalCents)
    }
}
