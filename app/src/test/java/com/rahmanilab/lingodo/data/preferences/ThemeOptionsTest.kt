package com.rahmanilab.lingodo.data.preferences

import com.rahmanilab.lingodo.data.preferences.model.BrandPalette
import com.rahmanilab.lingodo.data.preferences.model.SurfaceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThemeOptionsTest {

    @Test
    fun defaultsAreIndigoSlateAndSystemSurface() {
        assertEquals(BrandPalette.INDIGO_SLATE, BrandPalette.fromName(null))
        assertEquals(BrandPalette.INDIGO_SLATE, BrandPalette.fromName("nope"))
        // Existing users who chose Indigo Modern keep it.
        assertEquals(BrandPalette.INDIGO, BrandPalette.fromName("INDIGO"))
        assertEquals(SurfaceMode.SYSTEM, SurfaceMode.fromName(null))
        assertEquals(BrandPalette.TERRACOTTA, BrandPalette.fromName("TERRACOTTA"))
    }

    @Test
    fun surfaceModesForceTheRightBrightness() {
        assertNull(SurfaceMode.SYSTEM.forcedDark)
        assertEquals(false, SurfaceMode.CLEAN_LIGHT.forcedDark)
        assertEquals(false, SurfaceMode.WARM_PAPER.forcedDark)
        assertEquals(true, SurfaceMode.MATERIAL_DARK.forcedDark)
        assertEquals(true, SurfaceMode.AMOLED.forcedDark)
    }
}
