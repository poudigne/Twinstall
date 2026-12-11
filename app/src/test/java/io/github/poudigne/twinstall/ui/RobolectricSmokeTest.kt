package io.github.poudigne.twinstall.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Proves Compose UI tests run on the JVM with Robolectric (catalog-browsing-ui task 2.1). */
@RunWith(RobolectricTestRunner::class)
class RobolectricSmokeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun rendersComposeContent() {
        compose.setContent { Text("Hello Duo") }
        compose.onNodeWithText("Hello Duo").assertIsDisplayed()
    }
}
