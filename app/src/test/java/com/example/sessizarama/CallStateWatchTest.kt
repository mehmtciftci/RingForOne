package com.example.sessizarama

import android.Manifest
import android.app.Application
import android.os.Looper
import android.telephony.TelephonyManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29, 30, 31])
class CallStateWatchTest {
    @Test fun observesStatesAndStopsReceivingThemWhenUnregistered() {
        val app = RuntimeEnvironment.getApplication() as Application
        shadowOf(app).grantPermissions(Manifest.permission.READ_PHONE_STATE)
        val phone = shadowOf(app.getSystemService(TelephonyManager::class.java))
        val seen = mutableListOf<Int>()
        val unregister = watchPhoneState(app) { seen.add(it) }
        shadowOf(Looper.getMainLooper()).idle()
        seen.clear()
        phone.setCallState(TelephonyManager.CALL_STATE_RINGING)
        phone.setCallState(TelephonyManager.CALL_STATE_OFFHOOK)
        shadowOf(Looper.getMainLooper()).idle()
        unregister()
        phone.setCallState(TelephonyManager.CALL_STATE_IDLE)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(listOf(TelephonyManager.CALL_STATE_RINGING, TelephonyManager.CALL_STATE_OFFHOOK), seen)
    }
}
