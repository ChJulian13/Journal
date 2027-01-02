package com.chjulian.journal.data.i18n

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import java.util.Locale

/**
 * Resolves and wraps a Context with the active per-app language so background workers,
 * notifications, widgets, exports, and local AI prompts stay localized on Android 10-12 as well.
 */
object LocalizedContextHelper {

    private const val PREFS_NAME = "journal_locale_cache"
    private const val KEY_LANGUAGE_TAG = "app_language_tag"

    @Volatile
    private var cachedLanguageTag: String? = null

    fun persistLanguageTag(context: Context, languageTag: String?) {
        val normalized = languageTag?.trim()?.takeIf { it.isNotEmpty() }
        cachedLanguageTag = normalized
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (normalized == null) {
                prefs.edit().remove(KEY_LANGUAGE_TAG).apply()
            } else {
                prefs.edit().putString(KEY_LANGUAGE_TAG, normalized).apply()
            }
        }
    }

    fun getPersistedLanguageTag(context: Context): String? {
        cachedLanguageTag?.let { return it }
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getString(KEY_LANGUAGE_TAG, null)?.takeIf { it.isNotBlank() }.also {
                cachedLanguageTag = it
            }
        }.getOrNull()
    }

    fun activeLocale(context: Context): Locale {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val appLocales = localeManager?.applicationLocales
            if (appLocales != null && !appLocales.isEmpty) {
                return appLocales.get(0)
            }
        }
        val tag = getPersistedLanguageTag(context)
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
