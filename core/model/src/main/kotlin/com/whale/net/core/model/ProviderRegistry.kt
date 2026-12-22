package com.whale.net.core.model

/**
 * Runtime registry keeps orchestration independent from concrete provider implementations.
 * Providers can be added or removed as integrations become available; IDs remain unique.
 */
class ProviderRegistry(providers: List<VpnProvider>) {
    private val lock = Any()
    private val byId = LinkedHashMap<String, VpnProvider>()

    init {
        providers.forEach { provider ->
            require(provider.id.isNotBlank()) { "Provider IDs must not be blank" }
            require(byId.putIfAbsent(provider.id, provider) == null) { "Provider IDs must be unique" }
        }
    }

    /** Adds a provider. Returns false when its ID is already registered. */
    fun register(provider: VpnProvider): Boolean {
        require(provider.id.isNotBlank()) { "Provider IDs must not be blank" }
        return synchronized(lock) {
            if (byId.containsKey(provider.id)) false
            else {
                byId[provider.id] = provider
                true
            }
        }
    }

    /** Removes a provider by stable ID. Existing profiles are not deleted. */
    fun unregister(id: String): Boolean = synchronized(lock) { byId.remove(id) != null }

    fun all(): List<VpnProvider> = synchronized(lock) { byId.values.toList() }
    fun find(id: String): VpnProvider? = synchronized(lock) { byId[id] }
    fun compatibleWith(profile: ConnectionProfile): VpnProvider? =
        find(profile.providerId)?.takeIf { it.canHandle(profile) }
}

/** Stability-first comparator. Unknown measurements are never treated as perfect. */
object NetworkCandidateRanking {
    fun score(health: NetworkHealth): Double {
        val latency = health.latencyMs?.coerceIn(0.0, 10_000.0) ?: 10_000.0
        val jitter = health.jitterMs?.coerceIn(0.0, 10_000.0) ?: 10_000.0
        val loss = health.packetLossPercent?.coerceIn(0.0, 100.0) ?: 100.0
        val throughput = health.throughputKbps?.coerceAtLeast(0.0) ?: 0.0
        return (1000.0 / (1.0 + latency)) + (500.0 / (1.0 + jitter)) +
            (100.0 - loss) * 10.0 + kotlin.math.ln(1.0 + throughput) * 2.0
    }
}
