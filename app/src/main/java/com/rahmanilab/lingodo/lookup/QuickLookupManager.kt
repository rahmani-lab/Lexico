package com.rahmanilab.lingodo.lookup

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.rahmanilab.lingodo.data.preferences.SettingsRepository
import com.rahmanilab.lingodo.domain.model.QuickLookupMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Owns the Quick Word Lookup setting and keeps the [QuickLookupActivity] component in sync with it.
 *
 * The activity is the one registered for `android.intent.action.PROCESS_TEXT`. It is **disabled in
 * the manifest** and only enabled — via [PackageManager.setComponentEnabledSetting] — while the user
 * has chosen [QuickLookupMode.SYSTEM_WIDE], so in "In-app only" mode LingoDo does not appear in other
 * apps' text-selection menus at all.
 */
class QuickLookupManager(
    context: Context,
    private val settings: SettingsRepository
) {
    private val appContext = context.applicationContext

    val mode: Flow<QuickLookupMode> = settings.quickLookupModeName.map { QuickLookupMode.fromName(it) }

    suspend fun currentMode(): QuickLookupMode =
        QuickLookupMode.fromName(settings.currentQuickLookupModeName())

    /** Persist [mode] and enable/disable the PROCESS_TEXT activity to match. */
    suspend fun setMode(mode: QuickLookupMode) {
        settings.setQuickLookupModeName(mode.name)
        applyComponentState(mode)
    }

    /** Re-apply the stored mode (app start; the component state can be lost on reinstall/restore). */
    suspend fun syncComponentState() = applyComponentState(currentMode())

    private fun applyComponentState(mode: QuickLookupMode) {
        val state = if (mode == QuickLookupMode.SYSTEM_WIDE) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        appContext.packageManager.setComponentEnabledSetting(
            ComponentName(appContext, QuickLookupActivity::class.java),
            state,
            PackageManager.DONT_KILL_APP
        )
    }
}
