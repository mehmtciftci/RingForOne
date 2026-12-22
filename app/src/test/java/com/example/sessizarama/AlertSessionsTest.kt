package com.example.sessizarama

import org.junit.Assert.*
import org.junit.Test

class AlertSessionsTest {
    @Test fun rejectRequiresRingingButAnswerDoesNot() {
        val sessions = AlertSessions()
        val first = sessions.start(true)!!
        sessions.state(first, AlertSessions.State.IDLE)
        assertSame(first, sessions.current)
        sessions.state(first, AlertSessions.State.RINGING)
        sessions.state(first, AlertSessions.State.IDLE)
        assertNull(sessions.current)
        val second = sessions.start(true)!!
        sessions.state(second, AlertSessions.State.OFFHOOK)
        assertNull(sessions.current)
    }

    @Test fun callSupersedesPreviewButDuplicatesDoNotRestartPlayback() {
        val sessions = AlertSessions()
        val preview = sessions.start(false)!!
        sessions.state(preview, AlertSessions.State.OFFHOOK)
        assertSame(preview, sessions.current)
        val call = sessions.start(true)!!
        assertNull(sessions.start(true))
        assertNull(sessions.start(false))
        sessions.stop(preview)
        sessions.state(preview, AlertSessions.State.OFFHOOK)
        assertSame(call, sessions.current)
    }

    @Test fun failingCleanupDoesNotBlockOtherResourcesOrRunTwice() {
        val sessions = AlertSessions()
        val s = sessions.start(true)!!
        val released = mutableListOf<Int>()
        s.onClose { released.add(1) }
        s.onClose { throw IllegalStateException("release failed") }
        s.onClose { released.add(2) }
        sessions.stop(s)
        sessions.stop(s)
        assertEquals(listOf(2, 1), released)
    }

    @Test fun lateRegistrationIsReleasedAfterSynchronousAnswer() {
        val sessions = AlertSessions()
        val s = sessions.start(true)!!
        sessions.state(s, AlertSessions.State.OFFHOOK)
        var released = 0
        s.onClose { released++ }
        assertEquals(1, released)
        assertNull(sessions.current)
    }
}
