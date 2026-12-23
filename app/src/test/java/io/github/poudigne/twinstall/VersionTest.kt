package io.github.poudigne.twinstall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** app-release spec, "Versioning". */
class VersionTest {
    @Test
    fun versionCodeFollowsTheVersionName() {
        val (major, minor, patch) = BuildConfig.VERSION_NAME.substringBefore('-').split('.').map { it.toInt() }
        // A release build ends in 999; a nightly (X.Y.Z-nightly.N) in min(N, 998).
        val nightly = Regex("""-nightly\.(\d+)""").find(BuildConfig.VERSION_NAME)?.groupValues?.get(1)?.toInt()
        val suffix = if (nightly != null) minOf(nightly, 998) else 999
        assertEquals((major * 10000 + minor * 100 + patch) * 1000 + suffix, BuildConfig.VERSION_CODE)
        assertTrue(minor < 100 && patch < 100)
    }
}
