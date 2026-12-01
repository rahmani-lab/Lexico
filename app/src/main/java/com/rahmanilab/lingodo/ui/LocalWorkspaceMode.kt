package com.rahmanilab.lingodo.ui

import androidx.compose.runtime.compositionLocalOf
import com.rahmanilab.lingodo.domain.model.WorkspaceMode

/**
 * The active workspace's mode, provided once at the app root so any screen can hide
 * language-specific UI when the user is in a GENERAL (non-language) workspace.
 */
val LocalWorkspaceMode = compositionLocalOf { WorkspaceMode.LANGUAGE }
