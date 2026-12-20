package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.backup.TallerBackupPayload
import com.example.data.backup.TallerBackupSerializer
import com.example.data.local.EditedOrderLineInput
import com.example.data.local.GastoEntity
import com.example.data.local.ManualOrderLineInput
import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.local.RecetaItemEntity
import com.example.data.local.TallerDao
import com.example.data.local.TallerDatabase
import com.example.data.local.WebOrderLineInput
import com.example.data.local.cargarDatosInicialesSiEstaVacio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.util.WorkshopLocationHelper
import com.example.util.codificarImagenRespaldoDataUrl
import com.example.util.guardarComprobantePagoLocal
import com.example.util.guardarImagenRespaldoLocal
import com.example.util.limpiarComprobantesAntiguos

data class TallerConfig(
    val nombreTaller: String,
    val simboloMoneda: String,
    val latitudTaller: Double? = null,
    val longitudTaller: Double? = null,
    val direccionTaller: String = "",
    val telefonoTaller: String = ""
) {
    val tieneUbicacionTaller: Boolean
        get() = WorkshopLocationHelper.coordenadasValidas(latitudTaller, longitudTaller)
}

class TallerRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao: TallerDao = TallerDatabase.obtenerInstancia(appContext).tallerDao()
    private val prefs = appContext.getSharedPreferences("taller_prefs", Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(leerConfigNormalizada())
    val config: StateFlow<TallerConfig> = _config.asStateFlow()

    private val _metodosCobro = MutableStateFlow(leerMetodosCobroInicial())
    val metodosCobro: StateFlow<MetodosCobroConfig> = _metodosCobro.asStateFlow()

    private val _opcionesCatalogo = MutableStateFlow(leerOpcionesCatalogoInicial())
    val opcionesCatalogo: StateFlow<OpcionesCatalogoConfig> = _opcionesCatalogo.asStateFlow()

    private fun leerConfigNormalizada(): TallerConfig {
        val rawNombre = prefs.getString("nombre_taller", DEFAULT_TALLER_NAME)
        val nombreNormalizado = normalizarNombreTaller(rawNombre)
        if (!rawNombre.isNullOrBlank() && nombreNormalizado != rawNombre.trim()) {
            prefs.edit().putString("nombre_taller", nombreNormalizado).apply()
        }
        val moneda = prefs.getString("simbolo_moneda", DEFAULT_CURRENCY)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_CURRENCY
        val lat = prefs.getString(KEY_TALLER_LAT, null)?.toDoubleOrNull()
        val lng = prefs.getString(KEY_TALLER_LNG, null)?.toDoubleOrNull()
        val coordsValidas = WorkshopLocationHelper.coordenadasValidas(lat, lng)
        val direccion = prefs.getString(KEY_TALLER_ADDRESS, "").orEmpty().trim().take(240)
        val telefono = prefs.getString(KEY_TALLER_PHONE, "").orEmpty().trim().take(40)
        return TallerConfig(
            nombreTaller = nombreNormalizado,
            simboloMoneda = moneda,
            latitudTaller = if (coordsValidas) lat else null,
            longitudTaller = if (coordsValidas) lng else null,
            direccionTaller = direccion,
            telefonoTaller = telefono
        )
    }

    private fun leerMetodosCobroInicial(): MetodosCobroConfig {
        val raw = prefs.getString(KEY_PAYMENT_METHODS_JSON, null)
        if (raw.isNullOrBlank()) {
            val inicial = defaultMetodosCobroConfig()
            prefs.edit()
                .putString(KEY_PAYMENT_METHODS_JSON, MetodosCobroSerializer.toJsonString(inicial))
                .apply()
            return inicial
        }
        return MetodosCobroSerializer.fromJsonString(raw).getOrElse { defaultMetodosCobroConfig() }
    }

    private fun leerOpcionesCatalogoInicial(): OpcionesCatalogoConfig {
        val raw = prefs.getString(KEY_CATALOG_OPTIONS_JSON, null)
        if (raw.isNullOrBlank()) {
            val inicial = defaultOpcionesCatalogoConfig()
            prefs.edit()
                .putString(KEY_CATALOG_OPTIONS_JSON, OpcionesCatalogoSerializer.toJsonString(inicial))
                .apply()
            return inicial
        }
        return OpcionesCatalogoSerializer.fromJsonString(raw).getOrElse { defaultOpcionesCatalogoConfig() }
    }

    val materiales: Flow<List<MaterialEntity>> = dao.observarMateriales()
    val productos: Flow<List<ProductoEntity>> = dao.observarProductos()
    val recetas: Flow<List<RecetaItemEntity>> = dao.observarTodasLasRecetas()
    val pedidosPendientes: Flow<List<PedidoEntity>> = dao.observarPedidosPendientes()
    val ventasConcretadas: Flow<List<PedidoEntity>> = dao.observarVentasConcretadas()
    val todosLosItemsDePedidos: Flow<List<PedidoItemEntity>> = dao.observarTodosLosItemsDePedidos()
    val gastos: Flow<List<GastoEntity>> = dao.observarGastos()

    suspend fun inicializarSiVacio() {
        cargarDatosInicialesSiEstaVacio(dao)
    }

    suspend fun agregarMaterial(
        nombre: String,
        unidad: String,
        costo: Double,
        cantidad: Double,
        imagenPath: String = "",
        stockMinimo: Double = 2.0
    ) {
        dao.insertarMaterial(
            MaterialEntity(
                nombre = nombre.trim(),
                unidad = unidad.trim().ifEmpty { "ud" },
                costoUnitario = costo,
                cantidadDisponible = cantidad,
                imagenPath = imagenPath,
                stockMinimo = stockMinimo.coerceAtLeast(0.0)
            )
        )
    }

    suspend fun actualizarMaterial(material: MaterialEntity) {
        dao.actualizarMaterial(material)
    }

    suspend fun eliminarMaterial(materialId: Int): Int {
        return dao.eliminarMaterialYContarRecetas(materialId)
    }

    suspend fun crearProductoConReceta(
        nombre: String,
        genero: String,
        precioVenta: Double,
        itemsReceta: List<Pair<Int, Double>>,
        imagenPath: String = ""
    ) {
        dao.guardarProductoConReceta(nombre, genero, precioVenta, itemsReceta, imagenPath)
    }

    suspend fun actualizarProductoConReceta(
        productoOriginal: ProductoEntity,
        nuevoNombre: String,
        nuevoGenero: String,
        nuevoPrecioVenta: Double,
        itemsReceta: List<Pair<Int, Double>>,
        nuevoImagenPath: String = productoOriginal.imagenPath
    ) {
        dao.actualizarProductoConReceta(
            productoOriginal = productoOriginal,
            nuevoNombre = nuevoNombre,
            nuevoGenero = nuevoGenero,
            nuevoPrecioVenta = nuevoPrecioVenta,
            itemsReceta = itemsReceta,
            nuevoImagenPath = nuevoImagenPath
        )
    }

    suspend fun actualizarPrecioProducto(producto: ProductoEntity, nuevoPrecioVenta: Double) {
        if (!nuevoPrecioVenta.isFinite() || nuevoPrecioVenta <= 0.0) return
        dao.actualizarProducto(producto.copy(precioVenta = nuevoPrecioVenta))
    }

    suspend fun obtenerRecetaDeProducto(productoId: Int): List<RecetaItemEntity> {
        return dao.obtenerRecetaDeProducto(productoId)
    }

    suspend fun eliminarProductoConReceta(productoId: Int) {
        dao.eliminarProductoConReceta(productoId)
    }

    suspend fun obtenerProductosAhora(): List<ProductoEntity> {
        return dao.obtenerProductosAhora()
    }

    suspend fun crearPedido(
        clienteNombre: String,
        clienteTelefono: String,
        itemsSeleccionados: List<Pair<ProductoEntity, Int>>
    ): Result<PedidoEntity> {
        return dao.crearPedidoConItems(clienteNombre, clienteTelefono, itemsSeleccionados)
    }

    suspend fun crearPedidoManual(
        clienteNombre: String,
        clienteTelefono: String,
        itemsSeleccionados: List<ManualOrderLineInput>,
        notas: String = "",
        fechaEntregaMillis: Long? = null,
        metodoEntrega: String = "retiro",
        direccionEntrega: String = "",
        montoAbonado: Double = 0.0,
        pagoRecibido: Boolean = false,
        descuentoMonto: Double = 0.0
    ): Result<PedidoEntity> {
        return dao.crearPedidoManualConItems(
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
    }

    suspend fun crearPedidoDesdeWeb(
        clienteNombre: String,
        clienteTelefono: String,
        notasCliente: String,
        itemsWeb: List<WebOrderLineInput>,
        metodoEntrega: String = "",
        modalidadPago: String = "",
        metodoPago: String = "",
        cuentaPagoDestino: String = "",
        montoPagadoUsd: Double = 0.0,
        montoPagadoBs: Double = 0.0,
        tasaEuroBcvUsada: Double = 0.0,
        referenciaPago: String = "",
        pagadorDatos: String = "",
        comprobantePath: String = "",
        deliveryCostoUsd: Double = 0.0,
        deliveryDistanciaKm: Double = 0.0,
        deliveryDireccion: String = "",
        envioEmpresa: String = "",
        envioNombre: String = "",
        envioApellido: String = "",
        envioCedula: String = "",
        envioTelefono: String = "",
        envioOficina: String = ""
    ): Result<PedidoEntity> {
        return dao.crearPedidoDesdeWeb(
            clienteNombre = clienteNombre,
            clienteTelefono = clienteTelefono,
            notasCliente = notasCliente,
            itemsWeb = itemsWeb,
            metodoEntrega = metodoEntrega,
            modalidadPago = modalidadPago,
            metodoPago = metodoPago,
            cuentaPagoDestino = cuentaPagoDestino,
            montoPagadoUsd = montoPagadoUsd,
            montoPagadoBs = montoPagadoBs,
            tasaEuroBcvUsada = tasaEuroBcvUsada,
            referenciaPago = referenciaPago,
            pagadorDatos = pagadorDatos,
            comprobantePath = comprobantePath,
            deliveryCostoUsd = deliveryCostoUsd,
            deliveryDistanciaKm = deliveryDistanciaKm,
            deliveryDireccion = deliveryDireccion,
            envioEmpresa = envioEmpresa,
            envioNombre = envioNombre,
            envioApellido = envioApellido,
            envioCedula = envioCedula,
            envioTelefono = envioTelefono,
            envioOficina = envioOficina,
            opcionesCatalogo = _opcionesCatalogo.value,
            simboloMoneda = _config.value.simboloMoneda
        )
    }

    suspend fun guardarComprobantePagoWeb(dataUrl: String): String = withContext(Dispatchers.IO) {
        guardarComprobantePagoLocal(appContext, dataUrl)
    }

    suspend fun limpiarComprobantesAntiguosSiAplica(maxEdadDias: Int = 90): Int = withContext(Dispatchers.IO) {
        val rutasActivas = dao.obtenerTodosLosPedidosAhora()
            .mapNotNull { it.comprobantePath.trim().takeIf(String::isNotEmpty) }
            .toSet()
        limpiarComprobantesAntiguos(appContext, rutasActivas, maxEdadDias)
    }

    suspend fun editarPedidoPendiente(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevosItems: List<Pair<ProductoEntity, Int>>
    ): Result<Unit> {
        return dao.editarPedidoPendiente(pedidoOriginal, nuevoCliente, nuevoTelefono, nuevosItems)
    }

    suspend fun editarPedidoPendienteConLineas(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevasLineas: List<EditedOrderLineInput>
    ): Result<Unit> {
        return dao.editarPedidoPendienteConLineas(pedidoOriginal, nuevoCliente, nuevoTelefono, nuevasLineas)
    }

    suspend fun eliminarPedidoPendiente(pedidoId: Int) {
        dao.eliminarPedidoPendiente(pedidoId)
    }

    suspend fun editarVentaConcretada(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevosItems: List<Pair<ProductoEntity, Int>>
    ): Result<Unit> {
        return dao.editarVentaConcretada(pedidoOriginal, nuevoCliente, nuevoTelefono, nuevosItems)
    }

    suspend fun editarVentaConcretadaConLineas(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevasLineas: List<EditedOrderLineInput>
    ): Result<Unit> {
        return dao.editarVentaConcretadaConLineas(pedidoOriginal, nuevoCliente, nuevoTelefono, nuevasLineas)
    }

    suspend fun eliminarVentaConcretada(pedido: PedidoEntity) {
        dao.eliminarVentaConcretada(pedido)
    }

    suspend fun devolverVentaAPendientes(pedido: PedidoEntity) {
        dao.devolverVentaAPendientes(pedido)
    }

    suspend fun cambiarEstadoPedido(
        pedido: PedidoEntity,
        nuevoPedidoListo: Boolean,
        nuevoPagoRecibido: Boolean
    ): Result<Boolean> {
        return dao.cambiarEstadoPedido(pedido, nuevoPedidoListo, nuevoPagoRecibido)
    }

    suspend fun marcarPagoNoRecibido(pedidoId: Int) {
        dao.marcarPagoNoRecibido(pedidoId)
    }

    suspend fun actualizarAbono(pedidoId: Int, montoAbonado: Double) {
        dao.actualizarAbonoPedido(pedidoId, montoAbonado.coerceAtLeast(0.0))
    }

    suspend fun actualizarNotasPedido(pedidoId: Int, notas: String) {
        dao.actualizarNotasPedido(pedidoId, notas.trim())
    }

    suspend fun actualizarEtapaProduccion(pedidoId: Int, etapa: String, pedidoListo: Boolean) {
        dao.actualizarEtapaProduccion(pedidoId, etapa, pedidoListo)
    }

    suspend fun actualizarFechaEntrega(pedidoId: Int, fechaMillis: Long?) {
        dao.actualizarFechaEntrega(pedidoId, fechaMillis)
    }

    suspend fun obtenerItemsDePedidoAhora(pedidoId: Int): List<PedidoItemEntity> {
        return dao.obtenerItemsDePedido(pedidoId)
    }

    suspend fun restaurarPedidoEliminado(pedido: PedidoEntity, items: List<PedidoItemEntity>) {
        dao.reinsertarPedidoConItems(pedido, items)
    }

    suspend fun agregarGasto(concepto: String, categoria: String, monto: Double, fechaMillis: Long = System.currentTimeMillis()) {
        dao.insertarGasto(
            GastoEntity(
                concepto = concepto.trim(),
                categoria = categoria.trim().ifEmpty { "Otros" },
                monto = monto.coerceAtLeast(0.0),
                fechaMillis = fechaMillis
            )
        )
    }

    suspend fun eliminarGasto(gastoId: Int) {
        dao.eliminarGastoPorId(gastoId)
    }

    fun guardarConfiguracion(
        nuevoNombre: String,
        nuevaMoneda: String,
        nuevoTelefono: String = _config.value.telefonoTaller
    ) {
        val limpioNombre = nuevoNombre.trim().ifEmpty { DEFAULT_TALLER_NAME }
        val limpioMoneda = nuevaMoneda.trim().ifEmpty { DEFAULT_CURRENCY }
        val limpioTelefono = nuevoTelefono.trim().take(40)
        prefs.edit()
            .putString("nombre_taller", limpioNombre)
            .putString("simbolo_moneda", limpioMoneda)
            .putString(KEY_TALLER_PHONE, limpioTelefono)
            .apply()
        _config.value = _config.value.copy(
            nombreTaller = limpioNombre,
            simboloMoneda = limpioMoneda,
            telefonoTaller = limpioTelefono
        )
    }

    fun guardarUbicacionTaller(
        latitud: Double?,
        longitud: Double?,
        direccion: String
    ) {
        val validas = WorkshopLocationHelper.coordenadasValidas(latitud, longitud)
        val direccionLimpia = direccion.trim().take(240)
        val editor = prefs.edit()
        if (validas && latitud != null && longitud != null) {
            editor.putString(KEY_TALLER_LAT, latitud.toString())
                .putString(KEY_TALLER_LNG, longitud.toString())
                .putString(KEY_TALLER_ADDRESS, direccionLimpia)
        } else {
            editor.remove(KEY_TALLER_LAT)
                .remove(KEY_TALLER_LNG)
                .putString(KEY_TALLER_ADDRESS, direccionLimpia)
        }
        editor.apply()
        _config.value = _config.value.copy(
            latitudTaller = if (validas) latitud else null,
            longitudTaller = if (validas) longitud else null,
            direccionTaller = direccionLimpia
        )
    }

    fun guardarMetodosCobro(nuevo: MetodosCobroConfig) {
        val saneado = nuevo.copy(
            cuentasNacionales = nuevo.cuentasNacionales.take(20),
            pagosMoviles = nuevo.pagosMoviles.take(20)
        )
        prefs.edit()
            .putString(KEY_PAYMENT_METHODS_JSON, MetodosCobroSerializer.toJsonString(saneado))
            .apply()
        _metodosCobro.value = saneado
    }

    fun guardarCuentaNacional(cuenta: CuentaNacionalConfig) {
        val actual = _metodosCobro.value
        val lista = actual.cuentasNacionales.toMutableList()
        val idx = lista.indexOfFirst { it.id == cuenta.id }
        if (idx >= 0) {
            lista[idx] = cuenta
        } else if (lista.size < 20) {
            lista.add(cuenta)
        }
        guardarMetodosCobro(actual.copy(cuentasNacionales = lista))
    }

    fun eliminarCuentaNacional(id: String) {
        val actual = _metodosCobro.value
        guardarMetodosCobro(
            actual.copy(cuentasNacionales = actual.cuentasNacionales.filterNot { it.id == id })
        )
    }

    fun guardarPagoMovil(cuenta: PagoMovilConfig) {
        val actual = _metodosCobro.value
        val lista = actual.pagosMoviles.toMutableList()
        val idx = lista.indexOfFirst { it.id == cuenta.id }
        if (idx >= 0) {
            lista[idx] = cuenta
        } else if (lista.size < 20) {
            lista.add(cuenta)
        }
        guardarMetodosCobro(actual.copy(pagosMoviles = lista))
    }

    fun eliminarPagoMovil(id: String) {
        val actual = _metodosCobro.value
        guardarMetodosCobro(
            actual.copy(pagosMoviles = actual.pagosMoviles.filterNot { it.id == id })
        )
    }

    fun guardarBinance(binance: BinanceConfig) {
        val actual = _metodosCobro.value
        guardarMetodosCobro(actual.copy(binance = binance))
    }

    fun actualizarTasaEuroBcvApi(tasa: Double, fecha: String) {
        if (!tasa.isFinite() || tasa <= 0.0) return
        val actual = _metodosCobro.value
        guardarMetodosCobro(
            actual.copy(
                tasaEuroBcvApi = tasa,
                tasaEuroBcvActualizada = fecha.trim().take(80)
            )
        )
    }

    fun guardarTasaEuroBcvManual(tasaManual: Double) {
        val limpia = if (tasaManual.isFinite() && tasaManual > 0.0) tasaManual else 0.0
        val actual = _metodosCobro.value
        guardarMetodosCobro(actual.copy(tasaEuroBcvManual = limpia))
    }

    fun guardarOpcionesCatalogo(nuevo: OpcionesCatalogoConfig) {
        prefs.edit()
            .putString(KEY_CATALOG_OPTIONS_JSON, OpcionesCatalogoSerializer.toJsonString(nuevo))
            .apply()
        _opcionesCatalogo.value = nuevo
    }

    // --- Respaldo y Restauración ---
    suspend fun construirRespaldoActual(): TallerBackupPayload = withContext(Dispatchers.IO) {
        val materiales = dao.obtenerMaterialesAhora()
        val productos = dao.obtenerProductosAhora()
        val materialImages = buildMap<Int, String> {
            for (m in materiales) {
                if (m.imagenPath.isNotBlank()) {
                    val encoded = codificarImagenRespaldoDataUrl(m.imagenPath)
                    if (encoded.isNotBlank()) {
                        put(m.id, encoded)
                    }
                }
            }
        }
        val productoImages = buildMap<Int, String> {
            for (p in productos) {
                if (p.imagenPath.isNotBlank()) {
                    val encoded = codificarImagenRespaldoDataUrl(p.imagenPath)
                    if (encoded.isNotBlank()) {
                        put(p.id, encoded)
                    }
                }
            }
        }
        TallerBackupPayload(
            version = 1,
            fechaExportacionMillis = System.currentTimeMillis(),
            config = _config.value,
            materiales = materiales,
            productos = productos,
            recetas = dao.obtenerTodasLasRecetasAhora(),
            pedidos = dao.obtenerTodosLosPedidosAhora(),
            pedidoItems = dao.obtenerTodosLosItemsAhora(),
            metodosCobro = _metodosCobro.value,
            materialImagesBase64 = materialImages,
            productoImagesBase64 = productoImages,
            gastos = dao.obtenerTodosLosGastosAhora(),
            opcionesCatalogo = _opcionesCatalogo.value
        )
    }

    suspend fun exportarRespaldoAUri(uri: Uri): Result<TallerBackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = construirRespaldoActual()
            val json = TallerBackupSerializer.toJsonString(payload)
            appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: throw IllegalStateException("No se pudo abrir el destino para guardar el archivo.")
            payload
        }
    }

    suspend fun crearArchivoParaCompartir(): Result<Pair<Uri, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = construirRespaldoActual()
            val json = TallerBackupSerializer.toJsonString(payload)
            val backupsDir = File(appContext.cacheDir, "backups").apply { mkdirs() }
            val nombreArchivo = sugerirNombreArchivoRespaldo()
            val archivo = File(backupsDir, nombreArchivo)
            archivo.writeText(json, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                archivo
            )
            uri to nombreArchivo
        }
    }

    suspend fun leerYValidarRespaldo(uri: Uri): Result<TallerBackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val contenido = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IllegalArgumentException("No se pudo leer el archivo seleccionado.")
            TallerBackupSerializer.fromJsonString(contenido).getOrThrow()
        }
    }

    suspend fun restaurarRespaldo(payload: TallerBackupPayload): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val materialesConImagenes = payload.materiales.map { m ->
                val dataUrl = payload.materialImagesBase64[m.id]?.trim().orEmpty()
                val rutaResuelta = when {
                    dataUrl.isNotEmpty() -> {
                        guardarImagenRespaldoLocal(appContext, dataUrl)
                            ?: m.imagenPath.takeIf { it.isNotBlank() && File(it).exists() }.orEmpty()
                    }
                    m.imagenPath.isNotBlank() && File(m.imagenPath).exists() -> m.imagenPath
                    else -> ""
                }
                if (rutaResuelta == m.imagenPath) m else m.copy(imagenPath = rutaResuelta)
            }
            val productosConImagenes = payload.productos.map { p ->
                val dataUrl = payload.productoImagesBase64[p.id]?.trim().orEmpty()
                val rutaResuelta = when {
                    dataUrl.isNotEmpty() -> {
                        guardarImagenRespaldoLocal(appContext, dataUrl)
                            ?: p.imagenPath.takeIf { it.isNotBlank() && File(it).exists() }.orEmpty()
                    }
                    p.imagenPath.isNotBlank() && File(p.imagenPath).exists() -> p.imagenPath
                    else -> ""
                }
                if (rutaResuelta == p.imagenPath) p else p.copy(imagenPath = rutaResuelta)
            }
            dao.restaurarRespaldoCompleto(
                materiales = materialesConImagenes,
                productos = productosConImagenes,
                recetas = payload.recetas,
                pedidos = payload.pedidos,
                pedidoItems = payload.pedidoItems,
                gastos = payload.gastos,
                restaurarGastos = payload.incluyeGastos
            )
            guardarConfiguracion(
                normalizarNombreTaller(payload.config.nombreTaller),
                payload.config.simboloMoneda,
                payload.config.telefonoTaller.ifBlank { _config.value.telefonoTaller }
            )
            if (payload.config.tieneUbicacionTaller || payload.config.direccionTaller.isNotBlank()) {
                guardarUbicacionTaller(
                    latitud = payload.config.latitudTaller,
                    longitud = payload.config.longitudTaller,
                    direccion = payload.config.direccionTaller
                )
            }
            payload.metodosCobro?.let { guardarMetodosCobro(it) }
            payload.opcionesCatalogo?.let { guardarOpcionesCatalogo(it) }
            Unit
        }
    }

    fun sugerirNombreArchivoRespaldo(): String {
        val fecha = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
        return "respaldo_taller_$fecha.json"
    }

    fun esRespaldoAutomaticoActivo(): Boolean =
        prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, true)

    fun guardarRespaldoAutomaticoActivo(activo: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, activo).apply()
    }

    fun obtenerUltimoUidVinculado(): String? =
        prefs.getString(KEY_LAST_LINKED_UID, null)

    fun guardarUltimoUidVinculado(uid: String) {
        prefs.edit().putString(KEY_LAST_LINKED_UID, uid).apply()
    }

    fun esModoInvitado(): Boolean =
        prefs.getBoolean(KEY_GUEST_MODE, false)

    fun guardarModoInvitado(activo: Boolean) {
        prefs.edit().putBoolean(KEY_GUEST_MODE, activo).apply()
    }

    fun esCatalogoWebActivo(): Boolean =
        prefs.getBoolean(KEY_WEB_CATALOG_ENABLED, false)

    fun guardarCatalogoWebActivo(activo: Boolean) {
        prefs.edit().putBoolean(KEY_WEB_CATALOG_ENABLED, activo).apply()
    }

    fun obtenerUltimoFingerprintCatalogoPublicado(): Int? {
        return if (prefs.contains(KEY_LAST_PUBLISHED_CATALOG_FP)) {
            prefs.getInt(KEY_LAST_PUBLISHED_CATALOG_FP, 0)
        } else {
            null
        }
    }

    fun guardarUltimoFingerprintCatalogoPublicado(fingerprint: Int) {
        prefs.edit().putInt(KEY_LAST_PUBLISHED_CATALOG_FP, fingerprint).apply()
    }

    fun obtenerDominioWebBase(defaultUrl: String): String {
        val guardado = prefs.getString(KEY_WEB_BASE_URL, null)?.trim()?.trimEnd('/')
        return if (!guardado.isNullOrBlank()) guardado else defaultUrl.trim().trimEnd('/')
    }

    fun guardarDominioWebBase(url: String) {
        prefs.edit().putString(KEY_WEB_BASE_URL, url.trim().trimEnd('/')).apply()
    }

    fun obtenerUrlCortaGuardada(urlOriginal: String): String? {
        val origenGuardado = prefs.getString(KEY_WEB_SHORT_SOURCE_URL, null)?.trim()
        val cortaGuardada = prefs.getString(KEY_WEB_SHORT_URL, null)?.trim()
        return if (!origenGuardado.isNullOrBlank() &&
            origenGuardado == urlOriginal.trim() &&
            !cortaGuardada.isNullOrBlank()
        ) {
            cortaGuardada
        } else {
            null
        }
    }

    fun guardarUrlCorta(urlOriginal: String, urlCorta: String) {
        prefs.edit()
            .putString(KEY_WEB_SHORT_SOURCE_URL, urlOriginal.trim())
            .putString(KEY_WEB_SHORT_URL, urlCorta.trim())
            .apply()
    }

    fun limpiarUrlCorta() {
        prefs.edit()
            .remove(KEY_WEB_SHORT_SOURCE_URL)
            .remove(KEY_WEB_SHORT_URL)
            .apply()
    }

    fun obtenerPedidosWebImportadosIds(): Set<String> {
        val raw = prefs.getString(KEY_IMPORTED_WEB_ORDER_IDS, "").orEmpty()
        if (raw.isBlank()) return emptySet()
        return raw.split(',').filterTo(LinkedHashSet()) { it.isNotBlank() }
    }

    fun marcarPedidoWebImportadoLocal(orderId: String) {
        val limpio = orderId.trim()
        if (limpio.isEmpty()) return
        val actual = obtenerPedidosWebImportadosIds().toMutableList()
        actual.remove(limpio)
        actual.add(limpio)
        val recortado = if (actual.size > MAX_IMPORTED_WEB_IDS) {
            actual.takeLast(MAX_IMPORTED_WEB_IDS)
        } else {
            actual
        }
        prefs.edit().putString(KEY_IMPORTED_WEB_ORDER_IDS, recortado.joinToString(",")).apply()
    }

    companion object {
        private const val DEFAULT_TALLER_NAME = "Giulia Modistería"
        private const val LEGACY_TALLER_NAME = "Taller de Corbatines y Tirantes"
        private const val LEGACY_SUITE_NAME = "SuiteAtelier"
        private const val LEGACY_SUITE_SPACE_NAME = "Suite Atelier"
        private const val LEGACY_UNACCENTED_NAME = "Giulia Modisteria"
        private const val DEFAULT_CURRENCY = "$"

        internal fun normalizarNombreTaller(nombre: String?): String {
            val limpio = nombre?.trim().orEmpty()
            return if (
                limpio.isEmpty() ||
                limpio.equals(LEGACY_TALLER_NAME, ignoreCase = true) ||
                limpio.equals(LEGACY_SUITE_NAME, ignoreCase = true) ||
                limpio.equals(LEGACY_SUITE_SPACE_NAME, ignoreCase = true) ||
                limpio.equals(LEGACY_UNACCENTED_NAME, ignoreCase = true)
            ) {
                DEFAULT_TALLER_NAME
            } else {
                limpio
            }
        }
        private const val KEY_AUTO_BACKUP_ENABLED = "cloud_auto_backup_enabled"
        private const val KEY_LAST_LINKED_UID = "cloud_last_linked_uid"
        private const val KEY_GUEST_MODE = "guest_mode_enabled"
        private const val KEY_WEB_CATALOG_ENABLED = "web_catalog_enabled"
        private const val KEY_LAST_PUBLISHED_CATALOG_FP = "last_published_catalog_fp"
        private const val KEY_WEB_BASE_URL = "web_store_base_url"
        private const val KEY_WEB_SHORT_SOURCE_URL = "web_store_short_source_url"
        private const val KEY_WEB_SHORT_URL = "web_store_short_url"
        private const val KEY_IMPORTED_WEB_ORDER_IDS = "imported_web_order_ids"
        private const val KEY_PAYMENT_METHODS_JSON = "payment_methods_config_json"
        private const val KEY_CATALOG_OPTIONS_JSON = "catalog_options_config_json"
        private const val KEY_TALLER_LAT = "workshop_origin_lat"
        private const val KEY_TALLER_LNG = "workshop_origin_lng"
        private const val KEY_TALLER_ADDRESS = "workshop_origin_address"
        private const val KEY_TALLER_PHONE = "workshop_phone_whatsapp"
        private const val MAX_IMPORTED_WEB_IDS = 500
    }
}
