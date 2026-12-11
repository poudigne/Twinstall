package io.github.poudigne.twinstall

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.poudigne.twinstall.catalog.CatalogViewModel
import io.github.poudigne.twinstall.ui.home.HomeScreen
import io.github.poudigne.twinstall.ui.home.catalogStatusLine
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
                val catalogViewModel: CatalogViewModel = viewModel(factory = CatalogViewModel.Factory)
                val catalogState by catalogViewModel.state.collectAsStateWithLifecycle()
                HomeScreen(
                    versionName = BuildConfig.VERSION_NAME,
                    catalogStatus = catalogStatusLine(catalogState),
                )
            }
        }
    }
}
