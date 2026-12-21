package io.github.poudigne.twinstall.catalog

import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Parses catalog documents leniently: unknown fields are ignored and unusable entries are
 * skipped one by one, so a single bad or newer-format entry never hides the rest of the catalog.
 * Whole-document problems (not JSON, missing header fields, newer schema) are reported as results.
 */
object CatalogParser {
    /** Highest `schemaVersion` this app understands. */
    const val SUPPORTED_SCHEMA_VERSION = 1

    sealed interface Result {
        data class Success(val catalog: Catalog) : Result

        /** The document can't be used at all. */
        data class Invalid(val reason: String) : Result

        /** The catalog uses a newer format; Twinstall must be updated to read it. */
        data class UnsupportedSchema(val schemaVersion: Int) : Result
    }

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): Result {
        val root = try {
            json.parseToJsonElement(text) as? JsonObject
        } catch (e: SerializationException) {
            null
        } ?: return Result.Invalid("not a JSON object")

        val schemaVersion = root["schemaVersion"]?.primitiveOrNull()?.intOrNull
            ?: return Result.Invalid("missing schemaVersion")
        if (schemaVersion > SUPPORTED_SCHEMA_VERSION) return Result.UnsupportedSchema(schemaVersion)

        val updatedAt = root["updatedAt"]?.primitiveOrNull()?.contentOrNull?.let {
            try {
                Instant.parse(it)
            } catch (e: DateTimeParseException) {
                null
            }
        } ?: return Result.Invalid("missing or invalid updatedAt")

        val entries = root["apps"] as? JsonArray ?: return Result.Invalid("missing apps")
        val apps = entries.mapNotNull { entry ->
            try {
                json.decodeFromJsonElement(CatalogApp.serializer(), entry).takeIf { it.isUsable() }
            } catch (e: SerializationException) {
                null
            } catch (e: IllegalArgumentException) {
                null
            }
        }
        return Result.Success(
            Catalog(
                schemaVersion = schemaVersion,
                updatedAt = updatedAt,
                apps = apps,
                skippedEntries = entries.size - apps.size,
            ),
        )
    }

    private fun kotlinx.serialization.json.JsonElement.primitiveOrNull() =
        try {
            jsonPrimitive
        } catch (e: IllegalArgumentException) {
            null
        }

    /** Only a page source may omit the package name; patterns must compile. */
    private fun CatalogApp.isUsable(): Boolean = try {
        if (packageName.isBlank() && source !is AppSource.Page) return false
        when (val s = source) {
            is AppSource.Page -> Unit
            is AppSource.GitHub -> Pattern.compile(s.assetPattern)
            is AppSource.Html -> {
                Pattern.compile(s.apkPattern)
                if (Pattern.compile(s.versionPattern).matcher("").groupCount() < 1) return false
            }
        }
        true
    } catch (e: PatternSyntaxException) {
        false
    }
}
