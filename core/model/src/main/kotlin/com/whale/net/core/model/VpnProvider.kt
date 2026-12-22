package com.whale.net.core.model

/** Provider-neutral contract. Implementations belong in separate provider modules. */
interface VpnProvider {
    val id: String
    val displayName: String
    val capabilities: Set<ProviderCapability>
    fun canHandle(profile: ConnectionProfile): Boolean
}

enum class ProviderCapability {
    IMPORT_PROFILE,
    LATENCY_MEASUREMENT,
    MULTI_PATH,
    AUTOMATIC_RECONNECT
}

data class ConnectionProfile(
    val id: String,
    val providerId: String,
    val displayName: String,
    val configuration: Map<String, String> = emptyMap()
)

enum class ConnectionState {
    DISCONNECTED, PREPARING, CONNECTING, CONNECTED, RECONNECTING, DISCONNECTING, ERROR
}

data class NetworkHealth(
    val latencyMs: Double?,
    val jitterMs: Double?,
    val packetLossPercent: Double?,
    val throughputKbps: Double?
)
