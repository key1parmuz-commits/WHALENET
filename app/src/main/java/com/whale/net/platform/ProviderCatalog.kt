package com.whale.net.platform

import android.content.Context
import com.whale.net.core.model.ProviderRegistry
import com.whale.net.platform.wireguard.WireGuardProviderAdapter

/** Builds the runtime provider catalog. New protocol adapters can be added here independently. */
object ProviderCatalog {
    fun create(context: Context): ProviderRegistry =
        ProviderRegistry(listOf(WireGuardProviderAdapter(context.applicationContext)))
}
