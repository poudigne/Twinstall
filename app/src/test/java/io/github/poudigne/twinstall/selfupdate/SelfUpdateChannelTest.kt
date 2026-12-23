package io.github.poudigne.twinstall.selfupdate

import io.github.poudigne.twinstall.apps.PrimaryAction
import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.release.GitHubResolver
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.settings.UpdateChannel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Twinstall's own source per update channel (self-update spec, "Releases per channel"). */
class SelfUpdateChannelTest {
    private fun release(tag: String, asset: String, prerelease: Boolean, published: String) =
        """{"tag_name":"$tag","draft":false,"prerelease":$prerelease,"published_at":"$published",
           "assets":[{"name":"$asset","browser_download_url":"https://x/$asset","size":1},
                     {"name":"$asset.sha256","browser_download_url":"https://x/$asset.sha256","size":1}]}"""

    private fun releases(vararg items: String): JsonArray = Json.parseToJsonElement("[" + items.joinToString(",") + "]").jsonArray

    private val nightly4 = release("nightly", "twinstall-1.1.3-nightly.4.apk", prerelease = true, published = "2026-12-24T08:00:00Z")
    private val stable112 = release("v1.1.2", "twinstall-v1.1.2.apk", prerelease = false, published = "2026-12-23T12:00:00Z")
    private val stable113 = release("v1.1.3", "twinstall-v1.1.3.apk", prerelease = false, published = "2026-12-25T12:00:00Z")

    private fun pick(channel: UpdateChannel, list: JsonArray) =
        GitHubResolver.pickRelease(list, SelfUpdate.app(channel).source as AppSource.GitHub)

    @Test
    fun sourcesPerChannel() {
        val stable = SelfUpdate.app(UpdateChannel.STABLE)
        val nightly = SelfUpdate.app(UpdateChannel.NIGHTLY)
        assertEquals(SelfUpdate.ID, stable.id)
        assertEquals(SelfUpdate.ID, nightly.id)
        assertFalse((stable.source as AppSource.GitHub).includePrerelease)
        assertTrue((nightly.source as AppSource.GitHub).includePrerelease)
    }

    @Test
    fun stableIgnoresNightlies() {
        assertEquals("v1.1.2", pick(UpdateChannel.STABLE, releases(nightly4, stable112))!!.version)
    }

    @Test
    fun nightlyOffersTheNightlyVersionedFromItsAsset() {
        val latest = pick(UpdateChannel.NIGHTLY, releases(nightly4, stable112))!!
        assertEquals("1.1.3-nightly.4", latest.version)
        assertEquals("https://x/twinstall-1.1.3-nightly.4.apk", latest.apkUrl)
        assertEquals(PrimaryAction.UPDATE, SelfUpdateState(versionName = "1.1.2", release = ReleaseInfo.Resolved(latest)).action)
    }

    @Test
    fun aStableReleaseReachesANightlyUserWhateverTheListOrder() {
        // Highest version wins, not the newest in GitHub's list.
        assertEquals("v1.1.3", pick(UpdateChannel.NIGHTLY, releases(nightly4, stable113, stable112))!!.version)
        assertEquals("v1.1.3", pick(UpdateChannel.NIGHTLY, releases(stable113, nightly4))!!.version)
        val running = SelfUpdateState(versionName = "1.1.3-nightly.9", channel = UpdateChannel.NIGHTLY,
            release = ReleaseInfo.Resolved(pick(UpdateChannel.NIGHTLY, releases(stable113))!!))
        assertEquals(PrimaryAction.UPDATE, running.action)
    }

    @Test
    fun stableOnANightlyOffersNoOlderRelease() {
        val state = SelfUpdateState(versionName = "1.1.3-nightly.4", channel = UpdateChannel.STABLE,
            release = ReleaseInfo.Resolved(pick(UpdateChannel.STABLE, releases(nightly4, stable112))!!))
        assertEquals(PrimaryAction.OPEN, state.action)
        assertTrue(state.onNightlyWhileStable)
        assertFalse(state.copy(channel = UpdateChannel.NIGHTLY).onNightlyWhileStable)
        assertFalse(state.copy(versionName = "1.1.2").onNightlyWhileStable)
    }
}
