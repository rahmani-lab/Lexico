package com.rahmanilab.lingodo.lookup

import android.content.ComponentName
import android.content.Context
import android.content.Intent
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

    /**
     * Persist [mode] and enable/disable the PROCESS_TEXT activity to match. Returns true when the
     * system now agrees with the mode (the entry is resolvable exactly when system-wide is on).
     */
    suspend fun setMode(mode: QuickLookupMode): Boolean {
        settings.setQuickLookupModeName(mode.name)
        return applyComponentState(mode)
    }

    /** Re-apply the stored mode (app start/resume; component state can be lost on reinstall/restore). */
    suspend fun syncComponentState(): Boolean = applyComponentState(currentMode())

    /**
     * Whether the system currently resolves our PROCESS_TEXT activity — i.e. whether "LingoDo"
     * will be offered in other apps' text-selection menus. A disabled component is not returned.
     */
    fun isRegistered(): Boolean {
        val intent = Intent(Intent.ACTION_PROCESS_TEXT)
            .setType("text/plain")
            .setPackage(appContext.packageName)
        return appContext.packageManager.queryIntentActivities(intent, 0)
            .any { it.activityInfo?.name == QuickLookupActivity::class.java.name }
    }

    private fun applyComponentState(mode: QuickLookupMode): Boolean {
        val wanted = mode == QuickLookupMode.SYSTEM_WIDE
        val component = ComponentName(appContext, QuickLookupActivity::class.java)
        val state = if (wanted) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        runCatching {
            // Only touch the package manager when the state actually has to change.
            if (appContext.packageManager.getComponentEnabledSetting(component) != state) {
                appContext.packageManager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            }
        }
        return isRegistered() == wanted
    }
}
