package com.rahmanilab.lingodo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Standard corner radii: 16.dp cards ([Shapes.medium]), 12.dp inputs and chips ([Shapes.extraSmall]
 * is what outlined text fields use, [Shapes.small] what chips use), 24.dp bottom sheets and dialogs
 * ([Shapes.extraLarge]). Buttons keep Material's fully-rounded shape.
 */
val LingoDoShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val CardShape = RoundedCornerShape(16.dp)
val SheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
