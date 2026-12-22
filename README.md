# WHALE NET

WHALE NET is an Android-first modular VPN client foundation built with Kotlin and Jetpack Compose.

## Implemented
- Android app shell and Material 3 interface.
- English, Persian, and Iranian Sorani Kurdish UI resources.
- Multiple local profiles with add, select, and delete operations.
- Profile-to-document association using Android Storage Access Framework.
- Persistable read permission to the user-selected configuration document. The app stores the document URI and profile metadata, not private keys or raw configuration text.
- A 1 MiB import limit and in-memory WireGuard parser validation.
- Official WireGuard Android tunnel library and GoBackend adapter.
- Android system VPN consent flow.
- Background tunnel connect/disconnect and backend-confirmed state.
- Connection lifecycle coordinator wired to UI states, plus backend state polling.
- Runtime provider registry so additional provider adapters can be registered independently.

## Supported provider
WireGuard is the first implemented provider. A compatible .conf file and a working endpoint for a network the user is authorized to use are required. WHALE NET does not provide VPN servers, accounts, or configuration files.

Other protocols are not yet implemented. Multi-path, automatic provider failover, real network quality measurement, traffic statistics UI, and always-on/reboot reconnection are not claimed as supported.

## Configuration and privacy
The app does not copy configuration text or private keys into SharedPreferences, logs, or the Git repository. It retains a user-granted document URI so it can re-read the file when connecting. The selected file must remain available to Android's document provider. If access is revoked or the file is moved or deleted, import it again. Removing a profile releases its persisted read permission.

## Build and verification
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- JDK 17
- Android SDK 35
- Gradle 8.9 in the CI definition

A source commit is not a verified APK. Compilation, unit tests, installation, and live connection/disconnection must pass before this branch can be called a release. GitLab CI currently has not executed jobs for the merge request, so no successful build artifact is available yet.

## Project layout
- app/ — Android UI, document import, and WireGuard adapter
- core/model/ — provider-neutral contracts, registry, coordinator, ranking model, and unit tests
- docs/ — architecture and roadmap
