# WHALE NET

Android-first modular network connectivity app built with Kotlin and Jetpack Compose.

## Current implementation
- Android application shell with Material 3 UI
- In-app language selector: English, Persian, and Iranian Sorani Kurdish
- Local profile-label management (add/select/delete)
- Provider-neutral core models and provider registry
- Stability-first network candidate scoring model
- Explicit disconnected state; connection action remains disabled until a real provider adapter and Android VPN lifecycle are implemented and tested

## Important limitations
This repository is an early development build, not a production VPN client. It does not currently establish a tunnel, import provider configuration, store credentials, perform failover, or provide multi-path transport. Those capabilities require separately implemented and tested provider integrations. Do not enter passwords, private keys, or secret configuration in profile labels.

## Build
Open in Android Studio with JDK 17 and Android SDK 35. Sync the Gradle project and build the debug variant. A Gradle wrapper binary has not yet been added.

## Structure
- app/: Android UI and local profile-label storage
- core/model/: provider-neutral connection contracts, registry, and quality ranking
- docs/: architecture and staged roadmap
