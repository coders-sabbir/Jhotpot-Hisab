# Changelog

What changed in each version of Jhotpot Hisab. The APK for each version is attached to its GitHub Release.

## v4 — 1.0.4 (2026-11-27)

### Removed
- Settings: the "Check notifications" button. It was only for testing. App update notifications work as before.

## v3 — 1.0.3 (2026-11-26)

Credit sales, customer ledger, PDF documents and sharing.

### New
- Credit sales (বাকি): if the customer pays 0 or less than the bill, the rest is saved on credit under the customer's name. Saved names are suggested while typing, with each customer's current due
- Customer ledger (বাকির খাতা): who owes how much, customer search, receive payments (oldest bills are paid first), due statement PDF
- Edit the paid amount of a saved bill from History
- PDF documents on A4 in Bangla or English: daily, weekly and monthly sales reports, credit sales reports and customer bills
- Share summary and Copy summary: a short plain-text bill summary
- Shop details (name and phone) in Settings, printed on bills, reports and summaries
- Currency choice: Bangladeshi Taka, US Dollar, Euro or Chinese Yuan
- Product name field, with an icon shown for common products
- Settings, "Check notifications": show a test notification and copy the Firebase token

### Changed
- Keypad rebuilt; on wide screens C, ⌫ and . sit beside the digits
- The splash screen opens in the saved language
- Both languages are always included, also in Play Store installs
- Database version 5; existing bills are kept (migration 4 → 5)

### Tests
- New tests for credit sales, the customer ledger, bill summaries, PDFs, product icons, notifications and splash language
- Espresso 3.7.0

## v2 — 1.0.1 (2026-11-23)

Bug fixes and tests.

### Fixed
- Settings: the notification permission prompt and dialogs work again after the app language is changed
- Keypad digits now run 1-2-3 on top, like a phone keypad
- Splash screen: removed the "Powered by" badge at the bottom

### Tests and CI
- New MainActivity regression tests (Settings navigation, saved theme)
- The UI test suite compiles again (one test did not compile in 1.0.0)
- GitHub Actions also runs the Settings tests on an Android 15 emulator and uploads the reports and screenshots

## v1 — 1.0.0 (2026-11-19)

First release.

- Unit first, then quantity, then rate: kg, g, L and pcs, with an always-visible on-screen keypad (no system keyboard)
- Exact totals with BigDecimal; payment with quick Taka buttons (৳50, ৳100, ৳500, ৳1000, Exact) and change calculation
- Bills and unfinished drafts saved offline (Room) and kept across restarts
- Sales history with daily, weekly and monthly summaries
- Bangla and English, switchable instantly; dark, light and system themes
- Splash and About screens
- Optional app update notifications (Firebase), off by default
- Layouts for small phones, phones, tablets and foldables
- GitHub Actions builds a downloadable debug APK
