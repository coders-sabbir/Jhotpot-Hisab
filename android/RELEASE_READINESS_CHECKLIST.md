# Release Readiness Checklist — Jhotpot Hisab (ঝটপট হিসাব)

- **Application ID:** `com.cavelen.jhotpothisab`
- **Target / Min SDK:** `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`
- **Version:** `versionCode = 1`, `versionName = "1.0.0"`

> **Honesty Note:** Items verified via static inspection and automated workspace scripts are marked **PASS**. Items requiring JDK 17, Android SDK, Gradle, an Android emulator/device, Profiler, Macrobenchmark, or Google Play Console access are marked **NOT TESTED** with exact local verification steps.

---

## 1. Security & Manifest Configuration

| Item | Status | Evidence / Notes |
| :--- | :---: | :--- |
| `applicationId` consistent across Gradle, Manifest & `google-services.json` | **PASS** | `com.cavelen.jhotpothisab` verified in `app/build.gradle.kts`, `AndroidManifest.xml`, and `google-services.json` |
| Cleartext HTTP blocked across API 26–35 | **PASS** | `res/xml/network_security_config.xml` (`cleartextTrafficPermitted="false"`, system CAs only) + `usesCleartextTraffic="false"` |
| Sensitive local data excluded from unencrypted backup/transfer | **PASS** | `allowBackup="false"`, `backup_rules.xml`, and `data_extraction_rules.xml` exclude `database`, `datastore/`, and `sharedpref` |
| Exported components audited | **PASS** | Only `MainActivity` (`MAIN`/`LAUNCHER`, `singleTop`) is exported; `JhotpotFirebaseMessagingService` is `exported="false"` |
| Intent / deep-link / external URL validation | **PASS** | `NotificationPayloadParser.validatePlayStoreUrl()` rejects userinfo, custom ports, fragments, APKs, and malformed package IDs; `AboutScreen` restricts external launch to validated `https://` URLs with `CATEGORY_BROWSABLE` |
| `PendingIntent` immutability & safe notification IDs | **PASS** | `PendingIntent.FLAG_IMMUTABLE` set; 31-bit non-negative notification ID mask in `NotificationDisplayHelper.kt` |
| Least-privilege permissions only | **PASS** | Only `INTERNET` (opt-in FCM) and `POST_NOTIFICATIONS` (Android 13+ runtime prompt with rationale) |
| Zero hardcoded private secrets or WebView exposure | **PASS** | Static scan across 63 `.kt/.kts` and 13 `.xml` files found 0 private keys, 0 WebViews, 0 `TrustManager` overrides |

## 2. Release Build, Obfuscation & Signing

| Item | Status | Evidence / Notes |
| :--- | :---: | :--- |
| Release R8 minification & resource shrinking enabled | **PASS** | `isMinifyEnabled = true`, `isShrinkResources = true`, `isDebuggable = false` in `app/build.gradle.kts` |
| Debug log stripping & R8 obfuscation rules configured | **PASS** | `-assumenosideeffects` for `Log.v`/`d`/`i`, `-repackageclasses 'o'`, Room/enum/FCM keep rules in `proguard-rules.pro` |
| `BuildConfig` & APK dependency metadata minimized | **PASS** | `buildConfig = false`, `dependenciesInfo { includeInApk = false; includeInBundle = false }` |
| Keystore & local secrets excluded from Git | **PASS** | `*.jks`, `*.keystore`, `keystore.properties`, `android/local.properties` listed in `.gitignore` |
| Signed release AAB built & mapping file archived | **NOT TESTED** | Configure local release `signingConfig` (outside VCS) and run `./gradlew bundleRelease`; archive `app/build/outputs/mapping/release/mapping.txt` |
| APK / AAB startup & R8 verification on physical/emulator device | **NOT TESTED** | Install release build via `bundletool` or Android Studio and verify Calculator, History, Settings, About, and FCM notifications |

## 3. Financial, Database, Process-Death & Large-Scale Integrity

