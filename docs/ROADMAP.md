# WHALE NET roadmap

## Stage 0 — Repository foundation
- [x] Private GitLab repository
- [x] Android/Kotlin/Compose scaffold
- [x] Provider-neutral architecture notes
- [x] English, Persian, and Iranian Sorani resource files

## Stage 1 — App foundation
- [ ] Generate and commit Gradle wrapper
- [ ] Build and install the empty Android app
- [ ] Add in-app language selector and persist selection
- [ ] Add navigation and profile list UI

## Stage 2 — Connection core
- [ ] Define validated provider-neutral profile schema
- [ ] Implement encrypted local profile storage
- [ ] Implement connection state machine and coordinator
- [ ] Add Android VpnService consent and lifecycle handling

## Stage 3 — Provider integrations
- [ ] Select the first provider/protocol adapter based on available, lawful integration interfaces
- [ ] Add import/validation tests for supported profile formats
- [ ] Add adapter capability discovery so new integrations do not require UI rewrites

## Stage 4 — Network quality
- [ ] Measure latency, jitter, packet loss, and throughput with user consent
- [ ] Rank candidates with stability as the first priority
- [ ] Add health monitoring and safe automatic failover
- [ ] Explore multi-path only for adapters and networks that explicitly support it

## Stage 5 — Release readiness
- [ ] Security review and dependency audit
- [ ] Device testing across supported Android versions
- [ ] Accessibility, localization, and offline/error-state review
- [ ] Signed release build and installation testing
