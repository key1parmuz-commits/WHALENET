# WHALE NET

WHALE NET is an Android-first, modular network connectivity application.

## Product priorities
1. Connection stability
2. Connection speed
3. Intelligent multi-path capabilities, introduced only where supported and reliable

## Product constraints
- Do not hard-code the app to a fixed list of VPN brands or providers.
- Add new protocol/provider adapters without rewriting the app's UI or connection orchestration.
- Initial interface languages: Persian, Iranian Sorani Kurdish, and English.
- Keep provider credentials and connection profiles private; never commit secrets.

## Current status
This repository contains the initial Android application scaffold, localization resources, and architecture contracts. It does not yet contain working VPN protocol implementations or a production tunnel. Provider adapters, secure profile storage, connection lifecycle handling, health monitoring, failover, and multi-path behavior will be added and tested in separate stages.

## Project structure
- app/: Android application and UI
- core/model/: provider-neutral connection models and interfaces
- docs/ARCHITECTURE.md: module boundaries and design decisions
- docs/ROADMAP.md: staged implementation plan

## Build
Open the project in Android Studio with Android SDK 35 installed. The Gradle project uses Kotlin DSL and Jetpack Compose. A Gradle wrapper is not included in this initial repository commit; generate it from the installed Gradle distribution or Android Studio before command-line builds.

## Security principles
- Do not store credentials in source code, README files, logs, or Git history.
- Use Android's supported VPN APIs and explicit user consent for tunnel activation.
- Prefer encrypted local storage for sensitive profiles.
- Treat imported configuration files and links as untrusted input and validate them before use.
