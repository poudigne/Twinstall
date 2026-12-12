package io.github.poudigne.twinstall.catalog

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * The canonical platform values (catalog-format spec, "Canonical ... platform values"). `schema.json`
 * lists the same ids; `PlatformTest` keeps the two in sync. Display names are string resources.
 */
enum class Platform(val id: String) {
    GB("gb"), GBC("gbc"), GBA("gba"), NDS("nds"), N3DS("3ds"), NES("nes"), SNES("snes"), N64("n64"),
    GAMECUBE("gamecube"), WII("wii"), WIIU("wiiu"), SWITCH("switch"),
    PS1("ps1"), PS2("ps2"), PS3("ps3"), PS4("ps4"), PSP("psp"), VITA("vita"),
    XBOX("xbox"), XBOX360("xbox360"), GENESIS("genesis"), DREAMCAST("dreamcast"), ARCADE("arcade"),
    PC("pc"), ANDROID("android"),
    ;

    companion object {
        private val byId = entries.associateBy { it.id }
        fun fromId(id: String): Platform? = byId[id]
    }
}

/** Decodes `platforms`, dropping values this app version doesn't know (catalog-sync spec, "Tolerant parsing"). */
object PlatformListSerializer : KSerializer<List<Platform>> {
    private val delegate = ListSerializer(String.serializer())
    override val descriptor: SerialDescriptor = delegate.descriptor
    override fun deserialize(decoder: Decoder): List<Platform> =
        decoder.decodeSerializableValue(delegate).mapNotNull(Platform::fromId).distinct()
    override fun serialize(encoder: Encoder, value: List<Platform>) =
        encoder.encodeSerializableValue(delegate, value.map { it.id })
}

/** An entry's status on the Retroid Pocket Duo (catalog-format spec, "Compatibility statuses"). */
@Serializable(with = CompatibilityStatusSerializer::class)
enum class CompatibilityStatus(val id: String) {
    PLAYABLE("playable"),
    WORKING("working"),
    UNTESTED("untested"),
    BROKEN("broken"),
}

/** Unknown statuses count as untested, so newer catalogs never break this app version. */
object CompatibilityStatusSerializer : KSerializer<CompatibilityStatus> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("CompatibilityStatus", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): CompatibilityStatus {
        val id = decoder.decodeString()
        return CompatibilityStatus.entries.firstOrNull { it.id == id } ?: CompatibilityStatus.UNTESTED
    }
    override fun serialize(encoder: Encoder, value: CompatibilityStatus) = encoder.encodeString(value.id)
}

/** Compatibility on the Duo; a missing one is untested. */
@Serializable
data class Compatibility(
    val status: CompatibilityStatus = CompatibilityStatus.UNTESTED,
    /** The release tag it was tested with. */
    val testedVersion: String? = null,
    val note: String? = null,
)
