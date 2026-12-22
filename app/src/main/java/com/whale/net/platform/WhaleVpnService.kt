package com.whale.net.platform

import android.net.VpnService
import android.content.Intent
import android.os.IBinder

/**
 * Android platform boundary for future provider adapters.
 *
 * This scaffold intentionally does not call Builder.establish(): no tunnel is
 * created until a real, reviewed provider adapter supplies validated routing
 * and DNS configuration. Android's system consent must be requested by the
 * foreground activity with VpnService.prepare() before any future start.
 */
class WhaleVpnService : VpnService() {
    override fun onBind(intent: Intent?): IBinder? = super.onBind(intent)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Fail closed: never report a connection without an established tunnel.
        stopSelf(startId)
        return START_NOT_STICKY
    }

    override fun onRevoke() {
        // Android calls this when the user revokes VPN permission.
        stopSelf()
        super.onRevoke()
    }
}
