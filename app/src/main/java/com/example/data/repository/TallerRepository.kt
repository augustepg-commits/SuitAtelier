package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.backup.TallerBackupPayload
import com.example.data.backup.TallerBackupSerializer
import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.local.RecetaItemEntity
import com.example.data.local.TallerDao
import com.example.data.local.TallerDatabase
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

data class TallerConfig(
    val nombreTaller: String,
    val simboloMoneda: String
)

class TallerRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao: TallerDao = TallerDatabase.obtenerInstancia(appContext).tallerDao()
    private val prefs = appContext.getSharedPreferences("taller_prefs", Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(
        TallerConfig(
            nombreTaller = prefs.getString("nombre_taller", DEFAULT_TALLER_NAME) ?: DEFAULT_TALLER_NAME,
            simboloMoneda = prefs.getString("simbolo_moneda", DEFAULT_CURRENCY) ?: DEFAULT_CURRENCY
        )
    )
    val config: StateFlow<TallerConfig> = _config.asStateFlow()

    val materiales: Flow<List<MaterialEntity>> = dao.observarMateriales()
    val productos: Flow<List<ProductoEntity>> = dao.observarProductos()
    val recetas: Flow<List<RecetaItemEntity>> = dao.observarTodasLasRecetas()
    val pedidosPendientes: Flow<List<PedidoEntity>> = dao.observarPedidosPendientes()
    val ventasConcretadas: Flow<List<PedidoEntity>> = dao.observarVentasConcretadas()
    val todosLosItemsDePedidos: Flow<List<PedidoItemEntity>> = dao.observarTodosLosItemsDePedidos()

    suspend fun inicializarSiVacio() {
        cargarDatosInicialesSiEstaVacio(dao)
    }

    suspend fun agregarMaterial(
        nombre: String,
        unidad: String,
        costo: Double,
        cantidad: Double,
        imagenPath: String = ""
    ) {
        dao.insertarMaterial(
            MaterialEntity(
                nombre = nombre.trim(),
                unidad = unidad.trim().ifEmpty { "ud" },
                costoUnitario = costo,
                cantidadDisponible = cantidad,
                imagenPath = imagenPath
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

    suspend fun obtenerRecetaDeProducto(productoId: Int): List<RecetaItemEntity> {
        return dao.obtenerRecetaDeProducto(productoId)
    }

    suspend fun eliminarProductoConReceta(productoId: Int) {
        dao.eliminarProductoConReceta(productoId)
    }

    suspend fun crearPedido(
        clienteNombre: String,
        clienteTelefono: String,
        itemsSeleccionados: List<Pair<ProductoEntity, Int>>
    ): Result<PedidoEntity> {
        return dao.crearPedidoConItems(clienteNombre, clienteTelefono, itemsSeleccionados)
    }

    suspend fun editarPedidoPendiente(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevosItems: List<Pair<ProductoEntity, Int>>
    ): Result<Unit> {
        return dao.editarPedidoPendiente(pedidoOriginal, nuevoCliente, nuevoTelefono, nuevosItems)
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

    fun guardarConfiguracion(nuevoNombre: String, nuevaMoneda: String) {
        val limpioNombre = nuevoNombre.trim().ifEmpty { DEFAULT_TALLER_NAME }
        val limpioMoneda = nuevaMoneda.trim().ifEmpty { DEFAULT_CURRENCY }
        prefs.edit()
            .putString("nombre_taller", limpioNombre)
            .putString("simbolo_moneda", limpioMoneda)
            .apply()
        _config.value = TallerConfig(
            nombreTaller = limpioNombre,
            simboloMoneda = limpioMoneda
        )
    }

    // --- Respaldo y Restauración ---
    suspend fun construirRespaldoActual(): TallerBackupPayload = withContext(Dispatchers.IO) {
        TallerBackupPayload(
            version = 1,
            fechaExportacionMillis = System.currentTimeMillis(),
            config = _config.value,
            materiales = dao.obtenerMaterialesAhora(),
            productos = dao.obtenerProductosAhora(),
            recetas = dao.obtenerTodasLasRecetasAhora(),
            pedidos = dao.obtenerTodosLosPedidosAhora(),
            pedidoItems = dao.obtenerTodosLosItemsAhora()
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
            dao.restaurarRespaldoCompleto(
                materiales = payload.materiales,
                productos = payload.productos,
                recetas = payload.recetas,
                pedidos = payload.pedidos,
                pedidoItems = payload.pedidoItems
            )
            guardarConfiguracion(payload.config.nombreTaller, payload.config.simboloMoneda)
        }
    }

    fun sugerirNombreArchivoRespaldo(): String {
        val fecha = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
        return "respaldo_taller_$fecha.json"
    }

    companion object {
        private const val DEFAULT_TALLER_NAME = "Taller de Corbatines y Tirantes"
        private const val DEFAULT_CURRENCY = "$"
    }
}
