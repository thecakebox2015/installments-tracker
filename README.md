# أقساطي — Installments tracker

Offline Android app for tracking installment plans (تقسيط). Everything stays on the phone: no
account, no server, and the app has no network permission at all.

- Arabic, right to left throughout. Amounts in Latin digits (checked against contracts and
  receipts), dates and counts in Arabic-Indic digits. Accent green `#0E6C5C`, currency ج.م.
- Home shows what the current month costs, then a card per plan.
- Add a plan: name, total, monthly amount, months (computed from total ÷ monthly, editable),
  first installment date, plus a live strip with the monthly amount, the month count and the
  last installment date.
- Plan detail: what is left, how many of how many are paid, the next payment with its date, a
  one-tap mark-as-paid, and a second path for a payment that was late or for a different amount.
- Recording a different amount opens a sheet with the amount actually paid, the payment date,
  how late it is, and a preview of what will remain before committing. Anything paid above the
  installment is recorded as a separate expense line: it never reduces the plan balance and
  never changes the installment count.
- Reminders: one before each installment (1, 3 or 7 days, configurable) and one on the day, as
  local notifications at a configurable time of day.

## Build

Requires JDK 17 and the Android SDK with platform 34 and build-tools 34.0.0.

```
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`, signed with the debug key so it
installs directly on a phone.

Package: `com.abdulhamid.installments` · minSdk 24 · targetSdk 34 · Kotlin · Gradle 8.7 · AGP 8.5.2

Fonts: Cairo (SIL Open Font License), instanced to four weights.
