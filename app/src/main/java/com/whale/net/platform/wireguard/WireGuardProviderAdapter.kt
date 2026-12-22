package com.whale.net.platform.wireguard

import android.content.Context
import android.net.VpnService
import com.whale.net.core.model.ProviderCapability
import com.whale.net.core.model.VpnProvider
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.BufferedReader
import java.io.StringReader

/**
 * First concrete provider adapter for WHALE NET.
 *
 * The caller must obtain Android VPN consent with VpnService.prepare(activity)
 * and launch the returned intent when non-null before calling connect().
 * connect()/disconnect() perform blocking backend work and MUST run off the UI thread.
 * Configuration text is parsed in memory and must never be logged or persisted in plaintext.
 */
class WireGuardProviderAdapter(context: Context) : VpnProvider {
    override val id: String = PROVIDER_ID
    override val displayName: String = "WireGuard"
    override val capabilities: Set<ProviderCapability> = setOf(
        ProviderCapability.IMPORT_PROFILE
    )

    private val appContext = context.applicationContext
    private val backend = GoBackend(appContext)
    private val tunnel = NamedTunnel(TUNNEL_NAME)
    private val contextForConsent: Context = appContext

    override fun canHandle(profile: com.whale.net.core.model.ConnectionProfile): Boolean =
        profile.providerId == PROVIDER_ID

    /** Returns true only after the official backend confirms the tunnel is UP. */
    @Throws(Exception::class)
    fun connect(configurationText: String): Boolean {
        require(configurationText.isNotBlank()) { "WireGuard configuration is empty" }
        check(!VpnServiceConsentBoundary.isRequired(contextForConsent)) { "VPN permission has not been granted" }
        val parsed = Config.parse(BufferedReader(StringReader(configurationText)))
        val state = backend.setState(tunnel, Tunnel.State.UP, parsed)
        return state == Tunnel.State.UP
    }

    /** Stops the active tunnel through the official backend. */
    @Throws(Exception::class)
    fun disconnect(): Boolean {
        val state = backend.setState(tunnel, Tunnel.State.DOWN, null)
        return state == Tunnel.State.DOWN
    }

    private class NamedTunnel(private val tunnelName: String) : Tunnel {
        override fun getName(): String = tunnelName
        override fun onStateChange(newState: Tunnel.State) {
            // State is queried from Backend after each operation; never infer success here.
        }
    }

    companion object {
        const val PROVIDER_ID = "wireguard"
        private const val TUNNEL_NAME = "whalenet"
    }
}

/**
 * Marker used to make the consent boundary explicit at the call site.
 * The activity must call VpnService.prepare(activity) and obtain RESULT_OK first.
 */
private object VpnServiceConsentBoundary {
    fun isRequired(context: Context): Boolean = VpnService.prepare(context) != null
}
