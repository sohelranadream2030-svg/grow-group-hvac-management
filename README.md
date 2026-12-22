<p align="center">
  <img src="app/src/main/res/drawable/grow_group_logo.jpg" alt="Grow Group of Companies Logo" width="320" />
</p>

# Grow Group HVAC — Operations & Financial Management System

**Repository:** `grow-group-hvac-management`  
**Organization:** Grow Group of Companies · Male', Republic of Maldives  
**Tax Identification Number (TIN):** `1121012GST501`  
**Currency:** Maldivian Rufiyaa (`MVR`, exact integer Laari minor units: `1 MVR = 100 Laari`)  
**Timezone:** `Indian/Maldives` (`UTC+05:00`)

Smart HVAC Operations & Financial Management System for Grow Group of Companies, Maldives. Built as a native Android application using Kotlin, Jetpack Compose, Material Design 3, and Firebase Cloud Firestore.

---

## Application Features

- **Official Corporate Identity & Splash Screen** — Preserves the original Grow Group of Companies logo across the splash screen, sign-in, PIN lock, dashboard, navigation, headers, and exported PDF reports.
- **Secure Authentication & Device Lock**
  - Google Sign-In powered by Jetpack Credential Manager (`GetSignInWithGoogleOption`).
  - Two-step operator onboarding and 6-digit PIN setup.
  - PIN hash stored locally using **Android Keystore AES-256-GCM** wrapping a salted **PBKDF2-HMAC-SHA256** digest (never plaintext).
  - Escalating lockout after repeated incorrect PIN attempts (30s / 120s / 300s).
  - Optional Biometric (`BiometricPrompt`) unlock on supported devices.
  - Role-based profile safeguards (`SUPER_ADMIN`, `HEAD_OF_OPERATION`, `MANAGEMENT_VIEWER`) enforced in Firestore Security Rules.
- **Executive Financial Dashboard**
  - Real-time KPIs: Total Funds Received, Cash Received, Bank Received, Expenses, Cash Balance, Bank Balance, Funds Returned, and Remaining Company Funds.
  - Today's transactions, weekly/monthly summaries, expense category analysis, and 7-day cash flow visualizations.
  - Built-in decimal-safe (`BigDecimal`) calculator dialog.
- **Double-Safe Ledger & Expense Tracking**
  - Exact integer Laari (`Long`) arithmetic to eliminate floating-point rounding drift.
  - 7 transaction types: `FUND_RECEIVED`, `EXPENSE`, `FUND_RETURN`, `BANK_DEPOSIT`, `BANK_WITHDRAWAL`, `INTERNAL_TRANSFER`, `CASH_ADJUSTMENT`.
  - Soft reversals and restores with mandatory reason tracking—no hard deletion of financial records.
  - Receipt attachments via the zero-permission Android Photo Picker (`PickVisualMedia`), saved privately on-device.
  - Custom expense category management.
- **Bank Accounts & Cash Drawer Reconciliation**
  - Separate tracking for corporate bank accounts (e.g., BML, MIB) and physical cash drawer with independent opening balances.
- **HVAC Operations & Project Tracking**
  - Manage installation, maintenance, repair, servicing, and preventive maintenance jobs with budgets, site locations, assigned staff, and linked project expenses.
- **Reports & Exports**
  - Native multi-page **PDF** report generation (12 report types) embedding the official company logo and TIN.
  - **CSV (Excel-compatible)** ledger export.
  - Native Android print (`PrintManager`) and secure sharing via `FileProvider`.
- **Cloud Backup, Audit Trail & Team Directory**
  - Append-only immutable audit logs recording creations, edits, reversals, restores, and backup events.
  - Versioned Cloud Firestore backup snapshots with one-tap restore and JSON export.
  - Email backup notification launcher using `Intent.ACTION_SENDTO`.
  - System / Light / Dark mode support.
- **In-App APK Info & Distribution**
  - **Settings & Android APK** card displaying version, build number, build date, actual APK size, Galaxy S25 Ultra / Android 14–16+ install instructions, and a real **Download Android APK** share action.

> **Backend scope note:** Cloud receipts storage (Firebase Storage) and automated server-side SMTP scheduling are not enabled in this build. Receipt photos are stored locally on the device via Android Photo Picker, and backup notifications open the user's configured email client.

---

## Technology Stack

