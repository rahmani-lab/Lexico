package com.rahmanilab.lingodo.ui

import android.content.Context
import androidx.annotation.StringRes

/**
 * A user-facing message produced outside the UI layer. ViewModels have no Context, so they emit a
 * string-resource reference (translated in the app's current language when shown) or, for text that
 * already arrives as a finished string (e.g. a provider error), a raw string.
 */
class UiText private constructor(
    @StringRes private val res: Int?,
    private val args: List<Any>,
    private val raw: String
) {
    fun resolve(context: Context): String =
        if (res != null) context.getString(res, *args.toTypedArray()) else raw

    companion object {
        fun of(@StringRes res: Int, vararg args: Any) = UiText(res, args.toList(), "")
        fun raw(text: String) = UiText(null, emptyList(), text)
    }
}
