package com.whale.net.core.model

/** Provider-independent lifecycle state machine; tunnel work belongs to platform adapters. */
class ConnectionCoordinator {
    var state: ConnectionState = ConnectionState.DISCONNECTED
        private set

    fun beginPreparation() {
        check(state == ConnectionState.DISCONNECTED || state == ConnectionState.ERROR)
        state = ConnectionState.PREPARING
    }
    fun beginConnecting() {
        check(state == ConnectionState.PREPARING || state == ConnectionState.RECONNECTING)
        state = ConnectionState.CONNECTING
    }
    fun markConnected() {
        check(state == ConnectionState.CONNECTING)
        state = ConnectionState.CONNECTED
    }
    fun beginReconnect() {
        check(state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING)
        state = ConnectionState.RECONNECTING
    }
    fun beginDisconnect() {
        check(state != ConnectionState.DISCONNECTED)
        state = ConnectionState.DISCONNECTING
    }
    fun markDisconnected() {
        check(state == ConnectionState.DISCONNECTING || state == ConnectionState.ERROR)
        state = ConnectionState.DISCONNECTED
    }
    fun markError() { state = ConnectionState.ERROR }
}
