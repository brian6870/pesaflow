package com.pesaflow.utils

import android.content.Context
import android.content.SharedPreferences
import java.util.*

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("pesaflow_session", Context.MODE_PRIVATE)
    private var lastActivityTime: Long
        get() = prefs.getLong("last_activity", System.currentTimeMillis())
        set(value) = prefs.edit().putLong("last_activity", value).apply()

    var isLocked: Boolean
        get() = prefs.getBoolean("is_locked", false)
        set(value) = prefs.edit().putBoolean("is_locked", value).apply()

    private val timeoutMs = 5 * 60 * 1000L // 5 minutes

    fun updateActivity() {
        lastActivityTime = System.currentTimeMillis()
    }

    fun shouldLock(): Boolean {
        if (isLocked) return true
        return System.currentTimeMillis() - lastActivityTime > timeoutMs
    }

    fun lock() {
        isLocked = true
    }

    fun unlock() {
        isLocked = false
        updateActivity()
    }
}
