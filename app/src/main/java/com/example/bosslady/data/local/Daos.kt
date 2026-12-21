package com.example.bosslady.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY code COLLATE NOCASE")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun findById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE code = :code COLLATE NOCASE LIMIT 1")
    suspend fun findByCode(code: String): ProductEntity?

    @Query("SELECT * FROM products")
    suspend fun all(): List<ProductEntity>

    @Insert
    suspend fun insert(product: ProductEntity): Long

    @Update
    suspend fun update(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM products WHERE code IN (:codes)")
    suspend fun deleteByCodes(codes: List<String>)
}

@Dao
interface InvoiceDao {
    @Transaction
    @Query("SELECT * FROM invoices ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<InvoiceWithLines>>

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :id")
    fun observeById(id: Long): Flow<InvoiceWithLines?>

    @Query("SELECT number FROM invoices ORDER BY id DESC LIMIT 1")
    suspend fun latestNumber(): String?

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :id")
    suspend fun findById(id: Long): InvoiceWithLines?

    @Insert
    suspend fun insert(invoice: InvoiceEntity): Long

    @Update
    suspend fun update(invoice: InvoiceEntity)

    @Insert
    suspend fun insertLines(lines: List<InvoiceLineEntity>)

    @Query("DELETE FROM invoice_lines WHERE invoiceId = :invoiceId")
    suspend fun deleteLines(invoiceId: Long)

    @Query(
        "UPDATE invoices SET customerName = :name, customerPhone = :phone WHERE id = :id",
    )
    suspend fun updateCustomer(id: Long, name: String, phone: String)

    @Query("DELETE FROM invoices WHERE id = :id")
    suspend fun delete(id: Long)
}
