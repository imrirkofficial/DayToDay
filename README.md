# Day to Day — Expense & Income Tracker

A small, offline-first daily expense and income tracker for Android.

**Status:** original code written from scratch. No code, assets or resource files
were taken from any third-party app.

## Stack

| Layer | Choice |
|---|---|
| Language | Kotlin 2.2 |
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose |
| Storage | Room 2.7 (SQLite), schema v3 |
| Build | Gradle 8.14.3 + AGP 8.12 |
| Min / Target SDK | 26 / 36 |

## Features

### Core
- Add, edit and delete **expenses and income** with amount, category, purpose, details and date
- Month-by-month browsing with previous / next navigation
- Month balance (income − expenses), income/expense totals and per-day grouping
- Eight default categories plus custom categories with emoji and colour
- Currency symbol selector (৳ $ € ₹ £)
- Light and dark theme

### Import from "Day to Day Expenses"
- Import transactions exported from the Play Store app **Day To Day Expenses**
  (`com.seshadri.padmaja.expense`) after converting its `.xls` export to CSV
- Categories are created automatically with emoji and colour
- Existing entries stay untouched; re-importing the same CSV is skipped
- Lossless fields: date, income/expense type, category, amount, purpose,
  description and account
- Converter script: [`tools/convert_day_to_day_xls.py`](tools/convert_day_to_day_xls.py)

### Budget
- Set a monthly spending limit
- Progress bar on the home screen
- Turns red and shows "Over budget by ৳X" when exceeded

### Charts and statistics
- Total spent, income and balance for the month
- Donut chart of spending by category on the statistics screen
- Daily trend bar chart
- Per-category share list with percentages

### Recurring expenses
- Templates for rent, bills and subscriptions
- Runs automatically on the chosen day of each month (1–28)
- Enable / disable per template; entries are created once per due date

### Search and filter
- Free-text search over purposes and details
- Date range with presets (this month, last 30 days, this year, all time)
- Filter by category, with a running result count plus income/expense totals

### Backup and restore
- Whole-database backup to a ZIP through the system file picker
  (local folder, SD card, USB or **Google Drive**)
- Restore from a previously saved backup; the app restarts afterwards
- CSV export/share with `Date,Type,Category,Amount,Purpose,Description,Account`

## Project layout

```
app/src/main/java/com/robin/daytoday/
├── DayToDayApp.kt          Application, AppContainer, AppSettings
├── MainActivity.kt
├── data/                   Room entities, DAOs, migrations, repository
├── ui/
│   ├── AppRoot.kt          NavHost + bottom bar
│   ├── components/         Donut chart (Compose canvas)
│   ├── home/               Summary, budget card, category bars, list
│   ├── entry/              Add / edit expense or income
│   ├── stats/              Statistics and charts
│   ├── search/             Search and filters
│   ├── recurring/          Recurring expense templates
│   ├── settings/           Budget, currency, import/export, backup, categories
│   └── theme/              Material 3 colour schemes
├── util/                   Money formatting, CSV import/export, backup manager
tools/
└── convert_day_to_day_xls.py   Play Store export (.xls) → DayToDay import CSV
```

## Design notes

**Money** — amounts are stored as `Long` minor units (poisha) rather than
`Double`, so repeated sums stay exact. Conversion to display strings only
happens in `util/Money.kt`.

**Charts** — the donut is drawn with `Canvas` in `ui/components/DonutChart.kt`.
A charting dependency was not worth adding for one visual; the file is ~80 lines
and follows the Material colour scheme.

**Recurring entries** — `ExpenseRepository.materializeRecurring()` is idempotent.
It advances `lastAddedEpochDay` after inserting, so app restarts never duplicate
an entry, and a missed month is caught up once (not back-filled repeatedly).

**Import** — `util/DayToDayCsvImport.kt` contains a dependency-free CSV parser
and validator. `ExpenseRepository.importDayToDayCsv()` creates missing categories
on demand, inserts the batch with one Room `@Insert`, and stores a SHA-256 based
batch id on every row. Re-importing the exact same file is skipped, while
existing manual entries are never modified. Rows imported from the Play Store
app keep their income/expense flag, purpose, details and account.

**Backup** — the database and its WAL/SHM files are checkpointed into a ZIP.
Restore writes them back, closes the database and restarts the process. Because
the Storage Access Framework is used, no storage permission is needed and the
Google Drive provider is available straight from the picker. Fully automatic
Drive sync would need a Google Cloud project, OAuth client and Drive API scope —
not included here.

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
| Room DB | `/data/data/com.robin.daytoday/databases/daytoday.db` | `expenses`, `categories`, `recurring` tables |
| Settings | `shared_prefs/daytoday.settings.xml` | `currency_symbol` (default `৳`), `monthly_budget` (minor units) |
| CSV export | `cache/exports/daytoday-YYYYMMDD-HHmmss.csv` | `Date,Type,Category,Amount,Purpose,Description,Account` for every transaction |
| Import CSV | any file chosen through the system picker | same columns, UTF-8 (BOM optional); parsed by `DayToDayCsvImport` |
| Backup zip | user-picked location via Storage Access Framework | `daytoday.db`, `-wal`, `-shm` + `manifest.txt` (`app=daytoday`, `format=1`) |

- Amounts are stored in minor units (poisha) as integers; `isIncome` marks credits.
- Dates are epoch days (`LocalDate.toEpochDay()`).
- On a debug build, data can be pulled with `adb exec-out run-as com.robin.daytoday cat databases/daytoday.db`.
- `Settings -> Backup / Restore` writes and reads the zip above; restore asks for an app restart.

## Database migrations

| Version | Change |
|---|---|
| 1 | `expenses`, `categories` |
| 2 | `recurring` table (`MIGRATION_1_2` in `AppDatabase.kt`) |
| 3 | `expenses.isIncome`, `description`, `account`, `importBatch` (`MIGRATION_2_3` in `AppDatabase.kt`) |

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
