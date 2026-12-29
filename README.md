# Day to Day — Expense Tracker

A small, offline-first daily expense tracker for Android.

**Status:** original code written from scratch. No code, assets or resource files
were taken from any third-party app.

## Stack

| Layer | Choice |
|---|---|
| Language | Kotlin 2.2 |
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose |
| Storage | Room 2.7 (SQLite), schema v2 |
| Build | Gradle 8.14.3 + AGP 8.12 |
| Min / Target SDK | 26 / 36 |

## Features

### Core
- Add, edit and delete expenses with amount, category, note and date
- Month-by-month browsing with previous / next navigation
- Per-day grouping (Today / Yesterday / date) with daily subtotals
- Eight default categories plus custom categories with emoji and colour
- Currency symbol selector (৳ $ € ₹ £)
- Light and dark theme, automatic cloud backup of the database

### Budget
- Set a monthly spending limit
- Progress bar on the home screen
- Turns red and shows "Over budget by ৳X" when exceeded

### Charts
- Donut chart of spending by category on the statistics screen
- Daily trend bar chart
- Per-category share list with percentages

### Recurring expenses
- Templates for rent, bills and subscriptions
- Runs automatically on the chosen day of each month (1–28)
- Enable / disable per template; entries are created once per due date

### Search and filter
- Free-text search over notes
- Date range with presets (this month, last 30 days, this year, all time)
- Filter by category, with a running result count and total

### Backup and restore
- Whole-database backup to a ZIP through the system file picker
  (local folder, SD card, USB or **Google Drive**)
- Restore from a previously saved backup; the app restarts afterwards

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
│   ├── entry/              Add / edit expense
│   ├── stats/              Statistics and charts
│   ├── search/             Search and filters
│   ├── recurring/          Recurring expense templates
│   ├── settings/           Budget, currency, categories, data
│   └── theme/              Material 3 colour schemes
└── util/                   Money formatting, CSV export, backup manager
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

**Backup** — the database and its WAL/SHM files are checkpointed into a ZIP.
Restore writes them back, closes the database and restarts the process. Because
the Storage Access Framework is used, no storage permission is needed and the
Google Drive provider is available straight from the picker. Fully automatic
Drive sync would need a Google Cloud project, OAuth client and Drive API scope —
not included here.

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
| CSV export | `cache/exports/daytoday-YYYYMMDD-HHmmss.csv` | `Date,Category,Amount,Note` for every expense |
| Backup zip | user-picked location via Storage Access Framework | `daytoday.db`, `-wal`, `-shm` + `manifest.txt` (`app=daytoday`, `format=1`) |

- Amounts are stored in minor units (poisha) as integers.
- Dates are epoch days (`LocalDate.toEpochDay()`).
- On a debug build, data can be pulled with `adb exec-out run-as com.robin.daytoday cat databases/daytoday.db`.
- `Settings -> Backup / Restore` writes and reads the zip above; restore asks for an app restart.
## Database migrations

| Version | Change |
|---|---|
| 1 | `expenses`, `categories` |
| 2 | `recurring` table (`MIGRATION_1_2` in `AppDatabase.kt`) |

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
