# WHALE NET architecture

## Goals
The app is provider-neutral. The user interface talks to connection orchestration contracts and provider adapters, not to protocol implementation details. Providers are registered independently and declare their capabilities.

## Layers
1. Android app/UI — language selection, connection screen, profile-label management, and user-driven configuration import.
2. Core models — provider-neutral profiles, connection states, health metrics, and capability descriptions.
3. Provider adapters — one adapter per supported protocol/provider family. Adapters are independently addable/removable.
4. Connection coordinator — provider-independent lifecycle state machine. UI integration and retry/failover orchestration remain in progress.
5. Network intelligence — evaluates latency, jitter, packet loss, and throughput. Stability is the primary ranking objective; speed is secondary.
6. Secure storage — encrypted profile/credential storage is planned. Until then, imported secrets remain memory-only.

## Android VPN boundary
- Android's system VPN consent is mandatory. The Activity calls `VpnService.prepare(activity)`, launches the returned intent when non-null, and waits for `RESULT_OK`.
- Never start a provider before explicit system consent.
- Never mark the UI as connected unless the backend confirms the tunnel is UP.
- Provider operations that establish or stop tunnels run off the main/UI thread.
- Revocation and disconnect must close the active tunnel and update observable app state.

## WireGuard integration
- The first concrete provider adapter uses the official `com.wireguard.android:tunnel` library from Maven Central.
- `WireGuardProviderAdapter` validates and parses supplied configuration in memory and delegates tunnel lifecycle to the official `GoBackend`.
- `ProviderCatalog` registers one process-wide adapter instance so its backend state survives Activity recreation.
- The library's `GoBackend.VpnService` is registered in the merged Android manifest; the unused placeholder service is not registered.
- The UI imports a user-selected document through Android's Storage Access Framework. Configuration text is bounded to 1 MiB and is not persisted.
- The UI updates Connected only after the backend's `getState()` reports `UP`; disconnect is confirmed by `DOWN`.
- A valid configuration and a reachable server the user is authorized to use are still required. The app does not provide VPN servers or credentials.

## Important boundaries
- A provider adapter declares its capabilities and supported profile formats.
- UI code must not contain protocol-specific parsing or tunnel logic.
- The coordinator must not assume every provider supports parallel tunnels or multi-path operation.
- Multi-path is capability-gated and must never be presented as available when the selected transport does not support it.
- Imported files are untrusted input and require validation and bounded reads.
- Credentials and private keys must never be committed or logged. Persistent configuration storage must use reviewed platform-backed encryption before it is introduced.

## Quality attributes
- Stability before throughput.
- Clear connection states and recoverable errors.
- Minimal permissions and data collection.
- Testable provider contracts and deterministic selection logic.
- No success state is displayed before backend confirmation.

## Verification status
The source integration has been committed, but Gradle compilation, automated Android tests, installation, and live tunnel operation have not yet been verified. Do not treat this branch as a release build.
