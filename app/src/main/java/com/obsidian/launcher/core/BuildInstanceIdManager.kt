package com.obsidian.launcher.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.obsidian.launcher.BuildConfig
import kotlinx.coroutines.flow.first
import java.util.UUID

private val Context.instanceIdStore by preferencesDataStore(name = "obsidian_instance_id")

object BuildInstanceIdManager {
    private val KEY_INSTANCE_ID = stringPreferencesKey("instance_id")
    private val KEY_LAST_VERSION_CODE = intPreferencesKey("last_version_code")

    suspend fun getOrCreateBuildId(context: Context): String {
        val appContext = context.applicationContext
        val currentVersion = BuildConfig.VERSION_CODE
        val prefs = appContext.instanceIdStore.data.first()
        val savedVersion = prefs[KEY_LAST_VERSION_CODE] ?: -1
        val savedId = prefs[KEY_INSTANCE_ID]

        if (!savedId.isNullOrBlank() && savedVersion == currentVersion) {
            return savedId
        }

        val freshId = "obs_v${currentVersion}_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        appContext.instanceIdStore.edit {
            it[KEY_INSTANCE_ID] = freshId
            it[KEY_LAST_VERSION_CODE] = currentVersion
        }
        return freshId
    }
}
