# My Expense Tracker (Native Android — Kotlin + Jetpack Compose)

A completely offline, privacy-first personal expense tracker migrated from React Native / Expo to native Android using **Kotlin**, **Jetpack Compose**, **Room**, **DataStore**, **Hilt**, and **Material Design 3**.

- **App Name:** My Expense Tracker
- **Application ID:** `com.nafiz.myexpensetracker` (`namespace`: `com.nafiz.expensetracker`)
- **Version:** `1.0.0` (`versionCode = 1`)
- **SDK Support:** `minSdk = 26` (Android 8.0+) | `targetSdk = 35` | `compileSdk = 35`

---

## Key Features

- **Dashboard:** Monthly income, expense, and balance overview with quick insights (`DashboardUseCases`).
- **Transactions:** Full CRUD for income and expense entries (`TransactionsScreen`, `AddEditTransactionScreen`, `TransactionDetailScreen`), including payment method, shopping quantity/store fields, and smart suggestions (`SuggestionEngine`).
- **Monthly Budgets:** Per-category monthly spending limits with progress tracking (`BudgetsScreen`).
- **Categories:** Custom and seeded default categories with icons, color hexes, and archive support (`CategoriesScreen`).
- **Reports & Analytics:** Spending breakdowns and report summaries (`ReportsScreen`, `ReportUseCases`).
- **Personalization & Settings:** Theme, date format, budget threshold preferences, and Android Photo Picker (`PickVisualMedia`) for Profile Photo and Background Wallpaper (`SettingsScreen`).
- **Offline Backup & Restore:** Export and restore full app state via portable JSON (`BackupPayload` v1).

---

## Tech Stack & Dependencies

| Component | Technology / Version |
|---|---|
| **Language** | Kotlin `2.1.0` (JVM Target `17`) |
| **Build System** | Android Gradle Plugin `8.7.3`, KSP `2.1.0-1.0.29` |
| **UI** | Jetpack Compose (BOM `2024.12.01`), Material 3, Navigation Compose `2.8.5` |
| **DI** | Hilt `2.53.1` |
| **Database** | Room `2.6.1` (SQLite with exported schemas in `app/schemas`) |
| **Preferences** | Jetpack DataStore Preferences `1.1.1` |
| **Async & Serialization** | Kotlinx Coroutines `1.9.0`, Kotlinx Serialization JSON `1.7.3` |
| **Media & Background** | Coil Compose `2.7.0`, WorkManager `2.10.0` |
| **Testing** | JUnit `4.13.2`, Coroutines Test `1.9.0`, Room Testing `2.6.1`, Espresso `3.6.1` |

---

## Architecture Overview

- **Pattern:** MVVM + Clean Architecture (`core`, `data`, `domain`, `di`, `feature`)
- **UI:** Jetpack Compose + Material 3 with Telegram + OnePlus OxygenOS inspired color tokens (`#229ED9` primary, `#F4F7FA` light background, `#17212B` dark background, section-specific accents)
- **Database:** Room SQLite (`my_expense_tracker.db`) with integer monetary arithmetic (`amount_paisa`: `Long`, `1 BDT = 100 poisha`)
- **Preferences & Personalization:** Jetpack DataStore (`user_preferences`) + Android Photo Picker (`PickVisualMedia`) for Profile Photo and Background Wallpaper
- **Offline Privacy:** Zero network permissions (`INTERNET` is not declared in `AndroidManifest.xml`)

### Project Structure

