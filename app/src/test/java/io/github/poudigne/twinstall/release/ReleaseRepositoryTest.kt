package io.github.poudigne.twinstall.release

import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.ui.browse.TestApps
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseRepositoryTest {
    private var clock = Instant.parse("2026-12-11T12:00:00Z")
    private val calls = mutableListOf<AppSource>()
    private var next: ResolveResult = ResolveResult.Success(Resolution("v1.0.6", "https://x/gbaduo-v1.0.6.apk"))

    private val repository = ReleaseRepository(
        resolveSource = { source -> calls += source; next },
        now = { clock },
    )
    private val gbaduo = TestApps.app("gbaduo", Category.EMULATOR)

    @Test
    fun reusesAResultFor30MinutesThenResolvesAgain() = runTest {
        repository.resolve(gbaduo)
        clock += Duration.ofMinutes(29)
        repository.resolve(gbaduo)
        assertEquals(1, calls.size)
        assertEquals(ReleaseInfo.Resolved(Resolution("v1.0.6", "https://x/gbaduo-v1.0.6.apk")), repository.releases.value["gbaduo"])

        clock += Duration.ofMinutes(2)
        repository.resolve(gbaduo)
        assertEquals(2, calls.size)
    }

    @Test
    fun downloadPageAppsAreNeverResolved() = runTest {
        val mod = TestApps.app("stardual", Category.MOD, source = AppSource.Page("https://www.nexusmods.com/stardewvalley/mods/55498"))

        val result = repository.resolve(mod, force = true)

        assertEquals(ResolveResult.Failure(ResolutionError.ManualDownload), result)
        assertEquals(emptyList<AppSource>(), calls)
        assertEquals(null, repository.releases.value["stardual"])
    }

    @Test
    fun aResultForAnotherSourceIsNotReused() = runTest {
        repository.resolve(gbaduo)
        val otherSource = gbaduo.copy(source = AppSource.GitHub("khumam/gba-duo", "^other\\.apk$", includePrerelease = true))
        repository.resolve(otherSource)
        repository.resolve(otherSource)
        assertEquals(listOf(gbaduo.source, otherSource.source), calls)
    }

    @Test
    fun forceBypassesTheCache() = runTest {
        repository.resolve(gbaduo)
        repository.resolve(gbaduo, force = true)
        assertEquals(2, calls.size)
    }

    @Test
    fun failuresArePublishedAndRetriedAfterAMinute() = runTest {
        next = ResolveResult.Failure(ResolutionError.Offline)
        repository.resolve(gbaduo)
        assertEquals(ReleaseInfo.Failed(ResolutionError.Offline), repository.releases.value["gbaduo"])
        repository.resolve(gbaduo)
        assertEquals(1, calls.size)

        clock += Duration.ofSeconds(61)
        next = ResolveResult.Success(Resolution("v1.0.6", "u"))
        repository.resolve(gbaduo)
        assertEquals(2, calls.size)
        assertEquals(ReleaseInfo.Resolved(Resolution("v1.0.6", "u")), repository.releases.value["gbaduo"])
    }

    @Test
    fun forgettingFailuresRetriesThemAndKeepsSuccesses() = runTest {
        val azahar = TestApps.app("azahar", Category.EMULATOR)
        repository.resolve(gbaduo) // success
        next = ResolveResult.Failure(ResolutionError.RateLimited(clock + Duration.ofMinutes(40)))
        repository.resolve(azahar)
        assertEquals(2, calls.size)

        repository.forgetFailures()
        next = ResolveResult.Success(Resolution("2127.1", "u"))
        repository.resolve(gbaduo) // still cached
        assertEquals(2, calls.size)
        repository.resolve(azahar) // asked again despite the reset being 40 minutes away
        assertEquals(3, calls.size)
        assertEquals(ReleaseInfo.Resolved(Resolution("2127.1", "u")), repository.releases.value["azahar"])
    }

    @Test
    fun aForgottenFailurePublishesLoadingWhileResolving() = runTest {
        val seen = mutableListOf<ReleaseInfo?>()
        lateinit var repo: ReleaseRepository
        repo = ReleaseRepository(
            resolveSource = { seen += repo.releases.value["gbaduo"]; next },
            now = { clock },
        )
        next = ResolveResult.Failure(ResolutionError.RateLimited(clock + Duration.ofMinutes(40)))
        repo.resolve(gbaduo)
        repo.forgetFailures()
        next = ResolveResult.Success(Resolution("v1.0.6", "u"))
        repo.resolve(gbaduo)
        assertEquals(listOf(ReleaseInfo.Loading, ReleaseInfo.Loading), seen)
        assertEquals(ReleaseInfo.Resolved(Resolution("v1.0.6", "u")), repo.releases.value["gbaduo"])
    }

    @Test
    fun rateLimitWaitsForTheReset() = runTest {
        next = ResolveResult.Failure(ResolutionError.RateLimited(clock + Duration.ofMinutes(20)))
        repository.resolve(gbaduo)
        clock += Duration.ofMinutes(10)
        repository.resolve(gbaduo)
        assertEquals(1, calls.size)
        clock += Duration.ofMinutes(11)
        repository.resolve(gbaduo)
        assertEquals(2, calls.size)
    }
}
