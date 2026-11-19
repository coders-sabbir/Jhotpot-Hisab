# Performance Report — Jhotpot Hisab (ঝটপট হিসাব)

- **Application ID:** `com.cavelen.jhotpothisab`
- **Build Config Audited:** Release R8 (`isMinifyEnabled = true`, `isShrinkResources = true`, `isDebuggable = false`, `buildConfig = false`)
- **Runtime Measurement Status:** **`NOT TESTED`** in container (no Android Studio Profiler, Macrobenchmark device, or ADB shell available). Static architectural & algorithmic analysis + stress test design are documented below.

---

## 1. Large-Scale Data Performance (10,000+ Records)

### Database & Query Path Audit
- **Indexed Time-Range Query (`BillDao.observeBillsInRange`):**
  - Uses `@Index("createdAtEpochMillis")` introduced cleanly in Room v2 (`MIGRATION_1_2`).
  - Range predicates (`createdAtEpochMillis >= :startEpochMillis AND createdAtEpochMillis < :endEpochMillis`) avoid full-table scans when viewing Daily/Weekly reports even when historical tables hold 10,000+ rows.
- **Deterministic Sort (`BillDao.observeAllBills` & `observeBillsInRange`):**
  - Updated `observeAllBills()` in this QA pass to include `, id DESC` matching `observeBillsInRange()`.
- **Off-Main-Thread Mapping & Aggregation (`BillRepository.observeSalesReport`):**
  - `.flowOn(Dispatchers.Default)` ensures mapping `BillWithItems -> CompletedBill` and `SalesReportCalculator.buildReport()` execute off the main UI thread.
- **SQLite `@Relation` Parameter Chunking Note:**
  - Room internally chunks `@Relation` `IN (...)` queries at 999 parameters (safe for Android 8–10 SQLite limits and Android 11+ limits) without overflowing SQLite bind variable caps even when querying 10,000 bills in a busy month.
- **Future Scaling Headroom:**
  - Currently all bills matching a single selected month are held in memory for `HistoryUiState.report.bills`. For 10,000 bills (~25,000 items), memory is well within standard heap limits (~15–25 MB transient objects), though if a shopkeeper records >50,000 bills in a *single* month, switching the Monthly list to Room `PagingSource` + SQL `SUM()` aggregates is a clean future optimization.

### UI List Virtualization
- **`HistoryScreen` & `CalculatorScreen`:** Both use `LazyColumn` with stable unique keys (`key = { it.id }` and `key = { _, item -> "bill_item_${item.id}" }`) so scrolling through hundreds or thousands of items only composes visible viewport rows.
- **`remember` Memoization:** Formatted currency strings and zoned timestamps inside `SalesHistoryItem` and `HistoryScreen` wrap `Instant` conversion and `HisabCalculator.formatCurrency` inside `remember(...)` keyed on amount/timestamp/locale.

---

## 2. ANR & Threading Safety Audit

| Component | Threading Behavior | Risk & Fix |
| :--- | :--- | :--- |
| `CalculatorViewModel` (`saveCompletedSale`, `persistDraft`) | Room `suspend` DAOs dispatch to Room query/transaction executors off Main | Low risk; `isSavingSale` prevents duplicate stacked writes |
| `BillRepository.observeSalesReport` | `.flowOn(Dispatchers.Default)` offloads mapping & `BigDecimal` summation off Main | Low risk |
| `HisabCalculator` Currency Formatting | `ThreadLocal<DecimalFormat>` per thread (safe lock-free reuse across `Default` + `Main`) | Low risk |
| `JhotpotFirebaseMessagingService.onMessageReceived` | Runs on Firebase worker thread; DataStore read **fixed** in this QA pass with `withTimeoutOrNull(3_000L)` | Prevents indefinite hang if service tears down mid-read |
| `JhotpotFirebaseMessagingService.onNewToken` | Uses `SupervisorJob() + Dispatchers.IO` cancelled cleanly in `onDestroy()` | Safe against context leaks |
| `SplashScreen` | Pure Compose timeout + animation (`LaunchedEffect`) with no blocking I/O on Main | Fast cold start |

---

## 3. Memory Leak Audit

- **Singleton Application Dependencies (`JhotpotHisabApp`):** `JhotpotHisabDatabase`, `BillRepository`, and `PreferencesDataStore` hold `applicationContext` only (zero `Activity` or `View` context retention).
- **Locale Context Wrapper (`MainActivity.kt`):** `remember(prefs.language, baseContext)` avoids recreating configuration contexts on unrelated state emissions.
- **`SettingsViewModel` Flows:** Uses `SharingStarted.WhileSubscribed(5_000)` to stop upstream DataStore collection 5 seconds after UI stops observing.
- **`Service` Coroutine Lifecycle:** `JhotpotFirebaseMessagingService` cancels `serviceScope` in `onDestroy()`.
- **LeakCanary / Heap Dump Verification:** **`NOT TESTED`** (recommended during debug QA build testing on device).

---

## 4. Startup & Binary Footprint (R8 Release Configuration)

- `isMinifyEnabled = true` and `isShrinkResources = true` strip unused Material Icons/Compose classes and resources.
- `buildConfig = false` and `dependenciesInfo { includeInApk = false; includeInBundle = false }` reduce APK overhead.
- `proguard-rules.pro` strips `Log.v`, `Log.d`, and `Log.i` calls in release builds via `-assumenosideeffects`.
- **Cold/Warm Startup Benchmarks (Macrobenchmark / `am start -W`):** **`NOT TESTED`** — run locally before Play Store release:

```bash
# Quick cold start timing on connected device (release build)
adb shell am force-stop com.cavelen.jhotpothisab
adb shell am start -W -n com.cavelen.jhotpothisab/.MainActivity

# Frame jank dump while scrolling History / Calculator
adb shell dumpsys gfxinfo com.cavelen.jhotpothisab framestats
```

---

## 5. Benchmarks & Stress Tests Prepared

- **Pure JVM 12,000-Bill Stress Test (`LargeScaleSalesStressTest`):** Benchmarks sorting, filtering, `BigDecimal` aggregation, and Bangla/English formatting across 12,000 bills & ~30,000 items (`NOT TESTED` until Gradle runs).
- **Disposable Room 10,000-Bill Test (`RoomMigrationAndScaleTest`):** Benchmarks batch transaction insert, `observeSalesReport`, and `ON DELETE CASCADE` in `inMemoryDatabaseBuilder` (`NOT TESTED` until Android instrumentation runs).
