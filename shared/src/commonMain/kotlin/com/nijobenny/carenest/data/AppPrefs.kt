package com.nijobenny.carenest.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nijobenny.carenest.i18n.AppLanguage
import com.nijobenny.carenest.ui.theme.AccentTheme
import com.nijobenny.carenest.ui.theme.ThemeMode
import kotlinx.coroutines.flow.first
import okio.Path.Companion.toPath

fun createPreferencesDataStore(path: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { path.toPath() })

data class StoredPrefs(
    val language: AppLanguage?,
    val themeMode: ThemeMode,
    val accent: AccentTheme,
    val remindersOn: Boolean,
)

/** Small settings persisted with DataStore: language, appearance, reminders, offline session. */
class AppPrefs(private val dataStore: DataStore<Preferences>) {
    private object Keys {
        val language = stringPreferencesKey("language")
        val theme = stringPreferencesKey("theme_mode")
        val accent = stringPreferencesKey("accent")
        val reminders = booleanPreferencesKey("reminders_on")
        val localUid = stringPreferencesKey("local_uid")
    }

    suspend fun load(): StoredPrefs {
        val p = dataStore.data.first()
        return StoredPrefs(
            language = AppLanguage.entries.firstOrNull { it.code == p[Keys.language] },
            themeMode = ThemeMode.entries.firstOrNull { it.name == p[Keys.theme] } ?: ThemeMode.System,
            accent = AccentTheme.entries.firstOrNull { it.name == p[Keys.accent] } ?: AccentTheme.Rose,
            remindersOn = p[Keys.reminders] ?: true,
        )
    }

    suspend fun setLanguage(language: AppLanguage) = dataStore.edit { it[Keys.language] = language.code }
    suspend fun setTheme(mode: ThemeMode) = dataStore.edit { it[Keys.theme] = mode.name }
    suspend fun setAccent(accent: AccentTheme) = dataStore.edit { it[Keys.accent] = accent.name }
    suspend fun setReminders(on: Boolean) = dataStore.edit { it[Keys.reminders] = on }

    suspend fun localUid(): String? = dataStore.data.first()[Keys.localUid]

    suspend fun setLocalUid(uid: String?) {
        dataStore.edit { if (uid == null) it.remove(Keys.localUid) else it[Keys.localUid] = uid }
    }
}
