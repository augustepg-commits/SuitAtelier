package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.repository.OpcionesCatalogoConfig
import com.example.data.repository.defaultOpcionesCatalogoConfig
import com.example.util.formatearNumero
import kotlinx.coroutines.flow.Flow

data class WebOrderLineInput(
    val productoId: Int,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitario: Double
)

data class ManualOrderLineInput(
    val producto: ProductoEntity,
    val cantidad: Int,
    val variante: String = "",
    val precioUnitarioOverride: Double? = null
)

data class EditedOrderLineInput(
    val producto: ProductoEntity,
    val cantidad: Int,
    val variante: String = "",
    val precioUnitarioOverride: Double? = null,
    val nombreProductoOverride: String? = null
)

@Dao
interface TallerDao {
    // --- Materiales ---
    @Query("SELECT * FROM materiales ORDER BY id ASC")
    fun observarMateriales(): Flow<List<MaterialEntity>>

    @Query("SELECT * FROM materiales ORDER BY id ASC")
    suspend fun obtenerMaterialesAhora(): List<MaterialEntity>

    @Query("SELECT * FROM materiales WHERE id = :id LIMIT 1")
    suspend fun obtenerMaterialPorId(id: Int): MaterialEntity?

    @Insert
    suspend fun insertarMaterial(material: MaterialEntity): Long

    @Update
    suspend fun actualizarMaterial(material: MaterialEntity)

    @Query("UPDATE materiales SET cantidadDisponible = cantidadDisponible - :cantidadRestar WHERE id = :materialId")
    suspend fun restarCantidadMaterial(materialId: Int, cantidadRestar: Double)

    @Query("SELECT COUNT(*) FROM recetas WHERE materialId = :materialId")
    suspend fun contarRecetasConMaterial(materialId: Int): Int

    @Query("DELETE FROM materiales WHERE id = :materialId")
    suspend fun eliminarMaterialPorId(materialId: Int)

    @Transaction
    suspend fun eliminarMaterialYContarRecetas(materialId: Int): Int {
        val recetasAfectadas = contarRecetasConMaterial(materialId)
        eliminarMaterialPorId(materialId)
        return recetasAfectadas
    }

    // --- Productos y Recetas ---
    @Query("SELECT * FROM productos ORDER BY id ASC")
    fun observarProductos(): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos ORDER BY id ASC")
    suspend fun obtenerProductosAhora(): List<ProductoEntity>

    @Query("SELECT * FROM productos WHERE id = :id LIMIT 1")
    suspend fun obtenerProductoPorId(id: Int): ProductoEntity?

    @Query("SELECT * FROM recetas")
    fun observarTodasLasRecetas(): Flow<List<RecetaItemEntity>>

    @Insert
    suspend fun insertarProducto(producto: ProductoEntity): Long

    @Update
    suspend fun actualizarProducto(producto: ProductoEntity)

    @Insert
    suspend fun insertarRecetaItem(item: RecetaItemEntity)

    @Query("SELECT * FROM recetas WHERE productoId = :productoId")
    suspend fun obtenerRecetaDeProducto(productoId: Int): List<RecetaItemEntity>

    @Query("DELETE FROM recetas WHERE productoId = :productoId")
    suspend fun borrarRecetaDeProducto(productoId: Int)

    @Transaction
    suspend fun guardarProductoConReceta(
        nombre: String,
        genero: String,
        precioVenta: Double,
        itemsReceta: List<Pair<Int, Double>>,
        imagenPath: String = ""
    ) {
        val idNuevoProd = insertarProducto(
            ProductoEntity(
                nombre = nombre.trim(),
                genero = genero,
                precioVenta = precioVenta,
                imagenPath = imagenPath
            )
        ).toInt()

        for ((materialId, cantidadUsada) in itemsReceta) {
            if (cantidadUsada > 0.0) {
                insertarRecetaItem(
                    RecetaItemEntity(
                        productoId = idNuevoProd,
                        materialId = materialId,
                        cantidadUsada = cantidadUsada
                    )
                )
            }
        }
    }

    @Transaction
    suspend fun actualizarProductoConReceta(
        productoOriginal: ProductoEntity,
        nuevoNombre: String,
        nuevoGenero: String,
        nuevoPrecioVenta: Double,
        itemsReceta: List<Pair<Int, Double>>,
        nuevoImagenPath: String = productoOriginal.imagenPath
    ) {
        actualizarProducto(
            productoOriginal.copy(
                nombre = nuevoNombre.trim(),
                genero = nuevoGenero,
                precioVenta = nuevoPrecioVenta,
                imagenPath = nuevoImagenPath
            )
        )
        borrarRecetaDeProducto(productoOriginal.id)
        for ((materialId, cantidadUsada) in itemsReceta) {
            if (cantidadUsada > 0.0) {
                insertarRecetaItem(
                    RecetaItemEntity(
                        productoId = productoOriginal.id,
                        materialId = materialId,
                        cantidadUsada = cantidadUsada
                    )
                )
            }
        }
    }

    @Query("DELETE FROM productos WHERE id = :productoId")
    suspend fun eliminarProductoPorId(productoId: Int)

    @Transaction
    suspend fun eliminarProductoConReceta(productoId: Int) {
        borrarRecetaDeProducto(productoId)
        eliminarProductoPorId(productoId)
    }

    // --- Pedidos y Ventas Concretadas ---
    @Query("SELECT * FROM pedidos WHERE concretado = 0 ORDER BY id DESC")
    fun observarPedidosPendientes(): Flow<List<PedidoEntity>>

