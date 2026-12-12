package com.example.bosslady.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.bosslady.domain.DiscountKind
import com.example.bosslady.domain.PaymentMode

@Entity(
    tableName = "products",
    indices = [Index(value = ["code"], unique = true)],
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val pricePaise: Long,
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val customerName: String,
    val customerPhone: String,
    val discountKind: DiscountKind,
    val discountInput: Long,
    val discountPaise: Long,
    val paymentMode: PaymentMode,
    val subtotalPaise: Long,
    val totalPaise: Long,
    val createdAt: Long,
)

@Entity(
    tableName = "invoice_lines",
    foreignKeys = [
        ForeignKey(
            entity = InvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("invoiceId")],
)
data class InvoiceLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val productId: Long?,
    val code: String,
    val quantity: Int,
    val unitPricePaise: Long,
    val lineTotalPaise: Long,
)

data class InvoiceWithLines(
    @Embedded val invoice: InvoiceEntity,
    @Relation(parentColumn = "id", entityColumn = "invoiceId")
    val lines: List<InvoiceLineEntity>,
)
