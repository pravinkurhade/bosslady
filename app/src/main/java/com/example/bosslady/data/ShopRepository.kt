package com.example.bosslady.data

import com.example.bosslady.data.local.BossLadyDatabase
import androidx.room.withTransaction
import com.example.bosslady.data.local.InvoiceEntity
import com.example.bosslady.data.local.InvoiceLineEntity
import com.example.bosslady.data.local.InvoiceWithLines
import com.example.bosslady.data.local.ProductEntity
import com.example.bosslady.domain.BillLineRecord
import com.example.bosslady.domain.BillRecord
import com.example.bosslady.domain.DiscountKind
import com.example.bosslady.domain.InvoiceCalculator
import com.example.bosslady.domain.LineInput
import com.example.bosslady.domain.ParsedProductRow
import com.example.bosslady.domain.PaymentMode
import com.example.bosslady.domain.ShopProfile
import com.example.bosslady.domain.ocrCodeCandidates
import com.example.bosslady.domain.ocrTextContainsCode
import com.example.bosslady.domain.printedTagCodes
import com.example.bosslady.domain.productLookupCodes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class DraftLine(
    val code: String,
    val quantity: Int,
    val unitPricePaise: Long,
    val productId: Long?,
)

data class InvoiceDraft(
    val lines: List<DraftLine>,
    val customerName: String,
    val customerPhone: String,
    val discountKind: DiscountKind,
    val discountInput: Long,
    val payment: PaymentMode,
)

sealed class ProductSaveResult {
    data object Saved : ProductSaveResult()
    data object DuplicateCode : ProductSaveResult()
    data object Invalid : ProductSaveResult()
}

data class ImportCounts(
    val added: Int,
    val updated: Int,
    val skipped: Int,
)