| Layer | Technology |
|---|---|
| Language | Kotlin `2.4.21` |
| UI Framework | Jetpack Compose (BOM `2026.06.01`), Material Design 3 |
| Architecture | MVVM (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`) |
| Navigation | Navigation Compose `2.8.9` |
| Cloud Backend | Firebase BOM `35.1.0` (Cloud Firestore + Firebase Authentication) |
| Authentication | Jetpack Credential Manager `1.5.0`, Google Identity `1.1.1` |
| Local Security | Android Keystore (`AES/GCM/NoPadding`), `PBKDF2WithHmacSHA256`, `BiometricPrompt`, DataStore Preferences `1.1.7` |
| Media & Imaging | Coil Compose `2.7.0`, Android Photo Picker |
| Concurrency | Kotlin Coroutines `1.10.2` |
| Build System | Gradle `9.3.1`, Android Gradle Plugin `9.1.1`, Java `11` |
| Testing | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2`, Firebase Rules Unit Testing |

---

## Repository Structure

```text
grow-group-hvac-management/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/
│   │   │   ├── MainActivity.kt
│   │   │   ├── core/          # Company constants, MoneyMath, SecurityStore, Biometrics, PDF, APK helper
│   │   │   ├── data/          # Firestore models, repository, error handler
│   │   │   └── ui/            # Auth, PIN, dashboard, ledger, accounts, projects, reports, settings, theme
│   │   ├── res/               # Official Grow Group logo, adaptive icons, bundled fonts, XML configs
│   │   └── AndroidManifest.xml
│   ├── src/test/              # Unit & Robolectric tests (incl. MoneyMathTest)
│   ├── build.gradle.kts
│   ├── google-services.json.example  # Sanitized Firebase config template
│   └── proguard-rules.pro
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── firebase.json
├── firebase-blueprint.json
├── firestore.rules
├── firestore.test.js
├── .env.example               # Placeholder environment variables only
├── .gitignore
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── metadata.json
├── settings.gradle.kts
└── README.md
```

### Files Excluded from Git (`.gitignore`)

Private and generated files are intentionally excluded from version control:
- `app/google-services.json` (your private Firebase project config)
- `debug.keystore`, `debug.keystore.base64`, `*.jks`, `*.keystore`, `*.p12`, `*.key`, `*.pem`
- `.env` and `.env.*` (except `.env.example`)
- `*service-account*.json`, `*adminsdk*.json`
- `*.apk`, `*.aab`, `build/`, `app/build/`, `.gradle/`, `.kotlin/`, `.idea/`
- `backups/`, `receipts/`, `*.bak`, `*backup*.json`, `*.csv`, `*.pdf`, `*.log`

---

## Installation Instructions

### Prerequisites

- **Android Studio** (latest stable release supporting AGP `9.1.1` / JDK `17` or `21` to run Gradle, targeting Java `11` bytecode)
- **Android SDK Platform 37** (with build-tools installed)
- A **Firebase project** with **Cloud Firestore** and **Authentication (Google Sign-In)** enabled
- *(Optional)* **Node.js 20+** and **Firebase CLI** for testing/deploying `firestore.rules`

### 1. Clone the Repository

```bash
git clone https://github.com/<your-username>/grow-group-hvac-management.git
cd grow-group-hvac-management
```

### 2. Configure Firebase

1. Open the [Firebase Console](https://console.firebase.google.com/) and create or select your project.
2. Enable **Authentication → Sign-in method → Google**.
3. Create a **Cloud Firestore** database (named database or default—if using a named database, update `app/src/main/res/values/firebase_applet_config.xml` and `firebase.json` to match your database ID).
4. Add an Android app in Firebase Console with:
   - **Package name:** `com.aistudio.growgroup.kvrpzx` *(or update `applicationId` in `app/build.gradle.kts` to match your own registered package name)*
   - **SHA-1 & SHA-256** fingerprints of your debug and release signing keys.
5. Download the generated **`google-services.json`** and place it at:
   ```text
   app/google-services.json
   ```
   A sanitized reference template is provided at `app/google-services.json.example`.
6. *(Optional)* Review `firestore.rules` and `app/src/main/java/com/example/core/CompanyConstants.kt` to set your own authorized bootstrap owner email for `SUPER_ADMIN` assignment.

### 3. Configure Environment Variables (Optional)

```bash
cp .env.example .env
```

Never commit `.env` to Git. For signed release builds, export signing variables in your shell or CI/CD secrets manager instead of storing passwords in files.

---

## Development Instructions

1. Open the project folder in **Android Studio** and allow Gradle sync to complete.
2. Select an Android emulator or physical device running **Android 7.0 (API 24) or newer** (tested for Android 14, 15, and 16+, including Samsung Galaxy S25 Ultra).
3. Click **Run** or install via Gradle:
   ```bash
   ./gradlew :app:installDebug
   ```

### Running Tests

Run unit tests (including exact Laari accounting reconciliation tests):

```bash
./gradlew :app:testDebugUnitTest
```

Run Firestore Security Rules tests locally against the emulator (requires Firebase CLI & Node.js):

```bash
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

---

## Build Instructions

### Debug APK

```bash
./gradlew :app:assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

### Signed Release APK / AAB

Export your own upload keystore credentials via environment variables (never hardcode them):

```bash
export KEYSTORE_PATH="/secure/path/to/my-upload-key.jks"
export STORE_PASSWORD="your-keystore-password"
export KEY_PASSWORD="your-key-password"

# Release APK
./gradlew :app:assembleRelease

# Google Play App Bundle (AAB)
./gradlew :app:bundleRelease
```

> Preserve your upload keystore and SHA-1/SHA-256 certificate securely—Android requires the same signing key for future app updates, and Google Sign-In verifies those fingerprints.

---

## Deployment Instructions

### 1. Deploy Firestore Security Rules

```bash
firebase login
firebase use <your-firebase-project-id>
firebase deploy --only firestore:rules
```

The rules in `firestore.rules` enforce strict default-deny access, owner-only data isolation, server-timestamp verification, no hard deletes on ledger transactions/audit logs/backups, and restricted `SUPER_ADMIN` role claiming.

### 2. Distribute the Android App

- **Direct Enterprise Install:** Share the signed release APK (or use the in-app **Settings & Android APK → Download Android APK** menu on a device that already has it installed). On Android 14/15/16+ (including Samsung Galaxy S25 Ultra), allow **Install unknown apps** for the browser/Files app when installing outside Play Store.
- **Google Play Store:** Upload the signed `.aab` bundle to the Google Play Console (Internal Testing / Production track) and ensure Play App Signing SHA-1/SHA-256 fingerprints are registered in Firebase Console.

---

## Screenshots

Add real device screenshots under `docs/screenshots/` to display them here:

| Splash & Auth | Executive Dashboard | Ledger & Expenses | Reports & APK Settings |
| :---: | :---: | :---: | :---: |
| *`docs/screenshots/splash_auth.png`* | *`docs/screenshots/dashboard.png`* | *`docs/screenshots/ledger.png`* | *`docs/screenshots/reports_settings.png`* |

*(Screenshot images are intentionally omitted from the initial public repository to prevent accidentally publishing real financial figures or personal user data.)*

---

## Security & Privacy

- No API keys, service account JSON files, keystores, passwords, PIN hashes, or real financial records are committed to this repository.
- Device PINs are salted and hashed (`PBKDF2WithHmacSHA256`) and encrypted via **Android Keystore (`AES/GCM/NoPadding`)**.
- Release builds redact user email addresses, UIDs, and document paths from `FirestoreErrorHandler` Logcat output.
- All cloud reads/writes are isolated per authenticated user in `firestore.rules`, with Google Sign-In enforced via Credential Manager.
- Android cloud auto-backup is disabled (`android:allowBackup="false"`) to keep sensitive preferences and cached files off unencrypted backups.

If you discover a security concern, please notify the repository maintainer privately before opening a public issue.

---

## Version Information

| Field | Value |
|---|---|
| Application Name | Grow Group HVAC |
| Company | Grow Group of Companies |
| Version Name | `1.0.0` |
| Version Code (Build) | `1` |
| Build Date | `2026-12-22 21:47 MVT` |
| Application ID | `com.aistudio.growgroup.kvrpzx` |
| Namespace | `com.example` |
| Min SDK | `24` (Android 7.0) |
| Target / Compile SDK | `37` (Android 14 / 15 / 16+ compatible) |
| Default Branch | `main` |

---

## Publishing to GitHub (`main` Branch)

```bash
git init -b main
git status                       # Verify no private files are staged
git add .
git commit -m "Initial commit: Grow Group HVAC Operations & Financial Management System v1.0.0"
git remote add origin https://github.com/<your-username>/grow-group-hvac-management.git
git push -u origin main
```

Before pushing to a **public** repository, review the security items highlighted by your maintainer audit (such as the bootstrap owner email in `CompanyConstants.kt` / `firestore.rules` and your named Firestore database ID in `firebase.json` / `firebase_applet_config.xml`).
