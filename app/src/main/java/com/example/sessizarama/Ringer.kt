package com.example.sessizarama

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.telephony.TelephonyManager

object Ringer {
    private val handler = Handler(Looper.getMainLooper())
    private val sessions = AlertSessions()

    fun isPlaying(): Boolean = sessions.current != null

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else handler.post { block() }
    }

    private fun createPlayer(app: Context, uri: Uri): MediaPlayer {
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            mp.setDataSource(app, uri)
            mp.isLooping = true
            mp.prepare()
            return mp
        } catch (e: Exception) {
            mp.release()
            throw e
        }
    }

    fun start(ctx: Context, watchCall: Boolean) {
        val app = ctx.applicationContext
        runOnMain {
            val session = sessions.start(watchCall) ?: return@runOnMain
            try {
                val timeout = Runnable { sessions.stop(session) }
                session.onClose { handler.removeCallbacks(timeout) }
                handler.postDelayed(timeout, 45_000L)

                if (watchCall && app.checkSelfPermission(Manifest.permission.READ_PHONE_STATE)
                    == PackageManager.PERMISSION_GRANTED
                ) {
                    try {
                        session.onClose(watchPhoneState(app) { state ->
                            when (state) {
                                TelephonyManager.CALL_STATE_RINGING -> sessions.state(session, AlertSessions.State.RINGING)
                                TelephonyManager.CALL_STATE_OFFHOOK -> sessions.state(session, AlertSessions.State.OFFHOOK)
                                TelephonyManager.CALL_STATE_IDLE -> sessions.state(session, AlertSessions.State.IDLE)
                            }
                        })
                    } catch (_: Exception) { /* Timeout still bounds playback. */ }
                    if (sessions.current !== session) return@runOnMain
                }

                val saved = app.getSharedPreferences("p", Context.MODE_PRIVATE).getString("tone", null)
                val candidates = listOfNotNull(
                    saved?.let { Uri.parse(it) },
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                )
                val mp = candidates.firstNotNullOfOrNull { uri ->
                    try { createPlayer(app, uri) } catch (_: Exception) { null }
                }
                if (mp == null) {
                    sessions.stop(session)
                    return@runOnMain
                }
                session.onClose { mp.release() } // release() also stops playback, even if start() failed.
                raiseAlarmVolume(app, session)
                mp.setOnErrorListener { _, _, _ -> sessions.stop(session); true }
                mp.start()
            } catch (_: Exception) {
                sessions.stop(session)
            }
        }
    }

    private fun raiseAlarmVolume(app: Context, session: AlertSessions.Session) {
        try {
            val am = app.getSystemService(AudioManager::class.java)
            val stream = AudioManager.STREAM_ALARM
            val before = am.getStreamVolume(stream)
            val requested = am.getStreamMaxVolume(stream)
            if (before == requested || am.isVolumeFixed) return
            am.setStreamVolume(stream, requested, 0)
            session.onClose {
                // Don't undo a volume adjustment made by the user during the alert.
                if (am.getStreamVolume(stream) == requested) am.setStreamVolume(stream, before, 0)
            }
        } catch (_: Exception) { /* A fixed/restricted volume must not prevent the alert. */ }
    }

    fun stop() = runOnMain { sessions.current?.let { sessions.stop(it) } }
}
