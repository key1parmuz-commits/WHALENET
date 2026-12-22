package com.whale.net.platform

import android.content.Context
import com.whale.net.core.model.ProviderRegistry
import com.whale.net.platform.wireguard.WireGuardProviderAdapter

/**
 * Runtime provider catalog. Keeping one registry per app process also keeps the
 * GoBackend instance stable across Activity recreation.
 */
object ProviderCatalog {
    @Volatile
    private var cachedRegistry: ProviderRegistry? = null

    fun get(context: Context): ProviderRegistry =
        cachedRegistry ?: synchronized(this) {
            cachedRegistry ?: create(context.applicationContext).also { cachedRegistry = it }
        }

    fun create(context: Context): ProviderRegistry =
        ProviderRegistry(listOf(WireGuardProviderAdapter(context.applicationContext)))
}
