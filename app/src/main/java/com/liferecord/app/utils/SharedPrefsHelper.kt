package com.liferecord.app.utils

import android.content.Context
import android.content.SharedPreferences
import com.liferecord.app.data.model.AccessPermission
import com.liferecord.app.data.model.AccessRequest
import com.liferecord.app.data.model.AccessStatus
import com.liferecord.app.data.model.LifeRecord
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date

object SharedPrefsHelper {
    
    private const val PREFS_NAME = "liferecord_prefs"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_IS_SERVER_RUNNING = "is_server_running"
    private const val KEY_LAST_DISCOVERY = "last_discovery"
    
    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    
    fun getUserName(context: Context): String {
        return getPrefs(context).getString(KEY_USER_NAME, android.os.Build.MODEL) ?: android.os.Build.MODEL
    }
    
    fun setUserName(context: Context, name: String) {
        getPrefs(context).edit().putString(KEY_USER_NAME, name).apply()
    }
    
    fun isServerRunning(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_IS_SERVER_RUNNING, false)
    }
    
    fun setServerRunning(context: Context, running: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_IS_SERVER_RUNNING, running).apply()
    }
    
    fun getLastDiscoveryTime(context: Context): Long {
        return getPrefs(context).getLong(KEY_LAST_DISCOVERY, 0)
    }
    
    fun setLastDiscoveryTime(context: Context, time: Long) {
        getPrefs(context).edit().putLong(KEY_LAST_DISCOVERY, time).apply()
    }
}
