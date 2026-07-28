package com.hkm.linkbox.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.hkm.linkbox.data.model.SortOption
import com.hkm.linkbox.data.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PreferencesRepository(private val context: Context) {

    companion object {
        private val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        private val DARK_MODE = stringPreferencesKey("dark_mode") // "system", "light", "dark"
        private val DEFAULT_VIEW = stringPreferencesKey("default_view") // "grid", "list"
        private val DEFAULT_SORT = stringPreferencesKey("default_sort")
    }

    val dynamicColor: Flow<Boolean> = context.dataStore.data.map { it[DYNAMIC_COLOR] ?: true }
    val darkMode: Flow<String> = context.dataStore.data.map { it[DARK_MODE] ?: "system" }
    val defaultView: Flow<ViewMode> = context.dataStore.data.map {
        when (it[DEFAULT_VIEW]) {
            "list" -> ViewMode.LIST
            else -> ViewMode.GRID
        }
    }
    val defaultSort: Flow<SortOption> = context.dataStore.data.map {
        try {
            SortOption.valueOf(it[DEFAULT_SORT] ?: SortOption.NEWEST.name)
        } catch (e: Exception) {
            SortOption.NEWEST
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDarkMode(mode: String) {
        context.dataStore.edit { it[DARK_MODE] = mode }
    }

    suspend fun setDefaultView(view: ViewMode) {
        context.dataStore.edit { it[DEFAULT_VIEW] = view.name.lowercase() }
    }

    suspend fun setDefaultSort(sort: SortOption) {
        context.dataStore.edit { it[DEFAULT_SORT] = sort.name }
    }
}