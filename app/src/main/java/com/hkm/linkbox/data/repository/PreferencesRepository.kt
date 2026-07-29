package com.hkm.linkbox.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.hkm.linkbox.data.model.SortOption
import com.hkm.linkbox.data.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PreferencesRepository(context: Context) {

    private val dataStore = context.applicationContext.dataStore

    companion object {
        private val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        private val DARK_MODE = stringPreferencesKey("dark_mode") // "system", "light", "dark"
        private val DEFAULT_VIEW = stringPreferencesKey("default_view") // "grid", "list"
        private val DEFAULT_SORT = stringPreferencesKey("default_sort")
        private val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        private val HAPTICS = booleanPreferencesKey("haptics")
        private val FETCH_METADATA = booleanPreferencesKey("fetch_metadata")
    }

    private val safeData = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val dynamicColor: Flow<Boolean> = safeData.map { it[DYNAMIC_COLOR] ?: true }
    val darkMode: Flow<String> = safeData.map { it[DARK_MODE] ?: "system" }
    val defaultView: Flow<ViewMode> = safeData.map {
        when (it[DEFAULT_VIEW]) {
            "list" -> ViewMode.LIST
            else -> ViewMode.GRID
        }
    }
    val defaultSort: Flow<SortOption> = safeData.map {
        try {
            SortOption.valueOf(it[DEFAULT_SORT] ?: SortOption.NEWEST.name)
        } catch (e: Exception) {
            SortOption.NEWEST
        }
    }
    val reducedMotion: Flow<Boolean> = safeData.map { it[REDUCED_MOTION] ?: false }
    val hapticsEnabled: Flow<Boolean> = safeData.map { it[HAPTICS] ?: true }
    val fetchMetadata: Flow<Boolean> = safeData.map { it[FETCH_METADATA] ?: true }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDarkMode(mode: String) {
        dataStore.edit { it[DARK_MODE] = mode }
    }

    suspend fun setDefaultView(view: ViewMode) {
        dataStore.edit { it[DEFAULT_VIEW] = view.name.lowercase() }
    }

    suspend fun setDefaultSort(sort: SortOption) {
        dataStore.edit { it[DEFAULT_SORT] = sort.name }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        dataStore.edit { it[REDUCED_MOTION] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[HAPTICS] = enabled }
    }

    suspend fun setFetchMetadata(enabled: Boolean) {
        dataStore.edit { it[FETCH_METADATA] = enabled }
    }
}
