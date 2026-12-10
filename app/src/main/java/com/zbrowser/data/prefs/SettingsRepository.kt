package com.zbrowser.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("settings")

const val DEFAULT_SEARCH_ENGINE = "https://duckduckgo.com/?q=%s"

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val adblockEnabled: Flow<Boolean> = context.dataStore.data.map { it[ADBLOCK_ENABLED] ?: true }

    val searchEngine: Flow<String> = context.dataStore.data.map { it[SEARCH_ENGINE] ?: DEFAULT_SEARCH_ENGINE }

    val openTabs: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[OPEN_TABS]?.split('\n')?.filter { it.isNotEmpty() }.orEmpty()
    }

    val currentTabIndex: Flow<Int> = context.dataStore.data.map { it[CURRENT_TAB_INDEX] ?: 0 }

    val toolbarHintShown: Flow<Boolean> = context.dataStore.data.map { it[TOOLBAR_HINT_SHOWN] ?: false }

    suspend fun setToolbarHintShown() {
        context.dataStore.edit { it[TOOLBAR_HINT_SHOWN] = true }
    }

    suspend fun seeded(): Boolean = context.dataStore.data.first()[SEEDED] ?: false

    suspend fun setSeeded() {
        context.dataStore.edit { it[SEEDED] = true }
    }

    suspend fun setAdblockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[ADBLOCK_ENABLED] = enabled }
    }

    suspend fun setSearchEngine(template: String) {
        context.dataStore.edit { it[SEARCH_ENGINE] = template }
    }

    suspend fun setOpenTabs(urls: List<String>, currentIndex: Int) {
        context.dataStore.edit {
            it[OPEN_TABS] = urls.joinToString("\n")
            it[CURRENT_TAB_INDEX] = currentIndex
        }
    }

    suspend fun updateLastCheckAt(): Long = context.dataStore.data.first()[UPDATE_LAST_CHECK_AT] ?: 0L

    suspend fun setUpdateLastCheckAt(at: Long) {
        context.dataStore.edit { it[UPDATE_LAST_CHECK_AT] = at }
    }

    suspend fun updateSnoozedVersion(): String? = context.dataStore.data.first()[UPDATE_SNOOZED_VERSION]

    suspend fun updateSnoozedUntil(): Long = context.dataStore.data.first()[UPDATE_SNOOZED_UNTIL] ?: 0L

    suspend fun setUpdateSnoozed(version: String, until: Long) {
        context.dataStore.edit {
            it[UPDATE_SNOOZED_VERSION] = version
            it[UPDATE_SNOOZED_UNTIL] = until
        }
    }

    private companion object {
        val ADBLOCK_ENABLED = booleanPreferencesKey("adblockEnabled")
        val SEARCH_ENGINE = stringPreferencesKey("searchEngine")
        val TOOLBAR_HINT_SHOWN = booleanPreferencesKey("toolbarHintShown")
        val SEEDED = booleanPreferencesKey("seeded")
        val OPEN_TABS = stringPreferencesKey("openTabs")
        val CURRENT_TAB_INDEX = intPreferencesKey("currentTabIndex")
        val UPDATE_LAST_CHECK_AT = longPreferencesKey("update_last_check_at")
        val UPDATE_SNOOZED_VERSION = stringPreferencesKey("update_snoozed_version")
        val UPDATE_SNOOZED_UNTIL = longPreferencesKey("update_snoozed_until")
    }
}
