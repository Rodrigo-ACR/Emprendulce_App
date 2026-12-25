package cl.emprendulce.app.datos.modelos

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

/**
 * Lee una fecha venga como venga del servidor:
 * - número (milisegundos desde 1970),
 * - texto con zona ("2026-12-25T11:00:00-03:00" o "...Z"),
 * - texto sin zona ("2026-12-25T11:00:00", se toma como hora de Chile).
 * Si no se entiende, queda en null en vez de botar la pantalla.
 */
object FechaFlexible : KSerializer<Instant?> {
    override val descriptor = PrimitiveSerialDescriptor("FechaFlexible", PrimitiveKind.STRING)

    private val chile = ZoneId.of("America/Santiago")

    /** Esta parte revisa qué forma trae el valor y lo convierte a un instante. */
    override fun deserialize(decoder: Decoder): Instant? {
        val elemento = (decoder as? JsonDecoder)?.decodeJsonElement() ?: return null
        if (elemento is JsonNull || elemento !is JsonPrimitive) return null
        elemento.longOrNull?.let { return Instant.ofEpochMilli(it) }
        val texto = elemento.contentOrNull?.trim()?.replace(' ', 'T') ?: return null
        return runCatching { OffsetDateTime.parse(texto).toInstant() }
            .recoverCatching { Instant.parse(texto) }
            .recoverCatching { LocalDateTime.parse(texto).atZone(chile).toInstant() }
            .getOrNull()
    }

    /** La app nunca manda fechas al servidor con este formato, pero se deja como texto ISO. */
    override fun serialize(encoder: Encoder, value: Instant?) {
        encoder.encodeString(value?.toString() ?: "")
    }
}
