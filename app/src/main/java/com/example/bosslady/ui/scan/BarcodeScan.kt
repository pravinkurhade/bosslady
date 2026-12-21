package com.example.bosslady.ui.scan

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract

data class ScannedBillItem(
    val code: String,
    val quantity: Int,
    val unitPricePaise: Long? = null,
    val saveProduct: Boolean = false,
)

data class ScanProductsResult(
    val items: List<ScannedBillItem> = emptyList(),
    val error: String? = null,
)

data class ScanProductCodeResult(
    val code: String? = null,
    val error: String? = null,
)

private const val EXTRA_CODES = "codes"
private const val EXTRA_QTY = "qty"
private const val EXTRA_PRICES = "prices"
private const val EXTRA_SAVE = "save"
private const val EXTRA_ERROR = "error"
internal const val EXTRA_PRODUCT_MODE = "productMode"
internal const val EXTRA_PRODUCT_CODE = "productCode"

class ScanProductsContract : ActivityResultContract<Unit, ScanProductsResult>() {
    override fun createIntent(context: Context, input: Unit): Intent =
        Intent(context, BarcodeScanActivity::class.java)

    override fun parseResult(resultCode: Int, intent: Intent?): ScanProductsResult {
        if (intent == null) return ScanProductsResult()
        val error = intent.getStringExtra(EXTRA_ERROR)
        if (resultCode != Activity.RESULT_OK) return ScanProductsResult(error = error)
        return ScanProductsResult(items = readScannedItems(intent), error = error)
    }
}

class ScanProductCodeContract : ActivityResultContract<Unit, ScanProductCodeResult>() {
    override fun createIntent(context: Context, input: Unit): Intent =
        Intent(context, BarcodeScanActivity::class.java).putExtra(EXTRA_PRODUCT_MODE, true)

    override fun parseResult(resultCode: Int, intent: Intent?): ScanProductCodeResult {
        if (intent == null) return ScanProductCodeResult()
        val error = intent.getStringExtra(EXTRA_ERROR)
        if (resultCode != Activity.RESULT_OK) return ScanProductCodeResult(error = error)
        return ScanProductCodeResult(
            code = intent.getStringExtra(EXTRA_PRODUCT_CODE)?.trim()?.takeIf { it.isNotEmpty() },
            error = error,
        )
    }
}

internal fun writeScanResult(intent: Intent, items: List<ScannedBillItem>, error: String? = null) {
    intent.putExtras(scanBundle(items, error))
}

internal fun scanBundle(items: List<ScannedBillItem>, error: String? = null): android.os.Bundle {
    return android.os.Bundle().apply {
        putStringArrayList(EXTRA_CODES, ArrayList(items.map { it.code }))
        putIntegerArrayList(EXTRA_QTY, ArrayList(items.map { it.quantity }))
        putLongArray(EXTRA_PRICES, items.map { it.unitPricePaise ?: -1L }.toLongArray())
        putBooleanArray(EXTRA_SAVE, items.map { it.saveProduct }.toBooleanArray())
        if (!error.isNullOrBlank()) putString(EXTRA_ERROR, error)
    }
}

internal fun readScannedItems(intent: Intent): List<ScannedBillItem> =
    readScannedItems(intent.extras)

internal fun readScannedItems(bundle: android.os.Bundle?): List<ScannedBillItem> {
    if (bundle == null) return emptyList()
    val codes = bundle.getStringArrayList(EXTRA_CODES).orEmpty()
    val quantities = bundle.getIntegerArrayList(EXTRA_QTY).orEmpty()
    val prices = bundle.getLongArray(EXTRA_PRICES) ?: LongArray(0)
    val saveFlags = bundle.getBooleanArray(EXTRA_SAVE) ?: BooleanArray(0)
    return codes.mapIndexedNotNull { index, code ->
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return@mapIndexedNotNull null
        val quantity = quantities.getOrNull(index)?.coerceAtLeast(1) ?: 1
        val price = prices.getOrNull(index)?.takeIf { it >= 0L }
        ScannedBillItem(trimmed, quantity, price, saveFlags.getOrNull(index) == true)
    }
}

internal fun readScanError(bundle: android.os.Bundle?): String? = bundle?.getString(EXTRA_ERROR)
