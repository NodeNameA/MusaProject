package com.example.musaproject

import com.example.musaproject.data.local.CategoryDao
import com.example.musaproject.data.local.CategoryEntity
import com.example.musaproject.data.local.TransactionDao
import com.example.musaproject.data.local.TransactionEntity
import com.example.musaproject.data.local.TransactionWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeCategoryDao(initial: List<CategoryEntity> = emptyList()) : CategoryDao {
    val items = MutableStateFlow(initial)

    override fun observeAll(): Flow<List<CategoryEntity>> = items

    override suspend fun insert(category: CategoryEntity): Long {
        val id = (items.value.maxOfOrNull { it.id } ?: 0) + 1
        items.value = items.value + category.copy(id = id)
        return id
    }

    override suspend fun update(id: Long, name: String, budgetCents: Long?) {
        items.value = items.value.map { if (it.id == id) it.copy(name = name, budgetCents = budgetCents) else it }
    }

    override suspend fun delete(category: CategoryEntity) {
        items.value = items.value - category
    }
}

class FakeTransactionDao(private val categories: FakeCategoryDao) : TransactionDao {
    val items = MutableStateFlow<List<TransactionEntity>>(emptyList())
    var failOnUpsert = false

    private fun join(list: List<TransactionEntity>) = list.map { tx ->
        TransactionWithCategory(tx, categories.items.value.first { it.id == tx.categoryId }.name)
    }

    override fun observeBetween(fromDay: Long, toDay: Long): Flow<List<TransactionWithCategory>> =
        items.map { list -> join(list.filter { it.date in fromDay..toDay }) }

    override suspend fun getAll(): List<TransactionWithCategory> = join(items.value)

    override suspend fun getById(id: Long): TransactionEntity? = items.value.firstOrNull { it.id == id }

    override suspend fun upsert(transaction: TransactionEntity): Long {
        if (failOnUpsert) error("disk full")
        val id = if (transaction.id == 0L) (items.value.maxOfOrNull { it.id } ?: 0) + 1 else transaction.id
        items.value = items.value.filter { it.id != id } + transaction.copy(id = id)
        return id
    }

    override suspend fun delete(transaction: TransactionEntity) {
        items.value = items.value.filter { it.id != transaction.id }
    }
}
