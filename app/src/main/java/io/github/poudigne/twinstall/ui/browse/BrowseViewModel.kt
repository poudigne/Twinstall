package io.github.poudigne.twinstall.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.poudigne.twinstall.BuildConfig
import io.github.poudigne.twinstall.TwinstallApplication
import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.apps.InstalledApps
import io.github.poudigne.twinstall.apps.PrimaryAction
import io.github.poudigne.twinstall.apps.primaryAction
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.CatalogSync
import io.github.poudigne.twinstall.catalog.isDownloadPage
import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.install.InstallManager
import io.github.poudigne.twinstall.release.ResolveResult
import io.github.poudigne.twinstall.tracking.TrackedInstall
import io.github.poudigne.twinstall.selfupdate.SelfUpdate
import io.github.poudigne.twinstall.selfupdate.SelfUpdateState
import io.github.poudigne.twinstall.settings.UpdateChannel
import io.github.poudigne.twinstall.selfupdate.withoutSelf
import io.github.poudigne.twinstall.tracking.InstallRecognizer
import io.github.poudigne.twinstall.tracking.SkippedUpdates
import io.github.poudigne.twinstall.tracking.TrackedInstalls
import io.github.poudigne.twinstall.tracking.updateAvailable
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.release.ReleaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.time.Instant
import kotlinx.coroutines.FlowPreview

data class BrowseUiState(
    val catalogState: CatalogState = CatalogState(),
    val category: BrowseCategory = BrowseCategory.ALL,
    val query: String = "",
    val searchOpen: Boolean = false,
    /** Apps of the selected category matching the query, in catalog order. */
    val visibleApps: List<CatalogApp> = emptyList(),
    /** The app whose details are shown: follows grid focus, or the first visible app. */
    val selectedApp: CatalogApp? = null,
    /** Latest release info per app id, for the apps resolved so far (release-resolution spec). */
    val releases: Map<String, ReleaseInfo> = emptyMap(),
    /** Installed catalog apps by package name (app-install spec). */
    val installed: Map<String, InstalledApp> = emptyMap(),
    /** Install jobs by app id: queued, downloading, installing or failed. */
    val downloads: Map<String, DownloadState> = emptyMap(),
    /** What Twinstall installed, by package name (app-tracking spec). */
    val tracked: Map<String, TrackedInstall> = emptyMap(),
    /** Skipped releases (their tags) by package name (app-tracking spec, "Skip this version"). */
    val skipped: Map<String, String> = emptyMap(),
    /** About's "Check for updates": running, and when it last finished (self-update spec). */
    val selfCheck: SelfCheck = SelfCheck(),
    /** Twinstall's update channel (self-update spec). */
    val selfChannel: UpdateChannel = UpdateChannel.STABLE,
) {
    val selectedRelease: ReleaseInfo? get() = selectedApp?.let { releases[it.id] }

    /** Twinstall's own update status, for About and the Start legend (self-update spec). */
    val selfUpdate: SelfUpdateState
        get() = SelfUpdateState(
            release = releases[SelfUpdate.ID],
            download = downloads[SelfUpdate.ID],
            checking = selfCheck.checking,
            checkedAt = selfCheck.checkedAt,
            channel = selfChannel,
        )

    /** What A does for [app] right now. A skipped update leaves Open. */
    fun actionFor(app: CatalogApp): PrimaryAction {
        val action = primaryAction(installed[app.packageName], releases[app.id], downloads[app.id], tracked[app.packageName], app.versionNamePattern, app.isDownloadPage)
        return if (action == PrimaryAction.UPDATE && isSkipped(app)) PrimaryAction.OPEN else action
    }

    /** The tag of [app]'s latest release, once resolved. */
    fun latestTag(app: CatalogApp): String? = (releases[app.id] as? ReleaseInfo.Resolved)?.resolution?.version

    /** How many installed catalog apps have an update (the Installed tab's count). */
    val updateCount: Int
        get() = catalogState.catalog?.apps.orEmpty().count(::hasUpdate)

    /** Whether [app] is installed and has an update the user didn't skip (app-tracking spec); false while unknown. */
    fun hasUpdate(app: CatalogApp): Boolean = newerRelease(app) && !isSkipped(app)

    /** Whether [app] has an update and the user skipped exactly that release. */
    fun isSkipped(app: CatalogApp): Boolean =
        newerRelease(app) && skipped[app.packageName]?.let { it == latestTag(app) } == true

    private fun newerRelease(app: CatalogApp): Boolean {
        val installedApp = installed[app.packageName] ?: return false
        val latest = (releases[app.id] as? ReleaseInfo.Resolved)?.resolution
        return updateAvailable(installedApp, tracked[app.packageName], latest, app.versionNamePattern) == true
    }

    enum class Phase { LOADING, NO_CATALOG, READY }

    val phase: Phase
        get() = when {
            catalogState.catalog != null -> Phase.READY
            catalogState.sync == CatalogSync.LOADING -> Phase.LOADING
            else -> Phase.NO_CATALOG
        }
}

