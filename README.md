# Jhotpot Hisab (ঝটপট হিসাব)

ছোট দোকানের জন্য অফলাইন অ্যান্ড্রয়েড অ্যাপ। কেজি, গ্রাম, লিটার বা পিস ধরে বিল করুন, নগদ টাকা নিলে কত ফেরত দেবেন দেখুন, আর বাকিতে বিক্রি করলে ক্রেতার খাতায় পাওনা রাখুন।

Jhotpot Hisab helps shopkeepers in Bangladesh record sales in Bangla or English. Bills, unfinished sales and customer balances are saved on the device, so you can keep serving customers without an internet connection.

**[Download the latest APK](https://github.com/coders-sabbir/Jhotpot-Hisab/releases/latest/download/JhotpotHisab.apk)** · [All releases](https://github.com/coders-sabbir/Jhotpot-Hisab/releases) · [Changelog](CHANGELOG.md)

Requires Android 8.0 or later. To download from this private repository, sign in to GitHub with an account that has access.

## At the counter

- **Weigh or count an item.** Enter its quantity and rate. For a 250 g sale, enter the weight in grams and the price per kilogram. Use litres for liquids and whole pieces for counted items.
- **Take a payment.** Enter the amount received to see the change. If a customer pays part of the bill or takes the whole purchase on credit, save the balance under their name.
- **Settle a customer’s dues.** Open the customer ledger (বাকির খাতা) to check the outstanding balance or record a later payment. The app applies it to that customer’s oldest unpaid bills first.
- **Give the customer a copy.** Export a PDF bill or share a short text summary. Add your shop name and phone number in Settings to include them on the bill.
- **Review sales.** Browse saved bills, correct a payment or export a daily, weekly or monthly sales report as a PDF.

Switch between বাংলা and English in Settings. Billing and sales history work offline. Optional app-update notifications use Firebase Cloud Messaging.

## Build and test

The Android app uses Kotlin, Jetpack Compose, Room for bills and customer balances, and DataStore for preferences. Use JDK 17, Gradle 8.10.2 and Android SDK Platform 35. From the repository root, run the same unit-test and debug-build tasks used in CI.

```sh
cd android
gradle testDebugUnitTest assembleDebug
```

Gradle writes the APK to `android/app/build/outputs/apk/debug/app-debug.apk`. See the [Android project guide](android/README.md) for implementation details and the [build workflow](.github/workflows/build-apk.yml) for the emulator test setup.

## License

Copyright © 2026 Cavelen Software Ltd. All rights reserved. You may view the source and install the published APK on your own devices. Other uses, including modification and redistribution, require written permission as described in the [license](LICENSE).