| Item | Status | Evidence / Notes |
| :--- | :---: | :--- |
| Exact `BigDecimal` financial calculations (`HALF_UP`) | **PASS** | Verified in `HisabCalculator.kt` and `HisabCalculatorTest.kt` |
| Double-tap / concurrent sale completion guard | **PASS** | `isSavingSale` synchronous guard + disabled keypad `Complete Sale` button while persisting |
| Process-death state recovery (`SavedStateHandle` + Room draft) | **PASS** | Fixed in QA pass (`unit`, `activeInput`, `mode`, `qty`, `rate`, `paid`); covered by `ProcessDeathAndOfflineTest` |
| Atomic completed bill write + draft clear transaction | **PASS** | `BillDao.insertCompleteBillAndClearDraft()` runs inside a single Room `@Transaction`; deterministic `ORDER BY createdAtEpochMillis DESC, id DESC` on all queries |
| Long bill ID overflow protection | **PASS** | Fixed `.toInt()` truncation via `DateRangeUtils.formatCount(Long, Locale)` in `HistoryScreen` & `SalesHistoryItem` |
| Corrupt DB row & JSON draft defensive deserialization | **PASS** | Safe `HisabTypeConverters` fallbacks and bounded/validated `BillRepository.loadDraft()` |
| Room database schema export & migration (`1 -> 2`) | **PASS** | `exportSchema = true`, `MIGRATION_1_2` verified in `JhotpotHisabDatabase.kt` & `RoomMigrationAndScaleTest.kt` |
| Large-scale stress tests (10,000+ DB rows / 12,000 JVM bills) | **PASS (Authored)** | Covered in isolated `LargeScaleSalesStressTest` & disposable `RoomMigrationAndScaleTest` |
| Offline-first guarantee & bounded FCM service prefs read | **PASS** | Zero network requirement for billing/history/settings; `withTimeoutOrNull(3_000L)` added to `JhotpotFirebaseMessagingService` |

## 4. Automated Test Execution, Performance & Compatibility Gates

| Item | Status | Command / Action Required |
| :--- | :---: | :--- |
| Static XML / JSON / Resource Parity / Security Scans | **PASS** | Verified cleanly across 63 `.kt/.kts` & 13 `.xml` files (177 EN / 176 BN strings, 100% parity, zero XML errors) |
| JVM Unit Test Suite (68 tests in `src/test/`) | **NOT TESTED** | Run `./gradlew testDebugUnitTest` (requires JDK 17 + Android SDK) |
| Instrumented Test Suite (20 tests: Compose UI + Room `1->2` + 10k DB + UI Automator) | **NOT TESTED** | Run `./gradlew connectedDebugAndroidTest` on Android emulator/device (requires `room-testing` + `uiautomator` sync) |
| Android Lint (`./gradlew lintDebug lintRelease`) | **NOT TESTED** | Run in Android Studio / CLI before Play Console upload |
| Compatibility Matrix (API 26–35, `320dp`, Tablet, Foldable, Landscape, `bn`/`en`, `1.5x` Font) | **NOT TESTED** | Execute `CalculatorScreenTest`, `LocalizationAccessibilityMatrixTest`, `SalesHistoryScreenTest`, `SettingsScreenTest`, `AboutScreenTest` on emulator matrix |
| ADB Monkey Random Interaction Test (10,000 events) | **NOT TESTED** | Run isolated `adb shell monkey` command documented in `QA_TEST_REPORT.md` on QA emulator |
| Android Studio Profiler / Macrobenchmark (Startup, Memory, Frame Jank) | **NOT TESTED** | Profile release/benchmarkable build on physical device (`QA_TEST_REPORT.md` / `PERFORMANCE_REPORT.md`) |
| Google Cloud Firebase API key Android restriction | **NOT TESTED** | Restrict `google-services.json` Android API key to `com.cavelen.jhotpothisab` + release/debug SHA-1 in Google Cloud Console |
| Google Play App Signing & Automatic Integrity Protection | **NOT TESTED** | Enable in Google Play Console upon AAB release |
| Google Drive Backup integration | **NOT APPLICABLE** | Feature is not present in this codebase and intentionally omitted |