    @Query("SELECT * FROM pedidos WHERE concretado = 1 ORDER BY fechaConcretadoMillis DESC, id DESC")
    fun observarVentasConcretadas(): Flow<List<PedidoEntity>>

    @Query("SELECT * FROM pedido_items")
    fun observarTodosLosItemsDePedidos(): Flow<List<PedidoItemEntity>>

    @Query("SELECT * FROM pedido_items WHERE pedidoId = :pedidoId")
    suspend fun obtenerItemsDePedido(pedidoId: Int): List<PedidoItemEntity>

    @Query("SELECT COALESCE(MAX(numeroPedido), 100) FROM pedidos")
    suspend fun obtenerUltimoNumeroPedido(): Int

    @Insert
    suspend fun insertarPedido(pedido: PedidoEntity): Long

    @Update
    suspend fun actualizarPedido(pedido: PedidoEntity)

    @Query("DELETE FROM pedidos WHERE id = :pedidoId AND concretado = 0")
    suspend fun eliminarPedidoPendiente(pedidoId: Int)

    @Insert
    suspend fun insertarPedidoItem(item: PedidoItemEntity)

    @Query("DELETE FROM pedido_items WHERE pedidoId = :pedidoId")
    suspend fun borrarItemsDePedido(pedidoId: Int)

    @Transaction
    suspend fun crearPedidoConItems(
        clienteNombre: String,
        clienteTelefono: String,
        itemsSeleccionados: List<Pair<ProductoEntity, Int>>
    ): Result<PedidoEntity> {
        return crearPedidoManualConItems(
            clienteNombre = clienteNombre,
            clienteTelefono = clienteTelefono,
            itemsSeleccionados = itemsSeleccionados.map { (p, c) -> ManualOrderLineInput(p, c) }
        )
    }

    @Transaction
    suspend fun crearPedidoManualConItems(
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
        if (itemsSeleccionados.isEmpty()) {
            return Result.failure(IllegalArgumentException("Agrega al menos un producto al pedido."))
        }

        var subtotalVenta = 0.0
        var totalCosto = 0.0
        val listaParaGuardar = mutableListOf<PedidoItemEntity>()

        for (linea in itemsSeleccionados) {
            if (linea.cantidad <= 0) continue
            val producto = linea.producto
            val receta = obtenerRecetaDeProducto(producto.id)
            var costoUnitarioProducto = 0.0
            for (r in receta) {
                val mat = obtenerMaterialPorId(r.materialId)
                if (mat != null) {
                    costoUnitarioProducto += r.cantidadUsada * mat.costoUnitario
                }
            }
            val precioUnitarioFinal = linea.precioUnitarioOverride
                ?.takeIf { it.isFinite() && it > 0.0 }
                ?: producto.precioVenta
            subtotalVenta += precioUnitarioFinal * linea.cantidad
            totalCosto += costoUnitarioProducto * linea.cantidad
            val generoEnVariante = listOf("caballero", "dama", "niño", "nino", "niña", "nina")
                .any { g -> linea.variante.contains(g, ignoreCase = true) }
            val nombreLinea = if (
                producto.genero.isBlank() ||
                producto.genero.equals("Varios", ignoreCase = true) ||
                producto.genero.equals("Unisex", ignoreCase = true) ||
                producto.genero.equals("Todos", ignoreCase = true) ||
                generoEnVariante
            ) {
                producto.nombre
            } else {
                "${producto.nombre} (${producto.genero})"
            }
            listaParaGuardar.add(
                PedidoItemEntity(
                    pedidoId = 0,
                    productoId = producto.id,
                    nombreProducto = nombreLinea,
                    cantidad = linea.cantidad,
                    precioUnitario = precioUnitarioFinal,
                    costoMaterialUnitario = costoUnitarioProducto,
                    variante = linea.variante.trim().take(160)
                )
            )
        }

        if (listaParaGuardar.isEmpty()) {
            return Result.failure(IllegalArgumentException("Las cantidades deben ser mayores a 0."))
        }

        val descuentoAplicado = descuentoMonto.coerceIn(0.0, subtotalVenta)
        val totalVentaFinal = (subtotalVenta - descuentoAplicado).coerceAtLeast(0.0)
        val abonoFinal = when {
            pagoRecibido -> totalVentaFinal
            montoAbonado > 0.0 -> montoAbonado.coerceIn(0.0, totalVentaFinal)
            else -> 0.0
        }
        val entregaLimpia = when (metodoEntrega.trim().lowercase()) {
            "delivery" -> "delivery"
            "envio_nacional" -> "envio_nacional"
            else -> "retiro"
        }
        val dirLimpia = direccionEntrega.trim().take(240)
        val notasPartes = buildList {
            if (descuentoAplicado > 0.0) {
                add("Descuento: -${formatearNumero(descuentoAplicado)}")
            }
            if (notas.isNotBlank()) {
                add(notas.trim())
            }
        }

        val siguienteNumero = obtenerUltimoNumeroPedido() + 1
        val nuevoPedido = PedidoEntity(
            numeroPedido = siguienteNumero,
            clienteNombre = clienteNombre.trim().ifEmpty { "Cliente sin nombre" },
            clienteTelefono = clienteTelefono.trim().ifEmpty { "Sin teléfono" },
            notas = notasPartes.joinToString(" • ").take(1900),
            pedidoListo = false,
            pagoRecibido = pagoRecibido,
            montoAbonado = abonoFinal,
            concretado = false,
            totalVenta = totalVentaFinal,
            totalCostoMateriales = totalCosto,
            gananciaNeta = totalVentaFinal - totalCosto,
            fechaEntregaMillis = fechaEntregaMillis,
            etapaProduccion = "en_espera",
            metodoEntrega = entregaLimpia,
            direccionEntrega = dirLimpia
        )
        val idPedido = insertarPedido(nuevoPedido).toInt()
        for (item in listaParaGuardar) {
            insertarPedidoItem(item.copy(pedidoId = idPedido))
        }
        return Result.success(nuevoPedido.copy(id = idPedido))
    }

