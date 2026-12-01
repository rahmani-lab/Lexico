package com.rahmanilab.lingodo.lookup

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rahmanilab.lingodo.LingoDoApplication
import com.rahmanilab.lingodo.data.preferences.model.AppSettings
import com.rahmanilab.lingodo.data.preferences.model.ThemeMode
import com.rahmanilab.lingodo.ui.reading.WordLookupSheet
import com.rahmanilab.lingodo.ui.reading.WordLookupViewModel
import com.rahmanilab.lingodo.ui.theme.LingoDoTheme

/**
 * Lightweight translucent activity behind the system text-selection action ("LingoDo"). Selecting a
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
        val container = (application as LingoDoApplication).container

        setContent {
            val settings by container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LingoDoTheme(darkTheme = dark) {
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
