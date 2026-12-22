package com.example.sessizarama

import android.app.Application
import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.telecom.Call
import android.telecom.CallScreeningService
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.util.DataSource
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29, 30, 31])
class ScreeningServiceTest {
    private fun call(direction: Int, number: String?): Call.Details {
        val details = Shadow.newInstanceOf(Call.Details::class.java)
        ReflectionHelpers.setField(details, "mCallDirection", direction)
        ReflectionHelpers.setField(details, "mHandle", number?.let { Uri.fromParts("tel", it, null) })
        return details
    }

    @After fun stop() { Ringer.stop() }

    @Test fun onlyMatchingIncomingCallsPlayAndScreeningAllowsTheCallBeforePlayback() {
        val app = RuntimeEnvironment.getApplication() as Application
        val service = Robolectric.buildService(ScreeningService::class.java).create().get()
        val screening = shadowOf(service as CallScreeningService)
        val prefs = app.getSharedPreferences("p", Context.MODE_PRIVATE)
        prefs.edit().putString("num", "6505550100").commit()
        val incoming = Call.Details.DIRECTION_INCOMING
        val outgoing = Call.Details.DIRECTION_OUTGOING
        // No Activity is started.
        for ((direction, number) in listOf(incoming to "6505550199", incoming to null,
                outgoing to "6505550100")) {
            val details = call(direction, number)
            service.onScreenCall(details)
            assertFalse(Ringer.isPlaying())
            val allowed = screening.lastRespondToCallInput.get()
            assertSame(details, allowed.callDetails)
            assertFalse(allowed.callResponse.disallowCall)
            assertFalse(allowed.callResponse.rejectCall)
        }

        val selected = call(incoming, "6505550100")
        val tone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ShadowMediaPlayer.addMediaInfo(DataSource.toDataSource(app, tone), ShadowMediaPlayer.MediaInfo(90_000, 0))
        var allowedBeforePrepare = false
        ShadowMediaPlayer.setCreateListener { _, _ ->
            val allowed = screening.lastRespondToCallInput.get()
            allowedBeforePrepare = allowed.callDetails === selected &&
                !allowed.callResponse.disallowCall && !allowed.callResponse.rejectCall
        }
        service.onScreenCall(selected)
        assertTrue(allowedBeforePrepare)
        assertTrue(Ringer.isPlaying())
        assertTrue(LastScreenedCall.load(prefs)!!.matched)
    }
}