    @Transaction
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
        envioOficina: String = "",
        opcionesCatalogo: OpcionesCatalogoConfig = defaultOpcionesCatalogoConfig(),
        simboloMoneda: String = "$"
    ): Result<PedidoEntity> {
        if (itemsWeb.isEmpty()) {
            return Result.failure(IllegalArgumentException("El pedido web no contiene productos."))
        }

        var totalVenta = 0.0
        var totalCosto = 0.0
        val listaParaGuardar = mutableListOf<PedidoItemEntity>()
        var huboProductoNoEncontrado = false

        for (linea in itemsWeb) {
            val cantidad = linea.cantidad.coerceIn(0, 500)
            if (cantidad <= 0) continue

            val productoLocal = if (linea.productoId > 0) obtenerProductoPorId(linea.productoId) else null
            if (productoLocal != null) {
                val receta = obtenerRecetaDeProducto(productoLocal.id)
                var costoUnitarioProducto = 0.0
                for (r in receta) {
                    val mat = obtenerMaterialPorId(r.materialId)
                    if (mat != null) {
                        costoUnitarioProducto += r.cantidadUsada * mat.costoUnitario
                    }
                }
                val trimmedWebName = linea.nombreProducto.trim()
                val nombreBase = productoLocal.nombre.trim()
                val varianteExtra = if (nombreBase.isNotEmpty() && trimmedWebName.startsWith(nombreBase, ignoreCase = true)) {
                    val resto = trimmedWebName.substring(nombreBase.length).trim()
                    if (resto.startsWith("(") && resto.endsWith(")") && resto.length > 2) {
                        resto.substring(1, resto.length - 1).trim()
                    } else ""
                } else {
                    val idxClose = trimmedWebName.lastIndexOf(')')
                    val idxOpen = if (idxClose > 0) trimmedWebName.lastIndexOf('(', idxClose - 1) else -1
                    if (idxOpen > 0 && idxClose > idxOpen) {
                        trimmedWebName.substring(idxOpen + 1, idxClose).trim()
                    } else ""
                }
                val generoDetectado = when {
                    varianteExtra.contains("caballero", ignoreCase = true) -> "Caballero"
                    varianteExtra.contains("dama", ignoreCase = true) -> "Dama"
                    varianteExtra.contains("niño", ignoreCase = true) ||
                        varianteExtra.contains("nino", ignoreCase = true) -> "Niño"
                    varianteExtra.contains("niña", ignoreCase = true) ||
                        varianteExtra.contains("nina", ignoreCase = true) -> "Niña"
                    else -> ""
                }
                val generoEnVariante = generoDetectado.isNotEmpty()
                val precioAutoritativo = opcionesCatalogo
                    .resolverPrecioProductoEspecifico(productoLocal, generoDetectado)
                    .coerceAtLeast(0.0)
                totalVenta += precioAutoritativo * cantidad
                totalCosto += costoUnitarioProducto * cantidad
                val nombreDisplay = if (
                    productoLocal.genero.isBlank() ||
                    productoLocal.genero.equals("Varios", ignoreCase = true) ||
                    productoLocal.genero.equals("Unisex", ignoreCase = true) ||
                    productoLocal.genero.equals("Todos", ignoreCase = true) ||
                    generoEnVariante
                ) {
                    productoLocal.nombre
                } else {
                    "${productoLocal.nombre} (${productoLocal.genero})"
                }
                listaParaGuardar.add(
                    PedidoItemEntity(
                        pedidoId = 0,
                        productoId = productoLocal.id,
                        nombreProducto = nombreDisplay,
                        cantidad = cantidad,
                        precioUnitario = precioAutoritativo,
                        costoMaterialUnitario = costoUnitarioProducto,
                        variante = varianteExtra.take(160)
                    )
                )
            } else {
                huboProductoNoEncontrado = true
                val precioFallback = if (linea.precioUnitario.isFinite()) {
                    linea.precioUnitario.coerceIn(0.0, 1_000_000_000.0)
                } else {
                    0.0
                }
                totalVenta += precioFallback * cantidad
                listaParaGuardar.add(
                    PedidoItemEntity(
                        pedidoId = 0,
                        productoId = 0,
                        nombreProducto = linea.nombreProducto.trim().ifEmpty { "Producto web" },
                        cantidad = cantidad,
                        precioUnitario = precioFallback,
                        costoMaterialUnitario = 0.0
                    )
                )
            }
        }

        if (listaParaGuardar.isEmpty()) {
            return Result.failure(IllegalArgumentException("Las cantidades del pedido web deben ser mayores a 0."))
        }

        val entregaLimpia = metodoEntrega.trim().lowercase()
        val costoDeliveryReportado = if (deliveryCostoUsd.isFinite() && deliveryCostoUsd > 0.0) {
            deliveryCostoUsd.coerceIn(0.0, 1_000_000_000.0)
        } else {
            0.0
        }
        val costoDeliveryMinimoPorKm = if (
            entregaLimpia == "delivery" &&
            deliveryDistanciaKm.isFinite() &&
            deliveryDistanciaKm > 0.0
        ) {
            val bruto = maxOf(1.5, deliveryDistanciaKm / 2.0)
            kotlin.math.round(bruto * 100.0) / 100.0
        } else {
            0.0
        }
        val costoDeliveryFinal = if (entregaLimpia == "delivery") {
            maxOf(costoDeliveryReportado, costoDeliveryMinimoPorKm)
        } else {
            0.0
        }
        if (costoDeliveryFinal > 0.0) {
            totalVenta += costoDeliveryFinal
            listaParaGuardar.add(
                PedidoItemEntity(
                    pedidoId = 0,
                    productoId = 0,
                    nombreProducto = "Delivery",
                    cantidad = 1,
                    precioUnitario = costoDeliveryFinal,
                    costoMaterialUnitario = 0.0
                )
            )
        }

        val modalidadLimpia = modalidadPago.trim().lowercase()
        val pagoCompleto = modalidadLimpia == "pago_completo"
        val montoUsdSaneado = if (montoPagadoUsd.isFinite()) montoPagadoUsd.coerceAtLeast(0.0) else 0.0
        val esAbono = modalidadLimpia == "abono" && montoUsdSaneado > 0.0
        // Los pagos enviados desde la web quedan por confirmar hasta que el taller revise referencia/comprobante.
        val pagoRecibidoFinal = false
        val montoAbonadoFinal = when {
            pagoCompleto -> totalVenta
            esAbono -> montoUsdSaneado.coerceIn(0.0, totalVenta)
            else -> 0.0
        }

        val moneda = simboloMoneda.trim().ifEmpty { "$" }
        val notasPartes = mutableListOf("Pedido web")
        when (entregaLimpia) {
            "delivery" -> {
                val extraDelivery = buildList {
                    if (deliveryDistanciaKm.isFinite() && deliveryDistanciaKm > 0.0) {
                        add("${formatearNumero(deliveryDistanciaKm)} km")
                    }
                    if (costoDeliveryFinal > 0.0) {
                        add("$moneda${formatearNumero(costoDeliveryFinal)}")
                    }
                }.joinToString(" • ")
                notasPartes.add(
                    if (extraDelivery.isNotEmpty()) "Delivery ($extraDelivery)" else "Delivery"
                )
                val dirLimpia = deliveryDireccion.trim().take(240)
                if (dirLimpia.isNotEmpty()) {
                    notasPartes.add("Dir. Delivery: $dirLimpia")
                }
            }
            "retiro" -> notasPartes.add("Retiro en persona")
            "envio_nacional" -> {
                val empresaLabel = when (envioEmpresa.trim().lowercase()) {
                    "mrw" -> "MRW"
                    "tealca" -> "Tealca"
                    "zoom" -> "Zoom"
                    else -> envioEmpresa.trim().uppercase().take(30)
                }
                notasPartes.add(
                    if (empresaLabel.isNotEmpty()) "Envío nacional ($empresaLabel)" else "Envío nacional"
                )
                val nombreCompletoEnvio = listOf(envioNombre.trim(), envioApellido.trim())
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                val datosDespacho = buildList {
                    if (nombreCompletoEnvio.isNotEmpty()) add("Receptor: $nombreCompletoEnvio")
                    if (envioCedula.isNotBlank()) add("C.I: ${envioCedula.trim().take(40)}")
                    if (envioTelefono.isNotBlank()) add("Tel envío: ${envioTelefono.trim().take(40)}")
                    if (envioOficina.isNotBlank()) add("Oficina: ${envioOficina.trim().take(240)}")
                }.joinToString(" • ")
                if (datosDespacho.isNotEmpty()) {
                    notasPartes.add(datosDespacho)
                }
            }
        }
        when (modalidadLimpia) {
            "pago_completo" -> notasPartes.add("⏳ Pago completo reportado — por confirmar")
            "abono" -> {
                if (montoAbonadoFinal > 0.0) {
                    notasPartes.add("Abono web: $moneda${formatearNumero(montoAbonadoFinal)} — por confirmar")
                } else {
                    notasPartes.add("Abono web — por confirmar")
                }
            }
            "pagar_luego" -> notasPartes.add("Pagar luego")
        }
        val etiquetaMetodoPago = when (metodoPago.trim().lowercase()) {
            "pago_movil" -> "Pago Móvil"
            "banco_nacional" -> "Banco Nacional"
            "binance" -> "Binance"
            else -> ""
        }
        val cuentaLimpia = cuentaPagoDestino.trim().take(160)
        if (etiquetaMetodoPago.isNotEmpty()) {
            val detalleMetodo = if (cuentaLimpia.isNotEmpty()) {
                "$etiquetaMetodoPago ($cuentaLimpia)"
            } else {
                etiquetaMetodoPago
            }
            notasPartes.add(detalleMetodo)
        }
        if (montoPagadoBs.isFinite() && montoPagadoBs > 0.0) {
            notasPartes.add("Bs. ${formatearNumero(montoPagadoBs)}")
        }
        if (tasaEuroBcvUsada.isFinite() && tasaEuroBcvUsada > 0.0) {
            notasPartes.add("Tasa Euro BCV: ${formatearNumero(tasaEuroBcvUsada)}")
        }
        val refLimpia = referenciaPago.trim().take(120)
        if (refLimpia.isNotEmpty()) {
            notasPartes.add("Ref: $refLimpia")
        }
        val pagadorLimpio = pagadorDatos.trim().take(220)
        if (pagadorLimpio.isNotEmpty()) {
            notasPartes.add("Pagador: $pagadorLimpio")
        }
        val comprobanteLimpio = comprobantePath.trim().take(500)
        if (comprobanteLimpio.isNotEmpty()) {
            notasPartes.add("📎 Comprobante fotográfico adjunto")
        }
        val notasLimpias = notasCliente.trim()
        if (notasLimpias.isNotEmpty()) {
            notasPartes.add(notasLimpias)
        }
        if (huboProductoNoEncontrado) {
            notasPartes.add("Revisar: algún producto ya no está en el catálogo local.")
        }

        val metodoEntregaWeb = when (entregaLimpia) {
            "delivery" -> "delivery"
            "envio_nacional" -> "envio_nacional"
            else -> "retiro"
        }
        val direccionEntregaWeb = when (entregaLimpia) {
            "delivery" -> deliveryDireccion.trim().take(240)
            "envio_nacional" -> buildList {
                val empresaLabel = when (envioEmpresa.trim().lowercase()) {
                    "mrw" -> "MRW"
                    "tealca" -> "Tealca"
                    "zoom" -> "Zoom"
                    else -> envioEmpresa.trim().uppercase().take(30)
                }
                if (empresaLabel.isNotEmpty()) add(empresaLabel)
                if (envioOficina.isNotBlank()) add(envioOficina.trim().take(180))
            }.joinToString(" • ")
            else -> ""
        }

        val siguienteNumero = obtenerUltimoNumeroPedido() + 1
        val nuevoPedido = PedidoEntity(
            numeroPedido = siguienteNumero,
            clienteNombre = clienteNombre.trim().ifEmpty { "Cliente web" },
            clienteTelefono = clienteTelefono.trim().ifEmpty { "Sin teléfono" },
            notas = notasPartes.joinToString(" • ").take(1900),
            pedidoListo = false,
            pagoRecibido = pagoRecibidoFinal,
            montoAbonado = montoAbonadoFinal,
            concretado = false,
            totalVenta = totalVenta,
            totalCostoMateriales = totalCosto,
            gananciaNeta = totalVenta - totalCosto,
            etapaProduccion = "en_espera",
            metodoEntrega = metodoEntregaWeb,
            direccionEntrega = direccionEntregaWeb,
            comprobantePath = comprobanteLimpio
        )
        val idPedido = insertarPedido(nuevoPedido).toInt()
        for (item in listaParaGuardar) {
            insertarPedidoItem(item.copy(pedidoId = idPedido))
        }
        return Result.success(nuevoPedido.copy(id = idPedido))
    }

    @Transaction
    suspend fun editarPedidoPendiente(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevosItems: List<Pair<ProductoEntity, Int>>
    ): Result<Unit> = editarPedidoPendienteConLineas(
        pedidoOriginal = pedidoOriginal,
        nuevoCliente = nuevoCliente,
        nuevoTelefono = nuevoTelefono,
        nuevasLineas = nuevosItems.map { (producto, cantidad) ->
            EditedOrderLineInput(producto = producto, cantidad = cantidad)
        }
    )

    @Transaction
    suspend fun editarPedidoPendienteConLineas(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevasLineas: List<EditedOrderLineInput>
    ): Result<Unit> {
        val itemsAnteriores = obtenerItemsDePedido(pedidoOriginal.id)
        val itemsExternos = itemsAnteriores.filter { it.productoId <= 0 }
        val subtotalAnterior = itemsAnteriores.sumOf { it.precioUnitario * it.cantidad }
        val descuentoPrevio = (subtotalAnterior - pedidoOriginal.totalVenta).coerceAtLeast(0.0)

        var subtotalVenta = 0.0
        var totalCosto = 0.0
        val itemsListos = mutableListOf<PedidoItemEntity>()

        for (linea in nuevasLineas) {
            if (linea.cantidad <= 0) continue
            val producto = linea.producto
            val receta = obtenerRecetaDeProducto(producto.id)
            var costoUnitarioProducto = 0.0
            for (r in receta) {
                val mat = obtenerMaterialPorId(r.materialId)
                if (mat != null) {
                    costoUnitarioProducto += r.cantidadUsada * mat.costoUnitario
                }
            }
            val precioUnitario = linea.precioUnitarioOverride
                ?.takeIf { it.isFinite() && it >= 0.0 }
                ?: producto.precioVenta
            val nombreLinea = linea.nombreProductoOverride
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: "${producto.nombre} (${producto.genero})"
            subtotalVenta += precioUnitario * linea.cantidad
            totalCosto += costoUnitarioProducto * linea.cantidad
            itemsListos.add(
                PedidoItemEntity(
                    pedidoId = pedidoOriginal.id,
                    productoId = producto.id,
                    nombreProducto = nombreLinea,
                    cantidad = linea.cantidad,
                    precioUnitario = precioUnitario,
                    costoMaterialUnitario = costoUnitarioProducto,
                    variante = linea.variante.trim().take(160)
                )
            )
        }

        if (itemsListos.isEmpty()) {
            return Result.failure(IllegalArgumentException("El pedido debe tener al menos un producto."))
        }

        for (ext in itemsExternos) {
            subtotalVenta += ext.precioUnitario * ext.cantidad
            totalCosto += ext.costoMaterialUnitario * ext.cantidad
            itemsListos.add(ext.copy(id = 0, pedidoId = pedidoOriginal.id))
        }

        val descuentoAplicado = descuentoPrevio.coerceIn(0.0, subtotalVenta)
        val totalVenta = (subtotalVenta - descuentoAplicado).coerceAtLeast(0.0)
        val montoAbonadoAjustado = if (pedidoOriginal.pagoRecibido) {
            totalVenta
        } else {
            pedidoOriginal.montoAbonado.coerceIn(0.0, totalVenta)
        }

        borrarItemsDePedido(pedidoOriginal.id)
        for (item in itemsListos) {
            insertarPedidoItem(item)
        }

        actualizarPedido(
            pedidoOriginal.copy(
                clienteNombre = nuevoCliente.trim().ifEmpty { "Cliente sin nombre" },
                clienteTelefono = nuevoTelefono.trim().ifEmpty { "Sin teléfono" },
                totalVenta = totalVenta,
                totalCostoMateriales = totalCosto,
                gananciaNeta = totalVenta - totalCosto,
                montoAbonado = montoAbonadoAjustado
            )
        )
        return Result.success(Unit)
    }

    @Transaction
    suspend fun cambiarEstadoPedido(
        pedido: PedidoEntity,
        nuevoPedidoListo: Boolean,
        nuevoPagoRecibido: Boolean
    ): Result<Boolean> {
        if (nuevoPedidoListo && nuevoPagoRecibido && !pedido.concretado) {
            val items = obtenerItemsDePedido(pedido.id)
            if (items.isEmpty()) {
                return Result.failure(IllegalStateException("El pedido no tiene productos."))
            }

            val consumoPorMaterial = mutableMapOf<Int, Double>()
            var costoRealTotal = 0.0

            for (item in items) {
                if (item.productoId <= 0) continue
                val receta = obtenerRecetaDeProducto(item.productoId)
                if (receta.isEmpty()) {
                    return Result.failure(
                        IllegalStateException("El producto '${item.nombreProducto}' no tiene receta configurada.")
                    )
                }
                for (r in receta) {
                    val gasto = r.cantidadUsada * item.cantidad
                    consumoPorMaterial[r.materialId] = (consumoPorMaterial[r.materialId] ?: 0.0) + gasto
                }
            }

            for ((materialId, gastoTotal) in consumoPorMaterial) {
                val mat = obtenerMaterialPorId(materialId)
                    ?: return Result.failure(IllegalStateException("Falta un material en el inventario."))
                if (mat.cantidadDisponible + 1e-9 < gastoTotal) {
                    return Result.failure(
                        IllegalStateException(
                            "No alcanza '${mat.nombre}'. Disponible: ${formatearNumero(mat.cantidadDisponible)} ${mat.unidad}, necesario: ${formatearNumero(gastoTotal)} ${mat.unidad}."
                        )
                    )
                }
                costoRealTotal += gastoTotal * mat.costoUnitario
            }

            for ((materialId, gastoTotal) in consumoPorMaterial) {
                restarCantidadMaterial(materialId, gastoTotal)
            }

            val pedidoConcretado = pedido.copy(
                pedidoListo = true,
                pagoRecibido = true,
                montoAbonado = pedido.totalVenta,
                concretado = true,
                totalCostoMateriales = costoRealTotal,
                gananciaNeta = pedido.totalVenta - costoRealTotal,
                fechaConcretadoMillis = System.currentTimeMillis(),
                etapaProduccion = "listo"
            )
            actualizarPedido(pedidoConcretado)
            return Result.success(true)
        } else {
            val nuevaEtapa = when {
                nuevoPedidoListo -> "listo"
                pedido.etapaProduccion == "listo" -> "en_espera"
                else -> pedido.etapaProduccion
            }
            actualizarPedido(
                pedido.copy(
                    pedidoListo = nuevoPedidoListo,
                    pagoRecibido = nuevoPagoRecibido,
                    montoAbonado = if (nuevoPagoRecibido) pedido.totalVenta else pedido.montoAbonado,
                    etapaProduccion = nuevaEtapa
                )
            )
            return Result.success(false)
        }
    }

    @Query("UPDATE pedidos SET etapaProduccion = :etapa, pedidoListo = :pedidoListo WHERE id = :pedidoId AND concretado = 0")
    suspend fun actualizarEtapaProduccion(pedidoId: Int, etapa: String, pedidoListo: Boolean)

    @Query("UPDATE pedidos SET fechaEntregaMillis = :fechaMillis WHERE id = :pedidoId")
    suspend fun actualizarFechaEntrega(pedidoId: Int, fechaMillis: Long?)

    @Transaction
    suspend fun reinsertarPedidoConItems(pedido: PedidoEntity, items: List<PedidoItemEntity>) {
        val idPedido = insertarPedido(pedido).toInt()
        for (item in items) {
            insertarPedidoItem(item.copy(id = 0, pedidoId = idPedido))
        }
    }

    @Query("UPDATE pedidos SET pagoRecibido = 0, montoAbonado = 0.0 WHERE id = :pedidoId AND concretado = 0")
    suspend fun marcarPagoNoRecibido(pedidoId: Int)

    @Query("UPDATE pedidos SET pagoRecibido = 0, montoAbonado = :montoAbonado WHERE id = :pedidoId AND concretado = 0")
    suspend fun actualizarAbonoPedido(pedidoId: Int, montoAbonado: Double)

    @Query("UPDATE pedidos SET notas = :notas WHERE id = :pedidoId")
    suspend fun actualizarNotasPedido(pedidoId: Int, notas: String)

    @Query("UPDATE materiales SET cantidadDisponible = cantidadDisponible + :cantidadSumar WHERE id = :materialId")
    suspend fun sumarCantidadMaterial(materialId: Int, cantidadSumar: Double)

    @Query("DELETE FROM pedidos WHERE id = :pedidoId")
    suspend fun eliminarPedidoPorId(pedidoId: Int)

    @Transaction
    suspend fun eliminarVentaConcretada(pedido: PedidoEntity) {
        if (pedido.concretado) {
            val items = obtenerItemsDePedido(pedido.id)
            for (item in items) {
                val receta = obtenerRecetaDeProducto(item.productoId)
                for (r in receta) {
                    val mat = obtenerMaterialPorId(r.materialId)
                    if (mat != null) {
                        sumarCantidadMaterial(r.materialId, r.cantidadUsada * item.cantidad)
                    }
                }
            }
        }
        eliminarPedidoPorId(pedido.id)
    }

    @Transaction
    suspend fun devolverVentaAPendientes(pedido: PedidoEntity) {
        if (pedido.concretado) {
            val items = obtenerItemsDePedido(pedido.id)
            for (item in items) {
                if (item.productoId <= 0) continue
                val receta = obtenerRecetaDeProducto(item.productoId)
                for (r in receta) {
                    val mat = obtenerMaterialPorId(r.materialId)
                    if (mat != null) {
                        sumarCantidadMaterial(r.materialId, r.cantidadUsada * item.cantidad)
                    }
                }
            }
        }
        actualizarPedido(
            pedido.copy(
                concretado = false,
                fechaConcretadoMillis = null
            )
        )
    }

    @Transaction
    suspend fun editarVentaConcretada(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevosItems: List<Pair<ProductoEntity, Int>>
    ): Result<Unit> = editarVentaConcretadaConLineas(
        pedidoOriginal = pedidoOriginal,
        nuevoCliente = nuevoCliente,
        nuevoTelefono = nuevoTelefono,
        nuevasLineas = nuevosItems.map { (producto, cantidad) ->
            EditedOrderLineInput(producto = producto, cantidad = cantidad)
        }
    )

    @Transaction
    suspend fun editarVentaConcretadaConLineas(
        pedidoOriginal: PedidoEntity,
        nuevoCliente: String,
        nuevoTelefono: String,
        nuevasLineas: List<EditedOrderLineInput>
    ): Result<Unit> {
        if (nuevasLineas.isEmpty()) {
            return Result.failure(IllegalArgumentException("La venta debe tener al menos un producto."))
        }

        val itemsAnteriores = obtenerItemsDePedido(pedidoOriginal.id)
        val itemsExternos = itemsAnteriores.filter { it.productoId <= 0 }
        val subtotalAnterior = itemsAnteriores.sumOf { it.precioUnitario * it.cantidad }
        val descuentoPrevio = (subtotalAnterior - pedidoOriginal.totalVenta).coerceAtLeast(0.0)
        val consumoAnterior = mutableMapOf<Int, Double>()
        for (item in itemsAnteriores) {
            if (item.productoId <= 0) continue
            val receta = obtenerRecetaDeProducto(item.productoId)
            for (r in receta) {
                consumoAnterior[r.materialId] =
                    (consumoAnterior[r.materialId] ?: 0.0) + (r.cantidadUsada * item.cantidad)
            }
        }

        var subtotalVenta = 0.0
        var totalCosto = 0.0
        val consumoNuevo = mutableMapOf<Int, Double>()
        val itemsListos = mutableListOf<PedidoItemEntity>()

        for (linea in nuevasLineas) {
            if (linea.cantidad <= 0) continue
            val producto = linea.producto
            val receta = obtenerRecetaDeProducto(producto.id)
            if (receta.isEmpty()) {
                return Result.failure(
                    IllegalStateException("El producto '${producto.nombre}' no tiene receta configurada.")
                )
            }
            var costoUnitarioProducto = 0.0
            for (r in receta) {
                val mat = obtenerMaterialPorId(r.materialId)
                if (mat != null) {
                    costoUnitarioProducto += r.cantidadUsada * mat.costoUnitario
                }
                consumoNuevo[r.materialId] =
                    (consumoNuevo[r.materialId] ?: 0.0) + (r.cantidadUsada * linea.cantidad)
            }
            val precioUnitario = linea.precioUnitarioOverride
                ?.takeIf { it.isFinite() && it >= 0.0 }
                ?: producto.precioVenta
            val nombreLinea = linea.nombreProductoOverride
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: "${producto.nombre} (${producto.genero})"
            subtotalVenta += precioUnitario * linea.cantidad
            totalCosto += costoUnitarioProducto * linea.cantidad
            itemsListos.add(
                PedidoItemEntity(
                    pedidoId = pedidoOriginal.id,
                    productoId = producto.id,
                    nombreProducto = nombreLinea,
                    cantidad = linea.cantidad,
                    precioUnitario = precioUnitario,
                    costoMaterialUnitario = costoUnitarioProducto,
                    variante = linea.variante.trim().take(160)
                )
            )
        }

        if (itemsListos.isEmpty()) {
            return Result.failure(IllegalArgumentException("Las cantidades deben ser mayores a 0."))
        }

        for (ext in itemsExternos) {
            subtotalVenta += ext.precioUnitario * ext.cantidad
            totalCosto += ext.costoMaterialUnitario * ext.cantidad
            itemsListos.add(ext.copy(id = 0, pedidoId = pedidoOriginal.id))
        }

        for ((materialId, nuevoGasto) in consumoNuevo) {
            val mat = obtenerMaterialPorId(materialId)
                ?: return Result.failure(IllegalStateException("Falta un material en el inventario."))
            val disponibleTrasDevolver = mat.cantidadDisponible + (consumoAnterior[materialId] ?: 0.0)
            if (disponibleTrasDevolver + 1e-9 < nuevoGasto) {
                return Result.failure(
                    IllegalStateException(
                        "No alcanza '${mat.nombre}'. Disponible con devolución: ${formatearNumero(disponibleTrasDevolver)} ${mat.unidad}, necesario: ${formatearNumero(nuevoGasto)} ${mat.unidad}."
                    )
                )
            }
        }

        for ((materialId, gastoAnt) in consumoAnterior) {
            if (obtenerMaterialPorId(materialId) != null) {
                sumarCantidadMaterial(materialId, gastoAnt)
            }
        }
        for ((materialId, gastoNuevo) in consumoNuevo) {
            restarCantidadMaterial(materialId, gastoNuevo)
        }

        val descuentoAplicado = descuentoPrevio.coerceIn(0.0, subtotalVenta)
        val totalVenta = (subtotalVenta - descuentoAplicado).coerceAtLeast(0.0)

        borrarItemsDePedido(pedidoOriginal.id)
        for (item in itemsListos) {
            insertarPedidoItem(item)
        }

        actualizarPedido(
            pedidoOriginal.copy(
                clienteNombre = nuevoCliente.trim().ifEmpty { "Cliente sin nombre" },
                clienteTelefono = nuevoTelefono.trim().ifEmpty { "Sin teléfono" },
                totalVenta = totalVenta,
                totalCostoMateriales = totalCosto,
                gananciaNeta = totalVenta - totalCosto,
                montoAbonado = totalVenta
            )
        )
        return Result.success(Unit)
    }

    // --- Gastos operativos ---
    @Query("SELECT * FROM gastos ORDER BY fechaMillis DESC, id DESC")
    fun observarGastos(): Flow<List<GastoEntity>>

    @Query("SELECT * FROM gastos ORDER BY fechaMillis DESC, id DESC")
    suspend fun obtenerTodosLosGastosAhora(): List<GastoEntity>

    @Insert
    suspend fun insertarGasto(gasto: GastoEntity): Long

    @Query("DELETE FROM gastos WHERE id = :gastoId")
    suspend fun eliminarGastoPorId(gastoId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarGastosRespaldo(items: List<GastoEntity>)

    @Query("DELETE FROM gastos")
    suspend fun borrarTodosLosGastos()

    // --- Respaldo y Restauración ---
    @Query("SELECT * FROM recetas ORDER BY id ASC")
    suspend fun obtenerTodasLasRecetasAhora(): List<RecetaItemEntity>

    @Query("SELECT * FROM pedidos ORDER BY id ASC")
    suspend fun obtenerTodosLosPedidosAhora(): List<PedidoEntity>

    @Query("SELECT * FROM pedido_items ORDER BY id ASC")
    suspend fun obtenerTodosLosItemsAhora(): List<PedidoItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarMaterialesRespaldo(items: List<MaterialEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarProductosRespaldo(items: List<ProductoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarRecetasRespaldo(items: List<RecetaItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPedidosRespaldo(items: List<PedidoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPedidoItemsRespaldo(items: List<PedidoItemEntity>)

    @Query("DELETE FROM pedido_items")
    suspend fun borrarTodosLosPedidoItems()

    @Query("DELETE FROM recetas")
    suspend fun borrarTodasLasRecetas()

    @Query("DELETE FROM pedidos")
    suspend fun borrarTodosLosPedidos()

    @Query("DELETE FROM productos")
    suspend fun borrarTodosLosProductos()

    @Query("DELETE FROM materiales")
    suspend fun borrarTodosLosMateriales()

    @Transaction
    suspend fun restaurarRespaldoCompleto(
        materiales: List<MaterialEntity>,
        productos: List<ProductoEntity>,
        recetas: List<RecetaItemEntity>,
        pedidos: List<PedidoEntity>,
        pedidoItems: List<PedidoItemEntity>,
        gastos: List<GastoEntity> = emptyList(),
        restaurarGastos: Boolean = false
    ) {
        borrarTodosLosPedidoItems()
        borrarTodasLasRecetas()
        borrarTodosLosPedidos()
        borrarTodosLosProductos()
        borrarTodosLosMateriales()

        if (materiales.isNotEmpty()) insertarMaterialesRespaldo(materiales)
        if (productos.isNotEmpty()) insertarProductosRespaldo(productos)
        if (recetas.isNotEmpty()) insertarRecetasRespaldo(recetas)
        if (pedidos.isNotEmpty()) insertarPedidosRespaldo(pedidos)
        if (pedidoItems.isNotEmpty()) insertarPedidoItemsRespaldo(pedidoItems)
        if (restaurarGastos) {
            borrarTodosLosGastos()
            if (gastos.isNotEmpty()) insertarGastosRespaldo(gastos)
        }
    }
}
