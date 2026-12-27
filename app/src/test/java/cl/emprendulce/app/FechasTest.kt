package cl.emprendulce.app

import cl.emprendulce.app.datos.modelos.Ahora
import cl.emprendulce.app.datos.modelos.Resumen
import cl.emprendulce.app.util.Fechas
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Pruebas de las fechas: cómo se leen del servidor y cómo se muestran. */
class FechasTest {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }

    /** El servidor puede mandar la fecha como número (milisegundos): se lee igual. */
    @Test
    fun leeFechaComoNumero() {
        val a = json.decodeFromString<Ahora>("""{"por_aceptar":2,"aceptar_antes":1798210800000}""")
        assertEquals(Instant.ofEpochMilli(1798210800000), a.aceptarAntes)
        assertEquals(2, a.porAceptar)
    }

    /** También como texto con zona horaria. */
    @Test
    fun leeFechaComoTextoConZona() {
        val a = json.decodeFromString<Ahora>("""{"aceptar_antes":"2026-12-25T14:30:00-03:00"}""")
        assertEquals(Instant.parse("2026-12-25T17:30:00Z"), a.aceptarAntes)
    }

    /** Texto sin zona: se toma como hora de Chile. */
    @Test
    fun leeFechaSinZonaComoHoraDeChile() {
        val a = json.decodeFromString<Ahora>("""{"aceptar_antes":"2026-12-25 14:30:00"}""")
        assertEquals("14:30", Fechas.hora(a.aceptarAntes!!))
    }

    /** null o algo que no es fecha no bota la pantalla: queda en null. */
    @Test
    fun fechaRaraQuedaEnNull() {
        assertNull(json.decodeFromString<Ahora>("""{"aceptar_antes":null}""").aceptarAntes)
        assertNull(json.decodeFromString<Ahora>("""{"aceptar_antes":"ayer"}""").aceptarAntes)
    }

    /** Un resumen completo como el del microservicio de Pedidos se lee sin errores (y los campos nuevos se ignoran). */
    @Test
    fun leeResumenCompleto() {
        val r = json.decodeFromString<Resumen>(
            """{"ahora":{"por_aceptar":1,"aceptar_antes":null,"preparando":2,"listos":0,"para_hoy":3},
               "dias":[{"dia":"2026-12-25","pedidos":4}],"masPedidos":[{"nombre":"Torta tres leches","unidades":7}],
               "proximas":[{"codigo":"ED-20512","estado":"pagado","tipo_entrega":"retiro","entrega_programada":"2026-12-26T11:00:00-03:00","clienta":"Camila"}],
               "campoNuevo":true}"""
        )
        assertEquals(3, r.ahora.paraHoy)
        assertEquals("Camila", r.proximas.first().clienta)
        assertEquals("retiro", r.proximas.first().tipoEntrega)
    }

    /** "Hoy", "Mañana" u otro día, en la hora de Santiago. */
    @Test
    fun muestraDiaYHora() {
        val chile = ZoneId.of("America/Santiago")
        val hoy = LocalDate.of(2026, 12, 25)
        assertEquals("Hoy 11:00", Fechas.diaYHora(hoy.atTime(11, 0).atZone(chile).toInstant(), hoy))
        assertEquals("Mañana 09:30", Fechas.diaYHora(hoy.plusDays(1).atTime(9, 30).atZone(chile).toInstant(), hoy))
    }

    /** El saludo de Inicio: día con mayúscula y mes en minúscula. */
    @Test
    fun muestraHoyLargo() {
        val dia = ZonedDateTime.of(2026, 12, 25, 10, 0, 0, 0, ZoneId.of("America/Santiago"))
        assertEquals("Viernes 25 de diciembre", Fechas.hoyLargo(dia))
    }

    /** Montos cortos de los gráficos y montos grandes con punto de miles. */
    @Test
    fun montos() {
        assertEquals("620 mil", cl.emprendulce.app.util.Plata.corto(620_000))
        assertEquals("1,05 M", cl.emprendulce.app.util.Plata.corto(1_050_000))
        assertEquals("2 M", cl.emprendulce.app.util.Plata.corto(2_000_000))
        assertEquals("950", cl.emprendulce.app.util.Plata.corto(950))
        assertEquals("$3.420.000", cl.emprendulce.app.util.Plata.formato(3_420_000L))
        assertEquals("- $1.999", cl.emprendulce.app.util.Plata.formato(-1999))
    }
}