/** About's "Check for updates": whether one is running, and when the last one finished. */
data class SelfCheck(val checking: Boolean = false, val checkedAt: Instant? = null)

/**
 * Browser state: the catalog from [catalogState] plus category, search and selection.
 * Refreshes the catalog once when created (once per launch). The selected app's latest release is
 * resolved through [releaseRepository] once the selection settles for [resolveDelayMs].
 */
@OptIn(FlowPreview::class)
class BrowseViewModel(
    catalogState: StateFlow<CatalogState>,
    private val releaseRepository: ReleaseRepository? = null,
    resolveDelayMs: Long = 300,
    private val installedApps: InstalledApps? = null,
    private val installManager: InstallManager? = null,
    private val trackedInstalls: TrackedInstalls? = null,
    private val skippedUpdates: SkippedUpdates? = null,
    downloads: StateFlow<Map<String, DownloadState>>? = installManager?.states,
    /** Twinstall's update channel; a change looks its latest release up again (self-update spec). */
    private val selfChannel: StateFlow<UpdateChannel> = MutableStateFlow(UpdateChannel.STABLE),
    /** Records releases installed elsewhere, recognized by their APK's SHA-256 (app-tracking spec). */
    private val recognizer: InstallRecognizer? = null,
    refresh: suspend () -> Unit,
) : ViewModel() {
    private val category = MutableStateFlow(BrowseCategory.ALL)
    private val query = MutableStateFlow("")
    private val searchOpen = MutableStateFlow(false)
    private val selectedId = MutableStateFlow<String?>(null)
    private val selfCheck = MutableStateFlow(SelfCheck())

    private data class Status(
        val releases: Map<String, ReleaseInfo>,
        val installed: Map<String, InstalledApp>,
        val downloads: Map<String, DownloadState>,
        val tracked: Map<String, TrackedInstall>,
        val skipped: Map<String, String>,
    )

    private val status = combine(
        releaseRepository?.releases ?: MutableStateFlow(emptyMap()),
        installedApps?.installed ?: MutableStateFlow(emptyMap()),
        downloads ?: MutableStateFlow(emptyMap()),
        trackedInstalls?.records ?: MutableStateFlow(emptyMap()),
        skippedUpdates?.skipped ?: MutableStateFlow(emptyMap()),
        ::Status,
    )

    val uiState: StateFlow<BrowseUiState> =
        combine(catalogState, category, query, searchOpen, selectedId) { catalog, category, query, searchOpen, selectedId ->
            BrowseUiState(catalogState = catalog.withoutSelf(), category = category, query = query, searchOpen = searchOpen, selectedApp = null)
                .copy(visibleApps = emptyList()) to selectedId
        }.combine(status) { (shownBase, selectedId), status ->
            // Broken entries are hidden unless installed (catalog-browsing spec, "Broken entries hidden"),
            // before anything else, so tabs, search, counts and selection agree.
            val base = shownBase.copy(catalogState = shownBase.catalogState.withoutHiddenBroken(status.installed.keys))
            val withStatus = base.copy(
                releases = status.releases,
                installed = status.installed,
                downloads = status.downloads,
                tracked = status.tracked,
                skipped = status.skipped,
            )
            val visible = filterApps(
                base.catalogState.catalog?.apps.orEmpty(),
                base.category,
                base.query,
                installedPackages = status.installed.keys,
                hasUpdate = withStatus::hasUpdate,
            )
            val selected = resolveSelection(selectedId, visible)
            withStatus.copy(visibleApps = visible, selectedApp = visible.firstOrNull { it.id == selected })
        }.combine(selfCheck) { state, check -> state.copy(selfCheck = check) }
            .combine(selfChannel) { state, channel -> state.copy(selfChannel = channel) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, BrowseUiState(catalogState = catalogState.value))

    init {
        viewModelScope.launch { refresh() }
        // Twinstall's own latest release, from its hard-coded source (self-update spec).
        if (releaseRepository != null) {
            viewModelScope.launch { releaseRepository.resolve(selfApp()) }
            // A channel change looks up again at once, so About and the Start legend follow it.
            viewModelScope.launch {
                selfChannel.drop(1).collect { channel ->
                    launch { releaseRepository.resolve(SelfUpdate.app(channel), force = true) }
                }
            }
        }
        if (installedApps != null) {
            viewModelScope.launch {
                catalogState.map { state -> state.catalog?.apps.orEmpty().map { it.packageName }.toSet() }
                    .distinctUntilChanged()
                    .collect { refreshInstalledAndPrune(it) }
            }
        }
        if (releaseRepository != null && installedApps != null) {
            // Installed apps are looked up at launch and whenever the installed set changes (after a
            // refresh on resume, an install or an uninstall), so update marks need no focus
            // (app-tracking spec). The repository's cache keeps repeats free.
            viewModelScope.launch {
                combine(catalogState, installedApps.installed) { catalog, installed ->
                    // Download page apps are never looked up (release-resolution spec).
                    catalog.catalog?.apps.orEmpty().filter { it.packageName in installed && !it.isDownloadPage }
                }.distinctUntilChanged().collect { apps ->
                    apps.forEach { app -> launch { releaseRepository.resolve(app) } }
                }
            }
        }
        if (recognizer != null) {
            // An installed app without a valid record whose latest release publishes a SHA-256:
            // hash its APK once and record the release when it matches (app-tracking spec, "Latest
            // release recognized by its hash"). The records flow then updates its mark.
            val attempted = mutableSetOf<Triple<String, Long, String>>()
            viewModelScope.launch {
                status.collect { status ->
                    for (app in uiState.value.catalogState.catalog?.apps.orEmpty()) {
                        val installed = status.installed[app.packageName] ?: continue
                        val latest = (status.releases[app.id] as? ReleaseInfo.Resolved)?.resolution ?: continue
                        if (latest.sha256 == null) continue
                        val record = status.tracked[app.packageName]
                        if (record != null && TrackedInstalls.isValid(record, installed)) continue
                        if (!attempted.add(Triple(app.packageName, installed.versionCode, latest.version))) continue
                        launch { recognizer.recognize(app, installed, record, latest) }
                    }
                }
            }
        }
        if (releaseRepository != null) {
            viewModelScope.launch {
                uiState.map { it.selectedApp }.filterNotNull().distinctUntilChanged()
                    .let { if (resolveDelayMs > 0) it.debounce(resolveDelayMs) else it }
                    .collect { app -> launch { releaseRepository.resolve(app) } }
            }
        }
    }

    fun selectCategory(value: BrowseCategory) = category.update { value }
    fun nextCategory() = category.update { it.next() }
    fun previousCategory() = category.update { it.previous() }

    fun openSearch() = searchOpen.update { true }
    fun setQuery(value: String) = query.update { value }

    /** Closing the search also clears the query (catalog-browsing spec, "Close search"). */
    fun closeSearch() {
        searchOpen.value = false
        query.value = ""
    }

    fun select(appId: String) = selectedId.update { appId }

    /** Queues [app]'s latest release for download and install (app-install spec). */
    fun install(app: CatalogApp) {
        val manager = installManager ?: return
        viewModelScope.launch {
            // Usually cached; resolves again if the result expired since the details showed it.
            val result = releaseRepository?.resolve(app) as? ResolveResult.Success ?: return@launch
            manager.request(app, result.resolution)
        }
    }

    /** About's "Check for updates": looks up Twinstall's latest release again, ignoring the cache. */
    fun checkSelf() {
        val repository = releaseRepository ?: return
        if (selfCheck.value.checking) return
        selfCheck.update { it.copy(checking = true) }
        viewModelScope.launch {
            val started = System.nanoTime()
            try {
                repository.resolve(selfApp(), force = true)
            } finally {
                // Keep "Checking…" readable even when GitHub answers at once (not modified).
                val elapsedMs = (System.nanoTime() - started) / 1_000_000
                if (elapsedMs < MIN_CHECK_MS) delay(MIN_CHECK_MS - elapsedMs)
                selfCheck.value = SelfCheck(checking = false, checkedAt = Instant.now())
            }
        }
    }

    /**
     * The GitHub token was saved or cleared: forgets failed lookups (a rate limit included) and looks
     * up again, with the new token, the apps that need it now: Twinstall itself, the installed apps
     * and the selected app (release-resolution spec, "Token change rechecks failed lookups").
     * Successes stay cached, so they cost no request.
     */
    fun tokenChanged() {
        val repository = releaseRepository ?: return
        repository.forgetFailures()
        val state = uiState.value
        val installed = installedApps?.installed?.value.orEmpty()
        val apps = state.catalogState.catalog?.apps.orEmpty()
            .filter { it.packageName in installed && !it.isDownloadPage } + listOfNotNull(state.selectedApp)
        (listOf(selfApp()) + apps).distinctBy { it.id }.forEach { app ->
            viewModelScope.launch { repository.resolve(app) }
        }
    }

    private fun selfApp(): CatalogApp = SelfUpdate.app(selfChannel.value)

    /** Cancels [app]'s queued or running download. */
    fun cancel(app: CatalogApp) {
        installManager?.cancel(app.id)
    }

    /** Skips [app]'s latest release (the menu's "Skip"), or offers it again when [skip] is false. */
    fun skipUpdate(app: CatalogApp, skip: Boolean) {
        val store = skippedUpdates ?: return
        store.set(app.packageName, if (skip) uiState.value.latestTag(app) ?: return else null)
    }

    /** Re-reads installed versions, e.g. when Twinstall returns to the foreground. */
    fun refreshInstalled() {
        if (installedApps != null) viewModelScope.launch { refreshInstalledAndPrune(null) }
    }

    /**
     * Re-reads installed versions ([packages], or the current catalog's), then drops tracking records
     * and skips of the checked apps that were uninstalled or replaced. Does nothing without a catalog:
     * an empty check would look like "nothing installed" (app-tracking spec, "Records survive restarts").
     */
    private suspend fun refreshInstalledAndPrune(packages: Collection<String>?) {
        val apps = installedApps ?: return
        val list = packages ?: currentPackages()
        if (list.isEmpty()) return
        val result = apps.refresh(list)
        trackedInstalls?.prune(result.checked, result.installed)
        skippedUpdates?.prune(result.checked, result.installed.keys)
    }

    private fun currentPackages(): List<String> = uiState.value.catalogState.catalog?.apps.orEmpty().map { it.packageName }

    companion object {
        /** The shortest time About shows "Checking…" after "Check for updates". */
        const val MIN_CHECK_MS = 600L

        val Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as TwinstallApplication
                val repository = application.catalogRepository
                BrowseViewModel(
                    repository.state,
                    application.releaseRepository,
                    installedApps = application.installedApps,
                    installManager = application.installManager,
                    trackedInstalls = application.trackedInstalls,
                    skippedUpdates = application.skippedUpdates,
                    selfChannel = application.settings.updateChannel,
                    recognizer = application.installRecognizer,
                    refresh = repository::refresh,
                )
            }
        }
    }
}
