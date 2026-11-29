# Jhotpot Hisab (ঝটপট হিসাব) — Offline Android Retail Calculator & Billing App

**দোকানের হিসাব, মুহূর্তেই!** · **Powered by Cavelen Software Ltd.**

Jhotpot Hisab is a 100% offline-first Android application built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, and `BigDecimal` arithmetic for small shop owners, grocery stores, vegetable sellers, and fish/meat vendors in Bangladesh.

## Features

- **Unit-First Input Row (`UNIT → QUANTITY → RATE`)**: Horizontal single-row input selector supporting exactly four localized units:
  - `KG` (`kg` / `কেজি`, default)
  - `G` (`g` / `গ্রাম`, calculated against price per kg)
  - `L` (`L` / `লিটার`)
  - `PCS` (`pcs` / `পিস`, integer-only validation with decimal key disabled)
- **Always-Visible Custom Calculator Keyboard**: Zero Android system keyboard interference (`windowSoftInputMode="stateAlwaysHidden|adjustNothing"`).
- **2-Step `ENTER` Workflow**:
  1. Selecting a unit focuses `Quantity`.
  2. Pressing `ENTER` on a valid `Quantity` advances focus to `Rate` without clearing `Quantity` or adding an item yet.
  3. Pressing `ENTER` on a valid `Rate` calculates the `BigDecimal` (`HALF_UP`) total, adds/updates the item, updates Total Bill, clears `Quantity` & `Rate`, returns focus to `Quantity`, and preserves the selected unit.
- **Payment Mode & Cash Change Calculator**: Quick Bangladeshi Taka (`৳50`, `৳100`, `৳500`, `৳1000`, `Exact`) buttons, remaining due / change calculation, and `ENTER` sale completion.
- **Offline Bill History (Room)**: Persisted completed bills and draft recovery across restarts.
- **Credit Sales & Customer Ledger (বাকির খাতা)**: Entering 0 or less than the bill as paid saves the rest on credit under a customer name. Saved names are suggested while typing (with each customer's current due), repeat customers add up under one name, and the ledger shows who owes how much, takes later payments (applied to the oldest bills first) and exports a due statement.
- **Business Documents**: Daily, weekly and monthly report PDFs and customer-bill PDFs on A4 (summary cards, repeated table headers, page numbers, Bangla and English). "Share summary" and "Copy summary" send a short plain-text bill summary only, never a file. An optional shop name and phone (Settings) appear on documents and summaries.
- **Live Bangla & English Localization + Theme Preferences (DataStore)**: Immediate switching between `বাংলা` (`ঝটপট হিসাব`, `res/values-bn/strings.xml`) and `English` (`Jhotpot Hisab`, `res/values/strings.xml`), plus Dark, Light, and System themes without app restart.
- **Splash & About Branding**: Lightweight splash screen (`Powered by Cavelen Software Ltd.`) and About screen (`Developed by Cavelen Software Ltd.`).
- **Opt-In App Update Notifications (FCM)**: Optional, opt-in Firebase Cloud Messaging support subscribing to `"app_updates"` only when enabled by the user in Settings (Bangla & English localized `"App Updates"` channel, Android 13+ `POST_NOTIFICATIONS` benefit rationale, OS notification settings sync, zero impact on 100% offline billing/database).
- **Responsive & Adaptive Multi-Device Layouts**: Supports compact phones (`320–359dp`), standard phones (`360–599dp`), tablets & foldables (`600dp+` two-pane layout with `FoldingFeature` hinge awareness), portrait/landscape orientation, `WindowInsets.safeDrawing`, and accessibility font scaling (`heightIn` touch targets and adaptive `UNIT → QUANTITY → RATE` wrapping).

## Package & Migration Notes

- Gradle project name: `JhotpotHisab`
- `applicationId` & `namespace`: `com.cavelen.jhotpothisab`. If upgrading an existing device install that previously used `com.smarthisab.app`, keep `com.smarthisab.app` as the release `applicationId` or export local Room (`smart_hisab.db`) / DataStore (`smart_hisab_prefs`) data before uninstalling.
- **Firebase Config**: Place your `google-services.json` from Firebase Console (package `com.cavelen.jhotpothisab`) at `android/app/google-services.json` before building release/FCM-enabled APKs. The `com.google.gms.google-services` plugin activates automatically when `google-services.json` is present.

## Project Structure

- `app/src/main/java/com/cavelen/jhotpothisab/ui/adaptive/AdaptiveLayout.kt` — Width/height breakpoints, font-scale adaptation, and foldable hinge detection
- `app/src/main/java/com/cavelen/jhotpothisab/ui/splash/SplashScreen.kt` — Startup splash screen (`Powered by Cavelen Software Ltd.`)
- `app/src/main/java/com/cavelen/jhotpothisab/ui/about/AboutScreen.kt` — About screen (`Developed by Cavelen Software Ltd.`)
- `app/src/main/java/com/cavelen/jhotpothisab/notifications/` — Opt-in FCM messaging service, `"App Updates"` channel manager, payload/Play Store URL validator, and `"app_updates"` topic sync coordinator
- `app/src/main/java/com/cavelen/jhotpothisab/domain/model/Models.kt` — `UnitType` (`KG`, `G`, `L`, `PCS`), `ActiveInput`, `BillItem`, `CompletedBill`, `PaymentEvaluation`
- `app/src/main/java/com/cavelen/jhotpothisab/domain/calculator/HisabCalculator.kt` — `BigDecimal` engine, validation, keypad input, payment evaluation
- `app/src/main/java/com/cavelen/jhotpothisab/data/local/` — Room entities, DAO, database, DataStore preferences
- `app/src/main/java/com/cavelen/jhotpothisab/data/repository/BillRepository.kt` — `BillStorage` & Room-backed `BillRepository`
- `app/src/main/java/com/cavelen/jhotpothisab/viewmodel/` — `CalculatorViewModel`, `HistoryViewModel`, `SettingsViewModel`, `JhotpotHisabViewModelFactory`
- `app/src/main/java/com/cavelen/jhotpothisab/ui/` — Compose screens (`SplashScreen`, `CalculatorScreen`, `HistoryScreen`, `SettingsScreen`, `AboutScreen`, `PaymentSection`, `UnitSelector`, `CustomCalculatorKeyboard`)

## Build & Test (Android Studio / Gradle)

Install JDK 17, Gradle 8.10.2 and Android SDK Platform 35. Run from the repository root.

```bash
cd android
gradle testDebugUnitTest assembleDebug
```
