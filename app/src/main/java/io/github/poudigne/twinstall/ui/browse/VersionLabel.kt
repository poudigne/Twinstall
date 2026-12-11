package io.github.poudigne.twinstall.ui.browse

/** Text shown under the app name, e.g. "Version 0.1.0". */
fun versionLabel(versionName: String?): String =
    if (versionName.isNullOrBlank()) "Version unknown" else "Version ${versionName.trim()}"
