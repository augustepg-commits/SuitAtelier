package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.TallerBackupPayload
import com.example.data.local.GastoEntity
import com.example.data.local.ManualOrderLineInput
import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.local.RecetaItemEntity
import com.example.data.remote.CloudBackupRepository
import com.example.data.remote.WebStoreRepository
import com.example.data.repository.AcabadoColor
import com.example.data.repository.BinanceConfig
import com.example.data.repository.CategoriaProducto
import com.example.data.repository.CuentaNacionalConfig
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.OpcionesCatalogoConfig
import com.example.data.repository.PagoMovilConfig
import com.example.data.repository.TallerConfig
import com.example.data.repository.TallerRepository
import com.example.data.repository.defaultMetodosCobroConfig
import com.example.data.repository.defaultOpcionesCatalogoConfig
import com.example.notifications.WebOrderNotificationHelper
import com.example.notifications.WebOrdersSyncScheduler
import com.example.util.AvisoEstadoWhatsApp
import com.example.util.BcvEuroRateService
import com.example.util.TipoMensajeEstadoPedido
import com.example.util.WorkshopLocationHelper
import com.example.util.copiarImagenProducto
import com.example.util.eliminarArchivoImagenSiExiste
import com.example.util.formatearNumero
import com.example.util.generarMensajeCambioEstadoPedido
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TallerDestination(val titulo: String) {
    INVENTARIO("Inventario"),
    PEDIDOS("Pedidos"),
    PRODUCTOS("Productos"),
    ESTADISTICAS("Estadísticas"),
    VENTAS_CONCRETADAS("Ventas concretadas"),
    CONFIGURACION("Configuración"),
    RESPALDO("Respaldo y datos")
}

enum class PedidosSubVista {
    MENU,
    CREAR,
    PENDIENTES,
    PEDIDO_WEB
}

data class SnackbarEvent(
    val id: Long,
    val message: String,
    val isError: Boolean = false,
    val actionLabel: String? = null,
    val undoDeletePending: Pair<PedidoEntity, List<PedidoItemEntity>>? = null
)

private data class LocalUiControlState(
    val vistaActual: TallerDestination = TallerDestination.PEDIDOS,
    val pedidosSubVista: PedidosSubVista = PedidosSubVista.PENDIENTES,
    val mensajeEstado: String = "Listo. Tus datos se respaldan en tu cuenta de Google.",
    val esErrorMensaje: Boolean = false,
    val snackbarEvent: SnackbarEvent? = null,
    val nextSnackbarId: Long = 1L,
    val materialAEditar: MaterialEntity? = null,
    val productoAEditar: ProductoEntity? = null,
    val recetaInicialEdicion: Map<Int, String> = emptyMap(),
    val pedidoDetalle: PedidoEntity? = null,
    val pedidoAEditar: PedidoEntity? = null,
    val pedidoNotasTarget: PedidoEntity? = null,
    val pedidoWhatsAppTarget: PedidoEntity? = null,
    val avisoWhatsAppPendiente: AvisoEstadoWhatsApp? = null,
    val respaldoPendienteConfirmar: TallerBackupPayload? = null,
    val esRespaldoPendienteDeNube: Boolean = false,
    val ocupadoRespaldo: Boolean = false,
    val consultandoTasaBcv: Boolean = false,
    val obteniendoUbicacionTaller: Boolean = false
)

data class TallerUiState(
    val nombreTaller: String = "Giulia Modistería",
    val simboloMoneda: String = "$",
    val telefonoTaller: String = "",
    val latitudTaller: Double? = null,
    val longitudTaller: Double? = null,
    val direccionTaller: String = "",
    val tieneUbicacionTaller: Boolean = false,
    val obteniendoUbicacionTaller: Boolean = false,
    val metodosCobro: MetodosCobroConfig = defaultMetodosCobroConfig(),
    val opcionesCatalogo: OpcionesCatalogoConfig = defaultOpcionesCatalogoConfig(),
    val consultandoTasaBcv: Boolean = false,
    val materiales: List<MaterialEntity> = emptyList(),
    val productos: List<ProductoEntity> = emptyList(),
    val recetas: List<RecetaItemEntity> = emptyList(),
    val pedidosPendientes: List<PedidoEntity> = emptyList(),
    val ventasConcretadas: List<PedidoEntity> = emptyList(),
    val todosLosItems: List<PedidoItemEntity> = emptyList(),
    val itemsPorPedido: Map<Int, List<PedidoItemEntity>> = emptyMap(),
    val gastos: List<GastoEntity> = emptyList(),
    val vistaActual: TallerDestination = TallerDestination.PEDIDOS,
    val pedidosSubVista: PedidosSubVista = PedidosSubVista.PENDIENTES,
    val mensajeEstado: String = "Listo. Tus datos se respaldan en tu cuenta de Google.",
    val esErrorMensaje: Boolean = false,
    val snackbarEvent: SnackbarEvent? = null,
    val materialAEditar: MaterialEntity? = null,
    val productoAEditar: ProductoEntity? = null,
    val recetaInicialEdicion: Map<Int, String> = emptyMap(),
    val pedidoDetalle: PedidoEntity? = null,
    val pedidoAEditar: PedidoEntity? = null,
    val pedidoNotasTarget: PedidoEntity? = null,
    val pedidoWhatsAppTarget: PedidoEntity? = null,
    val avisoWhatsAppPendiente: AvisoEstadoWhatsApp? = null,
    val respaldoPendienteConfirmar: TallerBackupPayload? = null,
    val esRespaldoPendienteDeNube: Boolean = false,
    val ocupadoRespaldo: Boolean = false,
    val cloudState: CloudBackupUiState = CloudBackupUiState(),
    val webStoreState: WebStoreUiState = WebStoreUiState()
)

