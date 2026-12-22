package com.whale.net.platform.wireguard

import android.content.Context
import android.net.VpnService
import com.whale.net.core.model.ConnectionProfile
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
 * The Activity must call VpnService.prepare(activity), launch its consent intent
 * when non-null, and wait for RESULT_OK before invoking connect().
 * connect()/disconnect() are blocking and MUST run off the UI thread.
 * Configuration text is parsed in memory and must never be logged or persisted in plaintext.
 */
class WireGuardProviderAdapter(context: Context) : VpnProvider {
    override val id: String = PROVIDER_ID
    override val displayName: String = "WireGuard"
    override val capabilities: Set<ProviderCapability> =
        setOf(ProviderCapability.IMPORT_PROFILE)

    private val appContext = context.applicationContext
    private val backend = GoBackend(appContext)
    private val tunnel = NamedTunnel(TUNNEL_NAME)

    override fun canHandle(profile: ConnectionProfile): Boolean =
        profile.providerId == PROVIDER_ID

    /** Returns true only after the official backend confirms the tunnel is UP. */
    @Throws(Exception::class)
    fun connect(configurationText: String): Boolean {
        require(configurationText.isNotBlank()) { "WireGuard configuration is empty" }
        check(VpnService.prepare(appContext) == null) {
            "VPN permission has not been granted by the user"
        }
        val config = Config.parse(BufferedReader(StringReader(configurationText)))
        return backend.setState(tunnel, Tunnel.State.UP, config) == Tunnel.State.UP
    }

    /** Stops the active tunnel through the official backend. */
    @Throws(Exception::class)
    fun disconnect(): Boolean =
        backend.setState(tunnel, Tunnel.State.DOWN, null) == Tunnel.State.DOWN

    private class NamedTunnel(private val tunnelName: String) : Tunnel {
        override fun getName(): String = tunnelName
        override fun onStateChange(newState: Tunnel.State) {
            // Backend state is queried after operations; never infer success from this callback.
        }
    }

    companion object {
        const val PROVIDER_ID = "wireguard"
        private const val TUNNEL_NAME = "whalenet"
    }
}
