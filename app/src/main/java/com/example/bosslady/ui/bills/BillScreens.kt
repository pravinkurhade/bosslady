package com.example.bosslady.ui.bills

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.bosslady.domain.BillRecord
import com.example.bosslady.domain.DiscountKind
import com.example.bosslady.domain.InvoiceCalculator
import com.example.bosslady.domain.LineInput
import com.example.bosslady.domain.PaymentMode
import com.example.bosslady.domain.ShopProfile
import com.example.bosslady.data.local.ProductEntity
import com.example.bosslady.domain.formatPercent
import com.example.bosslady.domain.formatRupees
import com.example.bosslady.ui.BillDetailViewModel
import com.example.bosslady.ui.ShopCard
import com.example.bosslady.ui.BillListViewModel
import com.example.bosslady.ui.BillLineUi
import com.example.bosslady.ui.LayoutMode
import com.example.bosslady.ui.LocalLayoutMode
import com.example.bosslady.ui.NewBillViewModel
import com.example.bosslady.ui.customerLabel
import com.example.bosslady.ui.pdf.formatWhen
import com.example.bosslady.ui.pdf.printBill
import com.example.bosslady.ui.pdf.shareBill
import com.example.bosslady.ui.scan.ScanProductsContract
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun BillsScreen(
    viewModel: BillListViewModel,
    onOpen: (Long) -> Unit,
    onEdit: (Long) -> Unit,
) {
    val bills by viewModel.bills.collectAsState()
    val mode = LocalLayoutMode.current
    if (mode == LayoutMode.TABLET) {
        var selected by remember { mutableStateOf<Long?>(null) }
        Row(
            Modifier.fillMaxSize().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BillList(
                bills,
                { selected = it },
                Modifier.weight(1f).fillMaxHeight(),
                contentPadding = 0.dp,
                selectedId = selected,
            )
            if (selected == null) {
                Text(
                    "Select a bill",
                    modifier = Modifier.weight(1f),
                )
            } else {
                BillDetailRoute(
                    invoiceId = selected!!,
                    onDeleted = { selected = null },
                    onEdit = { onEdit(selected!!) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    } else {
        BillList(bills, onOpen, Modifier.fillMaxSize())
    }
}

@Composable
private fun BillList(
    bills: List<BillRecord>,
    onOpen: (Long) -> Unit,
    modifier: Modifier,
    contentPadding: Dp = 16.dp,
    selectedId: Long? = null,
) {
    Column(modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (bills.isEmpty()) {
            Text("No bills yet.")
        }
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(bills.size) { index ->
                val bill = bills[index]
                ShopCard(
                    onClick = { onOpen(bill.id) },
                    modifier = Modifier.fillMaxWidth(),
                    selected = bill.id == selectedId,
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(billLabel(bill), style = MaterialTheme.typography.titleMedium)
                        Text(formatRupees(bill.totalPaise))
                    }
                }
            }
        }
    }
}

private fun billLabel(bill: BillRecord): String {
    val whenText = Instant.ofEpochMilli(bill.createdAt)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM, h:mm a", Locale.ENGLISH))
    val who = listOf(bill.customerName, bill.customerPhone).filter { it.isNotBlank() }.joinToString(" · ")
    return if (who.isBlank()) "${bill.number} · $whenText" else "${bill.number} · $whenText · $who"
}

@Composable
fun NewBillScreen(viewModel: NewBillViewModel, onSaved: (Long) -> Unit) {
    if (viewModel.editingId != null && !viewModel.loaded.value) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val lines = viewModel.lines.value
    val totals = InvoiceCalculator.calculate(
        lines.map { LineInput(it.quantity, it.unitPricePaise) },
        viewModel.discountKind.value,
        viewModel.discountInput(),
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved by viewModel.savedProducts.collectAsState()
    val suggestions = codesStartingWith(saved, viewModel.code.value)
    val portrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val sideBySide = !portrait
    val discountTooHigh = viewModel.discountKind.value == DiscountKind.AMOUNT &&
        (com.example.bosslady.domain.parseRupeesToPaise(viewModel.discountText.value) ?: 0L) > totals.subtotalPaise
    var showCodeSheet by remember { mutableStateOf(false) }
    val scanLauncher = rememberLauncherForActivityResult(ScanProductsContract()) { result ->
        result.error?.let { viewModel.message.value = it }
        viewModel.addScannedItems(result.items)
    }
    val products = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { scanLauncher.launch(Unit) },
                    modifier = Modifier.weight(1f).height(56.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Scan barcode", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        viewModel.code.value = ""
                        showCodeSheet = true
                    },
                    modifier = Modifier.weight(1f).height(56.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) { Text("Enter code", maxLines = 1) }
            }
            if (lines.isNotEmpty()) {
                Text("Items", style = MaterialTheme.typography.titleMedium)
                lines.forEachIndexed { index, line ->
                    LineRow(
                        line = line,
                        onQuantity = { viewModel.changeQuantity(index, it) },
                        onRemove = { viewModel.removeLine(index) },
                    )
                }
            }
        }
    }
    val checkout = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            if (lines.isEmpty()) {
                Text(
                    "Discount, payment, and customer show here after the first item.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Discount", style = MaterialTheme.typography.titleMedium)
                    DiscountPicker(
                        kind = viewModel.discountKind.value,
                        text = viewModel.discountText.value,
                        onKind = {
                            viewModel.discountKind.value = it
                            viewModel.discountText.value = ""
                        },
                        onText = { viewModel.discountText.value = it },
                    )
                    if (discountTooHigh) {
                        Text("Discount cannot be more than the subtotal.", color = MaterialTheme.colorScheme.error)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Payment", style = MaterialTheme.typography.titleMedium)
                    PaymentPicker(viewModel.payment.value) { viewModel.payment.value = it }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Customer", style = MaterialTheme.typography.titleMedium)
                    Text("Customer details are optional.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = viewModel.customerName.value,
                        onValueChange = { viewModel.customerName.value = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                    OutlinedTextField(
                        value = viewModel.customerPhone.value,
                        onValueChange = { viewModel.customerPhone.value = it },
                        label = { Text("Phone") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                    )
                }
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        if (sideBySide) {
            Row(
                Modifier.weight(1f).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { products() }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { checkout() }
            }
        } else {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                products()
                if (lines.isNotEmpty()) checkout()
            }
        }
        if (showCodeSheet) {
            EnterCodeSheet(
                code = viewModel.code.value,
                suggestions = suggestions,
                onCode = { viewModel.code.value = it },
                onAdd = { typed ->
                    viewModel.addCode(typed)
                    showCodeSheet = false
                },
                onDismiss = { showCodeSheet = false },
            )
        }
        BillTotalBar(
            subtotal = formatRupees(totals.subtotalPaise),
            discount = if (totals.discountPaise > 0) formatRupees(totals.discountPaise) else null,
            total = formatRupees(totals.totalPaise),
            message = if (viewModel.pendingCode.value == null) viewModel.message.value else null,
            canSave = lines.isNotEmpty(),
            onSave = { viewModel.save(onSaved) },
            onSaveAndPrint = {
                viewModel.save { id ->
                    scope.launch {
                        val bill = viewModel.loadInvoice(id)
                        if (bill != null) printBill(context, viewModel.shop.value, bill)
                    }
                    onSaved(id)
                }
            },
        )
    }
    viewModel.pendingCode.value?.let { pending ->
        AlertDialog(
            onDismissRequest = viewModel::dismissPending,
            title = { Text("Price for $pending") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This code is not saved. Enter the price for this bill.")
                    OutlinedTextField(
                        value = viewModel.pendingPrice.value,
                        onValueChange = { viewModel.pendingPrice.value = it },
                        label = { Text("Price") },
                        prefix = { Text("₹") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { viewModel.confirmPendingPrice() }),
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = viewModel.savePendingProduct.value,
                                role = Role.Checkbox,
                                onValueChange = { viewModel.savePendingProduct.value = it },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = viewModel.savePendingProduct.value,
                            onCheckedChange = null,
                        )
                        Text("Save this product")
                    }
                    viewModel.message.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { TextButton(onClick = viewModel::confirmPendingPrice) { Text("Add") } },
            dismissButton = { TextButton(onClick = viewModel::dismissPending) { Text("Cancel") } },
        )
    }
}

@Composable
private fun codesStartingWith(products: List<ProductEntity>, prefix: String): List<ProductEntity> {
    val query = prefix.trim()
    if (query.isEmpty()) return emptyList()
    return products.filter { it.code.startsWith(query, ignoreCase = true) }.take(8)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EnterCodeSheet(
    code: String,
    suggestions: List<ProductEntity>,
    onCode: (String) -> Unit,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Enter code", style = MaterialTheme.typography.titleLarge)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = onCode,
                    label = { Text("Code") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onAdd(code) }),
                )
                Button(
                    onClick = { onAdd(code) },
                    modifier = Modifier.width(96.dp).height(56.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) { Text("Add") }
            }
            if (code.isBlank()) {
                Text(
                    "Type a code, or pick a saved product below.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (suggestions.isNotEmpty()) {
                ShopCard(Modifier.fillMaxWidth()) {
                    Column {
                        suggestions.forEachIndexed { index, product ->
                            if (index > 0) HorizontalDivider()
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onAdd(product.code) }
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(product.code, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    formatRupees(product.pricePaise),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillTotalBar(
    subtotal: String,
    discount: String?,
    total: String,
    message: String?,
    canSave: Boolean,
    onSave: () -> Unit,
    onSaveAndPrint: () -> Unit,
) {
    Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                "Subtotal $subtotal",
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
            if (discount != null) {
                Text("Discount $discount", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
            }
            Text(
                "Total $total",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.End,
            )
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onSave,
                    enabled = canSave,
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { Text("Save") }
                Button(
                    onClick = onSaveAndPrint,
                    enabled = canSave,
                    modifier = Modifier.weight(1f).height(52.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text(
                        "Save and print",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun LineRow(line: BillLineUi, onQuantity: (Int) -> Unit, onRemove: () -> Unit) {
    ShopCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(line.code, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${formatRupees(line.unitPricePaise)} each",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Delete, contentDescription = "Remove ${line.code}")
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(
                        onClick = { onQuantity(line.quantity - 1) },
                        enabled = line.quantity > 1,
                        modifier = Modifier.size(40.dp),
                    ) { Text("−", style = MaterialTheme.typography.titleLarge) }
                    Text(
                        line.quantity.toString(),
                        modifier = Modifier.width(40.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FilledTonalIconButton(
                        onClick = { onQuantity(line.quantity + 1) },
                        modifier = Modifier.size(40.dp),
                    ) { Text("+", style = MaterialTheme.typography.titleLarge) }
                }
                Text(
                    formatRupees(line.unitPricePaise * line.quantity),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
fun DiscountPicker(kind: DiscountKind, text: String, onKind: (DiscountKind) -> Unit, onText: (String) -> Unit) {
    val options = listOf(DiscountKind.NONE, DiscountKind.AMOUNT, DiscountKind.PERCENT)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = kind == option,
                onClick = { onKind(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = {},
            ) {
                Text(
                    when (option) {
                        DiscountKind.NONE -> "None"
                        DiscountKind.AMOUNT -> "₹ off"
                        DiscountKind.PERCENT -> "% off"
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
    if (kind != DiscountKind.NONE) {
        OutlinedTextField(
            value = text,
            onValueChange = onText,
            label = { Text(if (kind == DiscountKind.AMOUNT) "Amount" else "Percent") },
            prefix = { Text(if (kind == DiscountKind.AMOUNT) "₹" else "") },
            suffix = { Text(if (kind == DiscountKind.PERCENT) "%" else "") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        )
    }
}

@Composable
fun PaymentPicker(selected: PaymentMode, onSelect: (PaymentMode) -> Unit) {
    val options = listOf(PaymentMode.UPI, PaymentMode.CASH)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = selected == option,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = {},
            ) {
                Text(
                    if (option == PaymentMode.CASH) "Cash" else "UPI",
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun BillDetailRoute(
    invoiceId: Long,
    onDeleted: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val app = LocalContext.current.applicationContext as com.example.bosslady.BossLadyApplication
    val viewModel: BillDetailViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
        key = "bill-$invoiceId",
        factory = com.example.bosslady.ui.viewModelFactory {
            BillDetailViewModel(app.repository, invoiceId)
        },
    )
    BillDetailScreen(viewModel, onDeleted, onEdit, modifier)
}

@Composable
fun BillDetailScreen(
    viewModel: BillDetailViewModel,
    onDeleted: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val invoice by viewModel.invoice.collectAsState()
    val shop by viewModel.shop.collectAsState()
    val bill = invoice
    if (bill == null) {
        Text("Bill not found", modifier = modifier.padding(16.dp))
        return
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val customer = listOf(bill.invoice.customerName, bill.invoice.customerPhone)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val pane = LocalLayoutMode.current == LayoutMode.TABLET
    val receipt = @Composable {
            ShopCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            shop.name,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            shop.address,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Text(shop.phone, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider()
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(bill.invoice.number, style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatWhen(bill.invoice.createdAt),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (customer.isNotBlank()) {
                        Text(customer, style = MaterialTheme.typography.bodyLarge)
                    }
                    HorizontalDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        bill.lines.forEach { line ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "${line.code} × ${line.quantity}",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    formatRupees(line.lineTotalPaise),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Subtotal ${formatRupees(bill.invoice.subtotalPaise)}",
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                        )
                        if (bill.invoice.discountPaise > 0) {
                            val label = when (bill.invoice.discountKind) {
                                DiscountKind.PERCENT -> "Discount ${formatPercent(bill.invoice.discountInput)}"
                                else -> "Discount"
                            }
                            Text(
                                "$label ${formatRupees(bill.invoice.discountPaise)}",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.End,
                            )
                        }
                        Text(
                            "Total ${formatRupees(bill.invoice.totalPaise)}",
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.End,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Payment", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (bill.invoice.paymentMode == PaymentMode.CASH) "Cash" else "UPI",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
    }
    val actions = @Composable {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("Edit", maxLines = 1) }
                    Button(
                        onClick = { shareBill(context, shop, bill) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("Share PDF", maxLines = 1) }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { printBill(context, shop, bill) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("Print", maxLines = 1) }
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.weight(1f).height(48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    ) { Text("Delete", maxLines = 1) }
                }
            }
    }
    if (pane) {
        Column(
            modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            receipt()
            actions()
        }
    } else {
        Column(modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            ) { receipt() }
            Surface(Modifier.fillMaxWidth(), tonalElevation = 3.dp, shadowElevation = 8.dp) {
                Column(Modifier.padding(16.dp)) { actions() }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${bill.invoice.number}?") },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(onDeleted) }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}
