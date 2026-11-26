# Jhotpot Hisab (ঝটপট হিসাব)

Offline Android calculator and billing app for small shops in Bangladesh. Built with Kotlin, Jetpack Compose, Room and DataStore.

- App source: [`android/`](android/) (full feature list in [android/README.md](android/README.md))
- What changed in each version: [CHANGELOG.md](CHANGELOG.md)
- APK downloads: **Releases**

## Versions

| | Version | Tag | Main changes |
|---|---|---|---|
| v3 | 1.0.3 | `v1.0.3` | Credit sales and customer ledger, PDF reports and bills, share summary, shop details, currency choice |
| v2 | 1.0.1 | `v1.0.1` | Settings and keypad fixes, regression tests, emulator tests in CI |
| v1 | 1.0.0 | `v1.0.0` | First release: calculator, payment, offline history, sales summaries, Bangla/English, themes |

Each tag points to the exact source of that version.

## Build

```
cd android
gradle assembleDebug
```

Needs Gradle 8.10.2 and JDK 17 or newer. The APK is written to `android/app/build/outputs/apk/debug/`.
