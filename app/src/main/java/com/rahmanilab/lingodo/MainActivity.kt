package com.rahmanilab.lingodo

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahmanilab.lingodo.data.preferences.model.AppSettings
import com.rahmanilab.lingodo.ui.LingoDoApp
import com.rahmanilab.lingodo.ui.theme.LingoDoTheme

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Android 12+ native splash (and its backport); switches to the normal theme afterwards.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as LingoDoApplication).container

        // Keep the system-wide "LingoDo" text-selection entry in step with the saved mode every
        // time the app comes to the foreground (the component state can be reset by an
        // update/reinstall or a "clear data").
        lifecycle.addObserver(object : androidx.lifecycle.DefaultLifecycleObserver {
            override fun onStart(owner: androidx.lifecycle.LifecycleOwner) {
                owner.lifecycleScope.launch { runCatching { container.quickLookupManager.syncComponentState() } }
            }
        })

        setContent {
            val settings by container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = AppSettings())

            LingoDoTheme(
                themeMode = settings.themeMode,
                palette = settings.brandPalette,
                surfaceMode = settings.surfaceMode
            ) {
                LingoDoApp()
            }
        }
    }
}
