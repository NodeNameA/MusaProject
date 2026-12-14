package com.example.musaproject.data

import com.example.musaproject.data.local.CategoryDao
import com.example.musaproject.data.local.CategoryEntity
import com.example.musaproject.data.local.TransactionDao
import com.example.musaproject.data.local.TransactionEntity
import com.example.musaproject.data.local.TransactionWithCategory
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth

class FinanceRepository(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
) {
    fun observeTransactions(month: YearMonth): Flow<List<TransactionWithCategory>> =
        transactionDao.observeBetween(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())

    suspend fun getAllTransactions(): List<TransactionWithCategory> = transactionDao.getAll()
    suspend fun getTransaction(id: Long): TransactionEntity? = transactionDao.getById(id)
    suspend fun saveTransaction(transaction: TransactionEntity) = transactionDao.upsert(transaction)
    suspend fun deleteTransaction(transaction: TransactionEntity) = transactionDao.delete(transaction)

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()
    suspend fun addCategory(name: String, budgetCents: Long?) =
        categoryDao.insert(CategoryEntity(name = name, budgetCents = budgetCents))
    suspend fun updateCategory(id: Long, name: String, budgetCents: Long?) =
        categoryDao.update(id, name, budgetCents)
    suspend fun deleteCategory(category: CategoryEntity) = categoryDao.delete(category)
}
