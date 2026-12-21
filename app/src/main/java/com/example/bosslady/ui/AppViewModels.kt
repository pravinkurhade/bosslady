package com.example.bosslady.ui

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bosslady.data.DraftLine
import com.example.bosslady.data.InvoiceDraft
import com.example.bosslady.data.ProductSaveResult
import com.example.bosslady.data.ShopRepository
import com.example.bosslady.data.local.InvoiceWithLines
import com.example.bosslady.data.local.ProductEntity
import com.example.bosslady.domain.DiscountKind
import com.example.bosslady.domain.InvoiceCalculator
import com.example.bosslady.domain.PaymentMode
import com.example.bosslady.domain.ProductSort
import com.example.bosslady.domain.ReportPeriod
import com.example.bosslady.domain.SalesReport
import com.example.bosslady.domain.parseRupeesToPaise
import com.example.bosslady.domain.salesReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId

@Suppress("UNCHECKED_CAST")
fun <T : ViewModel> viewModelFactory(create: () -> T): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = create() as VM
    }
}

class HomeViewModel(repository: ShopRepository) : ViewModel() {
    val productCount = repository.products
        .combine(repository.bills) { products, _ -> products.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val todaySalesPaise = repository.bills
        .combine(repository.products) { bills, _ ->
            salesReport(
                bills = bills,
                savedCodes = emptyList(),
                period = ReportPeriod.TODAY,
                now = Instant.now(),
                zone = ZoneId.systemDefault(),
                sortProductsBy = ProductSort.PIECES,
            ).totalPaise
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
}

class ProductListViewModel(private val repository: ShopRepository) : ViewModel() {
    val products = repository.products.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteProduct(id) }
    }
}

class ProductFormViewModel(
    private val repository: ShopRepository,
    private val productId: Long?,
) : ViewModel() {
    var code = androidx.compose.runtime.mutableStateOf("")
    var price = androidx.compose.runtime.mutableStateOf("")
    var error = androidx.compose.runtime.mutableStateOf<String?>(null)

    init {
        if (productId != null) {
            viewModelScope.launch {
                repository.product(productId)?.let {
                    code.value = it.code
                    price.value = com.example.bosslady.domain.formatRupees(it.pricePaise).removePrefix("₹")
                }
            }
        }
    }

    fun save(onSaved: () -> Unit) {
        val paise = parseRupeesToPaise(price.value)
        if (code.value.isBlank() || paise == null) {
            error.value = "Enter a code and a price"
            return
        }
        viewModelScope.launch {
            when (repository.saveProduct(productId, code.value, paise)) {
                ProductSaveResult.Saved -> onSaved()
                ProductSaveResult.DuplicateCode -> error.value = "That code is already saved"
                ProductSaveResult.Invalid -> error.value = "Enter a code and a price"
            }
        }
    }
}

class ShopDetailsViewModel(private val repository: ShopRepository) : ViewModel() {
    var name = androidx.compose.runtime.mutableStateOf("")
    var address = androidx.compose.runtime.mutableStateOf("")
    var phone = androidx.compose.runtime.mutableStateOf("")
    var saved = androidx.compose.runtime.mutableStateOf(false)

    init {
        viewModelScope.launch {
            repository.shop.collect { profile ->
                if (name.value.isEmpty() && address.value.isEmpty() && phone.value.isEmpty()) {
                    name.value = profile.name
                    address.value = profile.address
                    phone.value = profile.phone
                }
            }
        }
    }

    fun save() {
        viewModelScope.launch {
            repository.saveShop(
                com.example.bosslady.domain.ShopProfile(name.value, address.value, phone.value),
            )
            saved.value = true
        }
    }
}

class BillListViewModel(repository: ShopRepository) : ViewModel() {
    val bills = repository.bills.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
}

class BillDetailViewModel(
    private val repository: ShopRepository,
    private val invoiceId: Long,
) : ViewModel() {
    val invoice = repository.observeInvoice(invoiceId).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null,
    )
    val shop = repository.shop.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        com.example.bosslady.domain.ShopDefaults.profile,
    )

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteInvoice(invoiceId)
            onDeleted()
        }
    }
}

data class BillLineUi(
    val code: String,
    val quantity: Int,
    val unitPricePaise: Long,
    val productId: Long?,
)