```text
app/src/main/java/com/nafiz/expensetracker/
├── core/
│   ├── common/          # Constants, CurrencyUtils, DateUtils
│   ├── database/        # AppDatabase, Daos, Entities, DatabaseSeeder
│   ├── datastore/       # UserPreferencesDataStore
│   ├── designsystem/    # Color, Theme, Components, CategoryIcons
│   └── navigation/      # AppNavGraph, Routes
├── data/
│   └── repository/      # BackupRepositoryImpl, BudgetRepositoryImpl, CategoryRepositoryImpl, TransactionRepositoryImpl
├── di/                  # AppModule (Hilt bindings)
├── domain/
│   ├── model/           # Domain models
│   ├── repository/      # Repository interfaces
│   └── usecase/         # DashboardUseCases, ReportUseCases, SuggestionEngine
└── feature/
    ├── budget/          # BudgetsScreen, BudgetsViewModel
    ├── categories/      # CategoriesScreen, CategoriesViewModel
    ├── dashboard/       # DashboardScreen, DashboardViewModel
    ├── reports/         # ReportsScreen, ReportsViewModel
    ├── settings/        # SettingsScreen, SettingsViewModel
    └── transactions/    # TransactionsScreen, AddEditTransactionScreen, TransactionDetailScreen & ViewModels
```

---

## Database Schema

1. **`categories`**
   - `id` (PK), `name`, `type` (`income` | `expense`), `icon`, `color_hex`, `is_default`, `is_archived`, `created_at`
   - Indexed on `(type, is_archived)`
2. **`transactions`**
   - `id` (PK), `type`, `amount_paisa` (INTEGER), `category_id` (FK -> `categories.id` `ON DELETE RESTRICT`), `title`, `note`, `payment_method`, `transaction_date` (`YYYY-MM-DD`), `shopping_quantity`, `shopping_store`, `created_at`, `updated_at`
   - Indexed on `transaction_date`, `type`, `category_id`, `(type, transaction_date)`
3. **`monthly_budgets`**
   - `id` (PK), `category_id` (FK -> `categories.id` `ON DELETE RESTRICT`), `month` (`YYYY-MM`), `limit_paisa` (INTEGER)
   - Unique index on `(category_id, month)`

---

## Data Migration & Backup / Restore

The app uses the exact same `BackupPayload` v1 JSON schema as the React Native application (`backupVersion = 1`, `currency = "BDT"`):

1. In the **React Native app**: Open **Settings -> Export Backup JSON** and save the `.json` file on your device.
2. In this **Native Android app**: Open **Settings -> Restore JSON**, select the exported `.json` file, and choose **Replace All** (for clean migration) or **Merge** (to combine without overwriting existing IDs).
3. All categories, transactions, monthly budgets, and portable preferences (theme, date format, budget threshold) are validated and restored inside a single Room transaction.

---

## Getting Started & Building

### Prerequisites

- **Android Studio** (with bundled JBR / JDK 17+)
- **Android SDK** (`compileSdk 35` / `targetSdk 35`)
- `local.properties` configured with your SDK path (e.g., `sdk.dir=D\:\\SDK`)

### Gradle Commands

```powershell
# Run unit tests
.\gradlew testDebugUnitTest

# Build Debug APK
.\gradlew assembleDebug

# Build Release APK (R8 + resource shrinking enabled)
.\gradlew assembleRelease

# Build Play Store / App Bundle (AAB)
.\gradlew bundleRelease
```

### Unit Tests

Unit tests are located in `app/src/test/java/com/nafiz/expensetracker/`:
- `CurrencyUtilsTest.kt`
- `DateUtilsTest.kt`
- `DashboardAndReportUseCasesTest.kt`
- `SuggestionEngineTest.kt`

### Installing on Device (e.g., OnePlus Nord 5)

1. Enable **Developer Options -> USB Debugging** on your Android device.
2. Connect via USB and install using `adb`:
   ```powershell
   # Debug build
   adb install -r app\build\outputs\apk\debug\app-debug.apk

   # Or Release build
   adb install -r app\build\outputs\apk\release\app-release.apk
   ```
   *(Or copy the APK to your phone and open it via your file manager.)*

---

## Removed Dependencies (Compared to React Native)

Removed all JS/React Native/Expo/Node dependencies (`react`, `react-native`, `expo`, `expo-router`, `expo-sqlite`, `drizzle-orm`, `zustand`, `zod`, `react-hook-form`, `react-native-gifted-charts`, `lucide-react-native`, `date-fns`) as well as non-core modules (AI Photography / VLM, App Lock, Todo/Books).
