package se.nhllive.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UserPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val keepOn = MutableStateFlow(prefs.getBoolean(KEY_KEEP_SCREEN, false))

    val keepScreenOn: StateFlow<Boolean> = keepOn.asStateFlow()

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN, enabled).apply()
        keepOn.value = enabled
    }

    companion object {
        const val PREFS = "nhl_live_prefs"
        private const val KEY_KEEP_SCREEN = "keep_screen_on"
    }
}
