package io.github.poudigne.twinstall.tracking

import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.ui.browse.TestApps
import java.io.File
import java.nio.file.Files
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class InstallRecognizerTest {
    private val dir: File = Files.createTempDirectory("hashes").toFile()
    private val apk = File(dir, "base.apk").apply { writeText("balatro v1.0") }
    private val apkSha = ApkHashes.sha256Of(apk)!!
    private val app = TestApps.app("balatro", Category.GAME)
    private val stored = mutableListOf<TrackedInstall>()
    private var hashed = 0
    private val hashes = ApkHashes(File(dir, "apk-hashes.json")) { file -> hashed++; ApkHashes.sha256Of(file) }
    private val recognizer = InstallRecognizer(hashes, { stored += it }, now = { 42 })

    // Balatro Dual Screen reports 0.1 for its v1.0 release.
    private val installed = InstalledApp(app.packageName, "0.1", 3, apk.path, lastUpdateTime = 100)
    private val published = Instant.parse("2026-08-01T00:00:00Z")
    private fun latest(sha: String? = apkSha) = Resolution("v1.0", "https://x/BalatroDualScreen-v1.0.apk", sha256 = sha, publishedAt = published)

    @Test
    fun theLatestReleaseInstalledElsewhereIsRecordedAndHasNoUpdate() = runTest {
        val record = recognizer.recognize(app, installed, null, latest(apkSha.uppercase()))!!
        assertEquals(listOf(record), stored)
        assertEquals("v1.0", record.tag)
        assertEquals("https://x/BalatroDualScreen-v1.0.apk", record.assetUrl)
        assertEquals(3L, record.versionCode)
        assertEquals(published.toEpochMilli(), record.publishedAt)
        assertEquals(42L, record.installedAt)
        assertEquals(false, updateAvailable(installed, record, latest()))
        // The next release, published later, is an update.
        assertEquals(true, updateAvailable(installed, record, Resolution("v1.1", "https://x/v1.1.apk", publishedAt = published.plusSeconds(60))))
    }

    @Test
    fun anotherFileIsNotRecordedAndTheVersionsAreCompared() = runTest {
        assertNull(recognizer.recognize(app, installed, null, latest("0".repeat(64))))
        assertEquals(emptyList<TrackedInstall>(), stored)
        assertEquals(true, updateAvailable(installed, null, latest()))
    }

    @Test
    fun nothingToCompareMeansNoRecord() = runTest {
        assertNull(recognizer.recognize(app, installed, null, latest(sha = null)))
        assertNull(recognizer.recognize(app, installed.copy(apkPath = null), null, latest()))
        assertNull(recognizer.recognize(app, installed.copy(apkPath = File(dir, "missing.apk").path, lastUpdateTime = 5), null, latest()))
        assertEquals(emptyList<TrackedInstall>(), stored)
    }

    @Test
    fun aValidRecordIsLeftAlone() = runTest {
        val record = TrackedInstall(app.packageName, app.id, tag = "v0.9", assetUrl = "u", versionCode = 3, installedAt = 1)
        assertNull(recognizer.recognize(app, installed, record, latest()))
        assertEquals(0, hashed)
        // A stale record (another version code) doesn't block recognition.
        assertEquals("v1.0", recognizer.recognize(app, installed, record.copy(versionCode = 2), latest())?.tag)
    }

    @Test
    fun theApkIsHashedOncePerInstalledVersionAcrossRestarts() = runTest {
        assertEquals(apkSha, hashes.sha256(installed))
        assertEquals(apkSha, hashes.sha256(installed))
        assertEquals(1, hashed)
        // A new instance reads the cache from disk.
        var rehashed = 0
        val again = ApkHashes(File(dir, "apk-hashes.json")) { file -> rehashed++; ApkHashes.sha256Of(file) }
        assertEquals(apkSha, again.sha256(installed))
        assertEquals(0, rehashed)
        // Updated: another version code and update time, so it's hashed again.
        apk.writeText("balatro v1.1")
        val updated = installed.copy(versionCode = 4, lastUpdateTime = 200)
        assertFalse(again.sha256(updated) == apkSha)
        assertEquals(1, rehashed)
    }
}
