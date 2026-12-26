package com.bedrocklauncher.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersTest {

    @Test
    fun formatBytes_handlesCommonUnits() {
        assertEquals("512 B", Formatters.formatBytes(512L))
        assertEquals("2 KB", Formatters.formatBytes(2048L))
        assertEquals("1.5 MB", Formatters.formatBytes(1572864L))
        assertEquals("1.00 GB", Formatters.formatBytes(1073741824L))
    }

    @Test
    fun compareSemanticVersions_ordersCorrectly() {
        assertTrue(Formatters.compareSemanticVersions("1.21.50", "1.21.44") > 0)
        assertTrue(Formatters.compareSemanticVersions("1.20.81", "1.21.30") < 0)
        assertEquals(0, Formatters.compareSemanticVersions("1.21.44", "1.21.44"))
    }
}
