package com.observer.core.datastore

import android.content.Context

/** The two interface languages. The experiment protocols themselves stay in Persian. */
enum class AppLanguage(val tag: String) {
    PERSIAN("fa-IR"),
    ENGLISH("en"),
}

/**
 * Stores the interface language in SharedPreferences, not DataStore, because the activity
 * must read it synchronously in attachBaseContext before any coroutine can run.
 * The database is not touched, so switching language never changes stored sessions.
 */
object LanguageStore {
    private const val PREFS = "observer_language"
    private const val KEY = "language"

    fun read(context: Context): AppLanguage {
        val tag = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.PERSIAN
    }

    fun write(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, language.tag)
            .apply()
    }
}
