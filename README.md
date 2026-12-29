# OpsDeck

**OpsDeck** is an Android app for managing your Supabase projects and Render services from one place. It brings common platform operations into a mobile dashboard so you can inspect and manage connected resources without switching between separate dashboards.

> **Status:** MVP (version 1.0.0-mvp). The project is under active development; available operations may vary by provider and API permissions.

## Features

### Supabase
- Connect using a Supabase Management API personal access token.
- View organizations and projects.
- Inspect project health and database information.
- Manage project lifecycle actions, including restart, pause, and restore.
- View and manage project secrets.
- View and manage Edge Functions.

### Render
- Connect using a Render API key.
- Browse owners and services.
- Manage service lifecycle actions, including restart, suspend, resume, and scaling.
- Inspect deployments and trigger, cancel, or roll back deploys.
- Manage environment variables.
- Access service logs.

Some operations are destructive or may cause downtime. Review the action and target resource carefully before confirming it.

## Tech stack

- **Language:** Kotlin
- **UI:** Jetpack Compose and Material 3
- **Architecture:** layered app structure with repository and domain layers
- **Dependency injection:** Hilt
- **Local persistence:** Room
- **Networking:** Retrofit and OkHttp
- **Serialization:** kotlinx.serialization
- **Async work:** Kotlin Coroutines
- **Minimum Android version:** Android 8.0 (API 26)
- **Compile / target SDK:** 35
- **JDK:** 17

## Getting started

### Requirements

- Android Studio with Android SDK 35 installed
- JDK 17
- Git

### Build

Clone the repository:

```bash
git clone https://github.com/ichigo137/OpsDeck.git
cd OpsDeck
```

Build the debug APK:

**Windows (PowerShell):**
```powershell
.\gradlew.bat assembleDebug
```

**macOS / Linux:**
```bash
chmod +x gradlew
./gradlew assembleDebug
```

The APK is generated under `app/build/outputs/apk/debug/`.

## Connect your providers

1. Open OpsDeck and go to the connections area.
2. Choose **Supabase** or **Render**.
3. Enter the corresponding API credential when prompted.
   - **Supabase:** create a Personal Access Token in your Supabase account settings.
   - **Render:** create an API key in your Render account settings.
4. Use credentials with only the permissions required for the operations you intend to perform.

OpsDeck validates credentials when a connection is added and stores provider connection data locally. Keep your API credentials private. Never commit tokens or keys to source control, screenshots, issue reports, or public discussions. Revoke credentials from the provider dashboard if they are exposed.

Provider APIs and account permissions can change. If an operation fails, check the provider's current API documentation and the permissions associated with your credential.

## Project structure

The Android source is organized under `app/src/main/java/com/opsdeck/`, with separate areas for:

- `app` — application entry points and app-level setup
- `core` — shared application infrastructure
- `data` — data sources and repository implementations
- `di` — dependency-injection modules
- `domain` — domain models and repository contracts
- `feature` — feature-specific UI and presentation logic

## Security

- Provider credentials are handled by the app's connection layer and encrypted before local persistence.
- Do not share your API tokens or keys.
- Prefer least-privilege credentials and revoke any credential that may have been compromised.
- Treat project deletion, service suspension, deploy rollback, and secret changes as sensitive operations.

## License

This project is licensed under the [Apache License 2.0](LICENSE).
