package io.github.poudigne.twinstall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** app-release spec, "Versioning". */
class VersionTest {
    @Test
    fun versionCodeFollowsTheVersionName() {
        val (major, minor, patch) = BuildConfig.VERSION_NAME.substringBefore('-').split('.').map { it.toInt() }
        assertEquals(major * 10000 + minor * 100 + patch, BuildConfig.VERSION_CODE)
        assertTrue(minor < 100 && patch < 100)
    }

    @Test
    fun firstReleaseIs100() {
        assertEquals("1.0.0", BuildConfig.VERSION_NAME.substringBefore('-')) // debug builds add "-dev"
        assertEquals(10000, BuildConfig.VERSION_CODE)
    }
}
