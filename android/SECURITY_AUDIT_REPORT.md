# Security Audit & Production Readiness Report — Jhotpot Hisab (ঝটপট হিসাব)

- **Application Name:** Jhotpot Hisab (ঝটপট হিসাব)
- **Developer:** Cavelen Software Ltd.
- **Application ID:** `com.cavelen.jhotpothisab` (`minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`)
- **Architecture:** Offline-first Kotlin + Jetpack Compose + Material 3 + MVVM + Room + DataStore + opt-in Firebase Cloud Messaging (no Google Drive backup implemented)
- **Audit Scope:** Full static code, manifest, build configuration, database schema/concurrency, financial arithmetic, FCM/intent handling, and regression test review across `android/`.

---

## 1. Executive Summary & Overall Risk Rating

- **Initial Risk Rating (Pre-Remediation):** **Medium**
- **Post-Remediation Risk Rating:** **Low**

The codebase already had a strong baseline: strict decimal parsing and `BigDecimal` (`RoundingMode.HALF_UP`) financial math in `HisabCalculator.kt`, an exportedRoom `Migration(1, 2)` in `JhotpotHisabDatabase.kt`, opt-in-only FCM subscription state separation in `NotificationPreferenceCoordinator.kt`, and `PendingIntent.FLAG_IMMUTABLE` in `NotificationDisplayHelper.kt`.

During the audit, **8 concrete security, reliability, and release-hardening findings** (5 Medium, 2 Low, 1 Informational/Operational) were confirmed in actual inspected source files and remediated directly without altering `applicationId`, user data, UI design, or offline billing functionality.

**Important Verification Note:** Because JDK, Gradle (`./gradlew`), and the Android SDK are **not installed** in this container environment, Gradle Sync, R8/APK release compilation, Android Lint, and JUnit/Compose instrumented execution are recorded as **NOT TESTED** in this environment and must be executed locally in Android Studio prior to Google Play upload. Static XML parsing, JSON validation, Kotlin syntax/brace balance checks, and dangerous-API pattern scans ran and passed across all 58 Kotlin/Gradle files and 13 XML files.

---

## 2. Confirmed Findings & Remediations

### Medium Severity Findings (All Remediated)

#### M-1: Unscoped Android Backup (`android:allowBackup="true"`) & Missing Extraction Rules
- **Evidence:** `android/app/src/main/AndroidManifest.xml` previously declared `android:allowBackup="true"` without `android:fullBackupContent` (API 26–30) or `android:dataExtractionRules` (API 31+).
- **Impact:** On Android 8.0–11 (supported by `minSdk = 26`), unencrypted `adb backup` could extract local Room sales ledgers (`smart_hisab.db`) and DataStore files (`smart_hisab_prefs`). Additionally, restoring `fcm_topic_subscribed = true` onto a new device without matching FCM registration state causes notification subscription drift, contradicting the app's *"All bills and settings are stored offline on this device"* notice.
- **Remediation Applied:**
  - Set `android:allowBackup="false"` in `android/app/src/main/AndroidManifest.xml`.
  - Created `android/app/src/main/res/xml/backup_rules.xml` and `android/app/src/main/res/xml/data_extraction_rules.xml` explicitly excluding `database`, `datastore/`, and `sharedpref` from cloud backup and device transfer.

#### M-2: Missing `network_security_config.xml` (API 26–27 Cleartext Default)
- **Evidence:** `android/app/src/main/AndroidManifest.xml` previously omitted `android:networkSecurityConfig` and `android:usesCleartextTraffic="false"`. On Android 8.0–8.1 (API 26–27), platform defaults still permit cleartext HTTP.
- **Remediation Applied:**
  - Created `android/app/src/main/res/xml/network_security_config.xml` enforcing `<base-config cleartextTrafficPermitted="false">` with `<certificates src="system" />` only.
  - Wired `android:networkSecurityConfig="@xml/network_security_config"` and `android:usesCleartextTraffic="false"` in `AndroidManifest.xml`.

#### M-3: Double-Tap Duplicate Sale Race Condition & Unbounded Cumulative Bill Total
- **Evidence:** `CalculatorViewModel.completeSale()` (`viewmodel/CalculatorViewModel.kt`) launched an async coroutine (`storage.saveCompletedSale(...)`) without an in-flight guard or disabling the `Complete Sale` action button, allowing rapid double-taps to insert duplicate bills into Room. `addOrUpdateCurrentItem()` also bounded individual item totals but did not cap cumulative bill sum.
- **Remediation Applied:**
  - Added `isSavingSale: Boolean = false` to `CalculatorUiState` and a synchronous in-flight check (`if (state.isSavingSale || state.items.isEmpty()) return`) before launching the coroutine, resetting safely on failure.
  - Gated `canCompleteSale` on `!uiState.isSavingSale` in both `SinglePaneCalculatorLayout` and `TwoPaneCalculatorLayout` (`ui/calculator/CalculatorScreen.kt`).
  - Added `HisabCalculator.MAX_ALLOWED_BILL_TOTAL` (`9,999,999,999.99`) enforcement in `CalculatorViewModel.addOrUpdateCurrentItem()`.
  - Added `CalculatorViewModelTest` concurrency & failure-recovery unit tests.

