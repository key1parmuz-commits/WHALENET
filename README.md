# WHALE NET

Android-first modular network connectivity app built with Kotlin and Jetpack Compose.

## Current implementation
- Android application shell with Material 3 UI
- In-app language selector: English, Persian, and Iranian Sorani Kurdish
- Local profile-label management (add/select/delete)
- Provider-neutral core models, runtime provider registry, stability-first ranking, and connection lifecycle coordinator
- Official WireGuard Android tunnel library and GoBackend adapter
- Android VPN consent flow using the system permission screen
- User-selected WireGuard configuration import through Android's document picker
- Background tunnel connect/disconnect operations with backend-confirmed state
- Imported configuration is held in memory only; it is not saved in preferences or logged

## Important limitations
This is an integration build, not a verified release. WireGuard is the only implemented provider at this stage. A valid configuration and a reachable server that the user is authorized to use are required. The app does not provide VPN servers or accounts. Other protocols, automatic failover, network-quality measurement, multi-path, encrypted persistent configuration storage, and full coordinator integration are not complete. The imported configuration is lost when the app process ends; this is intentional until secure encrypted storage is implemented.

The UI reports Connected only after the WireGuard backend reports the tunnel as UP. This confirms tunnel activation, not that every destination is reachable or that a server is trustworthy.

## Build
Open in Android Studio with JDK 17 and Android SDK 35. Sync the Gradle project and build the debug variant. A Gradle wrapper binary has not yet been added, and a successful build or device test has not yet been verified.

## Structure
- `app/`: Android UI, in-memory configuration import, and provider adapters
- `core/model/`: provider-neutral connection contracts, registry, coordinator, and quality ranking
- `docs/`: architecture and staged roadmap
