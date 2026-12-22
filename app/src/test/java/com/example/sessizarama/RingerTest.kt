package com.example.sessizarama

import android.Manifest
import android.app.Application
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Looper
import android.telephony.TelephonyManager
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29, 30, 31])
@LooperMode(LooperMode.Mode.PAUSED)
class RingerTest {
    private val app get() = RuntimeEnvironment.getApplication() as Application
    private val am get() = app.getSystemService(AudioManager::class.java)
    private val tm get() = shadowOf(app.getSystemService(TelephonyManager::class.java))
    private val loop get() = shadowOf(Looper.getMainLooper())
    private val stream = AudioManager.STREAM_ALARM
    private val volume get() = am.getStreamVolume(stream)
    private val permission = Manifest.permission.READ_PHONE_STATE

    @Before fun setUp() {
        Ringer.stop()
        am.setStreamVolume(stream, 2, 0)
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ShadowMediaPlayer.addMediaInfo(DataSource.toDataSource(app, uri), ShadowMediaPlayer.MediaInfo(90_000, 0))
        shadowOf(app).grantPermissions(permission)
        tm.setCallState(TelephonyManager.CALL_STATE_IDLE)
    }
    @After fun stop() { Ringer.stop() }

    @Test fun answerAndRejectStopAndRestoreTheAlarmVolume() {
        Ringer.start(app, true)
        loop.idle()
        assertTrue(Ringer.isPlaying())
        assertEquals(am.getStreamMaxVolume(stream), volume)
        tm.setCallState(TelephonyManager.CALL_STATE_OFFHOOK)
        loop.idle()
        assertFalse(Ringer.isPlaying()); assertEquals(2, volume)
        tm.setCallState(TelephonyManager.CALL_STATE_IDLE)
        Ringer.start(app, true)
        tm.setCallState(TelephonyManager.CALL_STATE_RINGING)
        tm.setCallState(TelephonyManager.CALL_STATE_IDLE)
        loop.idle()
        assertFalse(Ringer.isPlaying()); assertEquals(2, volume)
    }

    @Test fun deniedPermissionFallsBackToThe45SecondTimeout() {
        shadowOf(app).denyPermissions(permission)
        Ringer.start(app, true)
        tm.setCallState(TelephonyManager.CALL_STATE_OFFHOOK)
        loop.idleFor(44_999, TimeUnit.MILLISECONDS)
        assertTrue(Ringer.isPlaying())
        loop.idleFor(1, TimeUnit.MILLISECONDS)
        assertFalse(Ringer.isPlaying()); assertEquals(2, volume)
    }

    @Test fun previewIgnoresPhoneStateAndManualStopPreservesUserVolumeChange() {
        Ringer.start(app, false)
        tm.setCallState(TelephonyManager.CALL_STATE_RINGING)
        tm.setCallState(TelephonyManager.CALL_STATE_OFFHOOK)
        loop.idle()
        assertTrue(Ringer.isPlaying())
        am.setStreamVolume(stream, 1, 0)
        Ringer.stop()
        assertFalse(Ringer.isPlaying()); assertEquals(1, volume)
    }

    @Test fun incomingCallReplacesPreviewWithoutInheritingItsTimeout() {
        Ringer.start(app, false)
        loop.idleFor(5_000, TimeUnit.MILLISECONDS)
        Ringer.start(app, true)
        loop.idleFor(40_000, TimeUnit.MILLISECONDS)
        assertTrue(Ringer.isPlaying())
        loop.idleFor(5_000, TimeUnit.MILLISECONDS)
        assertFalse(Ringer.isPlaying()); assertEquals(2, volume)
    }
}
