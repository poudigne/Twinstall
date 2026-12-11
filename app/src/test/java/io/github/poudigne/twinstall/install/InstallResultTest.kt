package io.github.poudigne.twinstall.install

import android.content.pm.PackageInstaller
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallResultTest {
    @Test
    fun statusCodesMapToTheSpecsReasons() {
        assertEquals(InstallStatus.PendingUserAction, InstallResultReceiver.installStatus(PackageInstaller.STATUS_PENDING_USER_ACTION))
        assertEquals(InstallStatus.Success, InstallResultReceiver.installStatus(PackageInstaller.STATUS_SUCCESS))
        val cases = mapOf(
            PackageInstaller.STATUS_FAILURE_CONFLICT to InstallFailure.CONFLICT,
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE to InstallFailure.INCOMPATIBLE,
            PackageInstaller.STATUS_FAILURE_STORAGE to InstallFailure.STORAGE,
            PackageInstaller.STATUS_FAILURE_ABORTED to InstallFailure.ABORTED,
            PackageInstaller.STATUS_FAILURE_INVALID to InstallFailure.VERIFICATION,
            PackageInstaller.STATUS_FAILURE_BLOCKED to InstallFailure.OTHER,
            PackageInstaller.STATUS_FAILURE to InstallFailure.OTHER,
        )
        cases.forEach { (status, reason) ->
            assertEquals("status $status", InstallStatus.Failure(reason), InstallResultReceiver.installStatus(status))
        }
    }

    @Test
    fun onlyTheCatalogsPackageIsInstalled() {
        assertTrue(PackageInstallerApkInstaller.isExpectedPackage("io.github.khumam.gbaduo", "io.github.khumam.gbaduo"))
        assertFalse(PackageInstallerApkInstaller.isExpectedPackage("com.evil.gbaduo", "io.github.khumam.gbaduo"))
        assertFalse(PackageInstallerApkInstaller.isExpectedPackage(null, "io.github.khumam.gbaduo")) // not an APK
    }
}
