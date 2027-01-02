# Day to Day — Expense & Income Tracker

A small, offline-first daily expense and income tracker for Android — in
Bengali (default) or English.

**Status:** original code written from scratch. No code, assets or resource files
were taken from any third-party app. Current release: **v2.2.0**.

## Stack

| Layer | Choice |
|---|---|
| Language | Kotlin 2.2 |
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose |
| Storage | Room 2.7 (SQLite), schema v7 |
| Build | Gradle 8.14.3 + AGP 8.12 |
| Min / Target SDK | 26 / 36 |

## Features

### Core
- Add, edit and delete **expenses and income** with amount, category, purpose, details and date
- **Receipt photos**: attach one photo per entry from the system picker; images are EXIF-rotated, resized (max edge 1600 px) and compressed to JPEG in the app's private `files/receipts/` folder; tap to preview, replace or remove; attached entries show a camera icon on Home; orphans are cleaned up on start and receipts travel inside backups
- Month-by-month browsing with previous / next navigation
- Month balance (income − expenses), income/expense totals and per-day grouping
- Eight default categories plus custom categories with emoji and colour
- Currency symbol selector (৳ $ € ₹ £)
- **Theme selector** — System (default), Light or Dark — saved and applied instantly
- **Home 2.0 quick dashboard** — four tiles for Accounts total balance, Savings, Receivable and Payable that route to Accounts, Goals and Debts
- Quick-add shortcuts and home-screen widget for one-tap income / expense entry

### Language (বাংলা / English)
- Bengali UI and Bengali numerals (০–৯) by default, with localized month,
  weekday, date and currency formatting
- Switch between বাংলা and English any time from **Settings → Language**;
  the choice is saved in app preferences and applied instantly
- Material date pickers follow the in-app language too

### Import from "Day to Day Expenses"
- Import transactions exported from the Play Store app **Day To Day Expenses**
  (`com.seshadri.padmaja.expense`) after converting its `.xls` export to CSV
- Categories are created automatically with emoji and colour
- Existing entries stay untouched; re-importing the same CSV is skipped
- Lossless fields: date, income/expense type, category, amount, purpose,
  description and account
- Converter script: [`tools/convert_day_to_day_xls.py`](tools/convert_day_to_day_xls.py)

### Budgets
- Overall monthly spending limit, with a progress bar on Home and in **Settings → Budgets**
- **Per-category monthly limits** with progress bars, over-limit warnings and a
  running count of categories over budget
- Over-budget cards turn red and show the exact excess amount
- Home shows the category budget summary card, sorted with over-budget
  categories first; tap it to open the full budget screen

### Accounts and transfers
- Multiple accounts (Cash, Bank, Mobile banking, Card, Other) with name, opening
  balance and colour
- Live balance per account = opening balance + income − expenses + transfers in
  − transfers out
- **Transfer money** between two accounts: not counted as income/expense, only
  moves the balance; transfers can be deleted permanently with confirmation
- The primary account and accounts used by entries, transfers or recurring
  templates cannot be deleted; the last remaining account is always kept
- Renaming an account updates all entries, recurring templates and transfers;
  deleting a category also removes its category budget
- Entry and recurring editors pick the account from chips built from the
  accounts table

### Reports
- **Stats → Report** shows a monthly (last 12 months) or yearly (all years)
  income / expense / net summary, expense-by-category totals and account balances
- **Export PDF** and **Export Excel** generate a document in the app cache and
  open the system share/save sheet (no extra library: PDF via `PdfDocument`,
  XLSX via a minimal OOXML ZIP writer)

### App lock
- Set a 4–6 digit PIN from **Settings → Security → App lock**; the PIN is stored
  only as a salted SHA-256 hash in private preferences
- The app locks on a fresh process start and after 30 seconds in the background
  by default; **Lock after background** in **Settings → Security** offers
  30 sec / 1 min / 5 min / Immediately and is applied to the lifecycle timer
