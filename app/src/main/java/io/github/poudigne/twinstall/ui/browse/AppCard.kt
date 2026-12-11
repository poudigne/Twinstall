package io.github.poudigne.twinstall.ui.browse

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.DualScreen

/** Height reserved for the dual-screen badge (taller than the badge itself). */
private val BadgeSlotHeight = 28.dp

/** Tile colors for the letter placeholder, picked from the app id so they stay stable. */
private val PlaceholderColors = listOf(
    Color(0xFF4A3F7A), Color(0xFF2F5D57), Color(0xFF6B3E4E), Color(0xFF3D5578), Color(0xFF6A5A2E),
)

/**
 * The app's icon, or a tile with the first letter of its name while the icon loads, when it
 * fails, or when the catalog entry has none.
 */
@Composable
fun AppIcon(app: CatalogApp, size: Dp, modifier: Modifier = Modifier) {
    var loaded by remember(app.icon) { mutableStateOf(false) }
    val shape = RoundedCornerShape(size * 0.22f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (loaded) Color.Transparent else PlaceholderColors[Math.floorMod(app.id.hashCode(), PlaceholderColors.size)]),
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded) {
            Text(
                text = app.name.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.testTag("icon-letter-${app.id}"),
            )
        }
        if (app.icon != null) {
            AsyncImage(
                model = app.icon,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onSuccess = { loaded = true },
                onError = { loaded = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * One app in the grid. Focus draws a thick border; A (gamepad), D-pad center, Enter and taps
 * all trigger [onClick]. [onFocused] lets the details follow focus.
 */
@Composable
fun AppCard(
    app: CatalogApp,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    download: DownloadState? = null,
    installed: Boolean = false,
    hasUpdate: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .testTag("card-${app.id}")
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                shape = shape,
            )
            // Gamepad A isn't handled by `clickable` on every device: map it explicitly.
            .onPreviewKeyEvent {
                if (it.key != Key.ButtonA) return@onPreviewKeyEvent false
                if (it.type == KeyEventType.KeyUp) onClick()
                true
            }
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            // Recent Compose makes `clickable` unfocusable in touch mode, but the controller-first
            // UI must show focus from launch, before any key is pressed.
            .focusProperties { canFocus = true }
            .clickable(onClick = onClick),
    ) {
    Column(
        Modifier.fillMaxWidth().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppIcon(app, size = 64.dp)
        Text(
            text = app.name,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            // Always reserve two lines, so one- and two-line names give cards the same height.
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        // Fixed slot for the badge, present or not, so every card has the same height. While an
        // install job runs, its progress takes the badge's place.
        Box(Modifier.height(BadgeSlotHeight), contentAlignment = Alignment.Center) {
            if (download != null && download !is DownloadState.Failed) {
                CardProgress(app.id, download)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    DualScreenBadge(app.dualScreen)
                    if (installed && InstalledBadgePlacement == BadgePlacement.BESIDE_CHIP) StatusMark(app.id, hasUpdate)
                }
            }
        }
    }
        if (installed && InstalledBadgePlacement == BadgePlacement.CORNER) {
            StatusMark(app.id, hasUpdate, Modifier.align(Alignment.TopEnd).padding(10.dp))
        }
    }
}

/** Where the installed mark goes: still to be chosen (task 2.3), so both placements stay for now. */
internal enum class BadgePlacement { BESIDE_CHIP, CORNER }

internal var InstalledBadgePlacement = BadgePlacement.BESIDE_CHIP

/** The installed mark, or the update mark when [hasUpdate] (app-tracking spec, "Update mark on cards"). */
@Composable
private fun StatusMark(appId: String, hasUpdate: Boolean, modifier: Modifier = Modifier) {
    if (hasUpdate) UpdateMark(appId, modifier) else InstalledMark(appId, modifier)
}

/**
 * An up arrow in a filled circle: the installed app has an update. Same size as the installed
 * mark, in the primary color so it stands apart from it.
 */
@Composable
fun UpdateMark(appId: String, modifier: Modifier = Modifier) {
    val fill = MaterialTheme.colorScheme.primary
    val arrow = MaterialTheme.colorScheme.onPrimary
    val description = stringResource(R.string.badge_update)
    Canvas(
        modifier
            .size(22.dp)
            .semantics { contentDescription = description }
            .testTag("update-$appId"),
    ) {
        drawCircle(fill)
        val stroke = Stroke(width = size.width * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cx = size.width / 2
        drawLine(arrow, Offset(cx, size.height * 0.74f), Offset(cx, size.height * 0.28f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        val head = Path().apply {
            moveTo(size.width * 0.31f, size.height * 0.46f)
            lineTo(cx, size.height * 0.27f)
            lineTo(size.width * 0.69f, size.height * 0.46f)
        }
        drawPath(head, arrow, style = stroke)
    }
}

/**
 * A small check in a filled circle: the app is installed (app-install spec, "Installed badge on
 * cards"). Discreet, but readable without focusing the card.
 */
@Composable
fun InstalledMark(appId: String, modifier: Modifier = Modifier) {
    val fill = MaterialTheme.colorScheme.secondary
    val check = MaterialTheme.colorScheme.onSecondary
    val description = stringResource(R.string.badge_installed)
    Canvas(
        modifier
            .size(22.dp)
            .semantics { contentDescription = description }
            .testTag("installed-$appId"),
    ) {
        drawCircle(fill)
        val path = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.52f)
            lineTo(size.width * 0.44f, size.height * 0.68f)
            lineTo(size.width * 0.73f, size.height * 0.36f)
        }
        drawPath(path, check, style = Stroke(width = size.width * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** "Queued", "42 %" or "Installing…" over a thin progress bar (app-install spec). */
@Composable
private fun CardProgress(appId: String, download: DownloadState) {
    Column(
        Modifier.fillMaxWidth().testTag("card-progress-$appId"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(downloadStateText(download), style = MaterialTheme.typography.labelSmall, maxLines = 1, color = MaterialTheme.colorScheme.secondary)
        val barModifier = Modifier.fillMaxWidth().height(3.dp)
        when (download) {
            is DownloadState.Downloading -> download.percent?.let { percent ->
                LinearProgressIndicator(progress = { percent / 100f }, modifier = barModifier)
            } ?: LinearProgressIndicator(barModifier)
            DownloadState.Installing -> LinearProgressIndicator(barModifier)
            else -> LinearProgressIndicator(progress = { 0f }, modifier = barModifier)
        }
    }
}

@Composable
private fun DualScreenBadge(dualScreen: DualScreen) {
    val (text, strong) = when (dualScreen) {
        DualScreen.NATIVE -> stringResource(R.string.badge_dual_screen_native) to true
        DualScreen.OPTIONAL -> stringResource(R.string.badge_dual_screen_optional) to false
        DualScreen.NONE -> return
    }
    val shape = RoundedCornerShape(50)
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        color = if (strong) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.secondary,
        modifier = Modifier
            .clip(shape)
            .then(
                if (strong) {
                    Modifier.background(MaterialTheme.colorScheme.secondary)
                } else {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.secondary, shape)
                },
            )
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
