package com.datagasto.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateUtilsTest {

    @Test
    fun compareVersions_handlesPrefixesAndNumericSegments() {
        assertTrue(isNewerVersion("1.2.0", "1.1.0"))
        assertTrue(isNewerVersion("v1.10.0", "1.9.9"))
        assertTrue(isNewerVersion("2.0", "1.99.99"))
        assertFalse(isNewerVersion("1.1.0", "1.1.0"))
        assertFalse(isNewerVersion("v1.1", "1.1.0"))
        assertFalse(isNewerVersion("1.0.9", "1.1.0"))
        assertEquals("1.2.3", normalizeVersion(" v1.2.3 "))
    }

    @Test
    fun pickApkAsset_selectsApkOnly() {
        val apk = ReleaseAsset("Datagasto-v1.2.0.apk", "https://example.com/app.apk", 25_000_000L)
        val assets = listOf(
            ReleaseAsset("checksums.txt", "https://example.com/checksums.txt", 200L),
            apk,
            ReleaseAsset("Datagasto-v1.2.0.apk.sha256", "https://example.com/app.sha256", 70L),
        )
        assertEquals(apk, pickApkAsset(assets))
        assertNull(pickApkAsset(emptyList()))
        assertNull(pickApkAsset(assets.filter { !it.name.endsWith(".apk") }))
    }
}
