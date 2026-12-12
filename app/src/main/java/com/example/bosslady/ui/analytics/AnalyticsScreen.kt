package com.example.bosslady.ui.analytics

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bosslady.domain.ProductSort
import com.example.bosslady.domain.ProductStat
import com.example.bosslady.domain.RepeatCustomer
import com.example.bosslady.domain.ReportPeriod
import com.example.bosslady.domain.SalesReport
import com.example.bosslady.domain.formatRupees
import com.example.bosslady.ui.AnalyticsViewModel
import com.example.bosslady.ui.LayoutMode
import com.example.bosslady.ui.LocalLayoutMode
import com.example.bosslady.ui.ShopCard
import com.example.bosslady.ui.pdf.formatWhen

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel) {
    val period by viewModel.selectedPeriod.collectAsState()
    val sort by viewModel.selectedSort.collectAsState()
    val report by viewModel.report.collectAsState()
    val mode = LocalLayoutMode.current
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportPeriod.entries.forEach { item ->
                FilterChip(
                    selected = period == item,
                    onClick = { viewModel.selectPeriod(item) },
                    label = { Text(periodLabel(item)) },
                )
            }
        }
        if (mode == LayoutMode.TABLET) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryCard(report)
                    CustomersCard(report)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProductsCard(report, sort, viewModel::selectSort)
                }
            }
        } else {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SummaryCard(report)
                ProductsCard(report, sort, viewModel::selectSort)
                CustomersCard(report)
            }
        }
    }
}

@Composable
private fun SummaryCard(report: SalesReport) {
    ShopCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Sales", style = MaterialTheme.typography.titleLarge)
            StatRow("Total", formatRupees(report.totalPaise))
            StatRow("Bills", report.billCount.toString())
            StatRow("Average bill", formatRupees(report.averageBillPaise))
            StatRow("Discount", formatRupees(report.discountPaise))
            StatRow("Cash", formatRupees(report.cashPaise))
            StatRow("UPI", formatRupees(report.upiPaise))
            StatRow(
                "Repeat customers",
                "${formatRupees(report.repeatSharePaise)} of ${formatRupees(report.totalPaise)}",
            )
            StatRow("Walk-in bills", report.walkInBillCount.toString())
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductsCard(report: SalesReport, sort: ProductSort, onSort: (ProductSort) -> Unit) {
    val sold = report.products.filter { it.pieces > 0 || it.soldValuePaise > 0L }
    val unsold = report.products.filter { it.pieces == 0 && it.soldValuePaise == 0L }
    ShopCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Products", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = sort == ProductSort.PIECES, onClick = { onSort(ProductSort.PIECES) }, label = { Text("Pieces") })
                FilterChip(selected = sort == ProductSort.VALUE, onClick = { onSort(ProductSort.VALUE) }, label = { Text("₹") })
            }
            if (report.products.isEmpty()) {
                Text("No products yet.")
            } else if (sold.isEmpty()) {
                Text("Nothing sold in this period.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column {
                    sold.forEachIndexed { index, product ->
                        if (index > 0) HorizontalDivider()
                        ProductRow(product)
                    }
                }
            }
            if (unsold.isNotEmpty()) {
                Text("Not sold", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    unsold.forEach { product ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                product.code,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductRow(product: ProductStat) {
    val bills = if (product.billCount == 1) "1 bill" else "${product.billCount} bills"
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(product.code, style = MaterialTheme.typography.titleMedium)
            Text(
                "${product.pieces} pieces · $bills",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(formatRupees(product.soldValuePaise), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun CustomersCard(report: SalesReport) {
    ShopCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Repeat customers", style = MaterialTheme.typography.titleLarge)
            if (report.repeatCustomers.isEmpty()) {
                Text(
                    "No repeat customers in this period.",
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            report.repeatCustomers.forEachIndexed { index, customer ->
                if (index > 0) HorizontalDivider(Modifier.padding(vertical = 4.dp))
                CustomerRow(customer)
            }
        }
    }
}

@Composable
private fun CustomerRow(customer: RepeatCustomer) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                customer.name.ifBlank { "No name" },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(formatRupees(customer.spentInPeriodPaise), style = MaterialTheme.typography.titleMedium)
        }
        Text(customer.phone)
        Text(
            "${customer.visitsInPeriod} visits in this period, ${customer.visitsOverall} overall",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Last ${formatWhen(customer.lastVisitAt)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (customer.topCodes.isNotEmpty()) {
            Text(
                customer.topCodes.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun periodLabel(period: ReportPeriod): String = when (period) {
    ReportPeriod.TODAY -> "Today"
    ReportPeriod.THIS_WEEK -> "This week"
    ReportPeriod.THIS_MONTH -> "This month"
    ReportPeriod.LAST_MONTH -> "Last month"
    ReportPeriod.ALL -> "All"
}
