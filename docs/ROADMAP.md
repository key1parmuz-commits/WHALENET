# WHALE NET roadmap

## Stage 0 — Repository foundation
- [x] Private GitLab repository
- [x] Android/Kotlin/Compose scaffold
- [x] Provider-neutral architecture notes
- [x] English, Persian, and Iranian Sorani resource files

## Stage 1 — App foundation
- [x] Android application shell
- [x] In-app language selector
- [x] Local profile-label management
- [ ] Gradle wrapper and verified reproducible build
- [ ] Device installation test

## Stage 2 — Connection core
- [x] Provider-neutral profile and capability contracts
- [x] Provider registry
- [x] Connection lifecycle state machine
- [x] Initial unit tests for registry, ranking, and lifecycle
- [ ] Validated import schema for a selected provider format
- [ ] Encrypted local storage for credentials
- [ ] Android VpnService consent and lifecycle implementation

## Stage 3 — Provider integrations
- [ ] Choose first supported provider/protocol integration
- [ ] Implement adapter against documented interfaces
- [ ] Add profile import and validation tests
- [ ] Verify tunnel establishment on a test device

## Stage 4 — Network quality
- [x] Initial stability-first ranking model
- [ ] Real latency, jitter, loss, and throughput measurements
- [ ] Health monitoring and safe failover
- [ ] Explore multi-path only when explicitly supported

## Stage 5 — Release readiness
- [ ] Security and dependency review
- [ ] Device and Android-version testing
- [ ] Localization and accessibility review
- [ ] Signed release build
