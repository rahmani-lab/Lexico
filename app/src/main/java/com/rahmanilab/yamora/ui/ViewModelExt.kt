package com.rahmanilab.yamora.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.rahmanilab.yamora.YamoraApplication
import com.rahmanilab.yamora.di.AppContainer

/**
 * Pulls the app's [AppContainer] out of [CreationExtras] inside a ViewModel factory `initializer { }`.
 */
val CreationExtras.appContainer: AppContainer
    get() = (this[APPLICATION_KEY] as YamoraApplication).container
