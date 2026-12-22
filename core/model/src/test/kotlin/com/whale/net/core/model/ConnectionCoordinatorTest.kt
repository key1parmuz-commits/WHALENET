package com.whale.net.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ConnectionCoordinatorTest {
    @Test fun followsValidConnectionLifecycle() {
        val c = ConnectionCoordinator()
        c.beginPreparation()
        c.beginConnecting()
        c.markConnected()
        assertEquals(ConnectionState.CONNECTED, c.state)
        c.beginDisconnect()
        c.markDisconnected()
        assertEquals(ConnectionState.DISCONNECTED, c.state)
    }
    @Test fun rejectsInvalidTransitions() {
        val c = ConnectionCoordinator()
        assertFailsWith<IllegalStateException> { c.markConnected() }
    }
    @Test fun canRecoverFromError() {
        val c = ConnectionCoordinator()
        c.beginPreparation()
        c.markError()
        c.beginPreparation()
        assertEquals(ConnectionState.PREPARING, c.state)
    }
}
