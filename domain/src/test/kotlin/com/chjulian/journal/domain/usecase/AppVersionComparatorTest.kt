package com.chjulian.journal.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionComparatorTest {

    @Test
    fun `normalizeVersion strips v prefix and suffixes`() {
        assertEquals("1.2.3", AppVersionComparator.normalizeVersion("v1.2.3"))
        assertEquals("1.0.0", AppVersionComparator.normalizeVersion("V1.0.0-debug"))
        assertEquals("2.4.1", AppVersionComparator.normalizeVersion(" 2.4.1+build.42 "))
    }

    @Test
    fun `isRemoteNewer handles multi-digit and varied length versions`() {
        assertTrue(AppVersionComparator.isRemoteNewer("1.2.0", "1.10.0"))
        assertTrue(AppVersionComparator.isRemoteNewer("1.9.9", "v2.0"))
        assertTrue(AppVersionComparator.isRemoteNewer("1.0.0-debug", "v1.0.1"))
        assertFalse(AppVersionComparator.isRemoteNewer("1.0.0-debug", "v1.0.0"))
        assertFalse(AppVersionComparator.isRemoteNewer("2.1.0", "v2.0.9"))
        assertFalse(AppVersionComparator.isRemoteNewer("1.0", "1.0.0"))
    }

    @Test
    fun `isRemoteNewer returns false on invalid versions`() {
        assertFalse(AppVersionComparator.isRemoteNewer("1.0.0", ""))
        assertFalse(AppVersionComparator.isRemoteNewer("1.0.0", "invalid"))
        assertFalse(AppVersionComparator.isRemoteNewer("abc", "1.0.0"))
        assertFalse(AppVersionComparator.isRemoteNewer("1.0.0", "1.-2.0"))
    }
}
