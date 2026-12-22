package com.whale.net.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProviderRegistryTest {
    private class FakeProvider(override val id: String) : VpnProvider {
        override val displayName: String = id
        override val capabilities: Set<ProviderCapability> = emptySet()
        override fun canHandle(profile: ConnectionProfile): Boolean = profile.providerId == id
    }

    @Test fun findsRegisteredProvider() {
        val registry = ProviderRegistry(listOf(FakeProvider("sample")))
        assertNotNull(registry.find("sample"))
        assertNull(registry.find("missing"))
    }

    @Test fun rejectsDuplicateProviderIds() {
        assertFailsWith<IllegalArgumentException> {
            ProviderRegistry(listOf(FakeProvider("same"), FakeProvider("same")))
        }
    }

    @Test fun matchesProfileToProvider() {
        val provider = FakeProvider("sample")
        val registry = ProviderRegistry(listOf(provider))
        assertEquals(provider, registry.compatibleWith(ConnectionProfile("1", "sample", "Test")))
    }
}

class NetworkCandidateRankingTest {
    @Test fun stableCandidateRanksAboveHighLossCandidate() {
        val stable = NetworkCandidateRanking.score(NetworkHealth(35.0, 4.0, 0.0, 5000.0))
        val unstable = NetworkCandidateRanking.score(NetworkHealth(20.0, 30.0, 35.0, 9000.0))
        assertTrue(stable > unstable)
    }

    @Test fun unknownMetricsAreNotTreatedAsPerfect() {
        val unknown = NetworkCandidateRanking.score(NetworkHealth(null, null, null, null))
        val measured = NetworkCandidateRanking.score(NetworkHealth(40.0, 5.0, 0.0, 4000.0))
        assertTrue(measured > unknown)
    }
}
