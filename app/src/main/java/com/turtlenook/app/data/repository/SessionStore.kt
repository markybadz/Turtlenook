package com.turtlenook.app.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Remembers which child profile is active. Holds no sensitive data. */
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("turtlenook_session", Context.MODE_PRIVATE)
    private val _activeChildId = MutableStateFlow(prefs.getLong(KEY_ACTIVE_CHILD, NO_CHILD))
    val activeChildId: StateFlow<Long> = _activeChildId.asStateFlow()

    fun setActiveChild(id: Long) {
        prefs.edit().putLong(KEY_ACTIVE_CHILD, id).apply()
        _activeChildId.value = id
    }

    fun clear() {
        prefs.edit().clear().apply()
        _activeChildId.value = NO_CHILD
    }

    companion object {
        const val NO_CHILD = -1L
        private const val KEY_ACTIVE_CHILD = "active_child_id"
    }
}
