package io.github.poudigne.twinstall.apps

import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.install.InstallFailure
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.release.ResolutionError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrimaryActionTest {
    @Test
    fun normalizesEveryTagFormatInTheCatalog() {
        assertEquals("1.0.6", normalizeVersion("v1.0.6"))
        assertEquals("1.7.0", normalizeVersion("1.7.0"))
        assertEquals("0.1.5-beta14", normalizeVersion("android-0.1.5-beta14"))
        assertEquals("2127.1", normalizeVersion("2127.1"))
        assertEquals("9.0.2p2", normalizeVersion("v9.0.2P2"))
        assertNull(normalizeVersion("latest"))
        assertNull(normalizeVersion(null))
    }

    private fun latest(version: String) = ReleaseInfo.Resolved(Resolution(version, "u"))
    private fun installed(version: String?) = InstalledApp("p", version, 1)

    @Test
    fun installUpdateOpen() {
        assertEquals(PrimaryAction.INSTALL, primaryAction(null, latest("v1.0.6"), null))
        assertEquals(PrimaryAction.UPDATE, primaryAction(installed("1.0.5"), latest("v1.0.6"), null))
        assertEquals(PrimaryAction.OPEN, primaryAction(installed("1.7.0"), latest("1.7.0"), null))
        assertEquals(PrimaryAction.OPEN, primaryAction(installed("1.0.6"), latest("v1.0.6"), null))
        assertEquals(PrimaryAction.OPEN, primaryAction(installed("0.1.5-beta14"), latest("android-0.1.5-beta14"), null))
        assertEquals(PrimaryAction.OPEN, primaryAction(installed("9.0.2P2"), latest("v9.0.2P2"), null))
        assertEquals(PrimaryAction.UPDATE, primaryAction(installed(null), latest("2127.1"), null))
    }

    @Test
    fun unknownLatestRelease() {
        assertEquals(PrimaryAction.UNAVAILABLE, primaryAction(null, null, null))
        assertEquals(PrimaryAction.UNAVAILABLE, primaryAction(null, ReleaseInfo.Loading, null))
        assertEquals(PrimaryAction.UNAVAILABLE, primaryAction(null, ReleaseInfo.Failed(ResolutionError.Offline), null))
        assertEquals(PrimaryAction.OPEN, primaryAction(installed("1.0"), ReleaseInfo.Failed(ResolutionError.Offline), null))
    }

    @Test
    fun jobsTakePrecedence() {
        assertEquals(PrimaryAction.CANCEL, primaryAction(null, latest("1"), DownloadState.Queued))
        assertEquals(PrimaryAction.CANCEL, primaryAction(installed("0"), latest("1"), DownloadState.Downloading(40)))
        assertEquals(PrimaryAction.BUSY, primaryAction(null, latest("1"), DownloadState.Installing))
        assertEquals(PrimaryAction.INSTALL, primaryAction(null, latest("1"), DownloadState.Failed(InstallFailure.DOWNLOAD)))
    }
}
