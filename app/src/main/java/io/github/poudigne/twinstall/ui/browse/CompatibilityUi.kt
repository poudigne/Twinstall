package io.github.poudigne.twinstall.ui.browse

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.Compatibility
import io.github.poudigne.twinstall.catalog.CompatibilityStatus
import io.github.poudigne.twinstall.catalog.Platform

/** The display name of [platform] (catalog-format spec, "Canonical ... platform values"). */
@StringRes
fun platformLabel(platform: Platform): Int = when (platform) {
    Platform.GB -> R.string.platform_gb
    Platform.GBC -> R.string.platform_gbc
    Platform.GBA -> R.string.platform_gba
    Platform.NDS -> R.string.platform_nds
    Platform.N3DS -> R.string.platform_3ds
    Platform.NES -> R.string.platform_nes
    Platform.SNES -> R.string.platform_snes
    Platform.N64 -> R.string.platform_n64
    Platform.GAMECUBE -> R.string.platform_gamecube
    Platform.WII -> R.string.platform_wii
    Platform.WIIU -> R.string.platform_wiiu
    Platform.SWITCH -> R.string.platform_switch
    Platform.PS1 -> R.string.platform_ps1
    Platform.PS2 -> R.string.platform_ps2
    Platform.PS3 -> R.string.platform_ps3
    Platform.PS4 -> R.string.platform_ps4
    Platform.PSP -> R.string.platform_psp
    Platform.VITA -> R.string.platform_vita
    Platform.XBOX -> R.string.platform_xbox
    Platform.XBOX360 -> R.string.platform_xbox360
    Platform.GENESIS -> R.string.platform_genesis
    Platform.DREAMCAST -> R.string.platform_dreamcast
    Platform.ARCADE -> R.string.platform_arcade
    Platform.PC -> R.string.platform_pc
    Platform.ANDROID -> R.string.platform_android
}

@StringRes
fun compatibilityLabel(status: CompatibilityStatus): Int = when (status) {
    CompatibilityStatus.PLAYABLE -> R.string.compat_playable
    CompatibilityStatus.WORKING -> R.string.compat_working
    CompatibilityStatus.UNTESTED -> R.string.compat_untested
    CompatibilityStatus.BROKEN -> R.string.compat_broken
}

/** Amber for "working": the theme has no warning color. */
private val Amber = Color(0xFFFFC857)

/**
 * The card's compatibility pill (catalog-browsing spec, "Platform and compatibility shown"):
 * filled, so it reads over the card's icon; untested is neutral with an outline.
 */
@Composable
fun CompatibilityBadge(appId: String, status: CompatibilityStatus, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    val (fill, content) = when (status) {
        CompatibilityStatus.PLAYABLE -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.onSecondary
        CompatibilityStatus.WORKING -> Amber to Color(0xFF2A1F00)
        CompatibilityStatus.BROKEN -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.onError
        // Solid, so it stays readable where it overlaps the icon.
        CompatibilityStatus.UNTESTED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = stringResource(compatibilityLabel(status)),
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        color = content,
        modifier = modifier
            .testTag("compat-$appId")
            .clip(shape)
            .background(fill)
            .then(if (status == CompatibilityStatus.UNTESTED) Modifier.border(1.dp, content, shape) else Modifier)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** "Game Boy Advance · Game Boy Color", or null when [app] has no platforms. */
@Composable
fun platformsLine(app: CatalogApp): String? =
    app.platforms.takeIf { it.isNotEmpty() }?.map { stringResource(platformLabel(it)) }?.joinToString(" · ")

/** The details' "Compatibility on the Duo" section body: status and tested version, then the note. */
@Composable
fun CompatibilityDetails(appId: String, compatibility: Compatibility) {
    Column(Modifier.testTag("compat-details-$appId")) {
        val headline = if (compatibility.status == CompatibilityStatus.UNTESTED) {
            stringResource(R.string.compat_untested_details)
        } else {
            stringResource(compatibilityLabel(compatibility.status)) +
                (compatibility.testedVersion?.let { " · " + stringResource(R.string.compat_tested_with, it) } ?: "")
        }
        Text(headline, style = MaterialTheme.typography.bodyLarge)
        compatibility.note?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
        }
    }
}