#### M-4: Non-Atomic Bill Save + Draft Clear & Crash-Prone Room TypeConverters
- **Evidence:**
  - `BillRepository.saveCompletedSale()` (`data/repository/BillRepository.kt`) called `billDao.insertCompleteBill(...)` and `billDao.clearDraftBill()` in two separate database calls; a crash between them could leave a saved bill inside `draft_bill`.
  - `HisabTypeConverters.toBigDecimal()` and `toPaymentStatus()` (`data/local/BillEntities.kt`) called `BigDecimal(it)` and `PaymentStatus.valueOf(value)` directly without defensive handling against corrupted rows.
  - `BillRepository.loadDraft()` did not bound deserialized JSON item array length or validate positive quantities/non-negative totals.
- **Remediation Applied:**
  - Added `@Transaction suspend fun insertCompleteBillAndClearDraft(...)` in `data/local/BillDao.kt` (enforcing `items.isNotEmpty()`), and switched `BillRepository.saveCompletedSale()` to call it along with `require(...)` financial invariants (`paidAmount >= totalAmount`, `totalAmount >= 0`, `changeAmount >= 0`).
  - Hardened `HisabTypeConverters` with safe fallbacks (`BigDecimal.ZERO` / `PaymentStatus.EXACT`) and added `HisabTypeConvertersTest`.
  - Bounded `loadDraft()` JSON deserialization to 500 items and filtered invalid quantities/rates/totals.

#### M-5: Notification / External URL Authority Spoofing & Release Logging Surface
- **Evidence:**
  - `NotificationPayloadParser.validatePlayStoreUrl()` (`notifications/NotificationPayloadParser.kt`) checked scheme/host/path/query substrings without rejecting URI `userInfo` (`https://evil@play.google.com/...`), non-default ports, fragments, backslashes, or invalid `id=` package values.
  - `AboutScreen.openExternalBrowserUrl()` (`ui/about/AboutScreen.kt`) passed URL strings directly to `Intent.ACTION_VIEW` without HTTPS/authority validation.
  - `JhotpotFirebaseMessagingService.kt` logged raw `Throwable` objects via `Log.w(...)`, and `proguard-rules.pro` did not strip debug logs or flatten packages in release builds.
- **Remediation Applied:**
  - Hardened `NotificationPayloadParser.validatePlayStoreUrl()` to reject control chars, whitespace, backslashes, `userInfo != null`, `port != -1`, `rawFragment != null`, non-exact Play Store details paths, and malformed `id=` package query parameters. Added regression tests in `NotificationPayloadParserTest`.
  - Added `isSafeExternalHttpsUrl()` validation and `Intent.CATEGORY_BROWSABLE` to `AboutScreen.openExternalBrowserUrl()` and `CATEGORY_BROWSABLE` for HTTPS notification links in `MainActivity.kt`.
  - Stripped exception arguments from `Log.w` in `JhotpotFirebaseMessagingService.kt` and configured R8 `-assumenosideeffects` for `Log.v`/`d`/`i`, `-repackageclasses 'o'`, enum/Room/entry-point keep rules, and `-renamesourcefileattribute SourceFile` in `android/app/proguard-rules.pro`.

---

### Low & Informational Findings

#### L-1: Composition Side Effect (`Locale.setDefault`) & MutableStateFlow Encapsulation
- **Evidence & Fix:** `MainActivity.kt` called `Locale.setDefault(locale)` inside `createLocalizedContext` during composition (`remember`). Moved `Locale.setDefault(...)` into `LaunchedEffect(prefs.language)`. Encapsulated `_selectedPeriod` and `_anchorDate` in `HistoryViewModel.kt` using `.asStateFlow()`.

#### L-2: Per-Frame `DecimalFormat` Allocation During List Scrolling
- **Evidence & Fix:** `HisabCalculator.formatCurrency()` allocated new `DecimalFormatSymbols` and `DecimalFormat` instances on every call (every Compose bill row). Replaced with `ThreadLocal` cached formatters.