class ShopRepository(
    private val database: BossLadyDatabase,
    private val shopStore: ShopProfileStore,
) {
    val products: Flow<List<ProductEntity>> = database.productDao().observeAll()
    val shop: Flow<ShopProfile> = shopStore.profile
    val bills: Flow<List<BillRecord>> = database.invoiceDao().observeAll().map { invoices ->
        invoices.map { it.toRecord() }
    }

    fun observeInvoice(id: Long): Flow<InvoiceWithLines?> = database.invoiceDao().observeById(id)

    suspend fun ensureShopDefaults() = shopStore.ensureDefaults()

    suspend fun saveShop(profile: ShopProfile) = shopStore.save(profile)

    suspend fun product(id: Long): ProductEntity? = database.productDao().findById(id)

    suspend fun findProduct(code: String): ProductEntity? = database.productDao().findByCode(code.trim())

    suspend fun findSavedProduct(raw: String): ProductEntity? {
        productLookupCodes(raw).forEach { lookup ->
            findProduct(lookup)?.let { return it }
        }
        return null
    }

    suspend fun findProductFromOcr(raw: String): ProductEntity? {
        (printedTagCodes(raw) + ocrCodeCandidates(raw)).forEach { candidate ->
            productLookupCodes(candidate).forEach { lookup ->
                findProduct(lookup)?.let { return it }
            }
        }
        return database.productDao().all()
            .sortedByDescending { it.code.length }
            .firstOrNull { ocrTextContainsCode(raw, it.code) }
    }

    suspend fun saveProduct(id: Long?, code: String, pricePaise: Long): ProductSaveResult {
        val trimmed = code.trim()
        if (trimmed.isEmpty() || pricePaise < 0L) return ProductSaveResult.Invalid
        val clash = database.productDao().findByCode(trimmed)
        if (clash != null && clash.id != id) return ProductSaveResult.DuplicateCode
        if (id == null) {
            database.productDao().insert(ProductEntity(code = trimmed, pricePaise = pricePaise))
        } else {
            database.productDao().update(ProductEntity(id = id, code = trimmed, pricePaise = pricePaise))
        }
        return ProductSaveResult.Saved
    }

    suspend fun deleteProduct(id: Long) = database.productDao().delete(id)

    suspend fun removeLegacySeedProducts() {
        database.productDao().deleteByCodes(LegacySeedProducts.codes)
    }

    suspend fun importProducts(rows: List<ParsedProductRow>, skipped: Int): ImportCounts {
        var added = 0
        var updated = 0
        rows.forEach { row ->
            val existing = database.productDao().findByCode(row.code)
            if (existing == null) {
                database.productDao().insert(ProductEntity(code = row.code, pricePaise = row.pricePaise))
                added += 1
            } else {
                database.productDao().update(existing.copy(pricePaise = row.pricePaise))
                updated += 1
            }
        }
        return ImportCounts(added, updated, skipped)
    }

    suspend fun saveInvoice(draft: InvoiceDraft): Long {
        val totals = InvoiceCalculator.calculate(
            draft.lines.map { LineInput(it.quantity, it.unitPricePaise) },
            draft.discountKind,
            draft.discountInput,
        )
        val number = nextBillNumber()
        val invoiceId = database.invoiceDao().insert(
            InvoiceEntity(
                number = number,
                customerName = draft.customerName.trim(),
                customerPhone = draft.customerPhone.trim(),
                discountKind = draft.discountKind,
                discountInput = draft.discountInput,
                discountPaise = totals.discountPaise,
                paymentMode = draft.payment,
                subtotalPaise = totals.subtotalPaise,
                totalPaise = totals.totalPaise,
                createdAt = System.currentTimeMillis(),
            ),
        )
        database.invoiceDao().insertLines(
            draft.lines.map { line ->
                InvoiceLineEntity(
                    invoiceId = invoiceId,
                    productId = line.productId,
                    code = line.code,
                    quantity = line.quantity,
                    unitPricePaise = line.unitPricePaise,
                    lineTotalPaise = InvoiceCalculator.lineTotal(line.quantity, line.unitPricePaise),
                )
            },
        )
        return invoiceId
    }

    suspend fun updateInvoice(id: Long, draft: InvoiceDraft) {
        val current = database.invoiceDao().findById(id) ?: return
        val totals = InvoiceCalculator.calculate(
            draft.lines.map { LineInput(it.quantity, it.unitPricePaise) },
            draft.discountKind,
            draft.discountInput,
        )
        val updated = current.invoice.copy(
            customerName = draft.customerName.trim(),
            customerPhone = draft.customerPhone.trim(),
            discountKind = draft.discountKind,
            discountInput = draft.discountInput,
            discountPaise = totals.discountPaise,
            paymentMode = draft.payment,
            subtotalPaise = totals.subtotalPaise,
            totalPaise = totals.totalPaise,
        )
        val lines = draft.lines.map { line ->
            InvoiceLineEntity(
                invoiceId = id,
                productId = line.productId,
                code = line.code,
                quantity = line.quantity,
                unitPricePaise = line.unitPricePaise,
                lineTotalPaise = InvoiceCalculator.lineTotal(line.quantity, line.unitPricePaise),
            )
        }
        database.withTransaction {
            database.invoiceDao().update(updated)
            database.invoiceDao().deleteLines(id)
            database.invoiceDao().insertLines(lines)
        }
    }

    suspend fun updateCustomer(id: Long, name: String, phone: String) {
        database.invoiceDao().updateCustomer(id, name.trim(), phone.trim())
    }

    suspend fun deleteInvoice(id: Long) = database.invoiceDao().delete(id)

    suspend fun clearAll() {
        database.clearAllTables()
    }

    private suspend fun nextBillNumber(): String {
        val latest = database.invoiceDao().latestNumber()
        val current = latest?.substringAfter('-')?.toIntOrNull() ?: 0
        return "BL-%04d".format(current + 1)
    }
}

private fun InvoiceWithLines.toRecord() = BillRecord(
    id = invoice.id,
    number = invoice.number,
    createdAt = invoice.createdAt,
    totalPaise = invoice.totalPaise,
    discountPaise = invoice.discountPaise,
    payment = invoice.paymentMode,
    customerName = invoice.customerName,
    customerPhone = invoice.customerPhone,
    lines = lines.map {
        BillLineRecord(it.code, it.quantity, it.lineTotalPaise)
    },
)
