# WHALE NET architecture

## Goals
The app is provider-neutral. The user interface talks to connection orchestration contracts, not directly to individual VPN implementations.

## Planned layers
1. Android app/UI — onboarding, language selection, connection screen, profile management, diagnostics.
2. Core models — provider-neutral profiles, connection states, health metrics, and capability descriptions.
3. Provider adapters — one adapter per supported protocol/provider family. Adapters are independently addable/removable.
4. Connection coordinator — owns lifecycle, user consent, state transitions, retries, and failover policy.
5. Network intelligence — evaluates latency, jitter, packet loss, and throughput. Stability is the primary ranking objective; speed is secondary.
6. Secure storage — encrypted profile/credential storage; secrets must never enter source control or diagnostic logs.

## Important boundaries
- A provider adapter must declare its capabilities and supported profile formats.
- UI code must not contain protocol-specific parsing or tunnel logic.
- The coordinator must not assume every provider supports parallel tunnels or multi-path operation.
- Multi-path is capability-gated and must never be presented as available when the selected transport does not support it.
- Imported links/files are untrusted input and require validation.

## Android integration
Actual tunnel activation will use Android's supported VpnService flow, including the system consent step. The initial scaffold deliberately does not claim to establish a VPN connection.

## Quality attributes
- Stability before throughput.
- Clear connection states and recoverable errors.
- Minimal permissions and data collection.
- Testable provider contracts and deterministic selection logic.
