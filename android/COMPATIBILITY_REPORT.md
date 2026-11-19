# Compatibility Report — Jhotpot Hisab (ঝটপট হিসাব)

- **Application ID:** `com.cavelen.jhotpothisab`
- **Target APIs:** `minSdk = 26` (Android 8.0 Oreo) through `targetSdk = 35` (Android 15)
- **Verification Basis:** Static manifest/resource/adaptive-layout inspection + Compose UI / Robolectric-free unit & instrumentation test matrix (`NOT TESTED` on live emulators/devices in container).

---

## 1. Android OS Version Matrix (API 26–35)

| Android Version | API Level | Specific Platform Behaviors Verified in Code | Static Status | Runtime Status |
| :--- | :---: | :--- | :---: | :---: |
| Android 8.0 – 8.1 | 26–27 | Adaptive icons (`mipmap-anydpi-v26`), Notification Channel `"App Updates"` created in `NotificationChannelManager`, `@Relation` DB chunking safe (<999 vars) | **PASS** | **NOT TESTED** |
| Android 9 – 10 | 28–29 | Network Security Config blocks cleartext HTTP across all endpoints; `WindowInsets.safeDrawing` safe on display cutouts | **PASS** | **NOT TESTED** |
| Android 11 – 12 | 30–32 | `PendingIntent.FLAG_IMMUTABLE` set on notification tap intent; `allowBackup="false"` + `backup_rules.xml` | **PASS** | **NOT TESTED** |
| Android 13 | 33 | Runtime `POST_NOTIFICATIONS` permission checked & requested after user rationale dialog (`SettingsScreen`); denied state surfaces system Settings link without loop | **PASS** | **NOT TESTED** |
| Android 14 – 15 | 34–35 | `enableEdgeToEdge()`, `WindowMetricsCalculator` + `FoldingFeature` via `androidx.window:window:1.3.0`, `data_extraction_rules.xml`, `resizeableActivity="true"` | **PASS** | **NOT TESTED** |

---

## 2. Screen Size, Orientation & Foldable Matrix

| Form Factor | Test Dimensions / Posture | Adaptive Behavior Implemented | Test Coverage | Runtime Status |
| :--- | :--- | :--- | :--- | :---: |
| Compact Phone | `320dp × 568dp` (`COMPACT_NARROW`) | `Unit + Qty` row wraps `Rate` to second line; summary divider shifts right (`0.65f / 0.35f`); Settings theme cards stack vertically | `CalculatorScreenTest`, `SettingsScreenTest`, `AboutScreenTest`, `LocalizationAccessibilityMatrixTest` | **NOT TESTED** |
| Standard Phone | `393dp × 851dp` (`STANDARD`) | Fixed `JhotpotTopAppBar`, single horizontal `Unit -> Qty -> Rate` row, scrollable `LazyColumn` list, fixed bottom keypad | `CalculatorScreenTest`, `SettingsScreenTest`, `AboutScreenTest` | **NOT TESTED** |
| Phone Landscape | `640dp × 360dp` (`ULTRA_COMPACT`) | Reduced keypad/input heights; `HistoryScreen` switches to single-scroll feed (`maxHeight < 540.dp`) so list remains reachable | `CalculatorScreenTest`, `LocalizationAccessibilityMatrixTest`, `AdaptiveLayoutTest` | **NOT TESTED** |
| Tablet / Large Screen | `840dp × 800dp` (`EXPANDED`) | Dual-pane layout (`bill_items_pane` weight `1.05f` on left, bounded `controls_pane <= 460dp` on right with fixed keypad at bottom) | `CalculatorScreenTest`, `AdaptiveLayoutTest` | **NOT TESTED** |
| Foldable (Vertical Hinge) | `840dp` with `FoldingFeature` hinge (`24dp` gap) | `TwoPaneCalculatorLayout` sizes left pane cleanly before hinge bounds (`hingeBoundsLeftDp`) so UI never straddles fold/hinge | `FoldablePosture` + `LocalizationAccessibilityMatrixTest` | **NOT TESTED** |

---

## 3. Localization & Accessibility Font Scaling

- **String Resource Parity (`values/` vs `values-bn/`):**
  - Default (`strings.xml`): **177** strings (`notification_channel_updates_id` intentionally marked `translatable="false"`).
  - Bangla (`values-bn/strings.xml`): **176** localized Bangla strings (**100% parity**, zero missing translations).
  - Dynamic In-App Language Switching: `MainActivity.kt` applies `createConfigurationContext(config)` + `Locale.setDefault(Locale(language.code))` inside `key(prefs.language)` so Bangla/English toggle takes effect immediately across Calculator, History, Settings, About, and Notification Channels.
- **Large Accessibility Fonts (`fontScale = 1.4f–1.5f`):**
  - `AdaptiveUiSpec` enables `wrapInputRow = true` whenever `fontScale >= 1.3f`, preventing `Unit`, `Quantity`, or `Rate` text truncation on narrow screens.
  - `HistoryScreen` switches to unified scroll mode (`useSingleScrollFeed = true` when `fontScale >= 1.3f`) so oversized summary text never squishes the bill list to zero height.
  - Summary card keeps `maxLines = 1` + `TextOverflow.Ellipsis` and dedicated `65% / 35%` proportions.
  - **Covered Tests:** `LocalizationAccessibilityMatrixTest`, `CalculatorScreenTest`, `SalesHistoryScreenTest`, `SettingsScreenTest`, `AboutScreenTest`.

---

## 4. Network, Offline & Firebase Compatibility

- **Offline Core Guarantee:** All calculator inputs, `BigDecimal` math, Room draft persistence, completed bill storage, Sales History charts/reports, and theme/language settings operate 100% offline with zero network dependency.
- **Opt-In FCM (`app_updates`):**
  - `google-services.json` verified matching `com.cavelen.jhotpothisab`.
  - Requires Google Play Services on device for live FCM token registration & topic subscription (`NOT TESTED` without live device + Play Services).
  - Offline toggle/retry/unsubscribe state machine preserves user preference safely in DataStore (`pendingTopicUnsubscribe`) until connectivity resumes.
