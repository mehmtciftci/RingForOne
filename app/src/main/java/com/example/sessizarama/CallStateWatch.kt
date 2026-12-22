package com.example.sessizarama

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.content.Context
import android.os.Build
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import java.util.concurrent.Executor

/** Call only after the optional READ_PHONE_STATE permission has been checked. */
@SuppressLint("MissingPermission")
internal fun watchPhoneState(app: Context, onState: (Int) -> Unit): () -> Unit {
    val tm = app.getSystemService(TelephonyManager::class.java)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ModernWatch.register(tm, app.mainExecutor, onState)
    } else {
        registerLegacy(tm, app.mainExecutor, onState)
    }
}

@Suppress("DEPRECATION")
@SuppressLint("MissingPermission")
private fun registerLegacy(tm: TelephonyManager, executor: Executor, onState: (Int) -> Unit): () -> Unit {
    val listener = object : PhoneStateListener(executor) {
        override fun onCallStateChanged(state: Int, phoneNumber: String?) = onState(state)
    }
    tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
    return { tm.listen(listener, PhoneStateListener.LISTEN_NONE) }
}

// Isolate references to API 31 classes from the Android 10/11 verification path.
@TargetApi(Build.VERSION_CODES.S)
private object ModernWatch {
    @SuppressLint("MissingPermission")
    fun register(tm: TelephonyManager, executor: Executor, onState: (Int) -> Unit): () -> Unit {
        val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
            override fun onCallStateChanged(state: Int) = onState(state)
        }
        tm.registerTelephonyCallback(executor, callback)
        return { tm.unregisterTelephonyCallback(callback) }
    }
}
