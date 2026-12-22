# WHALE NET architecture

## Product principles
- Provider-neutral architecture; protocol logic stays inside adapters.
- Stability is prioritized over raw throughput.
- No provider capability is assumed unless its adapter explicitly declares it.
- VPN consent and system lifecycle are controlled by Android.
- Secrets are not committed, logged, or copied into ordinary preferences.

## Layers
1. Android UI: localized profile management, configuration document selection, consent, and connection status.
2. Core model: provider contracts, capabilities, profiles, connection states, coordinator, and candidate ranking.
3. Provider adapters: protocol-specific configuration parsing and tunnel lifecycle.
4. Provider catalog: process-scoped registry of available adapters.
5. Future network intelligence: measurements and failover only after reliable metrics and provider capability support exist.

## WireGuard adapter
- Uses the official com.wireguard.android:tunnel library and GoBackend.
- A process-scoped adapter instance owns its GoBackend and stable tunnel object.
- The Activity requests permission with VpnService.prepare(activity); the backend is invoked only after consent.
- The library's nested GoBackend.VpnService is registered with the system VPN service action and BIND_VPN_SERVICE permission.
- Connect and disconnect calls run on the IO dispatcher.
- UI state is driven by the provider-neutral ConnectionCoordinator and checked against backend state.
- Configuration is parsed in memory with a 1 MiB read cap.

## Profile document storage
- The user explicitly selects a document through Android Storage Access Framework.
- The app requests a persistable read grant and stores only profile metadata plus the document URI.
- Raw configuration and private keys are never copied into SharedPreferences or logs.
- The configuration is re-read and parsed when connecting. If document access is revoked or the file disappears, the user must select it again.
- Deleting a profile releases its persisted document read grant.

## Android VPN lifecycle and safety
- Only Android's system consent flow can authorize the app to create a VPN.
- The UI must never claim Connected before the backend reports the tunnel UP.
- Tunnel operations must not block the main thread.
- Android may revoke VPN authorization at any time; the UI polls backend state to reflect changes.
- The app should use configurations and endpoints the user is authorized to access.

## Capability boundaries
- The registry can accept future providers without changing core UI contracts.
- WireGuard is the only concrete provider currently implemented.
- Multi-path and automatic failover are capability-gated; they are not currently implemented.
- Real latency, jitter, packet loss, and throughput measurements remain future work.

## Verification
Source changes have been committed, but there is no verified build artifact yet. Gradle compilation, unit tests, Android installation, and live tunnel testing remain release gates.
