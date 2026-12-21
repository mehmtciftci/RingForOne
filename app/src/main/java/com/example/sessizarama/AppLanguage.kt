package com.example.sessizarama

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

internal enum class AppLanguage(val tag: String, val label: Int) {
    TURKISH("tr", R.string.language_tr),
    ENGLISH("en", R.string.language_en);

    val locale: Locale
        get() = Locale.forLanguageTag(tag)

    fun select(context: Context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit().putString(KEY, tag).apply()
    }

    companion object {
        private const val PREFERENCES = "ui_settings"
        private const val KEY = "language"

        fun selected(context: Context): AppLanguage {
            val tag = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(KEY, null)
            return values().firstOrNull { it.tag == tag } ?: TURKISH
        }

        fun localizedContext(context: Context): Context {
            val locale = selected(context).locale
            val config = Configuration().apply {
                setLocales(LocaleList(locale))
                setLayoutDirection(locale)
            }
            return context.createConfigurationContext(config)
        }
    }
}
