# 📱 My Expense Tracker (`my-expense-tracker-app`)

A clean, offline-first personal finance, productivity, and on-device AI photography mobile app built with **React Native (Expo)**, **TypeScript**, **Expo SQLite**, and **Drizzle ORM**.

> **100% Offline-First & Privacy-Focused:** All transactions, budgets, books/ledgers, tasks, and even AI photo analysis run locally on your device—no cloud servers or external API keys required.

---

## ✨ Full Feature Breakdown

### 1. 🏠 Home Dashboard (`Home`)
- Quick overview of your current financial balance, recent activity, and quick-access shortcuts.
- Direct header actions to open the **To-Do / Routine Planner** or **Add a New Transaction**.
- Custom **Wallpaper & Theme** support (`WallpaperBackground` + adaptive light/dark UI).

### 2. 💸 Expense & Income Tracking (`Transactions`)
- **Add, Edit & Inspect Transactions:** Log income and expenses with amounts, dates, notes, and categories (`add-transaction`, `edit-transaction`, `transaction-details`).
- **Categorized History:** Browse and filter transactions cleanly across custom categories.
- **Form Validation:** Powered by `react-hook-form` + `zod` for reliable input handling.

### 3. 📊 Budgets & Visual Reports (`Budget` & `Reports`)
- **Budget Management:** Set spending limits and monitor progress per category.
- **Interactive Charts & Analytics:** Visual spending breakdowns and trends powered by `react-native-gifted-charts`.

### 4. 📒 Books / Ledgers & Categories (`Books` & `Categories`)
- **Multiple Financial Books:** Maintain separate ledgers/books for personal, business, or shared accounts (`books/index`, `books/[id]`).
- **Custom Categories:** Create, customize, and organize your own income and expense categories (`categories/index`).

### 5. ✅ To-Do & Daily Routine Planner (`To-Do`)
- Built-in task manager (`todo/index`, `todo/[id]`) and daily routine tracker (`todo/routine`) integrated directly into the app.
- Local reminders and alerts powered by `expo-notifications`.

### 6. 📸 Offline AI Photography Assistant (`Photography`)
An on-device computer vision & neural network photography coach that evaluates photos with **zero network requests**:
- **Aesthetic & Technical Quality Scoring:** Uses `NIMA-LiteRT` (`nima_aesthetic_fp16.tflite` & `nima_technical_fp16.tflite`) via TensorFlow Lite.
- **Subject Detection:** Uses `MediaPipe EfficientDet-Lite0` (`efficientdet_lite0_int8.tflite`) to locate the primary subject.
- **Classical Composition Analysis (OpenCV):** Evaluates Rule of Thirds alignment, leading lines (Canny + HoughLinesP), horizontal/vertical symmetry, border framing, exposure histograms, and focus sharpness.
- Full technical details in [`mobile/OFFLINE_PHOTO_AI.md`](mobile/OFFLINE_PHOTO_AI.md).

### 7. 🔐 Security, Backup & Settings (`Settings`)
- **Biometric App Lock:** Protect your financial records with fingerprint/face authentication (`expo-local-authentication`) and `expo-secure-store`.
- **Export & Sharing:** Share reports or files easily via `expo-sharing`.
- **Screen Capture Protection:** Optional privacy protection via `expo-screen-capture`.

---

## 📸 Screenshots

| Home Dashboard | Budget & Reports | Transactions | AI Photography Assistant | Settings |
| :---: | :---: | :---: | :---: | :---: |
| ![Home](Home.jpeg) | ![Budget](Budget.jpeg) | ![Transactions](Transaction.jpeg) | ![Photography AI](Photography%20Assistsnt.jpeg) | ![Settings](Setting.jpeg) |

---

## 🛠️ Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Framework** | React Native (`0.88.2`), Expo (`~58.1.2`), Expo Router (`~58.0.35`) |
| **Language** | TypeScript (`~6.0.3`) |
| **Database & ORM** | `expo-sqlite` + `drizzle-orm` (`^0.45.4`) + `drizzle-kit` |
| **State Management** | `zustand` (`^5.1.0`) |
| **Forms & Validation** | `react-hook-form` + `zod` |
| **UI, Icons & Charts** | `lucide-react-native`, `react-native-gifted-charts`, `react-native-reanimated`, `@expo/ui` |
| **On-Device ML / CV** | TensorFlow Lite (`2.16.1`), MediaPipe Tasks Vision (`0.10.14`), OpenCV Android SDK (`4.9.0`) |
| **Security & Device** | `expo-local-authentication`, `expo-secure-store`, `expo-notifications`, `expo-sharing` |
| **Testing & Linting** | `vitest`, TypeScript (`tsc`), ESLint (`eslint-config-expo`) |

---

## 📁 Project Structure

```text
my-expense-tracker-app/
├── mobile/
│   ├── assets/              # App icons, splash screen, and local TFLite models
│   ├── drizzle/             # SQLite database migrations
│   ├── modules/             # Native Android modules (TFLite / MediaPipe / OpenCV)
│   ├── scripts/             # Project helper scripts
│   ├── src/
│   │   ├── app/             # Expo Router screens ((tabs), books, categories, todo, reports, etc.)
│   │   ├── components/      # Reusable UI components & WallpaperBackground
│   │   ├── constants/       # Theme & app constants
│   │   ├── database/        # SQLite & Drizzle schema/setup
│   │   ├── features/        # Feature modules
│   │   ├── hooks/           # Custom React hooks (useAppTheme, etc.)
│   │   ├── repositories/    # Data access layer
│   │   ├── services/        # Business logic & notifications
│   │   ├── store/           # Zustand state stores
│   │   ├── types/           # TypeScript type definitions
│   │   ├── utils/           # Utility helpers
│   │   └── __tests__/       # Unit tests
│   ├── OFFLINE_PHOTO_AI.md  # On-device AI photography setup & model docs
│   ├── app.json             # Expo app configuration
│   ├── eas.json             # EAS Build configuration
│   └── package.json
├── LICENSE
└── README.md
```

---

## 🚀 Getting Started

### Prerequisites
- **Node.js** (LTS) & **npm**
- **Android Studio / Expo CLI**
  > **Note:** Because this app includes custom native modules (TensorFlow Lite, MediaPipe, and OpenCV), use an **Expo Development Build** or EAS APK build rather than standard Expo Go.

### Installation & Running

```bash
# 1. Clone the repository
git clone https://github.com/Nafiz-144/my-expense-tracker-app.git
cd my-expense-tracker-app/mobile

# 2. Install dependencies
npm install

# 3. Start the Expo dev server
npm start
```

### Available Scripts (inside `mobile/`)

| Command | Description |
| :--- | :--- |
| `npm start` | Start Expo development server |
| `npm run android` | Build & run on Android device/emulator |
| `npm run ios` | Build & run on iOS simulator |
| `npm run web` | Start web build |
| `npm run lint` | Run ESLint checks |
| `npm test` | Compile test TypeScript config and run tests |

---

## 👤 Author

- **Nafiz** — [@Nafiz-144](https://github.com/Nafiz-144)

---

## 📄 License

This project is licensed under the [MIT License](LICENSE).
