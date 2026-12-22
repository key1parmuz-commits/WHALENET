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
- [x] Runtime provider registration and removal
- [x] Connection lifecycle state machine
- [x] Initial unit tests for registry, ranking, and lifecycle
- [ ] Validated import schema for a selected provider format
- [ ] Encrypted local storage for credentials
- [x] Android VpnService platform registration and fail-closed lifecycle scaffold
- [ ] Activity consent flow wired to a real provider adapter

## Stage 3 — Provider integrations
- [ ] Select the first provider/protocol integration
- [ ] Implement adapter against documented interfaces
- [ ] Add profile import and validation tests
- [ ] Verify tunnel establishment on a test device

## Stage 4 — Network quality
- [x] Initial stability-first ranking model
- [ ] Real latency, jitter, loss, and throughput measurements
- [ ] Health monitoring and safe failover
- [ ] Explore multi-path only when explicitly supported

## Stage 5 — Release readiness
- [ ] Gradle wrapper and reproducible debug build
- [ ] Security and dependency review
- [ ] Device and Android-version testing
- [ ] Localization and accessibility review
- [ ] Signed release build

> No protocol is advertised as supported until its adapter is implemented, reviewed, and verified on a device. Multi-path is capability-gated and is never assumed to work across all protocols.
