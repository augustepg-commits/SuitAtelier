package com.example.ui

import android.net.Uri
import com.example.data.local.PedidoEntity
import com.example.data.local.ProductoEntity
import com.example.data.local.WebOrderLineInput
import com.example.data.remote.IncomingWebOrder
import com.example.data.remote.WebStoreRepository
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.OpcionesCatalogoConfig
import com.example.data.repository.TallerConfig
import com.example.data.repository.TallerRepository
import com.example.data.repository.defaultOpcionesCatalogoConfig
import com.example.notifications.WebOrderImportLock
import com.example.util.UrlShortener
import com.example.util.formatearNumero
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class WebStoreUiState(
    val catalogoActivo: Boolean = false,
    val sincronizando: Boolean = false,
    val revisandoPedidos: Boolean = false,
    val acortandoEnlace: Boolean = false,
    val dominioBase: String = "",
    val urlTienda: String = "",
    val urlCorta: String = "",
    val ultimaPublicacionMillis: Long? = null,
    val productosPublicadosCount: Int = 0,
    val pedidosImportadosSesion: Int = 0,
    val errorWeb: String? = null
) {
    val urlParaCompartir: String
        get() = urlCorta.ifBlank { urlTienda }
}

class WebStoreCoordinator(
    private val scope: CoroutineScope,
    private val repository: TallerRepository,
    private val webStoreRepository: WebStoreRepository,
    private val currentUserId: String,
    defaultWebBaseUrl: String,
    private val catalogFingerprintFlow: Flow<Int>,
    private val onStatusMessage: (String, Boolean) -> Unit,
    private val onNewWebOrderImported: (IncomingWebOrder, PedidoEntity) -> Unit = { _, _ -> },
    private val onSyncBackgroundJob: (Boolean) -> Unit = {}
) {
    private val initialBaseUrl = repository.obtenerDominioWebBase(defaultWebBaseUrl)
    private val initialStoreUrl = construirUrlTienda(initialBaseUrl, currentUserId)
    private val _state = MutableStateFlow(
        WebStoreUiState(
            catalogoActivo = repository.esCatalogoWebActivo(),
            dominioBase = initialBaseUrl,
            urlTienda = initialStoreUrl,
            urlCorta = repository.obtenerUrlCortaGuardada(initialStoreUrl).orEmpty()
        )
    )
    val state: StateFlow<WebStoreUiState> = _state.asStateFlow()

    private val publishMutex = Mutex()

    private var metaObserverJob: Job? = null
    private var ordersObserverJob: Job? = null
    private var autoPublishJob: Job? = null
    private var activePublishJob: Job? = null
    private var activeImportJob: Job? = null

    private var ultimoFingerprintPublicado: Int? = repository.obtenerUltimoFingerprintCatalogoPublicado()
    private var ultimoEstadoPublicado: Boolean? = null
    private var isStopping = false

    fun iniciar() {
        isStopping = false
        onSyncBackgroundJob(_state.value.catalogoActivo)
        iniciarObservadorMeta()
        iniciarObservadorPedidosWeb()
        iniciarAutoPublicacion()
    }

    fun detener() {
        isStopping = true
        metaObserverJob?.cancel()
        ordersObserverJob?.cancel()
        autoPublishJob?.cancel()
        activePublishJob?.cancel()
        activeImportJob?.cancel()
        metaObserverJob = null
        ordersObserverJob = null
        autoPublishJob = null
        activePublishJob = null
        activeImportJob = null
    }

    fun toggleCatalogoWeb(activo: Boolean) {
        val previo = _state.value.catalogoActivo
        repository.guardarCatalogoWebActivo(activo)
        onSyncBackgroundJob(activo)
        _state.update { it.copy(catalogoActivo = activo, errorWeb = null) }
        activePublishJob = scope.launch {
            ejecutarPublicacion(
                activa = activo,
                esManual = true,
                esToggle = true,
                estadoAnteriorToggle = previo,
                fingerprintObjetivo = null
            )
        }
    }

    fun publicarCatalogoAhora() {
        activePublishJob = scope.launch {
            ejecutarPublicacion(
                activa = _state.value.catalogoActivo,
                esManual = true,
                esToggle = false,
                estadoAnteriorToggle = _state.value.catalogoActivo,
                fingerprintObjetivo = null
            )
        }
    }

    fun buscarPedidosWebAhora() {
        activeImportJob = scope.launch {
            if (isStopping || Firebase.auth.currentUser?.uid != currentUserId) return@launch
            _state.update { it.copy(revisandoPedidos = true, errorWeb = null) }
            val res = webStoreRepository.fetchPendingWebOrders(currentUserId)
            res.onSuccess { orders ->
                val importados = procesarPedidosEntrantes(orders)
                _state.update { it.copy(revisandoPedidos = false, errorWeb = null) }
                if (importados == 0) {
                    onStatusMessage("No hay pedidos web nuevos por ahora.", false)
                }
            }.onFailure { err ->
                val msg = mensajeAmigableTiendaWeb(err, "No se pudieron consultar los pedidos web.")
                _state.update { it.copy(revisandoPedidos = false, errorWeb = msg) }
                onStatusMessage(msg, true)
            }
        }
    }

    fun actualizarDominioBase(nuevoDominio: String) {
        val limpio = nuevoDominio.trim().trimEnd('/')
        if (!limpio.startsWith("https://") || limpio.length <= "https://".length || limpio.contains(' ')) {
            val msg = "Ingresa un dominio válido que empiece con https://"
            _state.update { it.copy(errorWeb = msg) }
            onStatusMessage(msg, true)
            return
        }
        val parsed = runCatching { Uri.parse(limpio) }.getOrNull()
        val host = parsed?.host
        if (host.isNullOrBlank() || !host.contains('.')) {
            val msg = "El dominio debe incluir un host válido (por ejemplo https://tu-sitio.web.app)."
            _state.update { it.copy(errorWeb = msg) }
            onStatusMessage(msg, true)
            return
        }
        val cleanBase = limpiarDominioBase(limpio)
        val nuevaUrlTienda = construirUrlTienda(cleanBase, currentUserId)
        val estabaAcortado = _state.value.urlCorta.isNotBlank()
        val cortaGuardada = repository.obtenerUrlCortaGuardada(nuevaUrlTienda).orEmpty()
        if (cortaGuardada.isEmpty()) {
            repository.limpiarUrlCorta()
        }
        repository.guardarDominioWebBase(cleanBase)
        _state.update {
            it.copy(
                dominioBase = cleanBase,
                urlTienda = nuevaUrlTienda,
                urlCorta = cortaGuardada,
                errorWeb = null
            )
        }
        onStatusMessage("Dominio de tienda web actualizado.", false)
        if (estabaAcortado && cortaGuardada.isEmpty() && nuevaUrlTienda.isNotBlank()) {
            acortarEnlaceTienda()
        }
    }

    fun acortarEnlaceTienda() {
        val urlLarga = _state.value.urlTienda
        if (urlLarga.isBlank() || _state.value.acortandoEnlace) return
        val cacheada = repository.obtenerUrlCortaGuardada(urlLarga)
        if (!cacheada.isNullOrBlank()) {
            _state.update { it.copy(urlCorta = cacheada, errorWeb = null) }
            onStatusMessage("Enlace corto listo para compartir.", false)
            return
        }
        scope.launch {
            _state.update { it.copy(acortandoEnlace = true, errorWeb = null) }
            val res = UrlShortener.acortarUrl(urlLarga)
            if (isStopping || _state.value.urlTienda != urlLarga) {
                _state.update { it.copy(acortandoEnlace = false) }
                return@launch
            }
            res.onSuccess { urlCorta ->
                repository.guardarUrlCorta(urlLarga, urlCorta)
                _state.update {
                    it.copy(
                        urlCorta = urlCorta,
                        acortandoEnlace = false,
                        errorWeb = null
                    )
                }
                onStatusMessage("Enlace corto listo para WhatsApp: $urlCorta", false)
            }.onFailure {
                _state.update { it.copy(acortandoEnlace = false) }
                onStatusMessage(
                    "No se pudo acortar el enlace. Revisa tu conexión a internet e intenta de nuevo.",
                    true
                )
            }
        }
    }

    fun usarEnlaceCompleto() {
        repository.limpiarUrlCorta()
        _state.update { it.copy(urlCorta = "") }
        onStatusMessage("Se restauró el enlace completo del catálogo.", false)
    }

    private fun iniciarObservadorMeta() {
        metaObserverJob?.cancel()
        metaObserverJob = scope.launch {
            webStoreRepository.observeStoreMeta(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (!isStopping && Firebase.auth.currentUser?.uid == currentUserId) {
                        val root = firestoreError ?: error
                        _state.update {
                            it.copy(
                                errorWeb = mensajeAmigableTiendaWeb(
                                    root,
                                    "No se pudo leer el estado de tu catálogo web."
                                )
                            )
                        }
                    }
                }
                .collect { meta ->
                    if (meta == null) return@collect
                    val sincronizandoAhora = publishMutex.isLocked
                    if (!sincronizandoAhora) {
                        repository.guardarCatalogoWebActivo(meta.activa)
                        onSyncBackgroundJob(meta.activa)
                    }
                    _state.update { current ->
                        current.copy(
                            catalogoActivo = if (sincronizandoAhora) current.catalogoActivo else meta.activa,
                            ultimaPublicacionMillis = meta.updatedAt?.toDate()?.time
                                ?: current.ultimaPublicacionMillis,
                            productosPublicadosCount = meta.productosCount.toInt(),
                            errorWeb = null
                        )
                    }
                }
        }
    }

    private fun iniciarObservadorPedidosWeb() {
        ordersObserverJob?.cancel()
        ordersObserverJob = scope.launch {
            webStoreRepository.observePendingWebOrders(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (!isStopping && Firebase.auth.currentUser?.uid == currentUserId) {
                        val root = firestoreError ?: error
                        _state.update {
                            it.copy(
                                errorWeb = mensajeAmigableTiendaWeb(
                                    root,
                                    "No se pudieron escuchar los pedidos web entrantes."
                                )
                            )
                        }
                    }
                }
                .collect { pendingOrders ->
                    if (pendingOrders.isNotEmpty() && !isStopping) {
                        procesarPedidosEntrantes(pendingOrders)
                    }
                }
        }
    }

    private fun iniciarAutoPublicacion() {
        autoPublishJob?.cancel()
        autoPublishJob = scope.launch {
            var primeraEmision = true
            catalogFingerprintFlow
                .distinctUntilChanged()
                .collectLatest { fp ->
                    if (isStopping) return@collectLatest
                    if (!_state.value.catalogoActivo) {
                        if (primeraEmision) primeraEmision = false
                        return@collectLatest
                    }
                    if (fp == ultimoFingerprintPublicado && ultimoEstadoPublicado == true) {
                        if (primeraEmision) primeraEmision = false
                        return@collectLatest
                    }

                    val delayMs = if (primeraEmision) 800L else AUTO_PUBLISH_DEBOUNCE_MS
                    primeraEmision = false
                    delay(delayMs)
                    if (!isStopping && _state.value.catalogoActivo && fp != ultimoFingerprintPublicado) {
                        activePublishJob = scope.launch {
                            ejecutarPublicacion(
                                activa = true,
                                esManual = false,
                                esToggle = false,
                                estadoAnteriorToggle = true,
                                fingerprintObjetivo = fp
                            )
                        }
                    }
                }
        }
    }

    private suspend fun ejecutarPublicacion(
        activa: Boolean,
        esManual: Boolean,
        esToggle: Boolean,
        estadoAnteriorToggle: Boolean,
        fingerprintObjetivo: Int?
    ) {
        publishMutex.withLock {
            if (isStopping || Firebase.auth.currentUser?.uid != currentUserId) return
            val config = repository.config.value
            val metodosCobro = repository.metodosCobro.value
            val opcionesCatalogo = repository.opcionesCatalogo.value
            val productos = repository.obtenerProductosAhora()
            val fpActual = fingerprintObjetivo ?: fingerprintDeCatalogo(
                config,
                productos,
                metodosCobro,
                opcionesCatalogo
            )
            if (!esManual && fpActual == ultimoFingerprintPublicado && ultimoEstadoPublicado == activa) {
                return
            }

            _state.update { it.copy(sincronizando = true, errorWeb = null) }
            val res = webStoreRepository.publishStoreCatalog(
                expectedUid = currentUserId,
                config = config,
                metodosCobro = metodosCobro,
                opcionesCatalogo = opcionesCatalogo,
                productos = productos,
                activa = activa
            )
            res.onSuccess {
                ultimoFingerprintPublicado = fpActual
                ultimoEstadoPublicado = activa
                repository.guardarUltimoFingerprintCatalogoPublicado(fpActual)
                repository.guardarCatalogoWebActivo(activa)
                _state.update {
                    it.copy(
                        catalogoActivo = activa,
                        sincronizando = false,
                        ultimaPublicacionMillis = System.currentTimeMillis(),
                        productosPublicadosCount = productos.count { p -> p.id > 0 },
                        errorWeb = null
                    )
                }
                if (esManual) {
                    val msg = if (activa) {
                        "Catálogo web publicado (${productos.count { p -> p.id > 0 }} producto(s))."
                    } else {
                        "Catálogo web pausado. Los clientes no podrán enviar nuevos pedidos."
                    }
                    onStatusMessage(msg, false)
                } else if (activa) {
                    onStatusMessage("Página web actualizada automáticamente.", false)
                }
            }.onFailure { err ->
                val msg = mensajeAmigableTiendaWeb(err, "No se pudo actualizar el catálogo web.")
                if (esToggle) {
                    repository.guardarCatalogoWebActivo(estadoAnteriorToggle)
                }
                _state.update {
                    it.copy(
                        catalogoActivo = if (esToggle) estadoAnteriorToggle else it.catalogoActivo,
                        sincronizando = false,
                        errorWeb = msg
                    )
                }
                if (esManual) {
                    onStatusMessage(msg, true)
                }
            }
        }
    }

    private suspend fun procesarPedidosEntrantes(orders: List<IncomingWebOrder>): Int {
        var nuevosImportados = 0
        WebOrderImportLock.mutex.withLock {
            if (isStopping || Firebase.auth.currentUser?.uid != currentUserId) return 0
            val yaImportados = repository.obtenerPedidosWebImportadosIds().toMutableSet()

            for (order in orders) {
                if (isStopping) break
                if (order.id in yaImportados) {
                    // Retry marking remote doc as imported if a prior update failed offline.
                    webStoreRepository.markWebOrderImported(currentUserId, order.id)
                    continue
                }

                val lineas = order.items.map { item ->
                    WebOrderLineInput(
                        productoId = item.productoId,
                        nombreProducto = item.nombreProducto,
                        cantidad = item.cantidad,
                        precioUnitario = item.precioUnitario
                    )
                }
                val comprobantePath = if (order.comprobanteDataUrl.isNotBlank()) {
                    repository.guardarComprobantePagoWeb(order.comprobanteDataUrl)
                } else {
                    ""
                }
                val creado = repository.crearPedidoDesdeWeb(
                    clienteNombre = order.clienteNombre,
                    clienteTelefono = order.clienteTelefono,
                    notasCliente = order.notas,
                    itemsWeb = lineas,
                    metodoEntrega = order.metodoEntrega,
                    modalidadPago = order.modalidadPago,
                    metodoPago = order.metodoPago,
                    cuentaPagoDestino = order.cuentaPagoDestino,
                    montoPagadoUsd = order.montoPagadoUsd,
                    montoPagadoBs = order.montoPagadoBs,
                    tasaEuroBcvUsada = order.tasaEuroBcvUsada,
                    referenciaPago = order.referenciaPago,
                    pagadorDatos = order.pagadorDatos,
                    comprobantePath = comprobantePath,
                    deliveryCostoUsd = order.deliveryCostoUsd,
                    deliveryDistanciaKm = order.deliveryDistanciaKm,
                    deliveryDireccion = order.deliveryDireccion,
                    envioEmpresa = order.envioEmpresa,
                    envioNombre = order.envioNombre,
                    envioApellido = order.envioApellido,
                    envioCedula = order.envioCedula,
                    envioTelefono = order.envioTelefono,
                    envioOficina = order.envioOficina
                )
                creado.onSuccess { pedido ->
                    repository.marcarPedidoWebImportadoLocal(order.id)
                    yaImportados += order.id
                    nuevosImportados++
                    _state.update {
                        it.copy(pedidosImportadosSesion = it.pedidosImportadosSesion + 1)
                    }
                    onNewWebOrderImported(order, pedido)
                    val etiquetaEmpresa = when (order.envioEmpresa.trim().lowercase()) {
                        "mrw" -> "MRW"
                        "tealca" -> "Tealca"
                        "zoom" -> "Zoom"
                        else -> ""
                    }
                    val etiquetaEntrega = when (order.metodoEntrega) {
                        "delivery" -> " • 🚚 Con Delivery"
                        "retiro" -> " • 🏪 Retiro en persona"
                        "envio_nacional" -> if (etiquetaEmpresa.isNotEmpty()) {
                            " • 📦 Envío $etiquetaEmpresa"
                        } else {
                            " • 📦 Envío nacional"
                        }
                        else -> ""
                    }
                    val moneda = repository.config.value.simboloMoneda
                    val etiquetaPago = when {
                        pedido.pagoRecibido -> " • ✅ Pagado (⚡ Fabricación inmediata)"
                        pedido.montoAbonado > 0.0 -> " • 🟡 Abonado ($moneda${formatearNumero(pedido.montoAbonado)})"
                        else -> " • 🔴 Sin pago"
                    }
                    onStatusMessage(
                        "¡Nuevo pedido web #${pedido.numeroPedido} de ${pedido.clienteNombre}$etiquetaEntrega$etiquetaPago! Ya está en Pedidos pendientes.",
                        false
                    )
                    webStoreRepository.markWebOrderImported(currentUserId, order.id)
                }.onFailure { err ->
                    if (comprobantePath.isNotBlank()) {
                        runCatching { java.io.File(comprobantePath).delete() }
                    }
                    onStatusMessage(
                        "No se pudo importar el pedido web de ${order.clienteNombre}: ${err.message ?: "error inesperado"}.",
                        true
                    )
                }
            }
        }
        return nuevosImportados
    }

    private fun mensajeAmigableTiendaWeb(error: Throwable, fallback: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val raw = firestoreError?.message ?: error.message.orEmpty()
        return when {
            raw.contains("Quota exceeded", ignoreCase = true) ->
                "Se alcanzó el límite diario de la nube. Intenta nuevamente mañana."
            firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "No tienes permiso para acceder al catálogo web. Verifica tu sesión de Google."
            firestoreError?.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                firestoreError?.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Sin conexión estable a internet. Intenta de nuevo al reconectar."
            firestoreError?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Tu sesión de Google expiró. Vuelve a iniciar sesión."
            else -> fallback
        }
    }

    companion object {
        private const val AUTO_PUBLISH_DEBOUNCE_MS = 1200L

        fun limpiarDominioBase(dominioBase: String): String {
            var base = dominioBase.trim()
                .substringBefore('?')
                .substringBefore('#')
                .trimEnd('/')
            if (base.endsWith("/index.html", ignoreCase = true)) {
                base = base.removeSuffix("/index.html").removeSuffix("/INDEX.HTML").trimEnd('/')
            }
            return base
        }

        fun construirUrlTienda(dominioBase: String, uid: String): String {
            val base = limpiarDominioBase(dominioBase)
            if (base.isEmpty() || uid.isBlank()) return ""
            return "$base/?t=${Uri.encode(uid)}"
        }

        fun fingerprintDeCatalogo(
            config: TallerConfig,
            productos: List<ProductoEntity>,
            metodosCobro: MetodosCobroConfig = MetodosCobroConfig(),
            opcionesCatalogo: OpcionesCatalogoConfig = defaultOpcionesCatalogoConfig()
        ): Int {
            var hash = config.hashCode()
            val resumen = productos
                .filter { it.id > 0 }
                .sortedBy { it.id }
                .map {
                    val imgModified = if (it.imagenPath.isNotBlank()) {
                        runCatching { java.io.File(it.imagenPath).lastModified() }.getOrDefault(0L)
                    } else 0L
                    listOf(it.id, it.nombre, it.genero, it.precioVenta, it.imagenPath, imgModified)
                }
            hash = 31 * hash + resumen.hashCode()
            hash = 31 * hash + metodosCobro.cuentasNacionalesActivas.hashCode()
            hash = 31 * hash + metodosCobro.pagosMovilesActivos.hashCode()
            hash = 31 * hash + if (metodosCobro.binanceActivoYValido) metodosCobro.binance.hashCode() else 0
            hash = 31 * hash + metodosCobro.tasaEuroBcvEfectiva.hashCode()
            hash = 31 * hash + metodosCobro.tasaEuroBcvActualizada.hashCode()
            hash = 31 * hash + opcionesCatalogo.hashCode()
            return hash
        }
    }
}