- Fingerprint unlock is offered automatically when the device has a sensor and
  an enrolled fingerprint; PIN is always the fallback
- Change PIN or remove the lock from the same dialog (current PIN required)

### Charts and statistics
- Total spent, income and balance for the month
- Donut chart of spending by category on the statistics screen
- Daily trend bar chart
- Per-category share list with percentages
- **6-month or yearly income vs expense trend** bar chart: toggle between
  **6 months** and **This year** (January–December of the selected month's year)
  right on the trend card
- **Monthly spending calendar heatmap** — each day shaded by spend; tap any day
  to see its total (or "No spending")
- **Smart insights** — change vs previous month, savings rate of income, top
  category, no-spend days and projected month-end spend

### Savings goals and debts
- **Savings goals** with target amount, optional deadline, emoji and colour;
  progress bar, saved amount, remaining amount and completed state
- Goals with a future deadline show the **monthly saving needed** to finish on
  time (for example `Save ৳240.00 per month`)
- Add money to a goal or withdraw from it (withdrawals cannot exceed what was
  saved); saving and withdrawing do not count as income or expense
- **Debts & lending** ledger for money lent (receivable) or borrowed (payable)
  with person, amount, note and optional due date
- Record partial or full repayments; outstanding amounts and paid progress bars
  are derived from payment history; open and settled tabs; totals for money to
  receive and money to repay
- Delete goals or debts with confirmation; account balances are unaffected
- Planning cards on Home and rows in **Settings → Planning** open both screens

### EMI calculator
- Enter loan amount, annual interest rate and tenure in months to get the
  monthly EMI, total interest and total payable amount
- Reducing-balance (monthly compounding) calculation; a 0% or blank interest
  rate is treated as an interest-free equal split
- Full month-by-month repayment schedule showing principal, interest and
  remaining balance for each installment
- Open from **Settings → Planning → EMI calculator** or the **EMI** action in
  the top bar of the Debts screen; nothing is saved to the ledger

### Recurring transactions
- Templates for **both expenses and income** (rent, bills, subscriptions,
  salary, received rent) with category, account and note
- Runs automatically on the chosen day of each month (1–28); entries are
  created once per due date and are idempotent across app restarts
- Optional **reminder** per template: a local notification at 09:00 on the due
  day, scheduled with `AlarmManager.setAndAllowWhileIdle` (no exact-alarm
  permission); alarms are rescheduled on boot and after edits
- Enable / disable per template; disabling or deleting also cancels its alarm
  and dismisses any reminder notification

### SMS auto entry (optional, off by default)
- Turn on **Settings → Automation → SMS auto entry** to let completed bank and
  mobile-banking (bKash, Nagad, Rocket and similar) transaction alerts become
  ledger entries automatically
- Turning it on requests the `RECEIVE_SMS` runtime permission; declining leaves
  the feature off and no SMS is read
- Parses BDT amounts (`Tk`, `Taka`, `BDT`, `৳`, `/=`, English or Bengali
  digits) and detects debit vs credit; OTPs, payment requests, promotional
  messages and failed / declined / reversed transactions are ignored
- Bills and recharge alerts are filed under **Bills** (falling back to **Other**)
  and the entry keeps the SMS text (up to 300 characters) as its description
  with `SMS` as the purpose
- Duplicate delivery of the same SMS is skipped using a hash stored in
  `importBatch`; all parsing and storage happen on the phone and nothing is
  sent anywhere; entries land in the default account for today's date

### Category management
- **Entry screen category picker** — the add/edit income or expense form shows
  the selected category in a single compact row; tapping it opens a searchable
  bottom sheet instead of listing every category as chips at once
- **Settings → Categories** opens a dedicated category screen with a search
  box, category count and compact single-line rows, so a long category list no
  longer stretches the Settings page
- Tap any category in **Settings → Categories** to edit its name, emoji or colour
  (the eight defaults can be restyled but not deleted)
- Add custom categories with the **+** button on the Categories screen
- Delete a custom category: its entries (including trashed ones) and recurring
  templates move to **Other** (or the first remaining category)
- Merge a custom category into another one: all its entries and recurring
  templates are reassigned, then the source category is removed
- Names are validated (required, no duplicates ignoring case)

### Search and filter
- Free-text search over purposes, details, category names and accounts
- Date range with presets (this month, last 30 days, this year, all time) plus
  custom from/to date pickers
- Type filter: all / expense / income
- Amount range (minimum and maximum), accepting Bengali or English digits
- Account filter built from the accounts actually used in the ledger
- Category filter, with a running result count plus income/expense totals and
  a one-tap **Reset**

### Trash and undo
- Deleting an entry moves it to **Trash** instead of removing it immediately
- A snackbar with **Undo** appears after deleting; the entry is restored in one tap
- **Settings → Recently deleted** opens the Trash screen, showing how many days
  are left for each entry
- Restore, delete forever, or empty the whole Trash from there
- **Settings → Delete all transactions** also moves everything to Trash, so it
  can be recovered for a while
- Trashed entries stay for **7 days**, then are purged automatically on app
  start and when Trash is opened; they are excluded from Home, Stats, Search,
  budget, recurring totals and CSV export

### Backup and restore
- Whole-database backup to a ZIP through the system file picker
  (local folder, SD card, USB or **Google Drive**); ZIP contains the DB files,
  `receipts/*.jpg` and `manifest.txt` (`format=2`)
- Restore from a previously saved backup (database + receipt photos); the app
  restarts afterwards
- CSV export/share with `Date,Type,Category,Amount,Purpose,Description,Account`

### Auto backup
- Automatic rotating local backup in the app's private files directory
  (`files/auto_backups/daytoday-auto-YYYYMMDD-HHmmss.zip`)
- Runs on app start and when leaving the app if the newest copy is older than
  the chosen interval: **Daily** (default) or **Weekly**
- Keeps only the newest 7 copies; **Backup now** in **Settings → Auto backup**
  creates one immediately
- No network or external-storage permission is involved; turning the switch on
  writes the first copy right away

### Home-screen widget and shortcuts
- Resizable home-screen widget shows current-month balance, income and
  expenses, plus **+ ব্যয়** / **+ আয়** quick-add buttons
- Widget totals update whenever entries, currency or language change
- Static launcher shortcuts (long-press the app icon): **Add expense** and
  **Add income**; both jump straight to the entry screen with the right type
  pre-selected (quick-add is queued while the app lock is showing)

## Project layout

```
app/src/main/java/com/robin/daytoday/
├── DayToDayApp.kt          Application, AppContainer, AppSettings, widget sync
├── MainActivity.kt         Locale, app-lock lifecycle, quick-add intents
├── data/                   Room entities/DAOs (expenses, categories, recurring,
│                           accounts, transfers, category budgets, savings goals, debts), migrations, repository
├── widget/
│   └── DayToDayWidget.kt   Home-screen widget provider + RemoteViews updates
├── ui/
│   ├── AppRoot.kt          NavHost + bottom bar + lock overlay + app-level snackbar
│   ├── UiMessenger.kt      Shared snackbar/Undo events
│   ├── components/         Donut chart (Compose canvas)
│   ├── home/               Summary, budget cards, category budgets, list
│   ├── entry/              Add / edit expense or income (account chips, category picker)
│   ├── accounts/           Account balances, add/edit/delete, transfers
│   ├── budgets/            Monthly + per-category budgets and progress
│   ├── categories/         Searchable category manager (add/edit/merge/delete)
│   ├── goals/              Savings goals, add/withdraw contributions
│   ├── debts/              Lending/borrowing ledger and repayments
│   ├── emi/                EMI calculator and repayment schedule
│   ├── report/             Monthly/yearly reports, PDF/Excel export
│   ├── lock/               PIN / fingerprint lock screen
│   ├── stats/              Statistics and charts, Report shortcut
│   ├── search/             Search and advanced filters
│   ├── recurring/          Recurring income/expense templates + reminders
│   ├── trash/              Trash screen (restore / delete forever / empty)
│   ├── settings/           Budget, security, accounts, auto backup, data, categories shortcut
│   └── theme/              Material 3 colour schemes
├── util/                   Money, AppStrings (বাংলা/English), CSV, backup, ReceiptStore,
│                           AutoBackupManager, AppLock/PinStore, ReminderScheduler,
│                           ReportExporter, EmiCalculator, SmsTransactionParser, SmsReceiver
└── res/
    ├── layout/widget_daytoday.xml       Widget layout
    └── xml/                             Widget info, launcher shortcuts, FileProvider paths
app/src/test/java/...        JUnit tests for EmiCalculator and SmsTransactionParser
tools/
└── convert_day_to_day_xls.py   Play Store export (.xls) → DayToDay import CSV
```

## Design notes

**Money** — amounts are stored as `Long` minor units (poisha) rather than
`Double`, so repeated sums stay exact. Conversion to display strings only
happens in `util/Money.kt`.

**Charts** — the donut is drawn with `Canvas` in `ui/components/DonutChart.kt`.
A charting dependency was not worth adding for one visual; the file is ~80 lines
and follows the Material colour scheme. The donut, trend bars, daily bars,
progress bars and bottom navigation animate into place with Compose's animation
APIs; no third-party chart or animation library is used.

**Design system (v2.2.0)** — `ui/theme/Theme.kt` defines a full Material 3
`Typography` scale tuned for Bengali and English, rounded `Shapes`, refined
light/dark `ColorScheme` (a calm deep-green `primaryContainer` hero card in dark
mode, explicit `surfaceContainer*` tones) and semantic income / expense /
warning roles via `LocalSemanticColors`. Shared building blocks live in
`ui/components/Ui.kt`: `AppCard`, `ScreenTopBar`, `IconBadge`,
`CategoryAvatar`, `EmptyState`, `AnimatedProgressBar`, `SectionHeader` and
`AppStatus`. Screens use the 4/8/12/16/20/24 spacing rhythm and a single
top-bar style, and navigation uses fade + slide transitions.

**Recurring entries** — `ExpenseRepository.materializeRecurring()` is idempotent.
It advances `lastAddedEpochDay` after inserting, so app restarts never duplicate
an entry, and a missed month is caught up once (not back-filled repeatedly).
Templates carry `isIncome`, `account` and `reminderEnabled`; the generated
entry inherits the type and account. `ReminderScheduler` registers one
inexact doze-safe alarm per enabled template with `setAndAllowWhileIdle`, shows
a notification through `ReminderReceiver`, and reschedules the next month;
`BootReceiver` re-registers alarms after reboot.

**Accounts and transfers** — `expenses.account` remains the ledger's account
name; the new `accounts` table stores metadata and the opening balance, seeded
from the distinct account names already present during `MIGRATION_4_5`.
Balances are computed from the live ledger plus transfers (opening + income −
expenses + in − out). Renaming an account rewrites the name in `expenses`,
`transfers` and `recurring`. Transfers are hard-deleted after confirmation and
never affect income/expense reports. Category budgets live in
`category_budgets(categoryId, amountMinor)`; deleting a category or setting an
empty limit removes the row.

**App lock** — `PinStore` keeps a random salt and `SHA-256(salt + PIN)` in the
private `daytoday.lock` preferences; the PIN is never stored in plain text.
`LockManager` exposes a `StateFlow<Boolean>` that `AppRoot` observes to show
`LockScreen` instead of the navigation tree. A fresh process locks in
`MainActivity.onCreate`, and a background timer using the saved
`lock_timeout_ms` (default 30 s; `0` means immediately) plus an `onStart` check
re-locks. Fingerprint unlock uses the platform `FingerprintManager`
(no AndroidX biometric dependency); the PIN field is always available as the
fallback.

**Reminders and notifications** — the app declares `POST_NOTIFICATIONS` and
asks once on Android 13+; on Android 12 and below the notification channel works
without a runtime prompt. The notification channel is created in
`AppContainer.bootstrap()`.

**Report export** — `ReportBuilder` aggregates periods, categories and account
balances in Kotlin. `ReportExporter` writes a paginated PDF with
`android.graphics.pdf.PdfDocument` and a minimal single-sheet OOXML `.xlsx`
using `ZipOutputStream`; both are saved under `cache/exports/` and shared with
the existing `FileProvider` (`file_paths.xml` exposes `exports/`).

**Widget and shortcuts** — `DayToDayWidget` is an `AppWidgetProvider` using a
`RemoteViews` layout. `AppContainer` combines the live ledger, currency and
language into a `WidgetSnapshot` and pushes it to all widget instances; widget
quick-add buttons open `MainActivity` with `quick_add=expense|income`.
`MainActivity` is `singleTop`, handles both `onCreate` and `onNewIntent`, and
publishes requests through `QuickAddBus`, which `AppRoot` consumes after the
lock overlay is cleared. Static shortcuts are declared in
`res/xml/shortcuts.xml` and attached to the activity via `android.app.shortcuts`.

**Import** — `util/DayToDayCsvImport.kt` contains a dependency-free CSV parser
and validator. `ExpenseRepository.importDayToDayCsv()` creates missing categories
on demand, inserts the batch with one Room `@Insert`, and stores a SHA-256 based
batch id on every row. Re-importing the exact same file is skipped, while
existing manual entries are never modified. Rows imported from the Play Store
app keep their income/expense flag, purpose, details and account.

**Localization** — `util/AppStrings.kt` holds a small Bengali dictionary keyed
by the English literals used in the Compose code, plus locale-aware helpers for
numbers, currency, month/weekday names and dates. `LocalStrings` is a
`CompositionLocal` provided once in `AppRoot`, so changing the language
recomposes every screen. `MainActivity.attachBaseContext` applies the saved
locale (`bn-BD` by default, or `en`), which also localizes Material components
such as `DatePicker`. Bengali digits are produced by `Money.toBengaliDigits`,
and amount inputs accept both Bengali and English digits.

**Trash** — `Expense.deletedAt` (epoch millis, `NULL` for active rows) marks a
soft-deleted entry. Every active query filters `deletedAt IS NULL`; the
duplicate-import check deliberately counts all rows, including trashed ones, so
a deleted import cannot be re-imported. `purgeExpiredTrash()` removes entries
older than 7 days on app start and when Trash opens.

**Receipts** — `ReceiptStore` reads the picked image URI, applies the EXIF
orientation, downsamples anything larger than 1600 px on its longest edge and
writes a JPEG (quality 82) with a random file name. `expenses.receiptPath`
stores only that file name (empty when none), so backups and restores are
portable. Replacing or clearing a photo and purging trashed entries remove the
old file; on app start `cleanupOrphans` deletes any file in `files/receipts/`
not referenced by a row. `BackupManager` writes receipt files under `receipts/`
in the ZIP and clears the receipts directory before extracting a restore.

**Theme** — `AppSettings.themeMode` stores `system`, `light` or `dark`; it is
read as a `StateFlow` in `MainActivity` and mapped to `DayToDayTheme(darkTheme)`.

**EMI calculator** — `util/EmiCalculator.kt` is a pure Kotlin utility (no
Android or database dependencies). It uses the standard reducing-balance formula
`P × r × (1 + r)^n / ((1 + r)^n − 1)` with monthly rate `r`, keeps every amount
in minor units, rounds each installment to the nearest poisha and lets the final
installment absorb the rounding difference so the closing balance is exactly
zero. Inputs outside principal > 0, tenure 1–600 months and rate 0–100% are
rejected. Unit tests live in `app/src/test/java/.../EmiCalculatorTest.kt`.

**SMS auto entry** — `util/SmsTransactionParser.kt` is also pure Kotlin: it
normalizes Bengali digits, extracts the first plausible BDT amount, skips
OTPs / requests / failed or reversed messages, and determines income vs expense
from `credited`/`debited` or the earliest credit/debit keyword. `SmsReceiver`
is an exported `SMS_RECEIVED` receiver that does nothing unless
`sms_auto_entry_enabled` is true and the `RECEIVE_SMS` permission is granted;
it concatenates multipart messages and calls
`ExpenseRepository.addSmsTransaction()` through `goAsync()` on the app's
application scope. A SHA-256 based `sms:<hash>` batch id stored in
`expenses.importBatch` prevents duplicate entries. Unit tests live in
`app/src/test/java/.../SmsTransactionParserTest.kt`.

**Backup** — the database and its WAL/SHM files are checkpointed into a ZIP,
together with any receipt photos under `receipts/`. Restore closes the database, deletes existing database sidecars (`-wal`,
`-shm`) and old receipts before extracting the backup, then restarts the process. Because the
Storage Access Framework is used, no storage permission is needed and the
Google Drive provider is available straight from the picker. Fully automatic
Drive sync would need a Google Cloud project, OAuth client and Drive API scope —
not included here. `AutoBackupManager` uses the same `BackupManager` ZIP writer
to write rotating copies in `files/auto_backups/` (newest 7 kept), throttled by
`auto_backup_interval_hours` (24 or 168) and triggered on app start and when the
activity goes to background.

## Importing from "Day to Day Expenses"

1. In the Play Store app open **Backup and export → Save as Excel** and save
   `day-to-day-expenses-excel.xls`.
2. On a computer install the converter dependency and convert the workbook:
   ```powershell
   pip install xlrd
   python tools\convert_day_to_day_xls.py day-to-day-expenses-excel.xls daytoday-expenses-import.csv
   ```
3. Copy the CSV to the phone:
   ```powershell
   adb push daytoday-expenses-import.csv /sdcard/Download/
   ```
4. In DayToDay open **Settings → Import Day to Day Expenses CSV** and pick the
   file. A snackbar reports how many entries and categories were imported.
5. Optionally open **Settings → Export transactions as CSV** or **Backup
   database** for a portable copy.

The converted CSV and the original `.xls` contain personal financial data. Keep
them out of version control (`.gitignore` excludes the common export names) and
never commit them to GitHub.

## Build

```powershell
.\gradlew.bat assembleDebug
```

Run the unit tests (EMI formula and SMS parser):

```powershell
.\gradlew.bat testDebugUnitTest
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

Install on a connected device:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Release build (unsigned — add your own keystore before publishing):

```powershell
.\gradlew.bat assembleRelease
```

## Data stored on device

All data stays locally on the phone (no network permission, no account):

| Store | Location | Contents |
|---|---|---|
| Room DB | `/data/data/com.robin.daytoday/databases/daytoday.db` | `expenses` (incl. soft-deleted via `deletedAt` and `receiptPath`), `categories`, `recurring`, `accounts`, `transfers`, `category_budgets`, `savings_goals`, `goal_contributions`, `debts`, `debt_payments` |
| Receipt photos | `files/receipts/receipt-*.jpg` | compressed JPEG copies referenced by `expenses.receiptPath` |
| Settings | `shared_prefs/daytoday.settings.xml` | `currency_symbol` (default `৳`), `monthly_budget` (minor units), `language` (`bn` default / `en`), `auto_backup_enabled` (default `true`), `auto_backup_interval_hours` (24 / 168), `biometric_enabled` (default `true`), `theme_mode` (`system` default / `light` / `dark`), `lock_timeout_ms` (default `30000`), `sms_auto_entry_enabled` (default `false`), `notification_permission_asked` |
| App lock | `shared_prefs/daytoday.lock.xml` | `pin_salt` + `pin_hash` (SHA-256 of salt + PIN); no plain PIN stored |
| Auto backups | `files/auto_backups/daytoday-auto-YYYYMMDD-HHmmss.zip` | ZIP copies of the database and receipts, newest 7 kept |
| CSV export | `cache/exports/daytoday-YYYYMMDD-HHmmss.csv` | `Date,Type,Category,Amount,Purpose,Description,Account` for every active transaction (trashed entries excluded) |
| Report export | `cache/exports/daytoday-report-YYYYMMDD-HHmmss.pdf` / `.xlsx` | Monthly or yearly report, shared through the system sheet |
| Import CSV | any file chosen through the system picker | same columns, UTF-8 (BOM optional); parsed by `DayToDayCsvImport` |
| Backup zip | user-picked location via Storage Access Framework | `daytoday.db`, `-wal`, `-shm`, `receipts/*.jpg` + `manifest.txt` (`app=daytoday`, `format=2`) |

- Amounts are stored in minor units (poisha) as integers; `isIncome` marks credits.
- Dates are epoch days (`LocalDate.toEpochDay()`).
- Soft deletes use `deletedAt` (epoch milliseconds, `NULL` when active); rows
  older than 7 days in Trash are purged automatically.
- Account balances are derived (opening balance + ledger + transfers), not
  stored as a running total; `accounts.openingBalanceMinor` is in minor units.
- Recurring rows add `isIncome`, `account` and `reminderEnabled`.
- Permissions: `POST_NOTIFICATIONS` (recurring reminders), `RECEIVE_SMS`
  (optional SMS auto entry, requested only when the user turns the switch on),
  `RECEIVE_BOOT_COMPLETED` (reschedule alarms), `USE_BIOMETRIC` /
  `USE_FINGERPRINT` (fingerprint unlock). There is still **no `INTERNET`
  permission** and no analytics or network code.
- On a debug build, data can be pulled with `adb exec-out run-as com.robin.daytoday cat databases/daytoday.db`
  (force-stopping the app does not always checkpoint the WAL; pull `daytoday.db`,
  `daytoday.db-wal` and `daytoday.db-shm` together or use the in-app backup).
- `Settings -> Backup / Restore` writes and reads the zip above; restore asks for an app restart.

## Database migrations

| Version | Change |
|---|---|
| 1 | `expenses`, `categories` |
| 2 | `recurring` table (`MIGRATION_1_2` in `AppDatabase.kt`) |
| 3 | `expenses.isIncome`, `description`, `account`, `importBatch` (`MIGRATION_2_3` in `AppDatabase.kt`) |
| 4 | `expenses.deletedAt` for Trash / soft delete (`MIGRATION_3_4` in `AppDatabase.kt`) |
| 5 | `recurring.isIncome`, `account`, `reminderEnabled`; new `accounts` (unique name index, seeded with Primary Account + existing ledger account names), `transfers`, `category_budgets` tables (`MIGRATION_4_5` in `AppDatabase.kt`) |
| 6 | `savings_goals`, `goal_contributions`, `debts`, `debt_payments` tables for savings goals and lending/borrowing (`MIGRATION_5_6` in `AppDatabase.kt`) |
| 7 | `expenses.receiptPath` for optional receipt photo file names (`MIGRATION_6_7` in `AppDatabase.kt`) |

## Publishing checklist

1. Change `applicationId` in `app/build.gradle.kts` if `com.robin.daytoday` is
   not your own domain.
2. Create a keystore and configure `signingConfigs`.
3. Bump `versionCode` / `versionName` for each release.
4. Add a privacy policy — Play Console requires one if you collect any data.
   This app stores everything locally and collects nothing.
5. Provide store screenshots and a short description.

## Licence

Your project. Add the licence of your choice (MIT or Apache-2.0 are common for
apps you intend to open source).
