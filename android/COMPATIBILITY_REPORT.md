# Jhotpot Hisab Android compatibility report

Verified on 24 November 2026 with app version 1.0.1 (version code 2). The same debug APK passed 25 on-device tests on each of nine Google ARM64 emulator images, including Android 12L. All 71 JVM tests passed. Debug and optimized release builds succeeded. Android Lint reported 0 errors and 81 warnings, mainly dependency versions and unused resources.

## Emulator results

Each row includes two tests through the app’s launcher activity and 23 instrumentation tests covering screens, storage and PDF output. The last column gives the median of three force-stopped launches measured with `am start -W`. It measures time to the displayed activity in the emulator. Host load varied across runs. Physical-device frame rates and time to first calculator input require separate measurements.

| Android | API | Emulator build | Tests passed | Median cold launch (ms) |
| --- | ---: | --- | ---: | ---: |
| 10 | 29 | `QSR1.211112.011` | 25/25 | 1907 |
| 11 | 30 | `RSR1.240422.006` | 25/25 | 1757 |
| 12 | 31 | `SE1A.220826.006.A1` | 25/25 | 697 |
| 12L | 32 | `SE1B.220616.006` | 25/25 | 652 |
| 13 | 33 | `TE1A.220922.034` | 25/25 | 908 |
| 14 | 34 | `UE1A.230829.036.A1` | 25/25 | 407 |
| 15 | 35 | `AE3A.240806.019` | 25/25 | 466 |
| 16 | 36 | `BE2A.250530.027` | 25/25 | 432 |
| 17 | 37 | `CE2A.260420.051.A3` | 25/25 | 3883 |

## Checks exercised

- **Language and layout.** A fresh activity displayed the saved Bangla or English title on the splash and calculator header. The header displays the full app name. Both resource sets contain the same 196 translatable strings. Layout tests covered 320dp and 393dp phones, 640 × 360dp landscape with large fonts, an 840dp tablet layout and a simulated vertical hinge. The shorter landscape keypad leaves room for the inputs. Rotation, backgrounding and resume were exercised through the launcher activity.
- **Checkout and history.** Tests entered a product name through the text input, restored edited items, saved a zero-payment sale with the customer’s name, and checked daily, weekly and monthly history. The app supports BDT, EUR, USD and CNY. Product icons match Bangla, English and common transliterated names offline. Unrecognized items display their first character.
- **Stored bills and drafts.** Room migration tests reopened a version 1 database as version 5 and checked the existing bill, item and draft data. A separate test reopened a 501-item draft with its product names. A 10,000-bill database test checked report totals and deletion.
- **PDFs and sharing.** Android’s PDF renderer opened a multipage Bangla receipt through the app’s sharing URI on every tested OS. The test checked the attachment name, MIME type, read grant and visible content on each page.
- **Release workflow.** On Android 10 and 17, a locally QA-signed copy of the optimized release build switched from Bangla to English, reopened in English, recorded a named credit sale, opened the Android share chooser, marked the bill paid, and saved a history PDF through Android’s document picker. The PDFs retrieved from both emulators showed the entered customer name, ৳5 paid and ৳0 change. The app also reopened after rotation and backgrounding.

## Build and coverage

- Install the [debug APK](app/build/outputs/apk/debug/app-debug.apk). SHA-256 `f5fd2191cd6c549890ae882e3dcb9ab252b87f6fd914e0065295e8b6a5d6bd17`.
- The [optimized release APK](app/build/outputs/apk/release/app-release-unsigned.apk) requires the app owner’s signing key for distribution.
- The Android build uses minimum SDK 26 and target SDK 35. Runtime verification for this report begins at Android 10 (API 29).
- Physical phones, manufacturer-specific Android builds, delivery to third-party sharing apps and live Firebase push delivery were outside the emulator runs.
