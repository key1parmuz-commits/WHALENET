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
- `WhaleVpnService` is registered with Android's `BIND_VPN_SERVICE` permission.
- The service is currently a fail-closed platform scaffold. It does not establish a TUN interface or claim a connection.
- A future connection flow must call `VpnService.prepare(activity)` and wait for the user's system consent before starting a provider.
- A provider adapter must validate its configuration, establish the tunnel, report actual lifecycle events, and close resources on disconnect or revocation.
- Never mark the UI as connected unless tunnel establishment succeeded.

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
