# WHALE NET architecture

## Goals
The app is provider-neutral. The user interface talks to connection orchestration contracts, not directly to individual VPN implementations.

## Layers
1. Android app/UI — onboarding, language selection, connection screen, profile management, diagnostics.
2. Core models — provider-neutral profiles, connection states, health metrics, and capability descriptions.
3. Provider adapters — one adapter per supported protocol/provider family. Adapters are independently addable/removable.
4. Connection coordinator — owns lifecycle, user consent, state transitions, retries, and failover policy.
5. Network intelligence — evaluates latency, jitter, packet loss, and throughput. Stability is the primary ranking objective; speed is secondary.
6. Secure storage — encrypted profile/credential storage; secrets must never enter source control or diagnostic logs.

## Android VPN boundary
- Android's system VPN consent is mandatory. The activity must call `VpnService.prepare(activity)`, launch the returned intent when non-null, and wait for `RESULT_OK`.
- Never start a provider before explicit system consent.
- Never mark the UI as connected unless the backend confirms the tunnel is UP.
- Provider operations that establish or stop tunnels must run off the main/UI thread.
- Revocation and disconnect must close the active tunnel and update the connection coordinator.

## WireGuard integration
- The first concrete provider adapter uses the official `com.wireguard.android:tunnel` library from Maven Central.
- `WireGuardProviderAdapter` parses supplied configuration in memory and delegates tunnel lifecycle to the official `GoBackend`.
- `ProviderCatalog` registers the WireGuard adapter in the runtime provider registry; additional adapters can be added independently.
- The library's `GoBackend.VpnService` is registered in the merged Android manifest; the app's placeholder VPN service is not used by this backend.
- Configuration strings contain private keys. Never log them, commit them, or store them as plaintext. Add encrypted storage before offering persistent profile import.
- The adapter is an integration boundary, not a bundled VPN service. A valid configuration and a reachable, authorized WireGuard server are still required.

## Important boundaries
- A provider adapter must declare its capabilities and supported profile formats.
- UI code must not contain protocol-specific parsing or tunnel logic.
- The coordinator must not assume every provider supports parallel tunnels or multi-path operation.
- Multi-path is capability-gated and must never be presented as available when the selected transport does not support it.
- Imported links/files are untrusted input and require validation.
- Credentials and private keys require encrypted storage and must never be committed or logged.

## Quality attributes
- Stability before throughput.
- Clear connection states and recoverable errors.
- Minimal permissions and data collection.
- Testable provider contracts and deterministic selection logic.
