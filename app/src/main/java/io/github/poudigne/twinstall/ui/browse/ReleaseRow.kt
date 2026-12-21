package io.github.poudigne.twinstall.ui.browse

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.release.ResolutionError
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "v1.0.6 · Dec 6 · 11.8 MB": the parts the source provided, in that order. */
fun releaseSummary(
    resolution: Resolution,
    zone: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zone),
    locale: Locale = Locale.getDefault(),
): String = listOfNotNull(
    resolution.version,
    resolution.publishedAt?.let { releaseDate(it, zone, today, locale) },
    resolution.sizeBytes?.let(::formatSize),
).joinToString(" · ")

private fun releaseDate(at: Instant, zone: ZoneId, today: LocalDate, locale: Locale): String {
    val date = at.atZone(zone).toLocalDate()
    val pattern = if (date.year == today.year) "MMM d" else "MMM d, yyyy"
    return DateTimeFormatter.ofPattern(pattern, locale).format(date)
}

/** Decimal megabytes, like the system storage screens: "4.2 MB", "12 MB" (rounded from 10 MB), "850 KB". */
fun formatSize(bytes: Long): String = when {
    bytes >= 10_000_000 -> "${(bytes + 500_000) / 1_000_000} MB"
    bytes >= 1_000_000 -> String.format(Locale.ROOT, "%.1f MB", bytes / 1_000_000.0)
    else -> "${maxOf(1, bytes / 1_000)} KB"
}

/** The plain-words explanation of a resolution failure (release-resolution spec). */
@StringRes
fun resolutionErrorMessage(error: ResolutionError): Int = when (error) {
    ResolutionError.Offline -> R.string.release_error_offline
    is ResolutionError.Unreachable -> R.string.release_error_unreachable
    is ResolutionError.RateLimited -> if (error.resetAt != null) R.string.release_error_rate_limited_until else R.string.release_error_rate_limited
    ResolutionError.NoMatchingApk -> R.string.release_error_no_apk
    ResolutionError.PageChanged -> R.string.release_error_page_changed
    ResolutionError.ManualDownload -> R.string.release_download_from
}

/**
 * Under the app's name in the details: its latest release, a spinner while checking, or why it
 * failed. A download page app is never resolved: "Download from <host>" (release-resolution spec).
 */
@Composable
fun ReleaseRow(app: CatalogApp, release: ReleaseInfo?, modifier: Modifier = Modifier) {
    val tagged = modifier.testTag("release-${app.id}")
    val page = app.source as? AppSource.Page
    if (page != null) {
        Text(stringResource(R.string.release_download_from, page.host), style = MaterialTheme.typography.bodyMedium, modifier = tagged)
        return
    }
    when (release) {
        null, ReleaseInfo.Loading -> Row(tagged, verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Text(
                stringResource(R.string.release_checking),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        is ReleaseInfo.Resolved -> Text(
            stringResource(R.string.release_latest, releaseSummary(release.resolution)),
            style = MaterialTheme.typography.bodyMedium,
            modifier = tagged,
        )
        is ReleaseInfo.Failed -> {
            val error = release.error
            val text = when (error) {
                is ResolutionError.Unreachable -> stringResource(resolutionErrorMessage(error), sourceLabel(app.source).value)
                is ResolutionError.RateLimited -> error.resetAt?.let { reset ->
                    stringResource(resolutionErrorMessage(error), DateTimeFormatter.ofPattern("HH:mm").format(reset.atZone(ZoneId.systemDefault())))
                } ?: stringResource(resolutionErrorMessage(error))
                else -> stringResource(resolutionErrorMessage(error))
            }
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = tagged)
        }
    }
}
