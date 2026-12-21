package io.github.poudigne.twinstall.apps

import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.install.InstallFailure
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.release.ResolutionError
import org.junit.Assert.assertEquals
import org.junit.Test

class PrimaryActionTest {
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
        // Quirky version name from another installer, and an installed version newer than the latest.
        assertEquals(PrimaryAction.OPEN, primaryAction(installed("2127.1-vanilla"), latest("2127.1"), null))
        assertEquals(PrimaryAction.OPEN, primaryAction(installed("2.0"), latest("v1.0.6"), null))
    }

    @Test
    fun unknownLatestRelease() {
        assertEquals(PrimaryAction.UNAVAILABLE, primaryAction(null, null, null))
        assertEquals(PrimaryAction.UNAVAILABLE, primaryAction(null, ReleaseInfo.Loading, null))
        assertEquals(PrimaryAction.UNAVAILABLE, primaryAction(null, ReleaseInfo.Failed(ResolutionError.Offline), null))
        assertEquals(PrimaryAction.OPEN, primaryAction(installed("1.0"), ReleaseInfo.Failed(ResolutionError.Offline), null))
    }

    @Test
    fun downloadPageAppsGetFromThePageOrOpen() {
        assertEquals(PrimaryAction.GET_FROM_PAGE, primaryAction(null, null, null, downloadPage = true))
        assertEquals(PrimaryAction.OPEN, primaryAction(installed("1.0"), null, null, downloadPage = true))
        // Never an update, even if a release were somehow known.
        assertEquals(PrimaryAction.OPEN, primaryAction(installed("1.0"), latest("v9.0"), null, downloadPage = true))
    }

    @Test
    fun jobsTakePrecedence() {
        assertEquals(PrimaryAction.CANCEL, primaryAction(null, latest("1"), DownloadState.Queued))
        assertEquals(PrimaryAction.CANCEL, primaryAction(installed("0"), latest("1"), DownloadState.Downloading(40)))
        assertEquals(PrimaryAction.BUSY, primaryAction(null, latest("1"), DownloadState.Installing))
        assertEquals(PrimaryAction.INSTALL, primaryAction(null, latest("1"), DownloadState.Failed(InstallFailure.DOWNLOAD)))
    }
}
