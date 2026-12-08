package com.thodu.familyassist.util

import android.content.Context
import android.content.res.Configuration
import com.thodu.familyassist.data.Prefs
import java.util.Locale

object LocaleHelper {
    const val TELUGU = "te"
    const val ENGLISH = "en"
    const val HINDI = "hi"

    fun wrap(context: Context): Context {
        val lang = Prefs(context).language
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
}
