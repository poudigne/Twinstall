package io.github.poudigne.twinstall.ui.browse

import org.junit.Assert.assertEquals
import org.junit.Test

class VersionLabelTest {
    @Test
    fun formatsVersionName() {
        assertEquals("Version 0.1.0", versionLabel("0.1.0"))
    }

    @Test
    fun trimsWhitespace() {
        assertEquals("Version 1.2.3", versionLabel(" 1.2.3 "))
    }

    @Test
    fun handlesMissingVersion() {
        assertEquals("Version unknown", versionLabel(null))
        assertEquals("Version unknown", versionLabel(""))
    }
}
