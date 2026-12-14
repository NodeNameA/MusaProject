package com.example.musaproject.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query(
        """
        SELECT t.*, c.name AS categoryName FROM transactions t
        JOIN categories c ON c.id = t.categoryId
        WHERE t.date BETWEEN :fromDay AND :toDay
        ORDER BY t.date DESC, t.id DESC
        """
    )
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<TransactionWithCategory>>

    @Query(
        """
        SELECT t.*, c.name AS categoryName FROM transactions t
        JOIN categories c ON c.id = t.categoryId
        ORDER BY t.date DESC, t.id DESC
        """
    )
    suspend fun getAll(): List<TransactionWithCategory>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Upsert
    suspend fun upsert(transaction: TransactionEntity): Long

    @Delete
    suspend fun delete(transaction: TransactionEntity)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Query("UPDATE categories SET name = :name, budgetCents = :budgetCents WHERE id = :id")
    suspend fun update(id: Long, name: String, budgetCents: Long?)

    @Delete
    suspend fun delete(category: CategoryEntity)
}
