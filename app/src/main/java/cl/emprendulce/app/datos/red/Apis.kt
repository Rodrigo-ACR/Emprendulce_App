package cl.emprendulce.app.datos.red

import cl.emprendulce.app.datos.modelos.Alergeno
import cl.emprendulce.app.datos.modelos.CambiarVisible
import cl.emprendulce.app.datos.modelos.CambioEstado
import cl.emprendulce.app.datos.modelos.Categoria
import cl.emprendulce.app.datos.modelos.EdicionProducto
import cl.emprendulce.app.datos.modelos.FormProducto
import cl.emprendulce.app.datos.modelos.FormTienda
import cl.emprendulce.app.datos.modelos.IdCreado
import cl.emprendulce.app.datos.modelos.NuevoCerrado
import cl.emprendulce.app.datos.modelos.ProductoPanel
import cl.emprendulce.app.datos.modelos.Tienda
import cl.emprendulce.app.datos.modelos.PedidoPanel
import cl.emprendulce.app.datos.modelos.RespuestaSesion
import cl.emprendulce.app.datos.modelos.RespuestaVerificar
import cl.emprendulce.app.datos.modelos.Resumen
import cl.emprendulce.app.datos.modelos.UsuarioVista
import cl.emprendulce.app.datos.modelos.Verificar
import retrofit2.Response
import cl.emprendulce.app.datos.modelos.AjusteStock
import cl.emprendulce.app.datos.modelos.FormInsumo
import cl.emprendulce.app.datos.modelos.MermaHoy
import cl.emprendulce.app.datos.modelos.ResumenInventario
import cl.emprendulce.app.datos.modelos.StockNuevo
import cl.emprendulce.app.datos.modelos.PackMerma
import cl.emprendulce.app.datos.modelos.PedidoPacks
import cl.emprendulce.app.datos.modelos.ProduccionHoy
import cl.emprendulce.app.datos.modelos.ResumenGanancias
import cl.emprendulce.app.datos.modelos.Tanda
import cl.emprendulce.app.datos.modelos.VistaPreviaPacks
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.PUT
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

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

/** Microservicio de Producción (a través del BFF): producción del día y Merma Cero. Solo la app. */
interface ApiProduccion {

    /** Lo que hay que hornear hoy, con la sugerencia según los mismos días anteriores. */
    @GET("produccion/hoy")
    suspend fun hoy(): ProduccionHoy

    /** Guarda unidades y "listo" de un producto (también lo agrega si no estaba). */
    @PUT("produccion/hoy/{productoId}")
    suspend fun guardar(@Path("productoId") productoId: String, @Body tanda: Tanda): Response<Unit>

    /** Quita un producto agregado a mano. */
    @DELETE("produccion/hoy/{productoId}")
    suspend fun quitar(@Path("productoId") productoId: String): Response<Unit>

    /** Marca todo lo de hoy como listo. */
    @POST("produccion/hoy/listo")
    suspend fun todoListo(): Response<Unit>

    /** Kilos salvados, productos y packs de los últimos 7 días. */
    @GET("merma/hoy")
    suspend fun mermaHoy(): MermaHoy

    /** Cómo quedarían los packs (no guarda nada). */
    @POST("merma/vista-previa")
    suspend fun vistaPrevia(@Body pedido: PedidoPacks): VistaPreviaPacks

    /** Publica los packs: quedan a la venta en la web. */
    @POST("merma/packs")
    suspend fun publicar(@Body pedido: PedidoPacks): PackMerma

    /** Saca de la venta los packs que quedan. */
    @DELETE("merma/packs/{id}")
    suspend fun retirar(@Path("id") id: String): Response<Unit>

    /** Ventas, comisión y ganancia de un mes ("2026-12"; null = el actual). */
    @GET("ganancias")
    suspend fun ganancias(@Query("mes") mes: String?): ResumenGanancias

    /** Insumos con el aviso de los que se están acabando. */
    @GET("inventario")
    suspend fun inventario(): ResumenInventario

    /** Agrega un insumo. */
    @POST("inventario")
    suspend fun crearInsumo(@Body f: FormInsumo): IdCreado

    /** Edita un insumo. */
    @PUT("inventario/{id}")
    suspend fun editarInsumo(@Path("id") id: String, @Body f: FormInsumo): Response<Unit>

    /** Suma o resta al stock. */
    @POST("inventario/{id}/ajuste")
    suspend fun ajustarInsumo(@Path("id") id: String, @Body a: AjusteStock): StockNuevo

