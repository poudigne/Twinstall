package io.github.poudigne.twinstall.install

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class InstallPermissionTest {
    @get:Rule
    val compose = createComposeRule()

    private var allowed = false
    private val started = mutableListOf<String>()
    private val gate = InstallPermissionGate(canInstall = { allowed }, start = { started += it })

    @Test
    fun withoutThePermissionTheDialogShowsAndTheInstallContinuesOnceAllowed() {
        gate.request("gbaduo")
        assertTrue(gate.dialogShown)
        assertTrue(started.isEmpty())

        // A: the setting opens. Coming back without allowing keeps waiting.
        gate.openingSetting()
        gate.onResume()
        assertTrue(started.isEmpty())
        assertEquals("gbaduo", gate.pendingAppId)

        allowed = true
        gate.onResume()
        assertEquals(listOf("gbaduo"), started)
        assertNull(gate.pendingAppId)
        gate.onResume()
        assertEquals(1, started.size)
    }

    @Test
    fun withThePermissionItStartsAtOnceAndBCancels() {
        allowed = true
        gate.request("gbaduo")
        assertFalse(gate.dialogShown)
        assertEquals(listOf("gbaduo"), started)

        allowed = false
        gate.request("retrods")
        gate.dismiss()
        allowed = true
        gate.onResume()
        assertEquals(listOf("gbaduo"), started)
    }

    @Test
    fun aOpensTheSettingFromTheDialog() {
        var opened = 0
        compose.setContent {
            TwinstallTheme { InstallPermissionDialog("GBADuo", onOpenSettings = { opened++ }, onDismiss = {}) }
        }
        compose.onNodeWithTag("permission-open").assertIsFocused()
        compose.onNode(isDialog()).assertExists()
        compose.onNodeWithTag("permission-open").performKeyInput { pressKey(Key.ButtonA) }
        compose.runOnIdle { assertEquals(1, opened) }
    }
}
