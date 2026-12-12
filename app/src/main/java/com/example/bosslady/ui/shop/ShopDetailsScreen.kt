package com.example.bosslady.ui.shop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.bosslady.ui.ShopDetailsViewModel

@Composable
fun ShopDetailsScreen(viewModel: ShopDetailsViewModel) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .widthIn(max = 640.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "These details appear on every bill.",
            style = MaterialTheme.typography.bodyLarge,
        )
        OutlinedTextField(
            value = viewModel.name.value,
            onValueChange = { viewModel.name.value = it; viewModel.saved.value = false },
            label = { Text("Shop name") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = viewModel.address.value,
            onValueChange = { viewModel.address.value = it; viewModel.saved.value = false },
            label = { Text("Address") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
        )
        OutlinedTextField(
            value = viewModel.phone.value,
            onValueChange = { viewModel.phone.value = it; viewModel.saved.value = false },
            label = { Text("Phone") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Button(onClick = viewModel::save) { Text("Save") }
        if (viewModel.saved.value) {
            Text("Saved. The next bill uses these details.")
        }
    }
}