class TallerViewModel(
    private val appContext: Context,
    private val repository: TallerRepository,
    cloudBackupRepository: CloudBackupRepository?,
    webStoreRepository: WebStoreRepository?,
    currentUserId: String?,
    userEmail: String?,
    defaultWebBaseUrl: String
) : ViewModel() {
    val esModoInvitado: Boolean = cloudBackupRepository == null || currentUserId.isNullOrBlank()

    private val controlState = MutableStateFlow(
        LocalUiControlState(
            mensajeEstado = if (esModoInvitado) {
                "Modo invitado. Todo se guarda en este teléfono."
            } else {
                "Listo. Tus datos se respaldan en tu cuenta de Google."
            }
        )
    )

    private val dataFlow1 = combine(
        repository.config,
        repository.materiales,
        repository.productos,
        repository.recetas,
        repository.metodosCobro
    ) { config, materiales, productos, recetas, metodosCobro ->
        DataSlice1(config, materiales, productos, recetas, metodosCobro)
    }

    private val dataFlow2 = combine(
        repository.pedidosPendientes,
        repository.ventasConcretadas,
        repository.todosLosItemsDePedidos,
        repository.gastos,
        repository.opcionesCatalogo
    ) { pendientes, concretadas, items, gastos, opcionesCatalogo ->
        DataSlice2(pendientes, concretadas, items, gastos, opcionesCatalogo)
    }

    private fun emitirMensaje(
        msg: String,
        esError: Boolean = false,
        actionLabel: String? = null,
        undoDeletePending: Pair<PedidoEntity, List<PedidoItemEntity>>? = null
    ) {
        controlState.update { current ->
            val id = current.nextSnackbarId
            current.copy(
                mensajeEstado = msg,
                esErrorMensaje = esError,
                nextSnackbarId = id + 1L,
                snackbarEvent = SnackbarEvent(
                    id = id,
                    message = msg,
                    isError = esError,
                    actionLabel = actionLabel,
                    undoDeletePending = undoDeletePending
                )
            )
        }
    }

    fun consumirSnackbar(id: Long) {
        controlState.update { current ->
            if (current.snackbarEvent?.id == id) current.copy(snackbarEvent = null) else current
        }
    }

    private val fingerprintFlow = combine(dataFlow1, dataFlow2) { d1, d2 ->
        CloudBackupCoordinator.fingerprintDeDatos(
            config = d1.config,
            materiales = d1.materiales,
            productos = d1.productos,
            recetas = d1.recetas,
            pedidos = d2.pedidosPendientes + d2.ventasConcretadas,
            items = d2.todosLosItems,
            metodosCobro = d1.metodosCobro,
            gastos = d2.gastos,
            opcionesCatalogo = d2.opcionesCatalogo
        )
    }

    private val cloudCoordinator: CloudBackupCoordinator? =
        if (cloudBackupRepository != null && !currentUserId.isNullOrBlank()) {
            CloudBackupCoordinator(
                scope = viewModelScope,
                repository = repository,
                cloudRepository = cloudBackupRepository,
                currentUserId = currentUserId,
                userEmail = userEmail,
                fingerprintFlow = fingerprintFlow,
                onStatusMessage = { msg, esError ->
                    emitirMensaje(msg, esError)
                },
                onCloudPayloadForRestore = { payload ->
                    controlState.update {
                        it.copy(
                            respaldoPendienteConfirmar = payload,
                            esRespaldoPendienteDeNube = true,
                            esErrorMensaje = false
                        )
                    }
                }
            )
        } else {
            null
        }

    private val catalogFingerprintFlow = combine(
        dataFlow1,
        repository.opcionesCatalogo
    ) { d1, opcionesCatalogo ->
        WebStoreCoordinator.fingerprintDeCatalogo(
            config = d1.config,
            productos = d1.productos,
            metodosCobro = d1.metodosCobro,
            opcionesCatalogo = opcionesCatalogo
        )
    }

    private val cloudStateFlow: StateFlow<CloudBackupUiState> =
        cloudCoordinator?.state ?: MutableStateFlow(
            CloudBackupUiState(
                esModoInvitado = true,
                respaldoAutomaticoActivo = false
            )
        )

    private val webStoreCoordinator: WebStoreCoordinator? =
        if (webStoreRepository != null && !currentUserId.isNullOrBlank()) {
            WebStoreCoordinator(
                scope = viewModelScope,
                repository = repository,
                webStoreRepository = webStoreRepository,
                currentUserId = currentUserId,
                defaultWebBaseUrl = defaultWebBaseUrl,
                catalogFingerprintFlow = catalogFingerprintFlow,
                onStatusMessage = { msg, esError ->
                    emitirMensaje(msg, esError)
                },
                onNewWebOrderImported = { order, pedido ->
                    WebOrderNotificationHelper.notificarNuevoPedidoWeb(
                        context = appContext,
                        pedido = pedido,
                        order = order,
                        moneda = repository.config.value.simboloMoneda
                    )
                },
                onSyncBackgroundJob = { enabled ->
                    WebOrdersSyncScheduler.syncSchedule(appContext, enabled)
                }
            )
        } else {
            null
        }

    private val webStoreStateFlow: StateFlow<WebStoreUiState> =
        webStoreCoordinator?.state ?: MutableStateFlow(WebStoreUiState())

    val uiState: StateFlow<TallerUiState> = combine(
        dataFlow1,
        dataFlow2,
        controlState,
        cloudStateFlow,
        webStoreStateFlow
    ) { d1, d2, ctrl, cloud, webStore ->
        TallerUiState(
            nombreTaller = d1.config.nombreTaller,
            simboloMoneda = d1.config.simboloMoneda,
            telefonoTaller = d1.config.telefonoTaller,
            latitudTaller = d1.config.latitudTaller,
            longitudTaller = d1.config.longitudTaller,
            direccionTaller = d1.config.direccionTaller,
            tieneUbicacionTaller = d1.config.tieneUbicacionTaller,
            obteniendoUbicacionTaller = ctrl.obteniendoUbicacionTaller,
            metodosCobro = d1.metodosCobro,
            opcionesCatalogo = d2.opcionesCatalogo,
            consultandoTasaBcv = ctrl.consultandoTasaBcv,
            materiales = d1.materiales,
            productos = d1.productos,
            recetas = d1.recetas,
            pedidosPendientes = d2.pedidosPendientes,
            ventasConcretadas = d2.ventasConcretadas,
            todosLosItems = d2.todosLosItems,
            itemsPorPedido = d2.todosLosItems.groupBy { it.pedidoId },
            gastos = d2.gastos,
            vistaActual = ctrl.vistaActual,
            pedidosSubVista = ctrl.pedidosSubVista,
            mensajeEstado = ctrl.mensajeEstado,
            esErrorMensaje = ctrl.esErrorMensaje,
            snackbarEvent = ctrl.snackbarEvent,
            materialAEditar = ctrl.materialAEditar,
            productoAEditar = ctrl.productoAEditar,
            recetaInicialEdicion = ctrl.recetaInicialEdicion,
            pedidoDetalle = ctrl.pedidoDetalle,
            pedidoAEditar = ctrl.pedidoAEditar,
            pedidoNotasTarget = ctrl.pedidoNotasTarget,
            pedidoWhatsAppTarget = ctrl.pedidoWhatsAppTarget,
            avisoWhatsAppPendiente = ctrl.avisoWhatsAppPendiente,
            respaldoPendienteConfirmar = ctrl.respaldoPendienteConfirmar,
            esRespaldoPendienteDeNube = ctrl.esRespaldoPendienteDeNube,
            ocupadoRespaldo = ctrl.ocupadoRespaldo,
            cloudState = cloud,
            webStoreState = webStore
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TallerUiState(
            nombreTaller = repository.config.value.nombreTaller,
            simboloMoneda = repository.config.value.simboloMoneda,
            telefonoTaller = repository.config.value.telefonoTaller,
            latitudTaller = repository.config.value.latitudTaller,
            longitudTaller = repository.config.value.longitudTaller,
            direccionTaller = repository.config.value.direccionTaller,
            tieneUbicacionTaller = repository.config.value.tieneUbicacionTaller,
            metodosCobro = repository.metodosCobro.value,
            opcionesCatalogo = repository.opcionesCatalogo.value,
            mensajeEstado = if (esModoInvitado) {
                "Modo invitado. Todo se guarda en este teléfono."
            } else {
                "Listo. Tus datos se respaldan en tu cuenta de Google."
            },
            cloudState = if (esModoInvitado) {
                CloudBackupUiState(
                    esModoInvitado = true,
                    respaldoAutomaticoActivo = false
                )
            } else {
                CloudBackupUiState(
                    esModoInvitado = false,
                    userEmail = userEmail,
                    respaldoAutomaticoActivo = repository.esRespaldoAutomaticoActivo()
                )
            },
            webStoreState = webStoreStateFlow.value
        )
    )

    init {
        if (cloudCoordinator != null) {
            cloudCoordinator.iniciar()
        } else {
            viewModelScope.launch {
                repository.inicializarSiVacio()
            }
        }
        webStoreCoordinator?.iniciar()
        consultarTasaEuroBcv(silencioso = true)
        viewModelScope.launch {
            runCatching { repository.limpiarComprobantesAntiguosSiAplica(maxEdadDias = 90) }
        }
    }

    fun toggleRespaldoAutomatico(activo: Boolean) {
        cloudCoordinator?.toggleRespaldoAutomatico(activo)
    }

    fun respaldarEnNubeAhora() {
        cloudCoordinator?.respaldarAhora()
    }

    fun solicitarRestaurarDesdeNube() {
        cloudCoordinator?.solicitarRestaurarDesdeNube()
    }

    fun confirmarRestaurarNubeInicial() {
        cloudCoordinator?.confirmarRestaurarNubeInicial()
    }

    fun mantenerDatosLocalesYSubir() {
        cloudCoordinator?.mantenerDatosLocalesYSubir()
    }

    fun toggleCatalogoWeb(activo: Boolean) {
        webStoreCoordinator?.toggleCatalogoWeb(activo)
    }

    fun publicarCatalogoWebAhora() {
        webStoreCoordinator?.publicarCatalogoAhora()
    }

    fun buscarPedidosWebAhora() {
        webStoreCoordinator?.buscarPedidosWebAhora()
    }

    fun actualizarDominioWebBase(nuevoDominio: String) {
        webStoreCoordinator?.actualizarDominioBase(nuevoDominio)
    }

    fun acortarEnlaceWeb() {
        webStoreCoordinator?.acortarEnlaceTienda()
    }

    fun usarEnlaceWebCompleto() {
        webStoreCoordinator?.usarEnlaceCompleto()
    }

    fun toggleColorCategoria(categoria: CategoriaProducto, colorId: String, activo: Boolean) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.conColorToggled(categoria, colorId, activo))
    }

    fun setTodosColoresCategoria(categoria: CategoriaProducto, activo: Boolean) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.conTodosColores(categoria, activo))
        val accion = if (activo) "activados" else "desactivados"
        emitirMensaje("Todos los colores de ${categoria.label} $accion.")
    }

    fun toggleGeneroCatalogo(genero: String, activo: Boolean) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.conGeneroToggled(genero, activo))
    }

    fun togglePliegueCatalogo(pliegue: String, activo: Boolean) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.conPliegueToggled(pliegue, activo))
    }

    fun guardarPrecioCategoriaGenero(categoria: CategoriaProducto, genero: String, precio: Double?) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.conPrecioCategoriaGenero(categoria, genero, precio))
    }

    fun toggleColorProducto(producto: ProductoEntity, colorId: String, activo: Boolean) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.conColorProductoToggled(producto, colorId, activo))
    }

    fun setTodosColoresProducto(producto: ProductoEntity, activo: Boolean) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.conTodosColoresProducto(producto, activo))
        val accion = if (activo) "activados" else "desactivados"
        emitirMensaje("Todos los colores de '${producto.nombre}' $accion.")
    }

    fun toggleGeneroProducto(producto: ProductoEntity, genero: String, activo: Boolean) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.conGeneroProductoToggled(producto, genero, activo))
    }

    fun togglePliegueProducto(producto: ProductoEntity, pliegue: String, activo: Boolean) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.conPliegueProductoToggled(producto, pliegue, activo))
    }

    fun actualizarPrecioProducto(producto: ProductoEntity, nuevoPrecio: Double) {
        if (!nuevoPrecio.isFinite() || nuevoPrecio <= 0.0) return
        if (kotlin.math.abs(nuevoPrecio - producto.precioVenta) < 0.0001) return
        viewModelScope.launch {
            repository.actualizarPrecioProducto(producto, nuevoPrecio)
        }
    }

    fun guardarPrecioProductoGenero(productoId: Int, genero: String, precio: Double?) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.conPrecioProductoGenero(productoId, genero, precio))
    }

    fun restablecerOpcionesProducto(producto: ProductoEntity) {
        val actual = repository.opcionesCatalogo.value
        repository.guardarOpcionesCatalogo(actual.limpiarOpcionesProducto(producto.id))
        emitirMensaje("'${producto.nombre}' volvió a usar las opciones predeterminadas.")
    }

    fun agregarColorPersonalizado(
        nombre: String,
        acabado: AcabadoColor,
        hex: String,
        productoActivar: ProductoEntity?,
        activarEnTodasCategorias: Boolean
    ): String? {
        val actual = repository.opcionesCatalogo.value
        val result = actual.conColorPersonalizadoAgregado(
            nombre = nombre,
            acabado = acabado,
            hex = hex,
            productoActivar = productoActivar,
            activarEnTodasCategorias = activarEnTodasCategorias
        )
        return result.fold(
            onSuccess = { (nuevoConfig, nuevoColor) ->
                repository.guardarOpcionesCatalogo(nuevoConfig)
                val extra = if (activarEnTodasCategorias) {
                    " y activado en todas las categorías."
                } else if (productoActivar != null) {
                    " y activado en '${productoActivar.nombre}'."
                } else {
                    "."
                }
                emitirMensaje("Color \"${nuevoColor.nombre}\" agregado$extra")
                null
            },
            onFailure = { error ->
                error.message ?: "No se pudo agregar el color."
            }
        )
    }

    fun eliminarColorPersonalizado(colorId: String) {
        val actual = repository.opcionesCatalogo.value
        val color = actual.colorPorId(colorId) ?: return
        if (!color.esPersonalizado) return
        repository.guardarOpcionesCatalogo(actual.conColorPersonalizadoEliminado(colorId))
        emitirMensaje("Color \"${color.nombre}\" eliminado del catálogo.")
    }

    fun prepararCierreSesion() {
        WebOrdersSyncScheduler.syncSchedule(appContext, false)
        webStoreCoordinator?.detener()
        cloudCoordinator?.detener()
    }

    override fun onCleared() {
        webStoreCoordinator?.detener()
        cloudCoordinator?.detener()
        super.onCleared()
    }

    fun seleccionarVista(destino: TallerDestination) {
        controlState.update {
            it.copy(
                vistaActual = destino,
                pedidosSubVista = if (destino == TallerDestination.PEDIDOS) {
                    PedidosSubVista.PENDIENTES
                } else {
                    it.pedidosSubVista
                }
            )
        }
    }

    fun seleccionarSubVistaPedidos(subVista: PedidosSubVista) {
        controlState.update { it.copy(pedidosSubVista = subVista) }
    }

    fun abrirPedidosPendientesDesdeNotificacion() {
        controlState.update {
            it.copy(
                vistaActual = TallerDestination.PEDIDOS,
                pedidosSubVista = PedidosSubVista.PENDIENTES
            )
        }
    }

    fun agregarMaterial(
        nombre: String,
        unidad: String,
        costo: Double,
        cantidad: Double,
        imagenUri: Uri?,
        stockMinimo: Double = 2.0
    ) {
        viewModelScope.launch {
            val imagenPath = if (imagenUri != null) {
                copiarImagenProducto(appContext, imagenUri) ?: ""
            } else {
                ""
            }
            repository.agregarMaterial(nombre, unidad, costo, cantidad, imagenPath, stockMinimo)
            emitirMensaje("Material '${nombre.trim()}' agregado al inventario.")
        }
    }

    fun abrirEditarMaterial(material: MaterialEntity) {
        controlState.update { it.copy(materialAEditar = material) }
    }

    fun cerrarEditarMaterial() {
        controlState.update { it.copy(materialAEditar = null) }
    }

    fun guardarMaterialEditado(
        original: MaterialEntity,
        nuevoNombre: String,
        nuevaUnidad: String,
        nuevoCosto: Double,
        nuevaCantidad: Double,
        nuevaImagenUri: Uri?,
        quitarImagen: Boolean,
        nuevoStockMinimo: Double = original.stockMinimo
    ) {
        viewModelScope.launch {
            val nuevoImagenPath = when {
                quitarImagen -> {
                    eliminarArchivoImagenSiExiste(original.imagenPath)
                    ""
                }
                nuevaImagenUri != null -> {
                    val copiada = copiarImagenProducto(appContext, nuevaImagenUri)
                    if (copiada != null) {
                        if (original.imagenPath != copiada) {
                            eliminarArchivoImagenSiExiste(original.imagenPath)
                        }
                        copiada
                    } else {
                        original.imagenPath
                    }
                }
                else -> original.imagenPath
            }
            repository.actualizarMaterial(
                original.copy(
                    nombre = nuevoNombre.trim(),
                    unidad = nuevaUnidad.trim().ifEmpty { "ud" },
                    costoUnitario = nuevoCosto,
                    cantidadDisponible = nuevaCantidad,
                    imagenPath = nuevoImagenPath,
                    stockMinimo = nuevoStockMinimo.coerceAtLeast(0.0)
                )
            )
            controlState.update { it.copy(materialAEditar = null) }
            emitirMensaje("Se actualizó '${nuevoNombre.trim()}' en el inventario.")
        }
    }

    fun eliminarMaterial(material: MaterialEntity) {
        viewModelScope.launch {
            val recetasAfectadas = repository.eliminarMaterial(material.id)
            eliminarArchivoImagenSiExiste(material.imagenPath)
            controlState.update { it.copy(materialAEditar = null) }
            emitirMensaje(
                if (recetasAfectadas > 0) {
                    "Material '${material.nombre}' eliminado del inventario y retirado de $recetasAfectadas receta(s)."
                } else {
                    "Material '${material.nombre}' eliminado del inventario."
                }
            )
        }
    }

    fun crearProducto(
        nombre: String,
        genero: String,
        precioVenta: Double,
        imagenUri: Uri?,
        itemsReceta: List<Pair<Int, Double>>
    ) {
        viewModelScope.launch {
            val imagenPath = if (imagenUri != null) {
                copiarImagenProducto(appContext, imagenUri) ?: ""
            } else {
                ""
            }
            repository.crearProductoConReceta(nombre, genero, precioVenta, itemsReceta, imagenPath)
            emitirMensaje("Producto '${nombre.trim()}' guardado con su receta.")
        }
    }

    fun abrirEditarProducto(producto: ProductoEntity) {
        viewModelScope.launch {
            val recetaGuardada = repository.obtenerRecetaDeProducto(producto.id)
            val mapa = recetaGuardada.associate {
                it.materialId to formatearNumero(it.cantidadUsada)
            }
            controlState.update {
                it.copy(
                    productoAEditar = producto,
                    recetaInicialEdicion = mapa
                )
            }
        }
    }

    fun cerrarEditarProducto() {
        controlState.update { it.copy(productoAEditar = null) }
    }

    fun guardarProductoEditado(
        original: ProductoEntity,
        nuevoNombre: String,
        nuevoGenero: String,
        nuevoPrecio: Double,
        nuevaImagenUri: Uri?,
        quitarImagen: Boolean,
        itemsReceta: List<Pair<Int, Double>>
    ) {
        viewModelScope.launch {
            val nuevoImagenPath = when {
                quitarImagen -> {
                    eliminarArchivoImagenSiExiste(original.imagenPath)
                    ""
                }
                nuevaImagenUri != null -> {
                    val copiada = copiarImagenProducto(appContext, nuevaImagenUri)
                    if (copiada != null) {
                        if (original.imagenPath != copiada) {
                            eliminarArchivoImagenSiExiste(original.imagenPath)
                        }
                        copiada
                    } else {
                        original.imagenPath
                    }
                }
                else -> original.imagenPath
            }
            repository.actualizarProductoConReceta(
                productoOriginal = original,
                nuevoNombre = nuevoNombre,
                nuevoGenero = nuevoGenero,
                nuevoPrecioVenta = nuevoPrecio,
                itemsReceta = itemsReceta,
                nuevoImagenPath = nuevoImagenPath
            )
            controlState.update { it.copy(productoAEditar = null) }
            emitirMensaje("Se actualizó la receta de '${nuevoNombre.trim()}'.")
        }
    }

    fun eliminarProductoConReceta(producto: ProductoEntity) {
        viewModelScope.launch {
            repository.eliminarProductoConReceta(producto.id)
            val opcionesActuales = repository.opcionesCatalogo.value
            if (opcionesActuales.tieneOpcionesPersonalizadas(producto.id)) {
                repository.guardarOpcionesCatalogo(opcionesActuales.limpiarOpcionesProducto(producto.id))
            }
            eliminarArchivoImagenSiExiste(producto.imagenPath)
            controlState.update { it.copy(productoAEditar = null) }
            emitirMensaje("Se eliminó '${producto.nombre} (${producto.genero})' y su receta.")
        }
    }

    fun crearPedido(
        clienteNombre: String,
        clienteTelefono: String,
        itemsSeleccionados: List<Pair<ProductoEntity, Int>>
    ) {
        crearPedidoManual(
            clienteNombre = clienteNombre,
            clienteTelefono = clienteTelefono,
            itemsSeleccionados = itemsSeleccionados.map { (p, c) -> ManualOrderLineInput(p, c) },
            onSuccess = {}
        )
    }

    fun crearPedidoManual(
        clienteNombre: String,
        clienteTelefono: String,
        itemsSeleccionados: List<ManualOrderLineInput>,
        notas: String = "",
        fechaEntregaMillis: Long? = null,
        metodoEntrega: String = "retiro",
        direccionEntrega: String = "",
        montoAbonado: Double = 0.0,
        pagoRecibido: Boolean = false,
        descuentoMonto: Double = 0.0,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.crearPedidoManual(
                clienteNombre = clienteNombre,
                clienteTelefono = clienteTelefono,
                itemsSeleccionados = itemsSeleccionados,
                notas = notas,
                fechaEntregaMillis = fechaEntregaMillis,
                metodoEntrega = metodoEntrega,
                direccionEntrega = direccionEntrega,
                montoAbonado = montoAbonado,
                pagoRecibido = pagoRecibido,
                descuentoMonto = descuentoMonto
            )
            res.onSuccess { ped ->
                onSuccess()
                controlState.update { it.copy(pedidosSubVista = PedidosSubVista.PENDIENTES) }
                emitirMensaje("Pedido #${ped.numeroPedido} creado para ${ped.clienteNombre}.")
            }.onFailure { err ->
                emitirMensaje(err.message ?: "No se pudo crear el pedido.", esError = true)
            }
        }
    }

    fun cambiarEtapaProduccion(pedido: PedidoEntity, etapa: com.example.util.EtapaProduccion) {
        viewModelScope.launch {
            if (etapa.esListo && pedido.pagoRecibido && !pedido.concretado) {
                cambiarEstadoPedido(pedido, listo = true, pagado = true)
            } else {
                repository.actualizarEtapaProduccion(pedido.id, etapa.key, etapa.esListo)
                emitirMensaje("Pedido #${pedido.numeroPedido}: ${etapa.label}.")
                val tipoAviso = when (etapa) {
                    com.example.util.EtapaProduccion.EN_ESPERA -> TipoMensajeEstadoPedido.EN_ESPERA
                    com.example.util.EtapaProduccion.EN_CORTE -> TipoMensajeEstadoPedido.EN_CORTE
                    com.example.util.EtapaProduccion.EN_CONFECCION -> TipoMensajeEstadoPedido.EN_CONFECCION
                    com.example.util.EtapaProduccion.LISTO -> TipoMensajeEstadoPedido.LISTO
                }
                emitirAvisoWhatsApp(
                    pedido = pedido.copy(etapaProduccion = etapa.key, pedidoListo = etapa.esListo),
                    tipo = tipoAviso
                )
            }
        }
    }

    fun actualizarFechaEntregaPedido(pedido: PedidoEntity, fechaMillis: Long?) {
        viewModelScope.launch {
            repository.actualizarFechaEntrega(pedido.id, fechaMillis)
            emitirMensaje(
                if (fechaMillis != null) {
                    "Entrega del Pedido #${pedido.numeroPedido} fijada para ${com.example.util.formatearFechaCorta(fechaMillis)}."
                } else {
                    "Se quitó la fecha de entrega del Pedido #${pedido.numeroPedido}."
                }
            )
        }
    }

    fun agregarGasto(concepto: String, categoria: String, monto: Double) {
        viewModelScope.launch {
            repository.agregarGasto(concepto, categoria, monto)
            emitirMensaje("Gasto '${concepto.trim()}' registrado.")
        }
    }

    fun eliminarGasto(gasto: GastoEntity) {
        viewModelScope.launch {
            repository.eliminarGasto(gasto.id)
            emitirMensaje("Gasto '${gasto.concepto}' eliminado.")
        }
    }

    fun cambiarEstadoPedido(pedido: PedidoEntity, listo: Boolean, pagado: Boolean) {
        viewModelScope.launch {
            val res = repository.cambiarEstadoPedido(pedido, listo, pagado)
            res.onSuccess { pasoAVentas ->
                emitirMensaje(
                    if (pasoAVentas) {
                        "¡Pedido #${pedido.numeroPedido} listo y pagado! Pasó a Ventas concretadas."
                    } else {
                        "Estado actualizado para Pedido #${pedido.numeroPedido}."
                    }
                )
                val tipoAviso = when {
                    pasoAVentas -> TipoMensajeEstadoPedido.CONCRETADO
                    pagado && !pedido.pagoRecibido -> TipoMensajeEstadoPedido.PAGO_RECIBIDO
                    listo && !pedido.pedidoListo -> TipoMensajeEstadoPedido.LISTO
                    !pagado && pedido.pagoRecibido -> TipoMensajeEstadoPedido.PAGO_PENDIENTE
                    !listo && pedido.pedidoListo -> TipoMensajeEstadoPedido.EN_ESPERA
                    else -> null
                }
                if (tipoAviso != null) {
                    emitirAvisoWhatsApp(
                        pedido = pedido.copy(
                            pedidoListo = listo,
                            pagoRecibido = pagado,
                            concretado = pasoAVentas,
                            montoAbonado = if (pagado) pedido.totalVenta else pedido.montoAbonado
                        ),
                        tipo = tipoAviso
                    )
                }
            }.onFailure { err ->
                emitirMensaje(err.message ?: "No se pudo completar el pedido.", esError = true)
            }
        }
    }

    fun marcarPagoNoRecibido(pedido: PedidoEntity) {
        viewModelScope.launch {
            repository.marcarPagoNoRecibido(pedido.id)
            emitirMensaje("Pago marcado como no recibido en Pedido #${pedido.numeroPedido}.")
            emitirAvisoWhatsApp(
                pedido = pedido.copy(pagoRecibido = false, montoAbonado = 0.0),
                tipo = TipoMensajeEstadoPedido.PAGO_PENDIENTE
            )
        }
    }

    fun actualizarAbonoPedido(pedido: PedidoEntity, montoAbonado: Double) {
        viewModelScope.launch {
            val montoLimpio = montoAbonado.coerceAtLeast(0.0)
            repository.actualizarAbono(pedido.id, montoLimpio)
            if (montoLimpio > 0.0) {
                emitirMensaje("Abono registrado en Pedido #${pedido.numeroPedido}.")
                emitirAvisoWhatsApp(
                    pedido = pedido.copy(montoAbonado = montoLimpio, pagoRecibido = false),
                    tipo = TipoMensajeEstadoPedido.ABONO_RECIBIDO
                )
            }
        }
    }

    private suspend fun emitirAvisoWhatsApp(pedido: PedidoEntity, tipo: TipoMensajeEstadoPedido) {
        val items = runCatching { repository.obtenerItemsDePedidoAhora(pedido.id) }.getOrDefault(emptyList())
        val cfg = repository.config.value
        val mensaje = generarMensajeCambioEstadoPedido(
            nombreTaller = cfg.nombreTaller,
            pedido = pedido,
            items = items,
            moneda = cfg.simboloMoneda,
            tipo = tipo
        )
        controlState.update {
            it.copy(
                avisoWhatsAppPendiente = AvisoEstadoWhatsApp(
                    pedido = pedido,
                    items = items,
                    tipo = tipo,
                    mensaje = mensaje
                )
            )
        }
    }

    fun cerrarAvisoWhatsApp() {
        controlState.update { it.copy(avisoWhatsAppPendiente = null) }
    }

    fun abrirNotasPedido(pedido: PedidoEntity) {
        controlState.update { it.copy(pedidoNotasTarget = pedido) }
    }

    fun cerrarNotasPedido() {
        controlState.update { it.copy(pedidoNotasTarget = null) }
    }

    fun guardarNotasPedido(pedido: PedidoEntity, notas: String) {
        viewModelScope.launch {
            val limpio = notas.trim()
            repository.actualizarNotasPedido(pedido.id, limpio)
            controlState.update { it.copy(pedidoNotasTarget = null) }
            emitirMensaje(
                if (limpio.isEmpty()) {
                    "Nota eliminada del Pedido #${pedido.numeroPedido}."
                } else {
                    "Nota guardada en Pedido #${pedido.numeroPedido}."
                }
            )
        }
    }

    fun abrirDetallePedido(pedido: PedidoEntity) {
        controlState.update { it.copy(pedidoDetalle = pedido) }
    }

    fun cerrarDetallePedido() {
        controlState.update { it.copy(pedidoDetalle = null) }
    }

    fun abrirWhatsAppPedido(pedido: PedidoEntity) {
        controlState.update { it.copy(pedidoWhatsAppTarget = pedido) }
    }

    fun cerrarWhatsAppPedido() {
        controlState.update { it.copy(pedidoWhatsAppTarget = null) }
    }

    fun reportarMensajeInfo(mensaje: String) {
        emitirMensaje(mensaje, esError = false)
    }

    fun abrirEditarPedido(pedido: PedidoEntity) {
        controlState.update { it.copy(pedidoAEditar = pedido) }
    }

    fun cerrarEditarPedido() {
        controlState.update { it.copy(pedidoAEditar = null) }
    }

    fun guardarPedidoEditadoConLineas(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevasLineas: List<com.example.data.local.EditedOrderLineInput>
    ) {
        viewModelScope.launch {
            val res = if (pedidoOriginal.concretado) {
                repository.editarVentaConcretadaConLineas(pedidoOriginal, nuevoCliente, nuevoTelefono, nuevasLineas)
            } else {
                repository.editarPedidoPendienteConLineas(pedidoOriginal, nuevoCliente, nuevoTelefono, nuevasLineas)
            }
            res.onSuccess {
                controlState.update { it.copy(pedidoAEditar = null) }
                emitirMensaje(
                    if (pedidoOriginal.concretado) {
                        "Venta #${pedidoOriginal.numeroPedido} actualizada."
                    } else {
                        "Pedido #${pedidoOriginal.numeroPedido} actualizado."
                    }
                )
            }.onFailure { err ->
                emitirMensaje(err.message ?: "Error al actualizar.", esError = true)
            }
        }
    }

    fun guardarPedidoEditado(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevosItems: List<Pair<ProductoEntity, Int>>
    ) {
        guardarPedidoEditadoConLineas(
            pedidoOriginal = pedidoOriginal,
            nuevoCliente = nuevoCliente,
            nuevoTelefono = nuevoTelefono,
            nuevasLineas = nuevosItems.map { (producto, cantidad) ->
                com.example.data.local.EditedOrderLineInput(producto = producto, cantidad = cantidad)
            }
        )
    }

    fun eliminarPedidoPendiente(pedido: PedidoEntity) {
        viewModelScope.launch {
            if (pedido.concretado) {
                repository.eliminarVentaConcretada(pedido)
                controlState.update { it.copy(pedidoAEditar = null) }
                emitirMensaje("Venta #${pedido.numeroPedido} eliminada y materiales devueltos al inventario.")
            } else {
                val itemsRespaldo = repository.obtenerItemsDePedidoAhora(pedido.id)
                repository.eliminarPedidoPendiente(pedido.id)
                controlState.update { it.copy(pedidoAEditar = null) }
                emitirMensaje(
                    msg = "Pedido #${pedido.numeroPedido} eliminado.",
                    esError = false,
                    actionLabel = "Deshacer",
                    undoDeletePending = pedido to itemsRespaldo
                )
            }
        }
    }

    fun deshacerEliminarPedido(pedido: PedidoEntity, items: List<PedidoItemEntity>) {
        viewModelScope.launch {
            repository.restaurarPedidoEliminado(pedido, items)
            emitirMensaje("Pedido #${pedido.numeroPedido} restaurado.")
        }
    }

    fun devolverVentaAPendientes(pedido: PedidoEntity) {
        viewModelScope.launch {
            repository.devolverVentaAPendientes(pedido)
            controlState.update { it.copy(pedidoAEditar = null) }
            emitirMensaje("Venta #${pedido.numeroPedido} devuelta a Pedidos pendientes e inventario restaurado.")
        }
    }

    fun guardarConfiguracion(
        nuevoNombre: String,
        nuevaMoneda: String,
        nuevoTelefono: String = repository.config.value.telefonoTaller
    ) {
        repository.guardarConfiguracion(nuevoNombre, nuevaMoneda, nuevoTelefono)
        emitirMensaje("Configuración guardada.")
    }

    fun capturarUbicacionActualTaller() {
        if (controlState.value.obteniendoUbicacionTaller) return
        viewModelScope.launch {
            controlState.update { it.copy(obteniendoUbicacionTaller = true) }
            val res = WorkshopLocationHelper.obtenerUbicacionActual(appContext)
            res.onSuccess { coords ->
                val direccionResuelta = WorkshopLocationHelper.resolverDireccionDesdeCoordenadas(
                    appContext,
                    coords.latitud,
                    coords.longitud
                ).ifBlank { repository.config.value.direccionTaller }
                repository.guardarUbicacionTaller(
                    latitud = coords.latitud,
                    longitud = coords.longitud,
                    direccion = direccionResuelta
                )
                controlState.update { it.copy(obteniendoUbicacionTaller = false) }
                emitirMensaje("Ubicación GPS del taller guardada para calcular Delivery.")
            }.onFailure { err ->
                controlState.update { it.copy(obteniendoUbicacionTaller = false) }
                emitirMensaje(err.message ?: "No se pudo obtener la ubicación GPS actual.", esError = true)
            }
        }
    }

    fun guardarUbicacionTallerManual(direccionTexto: String, coordenadasOEnlace: String) {
        if (controlState.value.obteniendoUbicacionTaller) return
        val dir = direccionTexto.trim().take(240)
        val raw = coordenadasOEnlace.trim()

        if (dir.isEmpty() && raw.isEmpty()) {
            repository.guardarUbicacionTaller(null, null, "")
            emitirMensaje("Se eliminó la ubicación del taller.")
            return
        }

        viewModelScope.launch {
            controlState.update { it.copy(obteniendoUbicacionTaller = true) }
            val parsedDirect = WorkshopLocationHelper.parsearCoordenadas(raw)
                ?: if (raw.isEmpty()) WorkshopLocationHelper.parsearCoordenadas(dir) else null

            val resolvedCoords = when {
                parsedDirect != null -> parsedDirect
                raw.isNotEmpty() -> WorkshopLocationHelper.geocodificarDireccion(appContext, raw)
                else -> WorkshopLocationHelper.geocodificarDireccion(appContext, dir)
            }

            if (resolvedCoords != null) {
                val direccionFinal = dir.ifEmpty {
                    WorkshopLocationHelper.resolverDireccionDesdeCoordenadas(
                        appContext,
                        resolvedCoords.latitud,
                        resolvedCoords.longitud
                    )
                }
                repository.guardarUbicacionTaller(
                    latitud = resolvedCoords.latitud,
                    longitud = resolvedCoords.longitud,
                    direccion = direccionFinal
                )
                controlState.update { it.copy(obteniendoUbicacionTaller = false) }
                emitirMensaje("Ubicación del taller guardada para calcular Delivery.")
            } else {
                controlState.update { it.copy(obteniendoUbicacionTaller = false) }
                emitirMensaje(
                    if (raw.isNotEmpty()) {
                        "No pudimos leer esas coordenadas. Pega el enlace de OpenStreetMap o escribe 'latitud, longitud'."
                    } else {
                        "No encontramos coordenadas para esa dirección. Usa el botón GPS o pega el enlace de OpenStreetMap."
                    },
                    esError = true
                )
            }
        }
    }

    fun consultarTasaEuroBcv(silencioso: Boolean = false) {
        if (controlState.value.consultandoTasaBcv) return
        viewModelScope.launch {
            controlState.update { it.copy(consultandoTasaBcv = true) }
            val res = BcvEuroRateService.obtenerTasaEuroBcv()
            res.onSuccess { quote ->
                repository.actualizarTasaEuroBcvApi(quote.tasa, quote.fechaActualizacion)
                controlState.update { it.copy(consultandoTasaBcv = false) }
                if (!silencioso) {
                    emitirMensaje("Tasa Euro BCV actualizada: ${formatearNumero(quote.tasa)} Bs.")
                }
            }.onFailure {
                controlState.update { it.copy(consultandoTasaBcv = false) }
                if (!silencioso) {
                    emitirMensaje(
                        "No se pudo consultar la tasa del Euro BCV. Verifica tu conexión o ingrésala manualmente.",
                        esError = true
                    )
                }
            }
        }
    }

    fun guardarTasaEuroBcvManual(tasa: Double) {
        repository.guardarTasaEuroBcvManual(tasa)
        emitirMensaje(
            if (tasa > 0.0) {
                "Tasa manual guardada: ${formatearNumero(tasa)} Bs."
            } else {
                "Se activó el uso automático de la tasa Euro BCV."
            }
        )
    }

    fun guardarCuentaNacional(cuenta: CuentaNacionalConfig) {
        repository.guardarCuentaNacional(cuenta)
        emitirMensaje("Cuenta nacional (${cuenta.banco}) guardada.")
    }

    fun eliminarCuentaNacional(id: String) {
        repository.eliminarCuentaNacional(id)
        emitirMensaje("Cuenta nacional eliminada.")
    }

    fun guardarPagoMovil(cuenta: PagoMovilConfig) {
        repository.guardarPagoMovil(cuenta)
        emitirMensaje("Pago móvil (${cuenta.banco}) guardado.")
    }

    fun eliminarPagoMovil(id: String) {
        repository.eliminarPagoMovil(id)
        emitirMensaje("Pago móvil eliminado.")
    }

    fun guardarBinance(binance: BinanceConfig) {
        repository.guardarBinance(binance)
        emitirMensaje("Configuración de Binance guardada.")
    }

    fun sugerirNombreArchivoRespaldo(): String {
        return repository.sugerirNombreArchivoRespaldo()
    }

    fun exportarRespaldoAUri(uri: Uri) {
        viewModelScope.launch {
            controlState.update { it.copy(ocupadoRespaldo = true) }
            val res = repository.exportarRespaldoAUri(uri)
            res.onSuccess { payload ->
                controlState.update { it.copy(ocupadoRespaldo = false) }
                emitirMensaje("Respaldo exportado (${payload.materiales.size} materiales, ${payload.productos.size} productos, ${payload.pedidos.size} pedidos, ${payload.totalImagenesRespaldadas} imágenes).")
            }.onFailure { err ->
                controlState.update { it.copy(ocupadoRespaldo = false) }
                emitirMensaje(err.message ?: "No se pudo guardar el respaldo.", esError = true)
            }
        }
    }

    fun prepararCompartirRespaldo(onArchivoListo: (Uri, String) -> Unit) {
        viewModelScope.launch {
            controlState.update { it.copy(ocupadoRespaldo = true) }
            val res = repository.crearArchivoParaCompartir()
            res.onSuccess { (uri, nombre) ->
                controlState.update { it.copy(ocupadoRespaldo = false) }
                emitirMensaje("Archivo '$nombre' listo para enviar o subir a Drive.")
                onArchivoListo(uri, nombre)
            }.onFailure { err ->
                controlState.update { it.copy(ocupadoRespaldo = false) }
                emitirMensaje(err.message ?: "No se pudo preparar el archivo.", esError = true)
            }
        }
    }

    fun cargarRespaldoDesdeUri(uri: Uri) {
        viewModelScope.launch {
            controlState.update { it.copy(ocupadoRespaldo = true) }
            val res = repository.leerYValidarRespaldo(uri)
            res.onSuccess { payload ->
                controlState.update {
                    it.copy(
                        ocupadoRespaldo = false,
                        respaldoPendienteConfirmar = payload,
                        esRespaldoPendienteDeNube = false,
                        esErrorMensaje = false
                    )
                }
            }.onFailure { err ->
                controlState.update { it.copy(ocupadoRespaldo = false) }
                emitirMensaje(err.message ?: "El archivo no es un respaldo válido.", esError = true)
            }
        }
    }

    fun cancelarConfirmacionRespaldo() {
        controlState.update {
            it.copy(
                respaldoPendienteConfirmar = null,
                esRespaldoPendienteDeNube = false
            )
        }
    }

    fun confirmarRestaurarRespaldo() {
        val estadoActual = controlState.value
        val payload = estadoActual.respaldoPendienteConfirmar ?: return
        val esDeNube = estadoActual.esRespaldoPendienteDeNube
        viewModelScope.launch {
            controlState.update {
                it.copy(
                    ocupadoRespaldo = true,
                    respaldoPendienteConfirmar = null,
                    esRespaldoPendienteDeNube = false
                )
            }
            val res = repository.restaurarRespaldo(payload)
            res.onSuccess {
                if (esDeNube) {
                    cloudCoordinator?.marcarRestauracionDesdeNube(payload)
                }
                controlState.update { it.copy(ocupadoRespaldo = false) }
                emitirMensaje("¡Respaldo restaurado! Se cargaron ${payload.materiales.size} materiales, ${payload.productos.size} productos, ${payload.pedidos.size} pedidos y ${payload.totalImagenesRespaldadas} imágenes.")
            }.onFailure { err ->
                controlState.update { it.copy(ocupadoRespaldo = false) }
                emitirMensaje(err.message ?: "No se pudo restaurar el respaldo.", esError = true)
            }
        }
    }

    fun reportarErrorMensaje(mensaje: String) {
        emitirMensaje(mensaje, esError = true)
    }

    private data class DataSlice1(
        val config: TallerConfig,
        val materiales: List<MaterialEntity>,
        val productos: List<ProductoEntity>,
        val recetas: List<RecetaItemEntity>,
        val metodosCobro: MetodosCobroConfig
    )

    private data class DataSlice2(
        val pedidosPendientes: List<PedidoEntity>,
        val ventasConcretadas: List<PedidoEntity>,
        val todosLosItems: List<PedidoItemEntity>,
        val gastos: List<GastoEntity>,
        val opcionesCatalogo: OpcionesCatalogoConfig
    )
}
