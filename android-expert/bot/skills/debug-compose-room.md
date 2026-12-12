---
description: Use when debugging Boss Lady Compose UI, navigation, ViewModel, or Room persistence issues.
---

# Debug Compose / Room in Boss Lady

1. Call `boss_lady_android_facts` with `modules` or `stack` if you need orientation.
2. Name the screen route in `BossLadyApp.kt` and the matching file under `ui/`.
3. Trace state: ViewModel in `ui/AppViewModels.kt` → `ShopRepository` → Room DAO.
4. For crashes, check theme/settings collectors in `MainActivity` and DataStore first.
5. Propose the smallest Kotlin change, then the unit or instrumented test to add.
6. Do not suggest rewriting the app architecture unless asked.
