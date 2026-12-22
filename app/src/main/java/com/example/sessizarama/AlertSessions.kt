package com.example.sessizarama

/** Main-thread-only ownership: a queued callback must never stop a later alert. */
internal class AlertSessions {
    enum class State { IDLE, RINGING, OFFHOOK }

    class Session internal constructor(val watchCall: Boolean) {
        internal var seenRinging = false
        private var closed = false
        private val cleanup = mutableListOf<() -> Unit>()

        /** Registration may synchronously deliver a final call state. */
        fun onClose(action: () -> Unit) {
            if (closed) safely(action) else cleanup.add(action)
        }

        internal fun close() {
            closed = true
            cleanup.asReversed().forEach { safely(it) }
            cleanup.clear()
        }

        private fun safely(action: () -> Unit) {
            try { action() } catch (_: Exception) { /* Continue releasing other resources. */ }
        }
    }

    var current: Session? = null
        private set

    fun start(watchCall: Boolean): Session? {
        current?.let {
            if (!watchCall || it.watchCall) return null
            stop(it) // A real incoming call takes precedence over a sound preview.
        }
        return Session(watchCall).also { current = it }
    }

    fun state(session: Session, state: State) {
        if (current !== session || !session.watchCall) return
        when (state) {
            State.RINGING -> session.seenRinging = true
            State.OFFHOOK -> stop(session)
            State.IDLE -> if (session.seenRinging) stop(session)
        }
    }

    fun stop(session: Session) {
        if (current !== session) return
        current = null
        session.close()
    }
}