    /** Borra un insumo. */
    @DELETE("inventario/{id}")
    suspend fun eliminarInsumo(@Path("id") id: String): Response<Unit>
}

/** Microservicio de Catálogo (a través del BFF): productos y Mi tienda, las mismas rutas del panel web. */
interface ApiCatalogo {

    /** Perfil público de una pastelería (lo que ve la clienta). */
    @GET("pastelerias/{slug}")
    suspend fun perfilPublico(@Path("slug") slug: String): cl.emprendulce.app.datos.modelos.PerfilPublico

    /** Detalle público de un producto, con tamaños y alérgenos. */
    @GET("catalogo/productos/{id}")
    suspend fun detallePublico(@Path("id") id: String): cl.emprendulce.app.datos.modelos.DetallePublico

    /** Categorías (Tortas, Kuchen...). Pública. */
    @GET("catalogo/categorias")
    suspend fun categorias(): List<Categoria>

    /** Alérgenos para marcar en los productos. Pública. */
    @GET("catalogo/alergenos")
    suspend fun alergenos(): List<Alergeno>

    /** Mis productos (también los pausados). */
    @GET("catalogo/panel/productos")
    suspend fun productos(): List<ProductoPanel>

    /** Un producto mío para editar. */
    @GET("catalogo/panel/productos/{id}")
    suspend fun producto(@Path("id") id: String): EdicionProducto

    /** Crea un producto. */
    @POST("catalogo/panel/productos")
    suspend fun crear(@Body f: FormProducto): IdCreado

    /** Edita un producto mío. */
    @PUT("catalogo/panel/productos/{id}")
    suspend fun editar(@Path("id") id: String, @Body f: FormProducto): Response<Unit>

    /** Muestra o pausa un producto en la tienda. */
    @PATCH("catalogo/panel/productos/{id}/visible")
    suspend fun visible(@Path("id") id: String, @Body c: CambiarVisible): Response<Unit>

    /** Elimina un producto (deja de verse; los pedidos viejos lo siguen mostrando). */
    @DELETE("catalogo/panel/productos/{id}")
    suspend fun eliminar(@Path("id") id: String): Response<Unit>

    /** Mi tienda. */
    @GET("catalogo/panel/tienda")
    suspend fun tienda(): Tienda

    /** Guarda Mi tienda y la devuelve como quedó. */
    @PUT("catalogo/panel/tienda")
    suspend fun guardarTienda(@Body f: FormTienda): Tienda

    /** Agrega un período cerrado. */
    @POST("catalogo/panel/tienda/cerrados")
    suspend fun agregarCerrado(@Body c: NuevoCerrado): Tienda

    /** Borra un período cerrado. */
    @DELETE("catalogo/panel/tienda/cerrados/{id}")
    suspend fun borrarCerrado(@Path("id") id: String): Tienda
}

/** Avisos al celular y su historial (microservicio Notificaciones, por el BFF). */
interface ApiNotificaciones {

    /** Registra o renueva este celular. */
    @POST("notificaciones/dispositivos")
    suspend fun registrar(@Body d: cl.emprendulce.app.datos.modelos.DispositivoPush): Response<Unit>

    /** Quita este celular (al cerrar sesión). */
    @POST("notificaciones/dispositivos/quitar")
    suspend fun quitar(@Body d: cl.emprendulce.app.datos.modelos.DispositivoPush): Response<Unit>

    /** Los últimos 50 avisos. */
    @GET("notificaciones/avisos")
    suspend fun historial(): cl.emprendulce.app.datos.modelos.HistorialAvisos

    /** Marca todos como leídos. */
    @POST("notificaciones/avisos/leidas")
    suspend fun marcarLeidas(): Response<Unit>
}

/** Miga, la asistente (microservicio Miga, por el BFF). Todo pide sesión. */
interface ApiMiga {

    /** Saludo, sugerencias y mensajes que quedan hoy. */
    @GET("miga/inicio")
    suspend fun inicio(): cl.emprendulce.app.datos.modelos.InicioMiga

    /** Le escribe a Miga. */
    @POST("miga/mensaje")
    suspend fun mensaje(@Body m: cl.emprendulce.app.datos.modelos.MensajeMiga): cl.emprendulce.app.datos.modelos.RespuestaMiga

    /** Empieza una conversación nueva (Miga olvida lo anterior). */
    @DELETE("miga/contexto")
    suspend fun nuevaConversacion(): Response<Unit>
}
