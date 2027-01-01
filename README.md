# DocVault

An offline-first, encrypted Android document vault built with **Java**, **XML (Material Design 3)**, and **SQLite**.

## Features

- **Encrypted Local Storage**: Documents are encrypted with **AES-256-GCM** using keys stored in the **Android Keystore** (`SecurityManager`).
- **PIN Security & Recovery**:
  - 4–6 digit PIN hashed with **PBKDF2WithHmacSHA256** (65,536 iterations + random salt).
  - Persistent 3-attempt lockout timer (30 seconds).
  - **Security Question PIN Recovery** to reset a forgotten PIN without deleting stored documents (configurable during setup and in Settings).
  - Full vault wipe fallback option.
- **Document Management**:
  - Import PDF, JPEG, PNG, and plain text files (up to 50 MB) via Android Storage Access Framework.
  - Background encryption on import and background decryption on preview.
  - Organize across 6 categories: **Identity**, **Financial**, **Medical**, **Legal**, **Personal**, and **Work**.
  - Rename, recategorize, search, filter by category, sort, share, and delete documents.
- **Secure Preview**:
  - Sampled in-app image preview (OOM-safe), UTF-8 text preview, and external viewer/share support via `FileProvider`.
  - Temporary decrypted preview cache cleanup.
- **Material Design 3 UI**:
  - Light & dark (`DayNight`) color palettes with reusable styles and vector icons.
  - Dashboard with time-based greeting, live storage overview card, quick actions, 6 category cards, and recent documents.
- **Offline & Private**: No cloud sync or backend server required. `android:allowBackup="false"` protects Keystore-encrypted data.

## Tech Stack

- **Language**: Java 11
- **UI**: Android XML Views, Material Components (Material 3 `DayNight`), RecyclerView, CardView
- **Database**: SQLite (`docvault.db`, v2 with non-destructive migration)
- **Security**: Android Keystore, `AES/GCM/NoPadding`, `PBKDF2WithHmacSHA256`
- **Target**: `minSdk 26`, `compileSdk 37`, `targetSdk 37`

## Getting Started

1. Clone this repository:
   ```bash
   git clone https://github.com/sahil-yerne/DocVault.git
   ```
2. Open the project in **Android Studio**.
3. Let Gradle sync and run the `app` configuration on an emulator or Android device (API 26+).

## Project Structure

```text
app/src/main/java/com/sahil/docvault/
├── activities/   # Splash, PIN Setup/Confirm/Login/Change, Dashboard, List, Search, Add, Details, Preview, Categories, Settings, About
├── adapter/      # DocumentAdapter, CategoryAdapter
├── database/     # DatabaseHelper (SQLite v2)
├── model/        # DocumentModel, SecuritySettingsModel
├── security/     # SecurityManager (AES-256-GCM), PinSecurityHelper (PBKDF2 + Recovery Questions)
└── storage/      # StorageManager (encrypted file I/O, temp preview cache)
```
