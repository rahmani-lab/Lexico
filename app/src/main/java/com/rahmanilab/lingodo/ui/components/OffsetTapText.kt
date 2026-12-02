package com.rahmanilab.lingodo.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle

/**
 * Text whose taps are reported as a character offset. This replaces the deprecated `ClickableText`:
 * the offset comes from the text layout, so it is correct for right-to-left and mixed-direction
 * paragraphs, and it is cheap for long chapters (no per-word link annotations).
 */
@Composable
fun OffsetTapText(
    text: AnnotatedString,
    style: TextStyle,
    onOffsetTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val callback by rememberUpdatedState(onOffsetTap)
    BasicText(
        text = text,
        style = style,
        onTextLayout = { layout = it },
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures { position -> layout?.let { callback(it.getOffsetForPosition(position)) } }
        }
    )
}
