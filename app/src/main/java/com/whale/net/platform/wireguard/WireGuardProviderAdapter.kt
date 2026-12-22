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
 * The Activity must request Android VPN consent before connect(). Blocking backend calls
 * must run off the main thread. Configurations remain in memory and must never be logged.
 */
class WireGuardProviderAdapter(context: Context) : VpnProvider {
    override val id: String = PROVIDER_ID
    override val displayName: String = "WireGuard"
    override val capabilities: Set<ProviderCapability> = setOf(ProviderCapability.IMPORT_PROFILE)

    private val appContext = context.applicationContext
    private val backend = GoBackend(appContext)
    private val tunnel = NamedTunnel(TUNNEL_NAME)

    override fun canHandle(profile: ConnectionProfile): Boolean = profile.providerId == PROVIDER_ID

    /** Parse once during import to reject invalid files before enabling Connect. */
    fun validateConfiguration(configurationText: String) {
        require(configurationText.isNotBlank()) { "Configuration is empty" }
        Config.parse(BufferedReader(StringReader(configurationText)))
    }

    /** Returns true only when the official backend reports the tunnel UP. */
    @Throws(Exception::class)
    fun connect(configurationText: String): Boolean {
        validateConfiguration(configurationText)
        check(VpnService.prepare(appContext) == null) {
            "VPN permission has not been granted by the user"
        }
        val config = Config.parse(BufferedReader(StringReader(configurationText)))
        val resultingState = backend.setState(tunnel, Tunnel.State.UP, config)
        return resultingState == Tunnel.State.UP && backend.getState(tunnel) == Tunnel.State.UP
    }

    /** Stops the active tunnel through the official backend and verifies DOWN. */
    @Throws(Exception::class)
    fun disconnect(): Boolean {
        backend.setState(tunnel, Tunnel.State.DOWN, null)
        return backend.getState(tunnel) == Tunnel.State.DOWN
    }

    fun isConnected(): Boolean = backend.getState(tunnel) == Tunnel.State.UP

    private class NamedTunnel : Tunnel {
        override fun getName(): String = TUNNEL_NAME
        override fun onStateChange(newState: Tunnel.State) {
            // UI state is updated only after getState() confirms the backend result.
        }
    }

    companion object {
        const val PROVIDER_ID = "wireguard"
        private const val TUNNEL_NAME = "whalenet"
    }
}
