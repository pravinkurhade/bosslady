---
description: Use for Boss Lady POS, barcode scan, invoice math, or PDF bill document questions.
---

# Barcode and billing

1. Call `boss_lady_android_facts` with `overview` when grounding the product surface.
2. Scan path: `ui/scan/BarcodeScan.kt`, `BarcodeScanActivity.kt`, CameraX / ML Kit deps.
3. Billing path: `ui/bills/*`, `domain/InvoiceCalculator.kt`, `domain/Money.kt`.
4. PDF path: `ui/pdf/BillDocument.kt`.
5. Keep currency and rounding changes in domain tests (`ShopLogicTest`) before UI.
6. Stay scoped to Boss Lady staff shop flows only.
