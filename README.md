
# VELORA

**Personal Finance Management Application**

VELORA is an Android application designed to help manage personal finances through a simple, organized, and intuitive experience.

The application brings together everyday financial management, investment tracking, budgeting, and financial insights in one place.

## Overview

VELORA is built to make personal financial management easier by providing tools to:

- Track income and expenses.
- Manage budgets and recurring bills.
- Monitor savings goals.
- Track investment portfolios, including stocks and mutual funds.
- Review cash flow and financial performance.
- Generate financial reports.
- Monitor overall financial health.

## Technology Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Design System:** Material 3
- **Database:** Room
- **Local Storage:** DataStore
- **Background Tasks:** WorkManager
- **Architecture:** MVVM

## Getting Started

### Requirements

- Android Studio
- Android SDK
- JDK compatible with the project Gradle configuration

### Setup

1. Clone this repository:

   ```bash
   git clone https://github.com/dmraf512/Velora.git
   ```

2. Open the project in Android Studio.

3. Wait for Gradle synchronization to complete.

4. Connect an Android device or start an emulator.

5. Build and run the application.

### Build APK

To generate a debug APK:

```bash
./gradlew assembleDebug
```

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

The generated APK will be located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Project Structure

```text
VELORA/
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/
│       │   └── res/
│       └── test/
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Development Notes

- VELORA is designed around local-first financial data management.
- User financial records are stored locally.
- Database migrations are used to maintain compatibility across application updates.
- Application updates should preserve existing user data.
- Sensitive configuration and signing credentials should not be committed to the repository.

## License

All rights reserved.

Copyright © 2026 Dwi Muhammad Raffi.
