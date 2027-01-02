package com.chjulian.journal.feature.widget

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import java.util.Locale

/**
 * Resolves and wraps a Context with the active per-app language for home screen widgets
 * without depending on :data.
 */
internal object WidgetLocaleHelper {

    private const val PREFS_NAME = "journal_locale_cache"
    private const val KEY_LANGUAGE_TAG = "app_language_tag"

    fun activeLocale(context: Context): Locale {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val appLocales = localeManager?.applicationLocales
            if (appLocales != null && !appLocales.isEmpty) {
                return appLocales.get(0)
            }
        }
        val tag = runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getString(KEY_LANGUAGE_TAG, null)?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (!tag.isNullOrBlank()) {
            return Locale.forLanguageTag(tag)
        }
        val configLocales = context.resources?.configuration?.locales
        if (configLocales != null && !configLocales.isEmpty) {
            return configLocales.get(0)
        }
        return Locale.getDefault()
    }

    fun wrap(context: Context): Context {
        val locale = activeLocale(context)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }
}
