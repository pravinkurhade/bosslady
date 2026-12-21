package com.example.bosslady.ui.products

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.bosslady.BossLadyApplication
import com.example.bosslady.data.ImportCounts
import com.example.bosslady.data.local.ProductEntity
import com.example.bosslady.domain.formatRupees
import com.example.bosslady.domain.parseProductWorkbook
import com.example.bosslady.ui.LayoutMode
import com.example.bosslady.ui.ShopCard
import com.example.bosslady.ui.LocalLayoutMode
import com.example.bosslady.ui.ProductFormViewModel
import com.example.bosslady.ui.ProductListViewModel
import com.example.bosslady.ui.scan.ScanProductCodeContract
import com.example.bosslady.ui.viewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProductsScreen(
    listViewModel: ProductListViewModel,
    onOpenProduct: (Long?) -> Unit,
) {
    val products by listViewModel.products.collectAsState()
    val mode = LocalLayoutMode.current
    var pendingDelete by remember { mutableStateOf<ProductEntity?>(null) }
    var importResult by remember { mutableStateOf<ImportCounts?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val app = LocalContext.current.applicationContext as BossLadyApplication
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                importError = "Could not read that file"
                return@launch
            }
            val parsed = runCatching { parseProductWorkbook(bytes) }.getOrElse {
                importError = "Could not read that Excel file"
                return@launch
            }
            if (parsed.headerMissing) {
                importError = "The first row needs Code and Price columns"
                return@launch
            }
            val counts = withContext(Dispatchers.IO) {
                app.repository.importProducts(parsed.rows, parsed.skipped)
            }
            importResult = counts
        }
    }

    if (mode == LayoutMode.TABLET) {
        var selectedId by remember { mutableStateOf<Long?>(null) }
        var creating by remember { mutableStateOf(true) }
        var newForm by remember { mutableIntStateOf(0) }
        Row(Modifier.fillMaxSize()) {
            ProductList(
                products = products,
                selectedId = if (creating) null else selectedId,
                onAdd = {
                    creating = true
                    selectedId = null
                    newForm += 1
                },
                onImport = {
                    picker.launch(
                        arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
                    )
                },
                onOpen = {
                    creating = false
                    selectedId = it
                },
                onDelete = { pendingDelete = it },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            ProductEditor(
                productId = if (creating) null else selectedId,
                formKey = if (creating) "new-$newForm" else selectedId,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    } else {
        ProductList(
            products = products,
            onAdd = { onOpenProduct(null) },
            onImport = {
                picker.launch(
                    arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
                )
            },
            onOpen = { onOpenProduct(it) },
            onDelete = { pendingDelete = it },
            modifier = Modifier.fillMaxSize(),
        )
    }

    pendingDelete?.let { product ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${product.code}?") },
            text = { Text("Bills already saved keep this code and price.") },
            confirmButton = {
                TextButton(onClick = {
                    listViewModel.delete(product.id)
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
    importResult?.let { counts ->
        AlertDialog(
            onDismissRequest = { importResult = null },
            title = { Text("Import finished") },
            text = { Text("Added ${counts.added}. Updated ${counts.updated}. Skipped ${counts.skipped}.") },
            confirmButton = { TextButton(onClick = { importResult = null }) { Text("OK") } },
        )
    }
    importError?.let { message ->
        AlertDialog(
            onDismissRequest = { importError = null },
            title = { Text("Import") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { importError = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun ProductList(
    products: List<ProductEntity>,
    onAdd: () -> Unit,
    onImport: () -> Unit,
    onOpen: (Long) -> Unit,
    onDelete: (ProductEntity) -> Unit,
    modifier: Modifier,
    selectedId: Long? = null,
) {
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = onAdd, modifier = Modifier.weight(1f).height(48.dp)) { Text("Add") }
            OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f).height(48.dp)) { Text("Import Excel") }
        }
        if (products.isEmpty()) {
            Text("No products yet. Add a code and price, or import an Excel file.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(products, key = { it.id }) { product ->
                    ShopCard(
                        onClick = { onOpen(product.id) },
                        modifier = Modifier.fillMaxWidth(),
                        selected = product.id == selectedId,
                    ) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(product.code, style = MaterialTheme.typography.titleMedium)
                                Text(formatRupees(product.pricePaise))
                            }
                            IconButton(onClick = { onDelete(product) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete ${product.code}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductEditor(
    productId: Long?,
    modifier: Modifier = Modifier,
    formKey: Any? = productId ?: "new",
    onSaved: () -> Unit = {},
) {
    val app = LocalContext.current.applicationContext as BossLadyApplication
    val viewModel: ProductFormViewModel = viewModel(
        key = "product-$formKey",
        factory = viewModelFactory { ProductFormViewModel(app.repository, productId) },
    )
    val scanLauncher = rememberLauncherForActivityResult(ScanProductCodeContract()) { result ->
        result.error?.let { viewModel.error.value = it }
        result.code?.let { viewModel.code.value = it }
    }
    Column(
        modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (productId == null) "New product" else "Edit product",
            style = MaterialTheme.typography.titleLarge,
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = viewModel.code.value,
                onValueChange = { viewModel.code.value = it },
                label = { Text("Code") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            IconButton(onClick = { scanLauncher.launch(Unit) }) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan product code")
            }
        }
        OutlinedTextField(
            value = viewModel.price.value,
            onValueChange = { viewModel.price.value = it },
            label = { Text("Price") },
            prefix = { Text("₹") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        viewModel.error.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = { viewModel.save(onSaved) }) { Text("Save") }
    }
}
