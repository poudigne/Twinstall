package io.github.poudigne.twinstall

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.poudigne.twinstall.ui.browse.BrowseActions
import io.github.poudigne.twinstall.ui.browse.BrowseCategory
import io.github.poudigne.twinstall.ui.browse.BrowseScreen
import io.github.poudigne.twinstall.ui.browse.BrowseViewModel
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app theme is always dark, so the system bars must use light icons whatever
        // the system's light or dark setting is. The default "auto" style follows the system
        // setting, which gives dark icons on our dark background.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            TwinstallTheme {
                val viewModel: BrowseViewModel = viewModel(factory = BrowseViewModel.Factory)
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val actions = remember(viewModel) {
                    object : BrowseActions {
                        override fun selectCategory(category: BrowseCategory) = viewModel.selectCategory(category)
                        override fun nextCategory() = viewModel.nextCategory()
                        override fun previousCategory() = viewModel.previousCategory()
                        override fun openSearch() = viewModel.openSearch()
                        override fun setQuery(query: String) = viewModel.setQuery(query)
                        override fun closeSearch() = viewModel.closeSearch()
                        override fun select(appId: String) = viewModel.select(appId)
                        override fun openUrl(url: String) = openInBrowser(url)
                    }
                }
                BrowseScreen(state = state, versionName = BuildConfig.VERSION_NAME, actions = actions)
            }
        }
    }

    private fun openInBrowser(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, getString(R.string.details_no_browser, url), Toast.LENGTH_LONG).show()
        }
    }
}
