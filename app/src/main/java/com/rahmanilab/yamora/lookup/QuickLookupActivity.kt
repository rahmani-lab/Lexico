package com.rahmanilab.yamora.lookup

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rahmanilab.yamora.YamoraApplication
import com.rahmanilab.yamora.data.preferences.model.AppSettings
import com.rahmanilab.yamora.ui.reading.WordLookupSheet
import com.rahmanilab.yamora.ui.reading.WordLookupViewModel
import com.rahmanilab.yamora.ui.theme.YamoraTheme

/**
 * Lightweight translucent activity behind the system text-selection action ("Yamora"). Selecting a
 * word in any app (browser, PDF viewer, messages…) opens the same lookup sheet as the Reading
 * screen — definition, phonetic, editable part of speech, cross-workspace deck picker, duplicate
 * check and Save to Deck — over the host app, and finishes cleanly back to it when dismissed.
 *
 * It is registered for `android.intent.action.PROCESS_TEXT` but disabled by default; see
 * [QuickLookupManager] for how it is switched on for "In-app + system-wide" mode.
 */
class QuickLookupActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val selection = intent?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
        if (selection.isNullOrBlank()) {
            finish()
            return
        }
        val container = (application as YamoraApplication).container

        setContent {
            val settings by container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            YamoraTheme(
                themeMode = settings.themeMode,
                palette = settings.brandPalette,
                surfaceMode = settings.surfaceMode
            ) {
                val viewModel: WordLookupViewModel = viewModel(factory = WordLookupViewModel.Factory)
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                var shown by remember { mutableStateOf(false) }

                // Only start a lookup on first creation; a rotation keeps the ViewModel's state.
                LaunchedEffect(Unit) {
                    if (savedInstanceState == null) viewModel.onTextSelected(selection)
                }
                LaunchedEffect(Unit) {
                    // The sheet closes on save, so confirmations/errors are shown as a toast.
                    viewModel.messages.collect {
                        Toast.makeText(this@QuickLookupActivity, it.resolve(this@QuickLookupActivity), Toast.LENGTH_SHORT).show()
                    }
                }
                // Sheet dismissed (swipe, back, or after saving) → return to the host app.
                LaunchedEffect(state.lookup) {
                    if (state.lookup != null) shown = true else if (shown) finish()
                }

                WordLookupSheet(state = state, viewModel = viewModel)
            }
        }
    }
}
