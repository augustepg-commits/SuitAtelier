package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.TallerBackupPayload
import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.local.RecetaItemEntity
import com.example.data.remote.CloudBackupRepository
import com.example.data.remote.WebStoreRepository
import com.example.data.repository.BinanceConfig
import com.example.data.repository.CuentaNacionalConfig
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.PagoMovilConfig
import com.example.data.repository.TallerConfig
import com.example.data.repository.TallerRepository
import com.example.data.repository.defaultMetodosCobroConfig
import com.example.notifications.WebOrderNotificationHelper
import com.example.notifications.WebOrdersSyncScheduler
import com.example.util.BcvEuroRateService
import com.example.util.WorkshopLocationHelper
import com.example.util.copiarImagenProducto
import com.example.util.eliminarArchivoImagenSiExiste
import com.example.util.formatearNumero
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

private data class LocalUiControlState(
    val vistaActual: TallerDestination = TallerDestination.PEDIDOS,
    val pedidosSubVista: PedidosSubVista = PedidosSubVista.MENU,
    val mensajeEstado: String = "Listo. Tus datos se respaldan en tu cuenta de Google.",
    val esErrorMensaje: Boolean = false,
    val materialAEditar: MaterialEntity? = null,
    val productoAEditar: ProductoEntity? = null,
    val recetaInicialEdicion: Map<Int, String> = emptyMap(),
    val pedidoDetalle: PedidoEntity? = null,
    val pedidoAEditar: PedidoEntity? = null,
    val pedidoNotasTarget: PedidoEntity? = null,
    val pedidoWhatsAppTarget: PedidoEntity? = null,
    val respaldoPendienteConfirmar: TallerBackupPayload? = null,
    val esRespaldoPendienteDeNube: Boolean = false,
    val ocupadoRespaldo: Boolean = false,
    val consultandoTasaBcv: Boolean = false,
    val obteniendoUbicacionTaller: Boolean = false
)

