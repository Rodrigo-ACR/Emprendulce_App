package cl.emprendulce.app.datos.red

import cl.emprendulce.app.datos.modelos.CambioEstado
import cl.emprendulce.app.datos.modelos.PedidoPanel
import cl.emprendulce.app.datos.modelos.RespuestaSesion
import cl.emprendulce.app.datos.modelos.RespuestaVerificar
import cl.emprendulce.app.datos.modelos.Resumen
import cl.emprendulce.app.datos.modelos.UsuarioVista
import cl.emprendulce.app.datos.modelos.Verificar
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Microservicio de Usuarios (a través del BFF): sesión y verificación en dos pasos. */
interface ApiUsuarios {

    /** Quién soy y si este ingreso ya pasó los dos pasos. */
    @GET("usuarios/yo")
    suspend fun yo(): UsuarioVista

    /** Después de la contraseña: dice si hace falta el código de 6 números. */
    @POST("usuarios/sesion")
    suspend fun sesion(): RespuestaSesion

    /** Revisa el código. Si se pidió confiar en el dispositivo, el BFF deja una cookie por 30 días. */
    @POST("usuarios/dos-pasos/verificar")
    suspend fun verificar(@Body datos: Verificar): RespuestaVerificar

    /** Pide un código nuevo (el servidor solo deja cada 30 segundos). */
    @POST("usuarios/dos-pasos/reenviar")
    suspend fun reenviar(): Response<Unit>

    /** Cierra este ingreso en el servidor: el token deja de servir al tiro. */
    @POST("usuarios/salir")
    suspend fun salir(): Response<Unit>
}

/** Microservicio de Pedidos (a través del BFF): lo que ve la pastelería. */
interface ApiPedidos {

    /** Resumen del día: pedidos por aceptar, en preparación, listos y próximas entregas. */
    @GET("pedidos/panel/resumen")
    suspend fun resumen(): Resumen

    /** Los pedidos de la pastelería, del más urgente al terminado (los últimos 100). */
    @GET("pedidos/panel")
    suspend fun tablero(): List<PedidoPanel>

    /** Mueve un pedido al siguiente paso. Si se rechaza uno pagado, Pedidos devuelve la plata a la clienta. */
    @PATCH("pedidos/panel/{codigo}/estado")
    suspend fun cambiarEstado(@Path("codigo") codigo: String, @Body cambio: CambioEstado): Response<Unit>
}
