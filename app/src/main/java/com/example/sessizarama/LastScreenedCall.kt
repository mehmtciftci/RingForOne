package com.example.sessizarama

import android.content.SharedPreferences

/** Store facts, not translated labels, so switching languages can also redraw the last call. */
internal data class LastScreenedCall(
    val number: String?,
    val matched: Boolean,
    val timeMillis: Long?,
    val legacyDateLabel: String? = null
) {
    fun store(preferences: SharedPreferences) {
        val timestamp = requireNotNull(timeMillis)
        preferences.edit()
            .putLong(TIME, timestamp)
            .putString(NUMBER, number)
            .putBoolean(MATCH, matched)
            .remove(LEGACY)
            .apply()
    }

    companion object {
        private const val TIME = "last_time_ms"
        private const val NUMBER = "last_number"
        private const val MATCH = "last_match"
        private const val LEGACY = "last"

        fun load(preferences: SharedPreferences): LastScreenedCall? {
            if (preferences.contains(TIME)) {
                return LastScreenedCall(
                    preferences.getString(NUMBER, null),
                    preferences.getBoolean(MATCH, false),
                    preferences.getLong(TIME, 0L)
                )
            }
            // Older builds stored three fields as one display string. Keep that numeric
            // date/time label and caller number, but translate its match status at render time.
            val parts = preferences.getString(LEGACY, null)?.split(" | ", limit = 3)
                ?: return null
            if (parts.size != 3) return null
            return LastScreenedCall(
                parts[1].takeIf { it.isNotBlank() && it != "numara yok" },
                parts[2] == "EŞLEŞTİ",
                null,
                parts[0]
            )
        }
    }
}