#### L-3: Positive 31-Bit Notification ID Masking & Gitignore Hygiene
- **Evidence & Fix:** Masked `messageId?.hashCode()` with `0x7FFFFFFF` in `NotificationDisplayHelper.kt` to avoid `Int.MIN_VALUE` edge cases. Added `*.jks`, `*.keystore`, `keystore.properties`, `android/local.properties`, and Android build folders to `/.gitignore`.

#### I-1: Google Cloud / Firebase Client API Key Restriction (`Needs Manual Console Action`)
- **Evidence:** `android/app/google-services.json` contains a standard Firebase Android client API key for project `jhotpot-hisab` (`com.cavelen.jhotpothisab`). This is expected in Android client apps and is **not** a server secret, provided it is application-restricted.
- **Recommended Action:** In Google Cloud Console -> APIs & Services -> Credentials, restrict this Android API key to package `com.cavelen.jhotpothisab` and the app's Play App Signing + upload SHA-1 fingerprints.

#### I-2: Release Build Hardening (`android/app/build.gradle.kts`)
- Set explicit `isDebuggable = false` in `release`, disabled unused `buildConfig = false`, and disabled `dependenciesInfo { includeInApk = false; includeInBundle = false }` to avoid embedding dependency metadata in release artifacts.
- **Release Signing:** No release `signingConfig` or keystore exists in the repository (correct security practice). Configure release signing locally via `keystore.properties` (excluded by `.gitignore`) or Google Play App Signing when building the signed `.aab`.

---

## 3. Reverse Engineering & Play Integrity Evaluation

- **R8 / Code Obfuscation:** `isMinifyEnabled = true`, `isShrinkResources = true`, `-repackageclasses 'o'`, `-allowaccessmodification`, and `SourceFile` renaming raise reverse-engineering effort while preserving `mapping.txt` compatibility for Play Console crash deobfuscation. (Note: R8 deters casual inspection; it cannot stop determined static/dynamic analysis on client devices.)
- **Play Integrity API Assessment:** Because Jhotpot Hisab is a **100% offline-first billing app with no backend verification server**, embedding client-side Play Integrity token checks without server-side signature verification provides no real security guarantee and risks locking out legitimate offline shopkeepers or non-GMS devices.
- **Recommended Distribution Defense:** Enable **Play App Signing** and **Automatic Integrity Protection** in Google Play Console when publishing the AAB.

---

## 4. Database, Privacy & Financial Integrity Summary

- **Financial Math:** All item prices, discounts/changes, totals, and report aggregations use exact `BigDecimal` (`RoundingMode.HALF_UP` at 2 decimal places) with regex-enforced input parsing (`^\d+(\.\d+)?$`).
- **Database Integrity:** Room database (`smart_hisab.db`, version `2`) uses explicit `MIGRATION_1_2`, indexed `bills.createdAtEpochMillis`, `ForeignKey.CASCADE` on `bill_items`, and an atomic `@Transaction` for bill insertion + draft cleanup.
- **Privacy & Permissions:** Only `INTERNET` (for opt-in FCM topic sync) and `POST_NOTIFICATIONS` (Android 13+ runtime permission with explicit pre-prompt rationale) are declared. Zero analytics SDKs, zero ad SDKs, zero location/contacts/storage permissions, zero WebViews.

---

## 5. Verification Status

| Check | Status | Details |
| :--- | :---: | :--- |
| XML Well-Formedness (`13` files) | **PASS** | `AndroidManifest.xml`, `network_security_config.xml`, `backup_rules.xml`, `data_extraction_rules.xml`, `strings.xml`, `values-bn/strings.xml`, `themes.xml`, etc. parsed cleanly |
| `google-services.json` Validation | **PASS** | Valid JSON; `project_id = jhotpot-hisab`, `package_name = com.cavelen.jhotpothisab` |
| Static Secret & Dangerous API Scan | **PASS** | Zero hardcoded private keys/tokens, zero cleartext HTTP in non-test source, zero unsafe WebView/TrustManager/dynamic code loading |
| Kotlin Brace & Logging Audit | **PASS** | Balanced braces across all `.kt` files; `Log.d` stripped in R8 release; `Log.w` free of exception dumps/PII |
| Gradle Sync & Release AAB Build | **NOT TESTED** | JDK / Gradle / Android SDK not installed in container; run `./gradlew assembleRelease bundleRelease` in Android Studio |
| Unit Tests (`testDebugUnitTest`) | **NOT TESTED** | Added regression tests in `HisabCalculatorTest`, `CalculatorViewModelTest`, `NotificationPayloadParserTest`, `HisabTypeConvertersTest`; run `./gradlew testDebugUnitTest` |
| Instrumented UI Tests (`connectedAndroidTest`) | **NOT TESTED** | Run `./gradlew connectedDebugAndroidTest` on Android emulator/device |
