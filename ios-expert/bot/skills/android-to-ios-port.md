---
description: Use when planning or executing a Boss Lady feature port from Android Kotlin/Compose to iOS Swift/SwiftUI.
---

# Android → iOS port for Boss Lady

1. Call `boss_lady_ios_facts` with `android_parity` or `port_order`.
2. Name the Android source files under `app/src/main/java/com/example/bosslady/`.
3. Separate domain (money, invoice) from UI; port domain first with tests.
4. Propose Swift types and store boundaries; avoid one-to-one Compose Widget clones.
5. Call out barcode, PDF, and Excel import as platform-specific adapters.
6. Do not invent non–Boss Lady features.
