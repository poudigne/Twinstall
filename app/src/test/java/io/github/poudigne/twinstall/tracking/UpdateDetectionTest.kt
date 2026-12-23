package io.github.poudigne.twinstall.tracking

import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.release.Resolution
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateDetectionTest {
    private fun older(a: String, b: String) = assertTrue("$a < $b", compareVersions(a, b) < 0)
    private fun same(a: String, b: String) = assertEquals("$a == $b", 0, compareVersions(a, b))

    @Test
    fun lenientComparisonOverTheRealFormats() {
        older("1.0.5", "v1.0.6")
        same("1.0.6", "v1.0.6")
        same("1.7.0", "1.7.0")
        same("1.7", "1.7.0")
        same("2127.1-vanilla", "2127.1") // Azahar from Obtainium
        older("2127.0", "2127.1")
        older("0.1.5-beta13", "android-0.1.5-beta14")
        assertTrue(compareVersions("0.1.5-rc1", "android-0.1.5-beta14") > 0)
        older("0.1.5-beta14", "0.1.5")
        older("1.0.0-alpha2", "1.0.0-beta1")
        same("9.0.2P2", "v9.0.2P2")
        older("1.9", "1.10")
        same("latest", "nightly") // no digits on either side: nothing to compare
    }

    @Test
    fun nightliesRankBelowAlphaAndByNumber() {
        older("1.1.3-nightly.9", "1.1.3")
        older("1.1.3-nightly.7", "1.1.3-nightly.9")
        older("1.1.3-nightly.9", "v1.1.3")
        older("1.1.3-nightly.9", "1.1.3-alpha1")
        older("v1.1.2", "1.1.3-nightly.4")
        assertTrue(compareVersions("1.1.3-nightly.4", "v1.1.2") > 0)
    }

    @Test
    fun versionNamePattern() {
        assertEquals("42", applyVersionNamePattern("build-42-release", "^build-(\\d+)"))
        assertEquals("1.0", applyVersionNamePattern("1.0", "^build-(\\d+)")) // no match: unchanged
        assertEquals("1.0", applyVersionNamePattern("1.0", "(unclosed")) // invalid: ignored
    }

    private val installed = InstalledApp("com.khumam.gbaduo", "1.0.6", 7)
    private fun record(tag: String = "v1.0.6", asset: String = "https://x/v1.0.6.apk", at: String? = "2026-12-06T00:00:00Z", code: Long = 7) =
        TrackedInstall("com.khumam.gbaduo", "gbaduo", tag = tag, assetUrl = asset, publishedAt = at?.let { Instant.parse(it).toEpochMilli() }, versionCode = code, installedAt = 0)
    private fun latest(tag: String, asset: String, at: String?) = Resolution(tag, asset, publishedAt = at?.let(Instant::parse))

    @Test
    fun trackedInstallsCompareReleasesNotVersionNames() {
        // Same release: no update, whatever the version name says.
        val quirky = InstalledApp("org.azahar_emu.azahar", "2127.1-vanilla", 3)
        val azahar = TrackedInstall("org.azahar_emu.azahar", "azahar", tag = "2127.1", assetUrl = "https://x/a.apk", versionCode = 3, installedAt = 0)
        assertEquals(false, updateAvailable(quirky, azahar, Resolution("2127.1", "https://x/a.apk")))

        assertEquals(true, updateAvailable(installed, record(), latest("v1.0.7", "https://x/v1.0.7.apk", "2026-12-20T00:00:00Z")))
        // The recorded release is newer than the newest one listed (withdrawn release): no update.
        assertEquals(false, updateAvailable(installed, record(), latest("v1.0.5", "https://x/v1.0.5.apk", "2026-11-01T00:00:00Z")))
        // A nightly rebuilt under the same tag, published later: update.
        assertEquals(true, updateAvailable(installed, record(tag = "nightly", asset = "https://x/n1.apk"), latest("nightly", "https://x/n2.apk", "2026-12-07T00:00:00Z")))
        // No dates: a different tag is an update.
        assertEquals(true, updateAvailable(installed, record(at = null), latest("v1.0.7", "https://x/v1.0.7.apk", null)))
    }

    @Test
    fun invalidOrMissingRecordFallsBackToLenient() {
        // Replaced from another source (version code changed): the record is ignored.
        assertEquals(false, updateAvailable(installed, record(tag = "v0.1", code = 99), latest("v1.0.6", "https://x/v1.0.6.apk", null)))
        assertEquals(true, updateAvailable(InstalledApp("p", "1.0.5", 1), null, latest("v1.0.6", "u", null)))
        assertFalse(updateAvailable(InstalledApp("p", "2.0", 1), null, latest("v1.0.6", "u", null))!!) // newer installed: no downgrade
        assertNull(updateAvailable(installed, null, null))
    }
}