class NewBillViewModel(
    private val repository: ShopRepository,
    val editingId: Long? = null,
) : ViewModel() {
    var loaded = androidx.compose.runtime.mutableStateOf(editingId == null)
    var lines = androidx.compose.runtime.mutableStateOf(listOf<BillLineUi>())
    var code = androidx.compose.runtime.mutableStateOf("")
    var customerName = androidx.compose.runtime.mutableStateOf("")
    var customerPhone = androidx.compose.runtime.mutableStateOf("")
    var discountKind = androidx.compose.runtime.mutableStateOf(DiscountKind.NONE)
    var discountText = androidx.compose.runtime.mutableStateOf("")
    var payment = androidx.compose.runtime.mutableStateOf(PaymentMode.UPI)
    var message = androidx.compose.runtime.mutableStateOf<String?>(null)
    var pendingCode = androidx.compose.runtime.mutableStateOf<String?>(null)
    var pendingPrice = androidx.compose.runtime.mutableStateOf("")
    var savePendingProduct = androidx.compose.runtime.mutableStateOf(true)

    val shop = repository.shop.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        com.example.bosslady.domain.ShopDefaults.profile,
    )

    init {
        val id = editingId
        if (id != null) {
            viewModelScope.launch {
                val bill = repository.observeInvoice(id).first()
                if (bill != null) {
                    lines.value = bill.lines.map {
                        BillLineUi(it.code, it.quantity, it.unitPricePaise, it.productId)
                    }
                    customerName.value = bill.invoice.customerName
                    customerPhone.value = bill.invoice.customerPhone
                    discountKind.value = bill.invoice.discountKind
                    discountText.value = discountFieldText(bill.invoice.discountKind, bill.invoice.discountInput)
                    payment.value = bill.invoice.paymentMode
                } else {
                    message.value = "Bill not found"
                }
                loaded.value = true
            }
        }
    }

    val savedProducts = repository.products.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    fun addCode(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            addResolvedCode(trimmed)
            code.value = ""
        }
    }

    fun addScannedItems(items: List<com.example.bosslady.ui.scan.ScannedBillItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            items.forEach { item ->
                val oneOffPrice = item.unitPricePaise
                if (oneOffPrice != null) {
                    val productId = if (item.saveProduct) {
                        repository.saveProduct(null, item.code, oneOffPrice)
                        repository.findSavedProduct(item.code)?.id
                    } else {
                        null
                    }
                    repeat(item.quantity.coerceAtLeast(1)) {
                        addLine(item.code, oneOffPrice, productId, playSound = false)
                    }
                } else {
                    repeat(item.quantity.coerceAtLeast(1)) {
                        addResolvedCode(item.code, playSound = false)
                    }
                }
            }
        }
    }

    private suspend fun addResolvedCode(raw: String, playSound: Boolean = true) {
        val product = repository.findSavedProduct(raw) ?: repository.findProductFromOcr(raw)
        if (product == null) {
            pendingCode.value = raw
            pendingPrice.value = ""
            savePendingProduct.value = true
        } else {
            addLine(product.code, product.pricePaise, product.id, playSound)
        }
    }

    fun addOneOff(code: String, priceText: String): Boolean {
        val paise = parseRupeesToPaise(priceText) ?: return false
        addLine(code, paise, null)
        return true
    }

    fun confirmPendingPrice() {
        val pending = pendingCode.value ?: return
        val paise = parseRupeesToPaise(pendingPrice.value)
        if (paise == null) {
            message.value = "Enter a price for $pending"
            return
        }
        viewModelScope.launch {
            val productId = if (savePendingProduct.value) {
                repository.saveProduct(null, pending, paise)
                repository.findSavedProduct(pending)?.id
            } else {
                null
            }
            addLine(pending, paise, productId)
            pendingCode.value = null
            pendingPrice.value = ""
        }
    }

    fun dismissPending() {
        pendingCode.value = null
    }

    fun changeQuantity(index: Int, quantity: Int) {
        if (quantity < 1) return
        lines.value = lines.value.toMutableList().also { it[index] = it[index].copy(quantity = quantity) }
    }

    fun removeLine(index: Int) {
        lines.value = lines.value.filterIndexed { itemIndex, _ -> itemIndex != index }
    }

    fun save(onSaved: (Long) -> Unit) {
        if (lines.value.isEmpty()) {
            message.value = "Add at least one product"
            return
        }
        val input = discountInput()
        val draft = InvoiceDraft(
            lines = lines.value.map {
                DraftLine(it.code, it.quantity, it.unitPricePaise, it.productId)
            },
            customerName = customerName.value,
            customerPhone = customerPhone.value,
            discountKind = discountKind.value,
            discountInput = input,
            payment = payment.value,
        )
        viewModelScope.launch {
            val id = editingId
            if (id == null) {
                onSaved(repository.saveInvoice(draft))
            } else {
                repository.updateInvoice(id, draft)
                onSaved(id)
            }
        }
    }

    suspend fun loadInvoice(id: Long): InvoiceWithLines? = repository.observeInvoice(id).first()

    fun discountInput(): Long {
        return when (discountKind.value) {
            DiscountKind.NONE -> 0L
            DiscountKind.AMOUNT -> parseRupeesToPaise(discountText.value) ?: 0L
            DiscountKind.PERCENT -> {
                val value = discountText.value.trim().toBigDecimalOrNull() ?: return 0L
                value.multiply(BigDecimal(InvoiceCalculator.PERCENT_SCALE))
                    .setScale(0, RoundingMode.HALF_UP)
                    .toLong()
            }
        }
    }

    private var addTone: ToneGenerator? = null

    private fun addLine(code: String, pricePaise: Long, productId: Long?, playSound: Boolean = true) {
        val existing = lines.value.indexOfFirst { it.code.equals(code, ignoreCase = true) }
        lines.value = if (existing >= 0) {
            lines.value.toMutableList().also { rows ->
                val row = rows[existing]
                rows[existing] = row.copy(quantity = row.quantity + 1)
            }
        } else {
            lines.value + BillLineUi(code, 1, pricePaise, productId)
        }
        if (playSound) playAddedSound()
    }

    private fun playAddedSound() {
        runCatching {
            val tone = addTone ?: ToneGenerator(AudioManager.STREAM_MUSIC, ToneGenerator.MAX_VOLUME).also { addTone = it }
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
        }
    }

    override fun onCleared() {
        addTone?.release()
        addTone = null
        super.onCleared()
    }
}

