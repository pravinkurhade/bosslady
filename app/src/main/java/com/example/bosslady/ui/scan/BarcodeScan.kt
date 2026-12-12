package com.example.bosslady.ui.scan

import android.app.Activity
import android.content.Context
import android.content.Intent

internal object ScanBus {
    var onCode: ((String) -> Unit)? = null
    var onOneOff: ((String, String) -> Boolean)? = null
    var onError: ((String) -> Unit)? = null

    fun clear() {
        onCode = null
        onOneOff = null
        onError = null
    }
}

fun launchBarcodeScan(
    context: Context,
    onCode: (String) -> Unit,
    onOneOff: (String, String) -> Boolean,
    onError: (String) -> Unit,
) {
    ScanBus.onCode = onCode
    ScanBus.onOneOff = onOneOff
    ScanBus.onError = onError
    val intent = Intent(context, BarcodeScanActivity::class.java)
    if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
