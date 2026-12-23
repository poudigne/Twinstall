package io.github.poudigne.twinstall.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun defaultsAndPersistence() {
        val settings = Settings(context)
        assertEquals(UpdateInterval.H24, settings.updateInterval.value)
        assertNull(settings.githubToken.value)

        settings.setUpdateInterval(UpdateInterval.OFF)
        settings.setGithubToken("  ghp_example  ")
        val reloaded = Settings(context)
        assertEquals(UpdateInterval.OFF, reloaded.updateInterval.value)
        assertEquals("ghp_example", reloaded.githubToken.value)
    }

    @Test
    fun rejectionIsClearedByANewTokenAndClearing() {
        val settings = Settings(context)
        settings.setGithubToken("old")
        settings.markTokenRejected()
        assertTrue(Settings(context).tokenRejected.value)

        settings.setGithubToken("new")
        assertFalse(settings.tokenRejected.value)
        settings.setGithubToken(" ")
        assertNull(Settings(context).githubToken.value)
    }

    @Test
    fun channelDefaultsToStableAndPersists() {
        val settings = Settings(context)
        assertEquals(UpdateChannel.STABLE, settings.updateChannel.value)
        settings.setUpdateChannel(UpdateChannel.STABLE.next())
        assertEquals(UpdateChannel.NIGHTLY, Settings(context).updateChannel.value)
        assertEquals(UpdateChannel.STABLE, UpdateChannel.NIGHTLY.next())
    }

    @Test
    fun intervalsCycle() {
        assertEquals(listOf(UpdateInterval.H6, UpdateInterval.H12, UpdateInterval.H24, UpdateInterval.OFF), UpdateInterval.entries.map { it.next() })
    }
}