class AnalyticsViewModel(repository: ShopRepository) : ViewModel() {
    private val period = MutableStateFlow(ReportPeriod.TODAY)
    private val sort = MutableStateFlow(ProductSort.PIECES)

    val selectedPeriod = period.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportPeriod.TODAY)
    val selectedSort = sort.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProductSort.PIECES)

    val report = combine(repository.bills, repository.products, period, sort) { bills, products, selected, productSort ->
        salesReport(
            bills = bills,
            savedCodes = products.map(ProductEntity::code),
            period = selected,
            now = Instant.now(),
            zone = ZoneId.systemDefault(),
            sortProductsBy = productSort,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SalesReport(0, 0, 0, 0, 0, 0, emptyList(), emptyList(), 0, 0),
    )

    fun selectPeriod(value: ReportPeriod) {
        period.value = value
    }

    fun selectSort(value: ProductSort) {
        sort.value = value
    }
}

fun InvoiceWithLines.customerLabel(): String {
    return listOf(invoice.customerName, invoice.customerPhone).filter { it.isNotBlank() }.joinToString(" · ")
}

private fun discountFieldText(kind: DiscountKind, input: Long): String {
    return when (kind) {
        DiscountKind.NONE -> ""
        DiscountKind.AMOUNT -> {
            val rupees = input / 100
            val fraction = (input % 100).toInt()
            if (fraction == 0) rupees.toString() else "$rupees.${fraction.toString().padStart(2, '0')}"
        }
        DiscountKind.PERCENT -> {
            val whole = input / InvoiceCalculator.PERCENT_SCALE
            val fraction = (input % InvoiceCalculator.PERCENT_SCALE).toInt()
            if (fraction == 0) {
                whole.toString()
            } else {
                "$whole.${fraction.toString().padStart(2, '0').trimEnd('0')}"
            }
        }
    }
}
