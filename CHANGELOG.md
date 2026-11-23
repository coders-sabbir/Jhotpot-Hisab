# Changelog

What changed in each version of Jhotpot Hisab. The APK for each version is attached to its GitHub Release.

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
