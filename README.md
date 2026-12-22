# WHALE NET

Android-first modular network connectivity app built with Kotlin and Jetpack Compose.

## Current implementation
- Android application shell with Material 3 UI
- In-app language selector: English, Persian, and Iranian Sorani Kurdish
- Local profile-label management (add/select/delete)
- Provider-neutral core models, provider registry, stability-first ranking, and connection lifecycle coordinator
- Android `VpnService` manifest registration and a fail-closed service scaffold

## Important limitations
This repository is still an early development build, not a working VPN client. The service scaffold does not establish a tunnel. There is no supported provider adapter yet, so the app cannot connect, import real VPN configurations, perform failover, or provide multi-path transport. Those capabilities require a selected protocol/provider integration, validated configuration parsing, Android system consent, encrypted secret storage, and device testing. Do not enter passwords, private keys, or secret configuration in profile labels.

## Build
Open in Android Studio with JDK 17 and Android SDK 35. Sync the Gradle project and build the debug variant. A Gradle wrapper binary has not yet been added, and a successful build has not yet been verified.

## Structure
- `app/`: Android UI, local profile-label storage, and Android VPN service boundary
- `core/model/`: provider-neutral connection contracts, registry, and quality ranking
- `docs/`: architecture and staged roadmap
