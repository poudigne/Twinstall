package io.github.poudigne.twinstall

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.Display
import android.view.InputDevice
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.poudigne.twinstall.apps.PrimaryAction
import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.dualscreen.DetailsPresentation
import io.github.poudigne.twinstall.dualscreen.SecondScreen
import io.github.poudigne.twinstall.dualscreen.SecondScreenDetails
import io.github.poudigne.twinstall.dualscreen.presentationDisplay
import io.github.poudigne.twinstall.install.InstallNotifications
import io.github.poudigne.twinstall.install.InstallPermissionDialog
import io.github.poudigne.twinstall.install.InstallPermissionGate
import androidx.core.app.NotificationManagerCompat
import io.github.poudigne.twinstall.settings.SettingsActions
import io.github.poudigne.twinstall.settings.SettingsUiState
import io.github.poudigne.twinstall.selfupdate.SelfUpdate
import io.github.poudigne.twinstall.settings.StartDialog
import io.github.poudigne.twinstall.settings.StartMenuState
import io.github.poudigne.twinstall.ui.browse.AppMenuState
import io.github.poudigne.twinstall.updates.UpdateSchedule
import io.github.poudigne.twinstall.ui.browse.uninstallIntent
import io.github.poudigne.twinstall.ui.browse.BrowseActions
import io.github.poudigne.twinstall.ui.browse.BrowseCategory
import io.github.poudigne.twinstall.ui.browse.BrowseScreen
import io.github.poudigne.twinstall.ui.browse.BrowseViewModel
import io.github.poudigne.twinstall.ui.browse.RightStickState
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: BrowseViewModel by viewModels { BrowseViewModel.Factory }

    /** Non-null while details are shown on a second display (dual-screen spec). */
    private var secondScreen by mutableStateOf<SecondScreen?>(null)
    private var presentation: DetailsPresentation? = null

    /**
     * Installs wait here for the "install unknown apps" permission. The waiting app is saved, since
     * the system may restart Twinstall when the setting changes.
     */
    private val permissionGate = InstallPermissionGate(
        canInstall = { packageManager.canRequestPackageInstalls() },
        start = { appId -> catalogApp(appId)?.let(::startInstall) },
    )
    private var askedForNotifications = false
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        // Denied is fine: downloads still run, just without a notification.
    }
    private val installManager get() = (application as TwinstallApplication).installManager

    /** The right stick, which scrolls the shown details (see dispatchGenericMotionEvent). */
    private val rightStick = RightStickState()

    private val actions = object : BrowseActions {
        override fun selectCategory(category: BrowseCategory) = viewModel.selectCategory(category)
        override fun nextCategory() = viewModel.nextCategory()
        override fun previousCategory() = viewModel.previousCategory()
        override fun openSearch() = viewModel.openSearch()
        override fun setQuery(query: String) = viewModel.setQuery(query)
        override fun closeSearch() = viewModel.closeSearch()
        override fun select(appId: String) = viewModel.select(appId)
        override fun openUrl(url: String) = openInBrowser(url)
        override fun runPrimaryAction(app: CatalogApp) = this@MainActivity.runPrimaryAction(app)
        override fun uninstall(app: CatalogApp) = this@MainActivity.uninstall(app)
        override fun openApp(app: CatalogApp) = this@MainActivity.openApp(app)
        override fun skipUpdate(app: CatalogApp, skip: Boolean) = viewModel.skipUpdate(app, skip)
    }

    /** The Start menu's dialogs; the update notification can open About. */
    private val startMenu = StartMenuState()

    /** The "More options" menu, shared with the second display's "More" button. */
    private val appMenu = AppMenuState()

    private val app get() = application as TwinstallApplication
    private var notificationsEnabled by mutableStateOf(true)

    private val settingsActions = object : SettingsActions {
        override fun cycleInterval() {
            val next = app.settings.updateInterval.value.next()
            app.settings.setUpdateInterval(next)
            UpdateSchedule.apply(this@MainActivity, next)
        }

        override fun cycleChannel() {
            // The view model looks Twinstall's release up again on the new channel.
            app.settings.setUpdateChannel(app.settings.updateChannel.value.next())
        }

        override fun saveToken(token: String?) {
            app.settings.setGithubToken(token)
            viewModel.tokenChanged() // failed lookups are retried with the new token right away
        }

        override fun openNotificationSettings() {
            try {
                startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "No notification settings screen", e)
            }
        }

        override fun updateSelf() = requestInstall(selfApp())
        override fun cancelSelfUpdate() = viewModel.cancel(selfApp())
        override fun checkSelf() = viewModel.checkSelf()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionGate.restore(savedInstanceState?.getString(STATE_PENDING_INSTALL))
        if (savedInstanceState == null) handleOpenTab(intent)
        // Downloads queued before Twinstall was closed (or killed) continue.
        installManager.resume()
        // The app theme is always dark, so the system bars must use light icons whatever
        // the system's light or dark setting is. The default "auto" style follows the system
        // setting, which gives dark icons on our dark background.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            TwinstallTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                BrowseScreen(
                    state = state,
                    versionName = BuildConfig.VERSION_NAME,
                    actions = actions,
                    secondScreen = secondScreen,
                    rightStick = rightStick,
                    menu = appMenu,
                    settings = SettingsUiState(
                        interval = app.settings.updateInterval.collectAsStateWithLifecycle().value,
                        channel = app.settings.updateChannel.collectAsStateWithLifecycle().value,
                        tokenSet = app.settings.githubToken.collectAsStateWithLifecycle().value != null,
                        tokenRejected = app.settings.tokenRejected.collectAsStateWithLifecycle().value,
                        notificationsEnabled = notificationsEnabled,
                    ),
                    settingsActions = settingsActions,
                    startMenu = startMenu,
                )
                val pendingApp = permissionGate.pendingAppId?.let(::catalogApp)
                if (permissionGate.dialogShown && pendingApp != null) {
                    InstallPermissionDialog(
                        appName = pendingApp.name,
                        onOpenSettings = ::openInstallPermissionSetting,
                        onDismiss = permissionGate::dismiss,
                    )
                }
            }
        }
        // Android's install prompts, one at a time, whenever Twinstall is in front.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                installManager.confirmations.collect { pending ->
                    val next = pending.firstOrNull() ?: return@collect
                    installManager.confirmationShown(next)
                    InstallNotifications(this@MainActivity).cancelConfirmation(next.appId)
                    try {
                        startActivity(next.intent)
                    } catch (e: ActivityNotFoundException) {
                        Log.w(TAG, "No installer UI for ${next.appId}", e)
                    }
                }
            }
        }
        // Follow the second display only while started: the presentation must not outlive the
        // visible activity, so the bottom screen goes back to the system when we leave.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                presentationDisplay(this@MainActivity).collect(::useSecondDisplay)
            }
        }
    }

    /**
     * Compose gets no joystick events, so read the right stick's vertical axis here (AXIS_RZ on the
     * Retroid Pocket Duo, checked on the device). The event is never consumed: the system still
     * turns the hat and left-stick axes of the same events into D-pad keys.
     */
    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.isFromSource(InputDevice.SOURCE_JOYSTICK) && event.actionMasked == MotionEvent.ACTION_MOVE) {
            rightStick.vertical = event.getAxisValue(MotionEvent.AXIS_RZ)
        }
        return super.dispatchGenericMotionEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOpenTab(intent)
    }

    /**
     * The update notification opens Twinstall on the Installed tab (update-checks spec), or on About
     * when Twinstall itself is the only update (self-update spec).
     */
    private fun handleOpenTab(intent: Intent?) {
        if (intent?.getStringExtra(EXTRA_OPEN_TAB) == TAB_ABOUT) {
            startMenu.open = StartDialog.ABOUT
            intent.removeExtra(EXTRA_OPEN_TAB)
            return
        }
        val tab = tabToOpen(intent) ?: return
        viewModel.selectCategory(tab)
        intent?.removeExtra(EXTRA_OPEN_TAB)
    }

    override fun onResume() {
        super.onResume()
        // Apps may have been installed, updated or removed while we were away.
        viewModel.refreshInstalled()
        notificationsEnabled = NotificationManagerCompat.from(this).areNotificationsEnabled()
        // Back from the "install unknown apps" setting: continue the install if it was allowed.
        permissionGate.onResume()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PENDING_INSTALL, permissionGate.pendingAppId)
    }

    override fun onStop() {
        // Hand the bottom screen back, but keep secondScreen (scroll and screenshot position)
        // so coming back, e.g. from the homepage in the browser, lands where the user left off.
        presentation?.dismiss()
        presentation = null
        super.onStop()
    }

    private fun useSecondDisplay(display: Display?) {
        if (display != null && presentation?.display?.displayId == display.displayId) return
        presentation?.dismiss()
        presentation = null
        if (display == null) {
            secondScreen = null
            return
        }

        val screen = secondScreen?.takeIf { it.displayId == display.displayId }
            ?: SecondScreen(display.displayId)
        val shown = DetailsPresentation(this, display) {
            TwinstallTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                SecondScreenDetails(
                    state,
                    screen,
                    onOpenUrl = ::openInBrowser,
                    onPrimaryAction = ::runPrimaryAction,
                    onMore = { app -> appMenu.openFor = app.id },
                )
            }
        }
        // The system dismisses a presentation whose display goes away: fall back to one screen.
        shown.setOnDismissListener {
            if (presentation === shown) {
                presentation = null
                secondScreen = null
            }
        }
        try {
            shown.show()
        } catch (e: RuntimeException) {
            // The display vanished, or the system refused the window (e.g. Android 10 overlay
            // displays asking for WAKE_LOCK). Never crash over the second screen: use one screen.
            Log.w(TAG, "Can't show details on display ${display.displayId}, using one screen", e)
            secondScreen = null
            return
        }
        presentation = shown
        secondScreen = screen
    }

    companion object {
        const val EXTRA_OPEN_TAB = "io.github.poudigne.twinstall.OPEN_TAB"
        const val TAB_INSTALLED = "installed"
        const val TAB_ABOUT = "about"

        /** The tab an intent asks for (the update notification asks for Installed), or null. */
        fun tabToOpen(intent: Intent?): BrowseCategory? =
            if (intent?.getStringExtra(EXTRA_OPEN_TAB) == TAB_INSTALLED) BrowseCategory.INSTALLED else null
        private const val TAG = "Twinstall"
        private const val STATE_PENDING_INSTALL = "pendingInstall"
    }

    /** A, or the details' action button (app-install spec). */
    private fun runPrimaryAction(app: CatalogApp) {
        when (viewModel.uiState.value.actionFor(app)) {
            PrimaryAction.OPEN -> openApp(app)
            PrimaryAction.INSTALL, PrimaryAction.UPDATE -> requestInstall(app)
            PrimaryAction.CANCEL -> viewModel.cancel(app)
            PrimaryAction.GET_FROM_PAGE -> (app.source as? AppSource.Page)?.let { openInBrowser(it.url) }
            PrimaryAction.BUSY, PrimaryAction.UNAVAILABLE -> Unit
        }
    }

    /** Installs need "install unknown apps": explain and open the setting first if it's missing. */
    private fun requestInstall(app: CatalogApp) = permissionGate.request(app.id)

    /** Twinstall's own source, on the chosen update channel. */
    private fun selfApp(): CatalogApp = SelfUpdate.app(app.settings.updateChannel.value)

    /** A catalog app, or Twinstall's own source (self-update). */
    private fun catalogApp(appId: String): CatalogApp? =
        if (appId == SelfUpdate.ID) selfApp()
        else viewModel.uiState.value.catalogState.catalog?.apps?.firstOrNull { it.id == appId }

    private fun startInstall(app: CatalogApp) {
        // Android 13+: ask once for notifications, so downloads show progress outside the app.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedForNotifications &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            askedForNotifications = true
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.install(app)
    }

    private fun openInstallPermissionSetting() {
        permissionGate.openingSetting()
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:$packageName".toUri()))
        } catch (e: ActivityNotFoundException) {
            permissionGate.dismiss()
            Toast.makeText(this, R.string.install_permission_title, Toast.LENGTH_LONG).show()
        }
    }

    /** Android's uninstall confirmation; the outcome shows on resume, when installed apps are re-read. */
    private fun uninstall(app: CatalogApp) {
        try {
            startActivity(uninstallIntent(app.packageName))
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No uninstaller for ${app.packageName}", e)
        }
    }

    private fun openApp(app: CatalogApp) {
        val launch = packageManager.getLaunchIntentForPackage(app.packageName)
        if (launch == null) {
            Toast.makeText(this, getString(R.string.open_failed, app.name), Toast.LENGTH_LONG).show()
            return
        }
        startActivity(launch)
    }

    private fun openInBrowser(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, getString(R.string.details_no_browser, url), Toast.LENGTH_LONG).show()
        }
    }
}
