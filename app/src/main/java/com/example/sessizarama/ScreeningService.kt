package com.example.sessizarama

import android.telecom.Call
import android.telecom.CallScreeningService
import android.telephony.PhoneNumberUtils

class ScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        var alert = false
        try {
            if (callDetails.callDirection == Call.Details.DIRECTION_INCOMING) {
                val prefs = getSharedPreferences("p", MODE_PRIVATE)
                val incoming = callDetails.handle?.schemeSpecificPart
                val saved = prefs.getString("num", "") ?: ""
                val match = !incoming.isNullOrBlank() && saved.isNotBlank() &&
                    PhoneNumberUtils.compare(this, incoming, saved)

                LastScreenedCall(incoming?.takeIf { it.isNotBlank() }, match, System.currentTimeMillis())
                    .store(prefs)

                alert = match
            }
        } catch (e: Exception) {
            // Hata olsa bile aramayı engelleme
        }
        // Aramayı her zaman olduğu gibi geçir (reddetme yok)
        respondToCall(callDetails, CallResponse.Builder().build())
        // Audio preparation must never hold up Android's screening response.
        if (alert) Ringer.start(this, true)
    }
}
