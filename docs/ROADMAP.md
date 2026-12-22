# WHALE NET roadmap

## Foundation
- [x] Android/Kotlin/Compose project
- [x] Provider-neutral core contracts and runtime registry
- [x] English, Persian, Iranian Sorani localization
- [x] Multiple local profile records
- [x] Profile persistence and selection

## WireGuard MVP
- [x] Official WireGuard tunnel dependency and backend adapter
- [x] Android system VPN consent flow
- [x] User-selected configuration document import
- [x] Persistable document read permission (URI only; no raw private key storage)
- [x] Configuration validation with bounded in-memory reads
- [x] Background connect/disconnect
- [x] Backend-confirmed connection status
- [x] Provider-neutral lifecycle coordinator wired to the UI
- [ ] Verified Gradle build and unit test run
- [ ] Installation and connect/disconnect test on a physical Android device

## Security and reliability
- [x] Keep private keys out of repository, logs, and preferences
- [x] Release document permissions when a profile is deleted
- [ ] Handle revoked document permissions and provider failures with a dedicated reselect prompt
- [ ] Test VPN permission revocation and app process recreation
- [ ] Dependency and manifest review

## Additional providers and network intelligence
- [ ] Implement another provider adapter after WireGuard verification
- [ ] Real latency, jitter, packet loss, and throughput measurements
- [ ] Health monitoring and safe provider failover
- [ ] Multi-path only when a selected provider explicitly supports it

## Release
- [ ] Successful reproducible debug build
- [ ] Automated test suite passing
- [ ] Physical-device verification
- [ ] Accessibility and localization review
- [ ] Signed release build and release notes

A provider is not advertised as supported until its adapter is implemented and tested. A source-only commit is not a release APK.
