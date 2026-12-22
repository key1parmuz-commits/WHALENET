package com.whale.net.core.model

/** Registry keeps UI and orchestration independent from concrete provider implementations. */
class ProviderRegistry(providers: List<VpnProvider>) {
    private val byId: Map<String, VpnProvider>

    init {
        require(providers.all { it.id.isNotBlank() }) { "Provider IDs must not be blank" }
        require(providers.map { it.id }.distinct().size == providers.size) { "Provider IDs must be unique" }
        byId = providers.associateBy { it.id }
    }

    fun all(): List<VpnProvider> = byId.values.toList()
    fun find(id: String): VpnProvider? = byId[id]
    fun compatibleWith(profile: ConnectionProfile): VpnProvider? =
        byId[profile.providerId]?.takeIf { it.canHandle(profile) }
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
