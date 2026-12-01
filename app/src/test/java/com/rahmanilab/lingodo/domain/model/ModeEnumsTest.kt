package com.rahmanilab.lingodo.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ModeEnumsTest {

    @Test
    fun workspaceMode_defaultsToLanguage() {
        assertEquals(WorkspaceMode.LANGUAGE, WorkspaceMode.fromName(null))
        assertEquals(WorkspaceMode.LANGUAGE, WorkspaceMode.fromName(""))
        assertEquals(WorkspaceMode.LANGUAGE, WorkspaceMode.fromName("nonsense"))
        assertEquals(WorkspaceMode.GENERAL, WorkspaceMode.fromName("GENERAL"))
    }

    @Test
    fun quickLookupMode_defaultsToInAppOnly() {
        assertEquals(QuickLookupMode.IN_APP, QuickLookupMode.fromName(null))
        assertEquals(QuickLookupMode.IN_APP, QuickLookupMode.fromName("bogus"))
        assertEquals(QuickLookupMode.SYSTEM_WIDE, QuickLookupMode.fromName("SYSTEM_WIDE"))
    }
}