data class TallerUiState(
    val nombreTaller: String = "SuiteAtelier",
    val simboloMoneda: String = "$",
    val latitudTaller: Double? = null,
    val longitudTaller: Double? = null,
    val direccionTaller: String = "",
    val tieneUbicacionTaller: Boolean = false,
    val obteniendoUbicacionTaller: Boolean = false,
    val metodosCobro: MetodosCobroConfig = defaultMetodosCobroConfig(),
    val consultandoTasaBcv: Boolean = false,
    val materiales: List<MaterialEntity> = emptyList(),
    val productos: List<ProductoEntity> = emptyList(),
    val recetas: List<RecetaItemEntity> = emptyList(),
    val pedidosPendientes: List<PedidoEntity> = emptyList(),
    val ventasConcretadas: List<PedidoEntity> = emptyList(),
    val todosLosItems: List<PedidoItemEntity> = emptyList(),
    val vistaActual: TallerDestination = TallerDestination.PEDIDOS,
    val pedidosSubVista: PedidosSubVista = PedidosSubVista.MENU,
    val mensajeEstado: String = "Listo. Tus datos se respaldan en tu cuenta de Google.",
    val esErrorMensaje: Boolean = false,
    val materialAEditar: MaterialEntity? = null,
    val productoAEditar: ProductoEntity? = null,
    val recetaInicialEdicion: Map<Int, String> = emptyMap(),
    val pedidoDetalle: PedidoEntity? = null,
    val pedidoAEditar: PedidoEntity? = null,
    val pedidoNotasTarget: PedidoEntity? = null,
    val pedidoWhatsAppTarget: PedidoEntity? = null,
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
        repository.todosLosItemsDePedidos
    ) { pendientes, concretadas, items ->
        DataSlice2(pendientes, concretadas, items)
    }

    private val fingerprintFlow = combine(dataFlow1, dataFlow2) { d1, d2 ->
        CloudBackupCoordinator.fingerprintDeDatos(
            config = d1.config,
            materiales = d1.materiales,
            productos = d1.productos,
            recetas = d1.recetas,
            pedidos = d2.pedidosPendientes + d2.ventasConcretadas,
            items = d2.todosLosItems,
            metodosCobro = d1.metodosCobro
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
                    controlState.update { it.copy(mensajeEstado = msg, esErrorMensaje = esError) }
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

    private val catalogFingerprintFlow = dataFlow1.map { d1 ->
        WebStoreCoordinator.fingerprintDeCatalogo(
            config = d1.config,
            productos = d1.productos,
            metodosCobro = d1.metodosCobro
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
                    controlState.update { it.copy(mensajeEstado = msg, esErrorMensaje = esError) }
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
            latitudTaller = d1.config.latitudTaller,
            longitudTaller = d1.config.longitudTaller,
            direccionTaller = d1.config.direccionTaller,
            tieneUbicacionTaller = d1.config.tieneUbicacionTaller,
            obteniendoUbicacionTaller = ctrl.obteniendoUbicacionTaller,
            metodosCobro = d1.metodosCobro,
            consultandoTasaBcv = ctrl.consultandoTasaBcv,
            materiales = d1.materiales,
            productos = d1.productos,
            recetas = d1.recetas,
            pedidosPendientes = d2.pedidosPendientes,
            ventasConcretadas = d2.ventasConcretadas,
            todosLosItems = d2.todosLosItems,
            vistaActual = ctrl.vistaActual,
            pedidosSubVista = ctrl.pedidosSubVista,
            mensajeEstado = ctrl.mensajeEstado,
            esErrorMensaje = ctrl.esErrorMensaje,
            materialAEditar = ctrl.materialAEditar,
            productoAEditar = ctrl.productoAEditar,
            recetaInicialEdicion = ctrl.recetaInicialEdicion,
            pedidoDetalle = ctrl.pedidoDetalle,
            pedidoAEditar = ctrl.pedidoAEditar,
            pedidoNotasTarget = ctrl.pedidoNotasTarget,
            pedidoWhatsAppTarget = ctrl.pedidoWhatsAppTarget,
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
            latitudTaller = repository.config.value.latitudTaller,
            longitudTaller = repository.config.value.longitudTaller,
            direccionTaller = repository.config.value.direccionTaller,
            tieneUbicacionTaller = repository.config.value.tieneUbicacionTaller,
            metodosCobro = repository.metodosCobro.value,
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
                    PedidosSubVista.MENU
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
        imagenUri: Uri?
    ) {
        viewModelScope.launch {
            val imagenPath = if (imagenUri != null) {
                copiarImagenProducto(appContext, imagenUri) ?: ""
            } else {
                ""
            }
            repository.agregarMaterial(nombre, unidad, costo, cantidad, imagenPath)
            controlState.update {
                it.copy(
                    mensajeEstado = "Material '${nombre.trim()}' agregado al inventario.",
                    esErrorMensaje = false
                )
            }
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
        quitarImagen: Boolean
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
                    imagenPath = nuevoImagenPath
                )
            )
            controlState.update {
                it.copy(
                    materialAEditar = null,
                    mensajeEstado = "Se actualizó '${nuevoNombre.trim()}' en el inventario.",
                    esErrorMensaje = false
                )
            }
        }
    }

    fun eliminarMaterial(material: MaterialEntity) {
        viewModelScope.launch {
            val recetasAfectadas = repository.eliminarMaterial(material.id)
            eliminarArchivoImagenSiExiste(material.imagenPath)
            controlState.update {
                it.copy(
                    materialAEditar = null,
                    mensajeEstado = if (recetasAfectadas > 0) {
                        "Material '${material.nombre}' eliminado del inventario y retirado de $recetasAfectadas receta(s)."
                    } else {
                        "Material '${material.nombre}' eliminado del inventario."
                    },
                    esErrorMensaje = false
                )
            }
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
            controlState.update {
                it.copy(
                    mensajeEstado = "Producto '${nombre.trim()}' guardado con su receta.",
                    esErrorMensaje = false
                )
            }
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
            controlState.update {
                it.copy(
                    productoAEditar = null,
                    mensajeEstado = "Se actualizó la receta de '${nuevoNombre.trim()}'.",
                    esErrorMensaje = false
                )
            }
        }
    }

    fun eliminarProductoConReceta(producto: ProductoEntity) {
        viewModelScope.launch {
            repository.eliminarProductoConReceta(producto.id)
            eliminarArchivoImagenSiExiste(producto.imagenPath)
            controlState.update {
                it.copy(
                    productoAEditar = null,
                    mensajeEstado = "Se eliminó '${producto.nombre} (${producto.genero})' y su receta.",
                    esErrorMensaje = false
                )
            }
        }
    }

    fun crearPedido(
        clienteNombre: String,
        clienteTelefono: String,
        itemsSeleccionados: List<Pair<ProductoEntity, Int>>
    ) {
        viewModelScope.launch {
            val res = repository.crearPedido(clienteNombre, clienteTelefono, itemsSeleccionados)
            res.onSuccess { ped ->
                controlState.update {
                    it.copy(
                        mensajeEstado = "Pedido #${ped.numeroPedido} creado para ${ped.clienteNombre}.",
                        esErrorMensaje = false
                    )
                }
            }.onFailure { err ->
                controlState.update {
                    it.copy(
                        mensajeEstado = err.message ?: "No se pudo crear el pedido.",
                        esErrorMensaje = true
                    )
                }
            }
        }
    }

    fun cambiarEstadoPedido(pedido: PedidoEntity, listo: Boolean, pagado: Boolean) {
        viewModelScope.launch {
            val res = repository.cambiarEstadoPedido(pedido, listo, pagado)
            res.onSuccess { pasoAVentas ->
                controlState.update {
                    it.copy(
                        mensajeEstado = if (pasoAVentas) {
                            "¡Pedido #${pedido.numeroPedido} listo y pagado! Pasó a Ventas concretadas y se descontó el inventario."
                        } else {
                            "Estado actualizado para Pedido #${pedido.numeroPedido}."
                        },
                        esErrorMensaje = false
                    )
                }
            }.onFailure { err ->
                controlState.update {
                    it.copy(
                        mensajeEstado = err.message ?: "No se pudo completar el pedido.",
                        esErrorMensaje = true
                    )
                }
            }
        }
    }

    fun marcarPagoNoRecibido(pedido: PedidoEntity) {
        viewModelScope.launch {
            repository.marcarPagoNoRecibido(pedido.id)
            controlState.update {
                it.copy(
                    mensajeEstado = "Pago marcado como no recibido en Pedido #${pedido.numeroPedido}.",
                    esErrorMensaje = false
                )
            }
        }
    }

    fun actualizarAbonoPedido(pedido: PedidoEntity, montoAbonado: Double) {
        viewModelScope.launch {
            repository.actualizarAbono(pedido.id, montoAbonado)
        }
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
            controlState.update {
                it.copy(
                    pedidoNotasTarget = null,
                    mensajeEstado = if (limpio.isEmpty()) {
                        "Nota eliminada del Pedido #${pedido.numeroPedido}."
                    } else {
                        "Nota guardada en Pedido #${pedido.numeroPedido}."
                    },
                    esErrorMensaje = false
                )
            }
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
        controlState.update {
            it.copy(
                mensajeEstado = mensaje,
                esErrorMensaje = false
            )
        }
    }

    fun abrirEditarPedido(pedido: PedidoEntity) {
        controlState.update { it.copy(pedidoAEditar = pedido) }
    }

    fun cerrarEditarPedido() {
        controlState.update { it.copy(pedidoAEditar = null) }
    }

    fun guardarPedidoEditado(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevosItems: List<Pair<ProductoEntity, Int>>
    ) {
        viewModelScope.launch {
            val res = if (pedidoOriginal.concretado) {
                repository.editarVentaConcretada(pedidoOriginal, nuevoCliente, nuevoTelefono, nuevosItems)
            } else {
                repository.editarPedidoPendiente(pedidoOriginal, nuevoCliente, nuevoTelefono, nuevosItems)
            }
            res.onSuccess {
                controlState.update {
                    it.copy(
                        pedidoAEditar = null,
                        mensajeEstado = if (pedidoOriginal.concretado) {
                            "Venta #${pedidoOriginal.numeroPedido} actualizada."
                        } else {
                            "Pedido #${pedidoOriginal.numeroPedido} actualizado."
                        },
                        esErrorMensaje = false
                    )
                }
            }.onFailure { err ->
                controlState.update {
                    it.copy(
                        mensajeEstado = err.message ?: "Error al actualizar.",
                        esErrorMensaje = true
                    )
                }
            }
        }
    }

    fun eliminarPedidoPendiente(pedido: PedidoEntity) {
        viewModelScope.launch {
            if (pedido.concretado) {
                repository.eliminarVentaConcretada(pedido)
            } else {
                repository.eliminarPedidoPendiente(pedido.id)
            }
            controlState.update {
                it.copy(
                    pedidoAEditar = null,
                    mensajeEstado = if (pedido.concretado) {
                        "Venta #${pedido.numeroPedido} eliminada y materiales devueltos al inventario."
                    } else {
                        "Pedido #${pedido.numeroPedido} eliminado."
                    },
                    esErrorMensaje = false
                )
            }
        }
    }

    fun devolverVentaAPendientes(pedido: PedidoEntity) {
        viewModelScope.launch {
            repository.devolverVentaAPendientes(pedido)
            controlState.update {
                it.copy(
                    pedidoAEditar = null,
                    mensajeEstado = "Venta #${pedido.numeroPedido} devuelta a Pedidos pendientes e inventario restaurado.",
                    esErrorMensaje = false
                )
            }
        }
    }

    fun guardarConfiguracion(nuevoNombre: String, nuevaMoneda: String) {
        repository.guardarConfiguracion(nuevoNombre, nuevaMoneda)
        controlState.update {
            it.copy(
                mensajeEstado = "Configuración guardada.",
                esErrorMensaje = false
            )
        }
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
                controlState.update {
                    it.copy(
                        obteniendoUbicacionTaller = false,
                        mensajeEstado = "Ubicación GPS del taller guardada para calcular Delivery.",
                        esErrorMensaje = false
                    )
                }
            }.onFailure { err ->
                controlState.update {
                    it.copy(
                        obteniendoUbicacionTaller = false,
                        mensajeEstado = err.message ?: "No se pudo obtener la ubicación GPS actual.",
                        esErrorMensaje = true
                    )
                }
            }
        }
    }

    fun guardarUbicacionTallerManual(direccionTexto: String, coordenadasOEnlace: String) {
        if (controlState.value.obteniendoUbicacionTaller) return
        val dir = direccionTexto.trim().take(240)
        val raw = coordenadasOEnlace.trim()

        if (dir.isEmpty() && raw.isEmpty()) {
            repository.guardarUbicacionTaller(null, null, "")
            controlState.update {
                it.copy(
                    mensajeEstado = "Se eliminó la ubicación del taller.",
                    esErrorMensaje = false
                )
            }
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
                controlState.update {
                    it.copy(
                        obteniendoUbicacionTaller = false,
                        mensajeEstado = "Ubicación del taller guardada para calcular Delivery.",
                        esErrorMensaje = false
                    )
                }
            } else {
                controlState.update {
                    it.copy(
                        obteniendoUbicacionTaller = false,
                        mensajeEstado = if (raw.isNotEmpty()) {
                            "No pudimos leer esas coordenadas. Pega el enlace largo de Google Maps (con @lat,lng) o escribe 'latitud, longitud'."
                        } else {
                            "No encontramos coordenadas para esa dirección. Usa el botón GPS o pega el enlace de Google Maps."
                        },
                        esErrorMensaje = true
                    )
                }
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
                controlState.update {
                    it.copy(
                        consultandoTasaBcv = false,
                        mensajeEstado = if (silencioso) {
                            it.mensajeEstado
                        } else {
                            "Tasa Euro BCV actualizada: ${formatearNumero(quote.tasa)} Bs."
                        },
                        esErrorMensaje = if (silencioso) it.esErrorMensaje else false
                    )
                }
            }.onFailure {
                controlState.update {
                    it.copy(
                        consultandoTasaBcv = false,
                        mensajeEstado = if (silencioso) {
                            it.mensajeEstado
                        } else {
                            "No se pudo consultar la tasa del Euro BCV. Verifica tu conexión o ingrésala manualmente."
                        },
                        esErrorMensaje = if (silencioso) it.esErrorMensaje else true
                    )
                }
            }
        }
    }

    fun guardarTasaEuroBcvManual(tasa: Double) {
        repository.guardarTasaEuroBcvManual(tasa)
        controlState.update {
            it.copy(
                mensajeEstado = if (tasa > 0.0) {
                    "Tasa manual guardada: ${formatearNumero(tasa)} Bs."
                } else {
                    "Se activó el uso automático de la tasa Euro BCV."
                },
                esErrorMensaje = false
            )
        }
    }

    fun guardarCuentaNacional(cuenta: CuentaNacionalConfig) {
        repository.guardarCuentaNacional(cuenta)
        controlState.update {
            it.copy(
                mensajeEstado = "Cuenta nacional (${cuenta.banco}) guardada.",
                esErrorMensaje = false
            )
        }
    }

    fun eliminarCuentaNacional(id: String) {
        repository.eliminarCuentaNacional(id)
        controlState.update {
            it.copy(
                mensajeEstado = "Cuenta nacional eliminada.",
                esErrorMensaje = false
            )
        }
    }

    fun guardarPagoMovil(cuenta: PagoMovilConfig) {
        repository.guardarPagoMovil(cuenta)
        controlState.update {
            it.copy(
                mensajeEstado = "Pago móvil (${cuenta.banco}) guardado.",
                esErrorMensaje = false
            )
        }
    }

    fun eliminarPagoMovil(id: String) {
        repository.eliminarPagoMovil(id)
        controlState.update {
            it.copy(
                mensajeEstado = "Pago móvil eliminado.",
                esErrorMensaje = false
            )
        }
    }

    fun guardarBinance(binance: BinanceConfig) {
        repository.guardarBinance(binance)
        controlState.update {
            it.copy(
                mensajeEstado = "Configuración de Binance guardada.",
                esErrorMensaje = false
            )
        }
    }

    fun sugerirNombreArchivoRespaldo(): String {
        return repository.sugerirNombreArchivoRespaldo()
    }

    fun exportarRespaldoAUri(uri: Uri) {
        viewModelScope.launch {
            controlState.update { it.copy(ocupadoRespaldo = true) }
            val res = repository.exportarRespaldoAUri(uri)
            res.onSuccess { payload ->
                controlState.update {
                    it.copy(
                        ocupadoRespaldo = false,
                        mensajeEstado = "Respaldo exportado (${payload.materiales.size} materiales, ${payload.productos.size} productos, ${payload.pedidos.size} pedidos, ${payload.totalImagenesRespaldadas} imágenes).",
                        esErrorMensaje = false
                    )
                }
            }.onFailure { err ->
                controlState.update {
                    it.copy(
                        ocupadoRespaldo = false,
                        mensajeEstado = err.message ?: "No se pudo guardar el respaldo.",
                        esErrorMensaje = true
                    )
                }
            }
        }
    }

    fun prepararCompartirRespaldo(onArchivoListo: (Uri, String) -> Unit) {
        viewModelScope.launch {
            controlState.update { it.copy(ocupadoRespaldo = true) }
            val res = repository.crearArchivoParaCompartir()
            res.onSuccess { (uri, nombre) ->
                controlState.update {
                    it.copy(
                        ocupadoRespaldo = false,
                        mensajeEstado = "Archivo '$nombre' listo para enviar o subir a Drive.",
                        esErrorMensaje = false
                    )
                }
                onArchivoListo(uri, nombre)
            }.onFailure { err ->
                controlState.update {
                    it.copy(
                        ocupadoRespaldo = false,
                        mensajeEstado = err.message ?: "No se pudo preparar el archivo.",
                        esErrorMensaje = true
                    )
                }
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
                controlState.update {
                    it.copy(
                        ocupadoRespaldo = false,
                        mensajeEstado = err.message ?: "El archivo no es un respaldo válido.",
                        esErrorMensaje = true
                    )
                }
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
                controlState.update {
                    it.copy(
                        ocupadoRespaldo = false,
                        mensajeEstado = "¡Respaldo restaurado! Se cargaron ${payload.materiales.size} materiales, ${payload.productos.size} productos, ${payload.pedidos.size} pedidos y ${payload.totalImagenesRespaldadas} imágenes.",
                        esErrorMensaje = false
                    )
                }
            }.onFailure { err ->
                controlState.update {
                    it.copy(
                        ocupadoRespaldo = false,
                        mensajeEstado = err.message ?: "No se pudo restaurar el respaldo.",
                        esErrorMensaje = true
                    )
                }
            }
        }
    }

    fun reportarErrorMensaje(mensaje: String) {
        controlState.update {
            it.copy(mensajeEstado = mensaje, esErrorMensaje = true)
        }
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
        val todosLosItems: List<PedidoItemEntity>
    )
}
