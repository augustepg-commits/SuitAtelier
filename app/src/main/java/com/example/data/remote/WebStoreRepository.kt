package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.ProductoEntity
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.OpcionesCatalogoConfig
import com.example.data.repository.OpcionesCatalogoSerializer
import com.example.data.repository.TallerConfig
import com.example.data.repository.defaultOpcionesCatalogoConfig
import com.example.util.codificarMiniaturaWebBase64
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class WebStoreMeta(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val nombreTaller: String = "",
    val simboloMoneda: String = "$",
    val activa: Boolean = false,
    val productosCount: Long = 0L,
    val tasaEuroBcv: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WebOrderItemDto(
    val productoId: Int,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitario: Double
)

data class IncomingWebOrder(
    val id: String,
    val storeId: String,
    val clienteUid: String,
    val clienteNombre: String,
    val clienteTelefono: String,
    val metodoEntrega: String,
    val notas: String,
    val items: List<WebOrderItemDto>,
    val totalEstimado: Double,
    val estado: String,
    val createdAtMillis: Long,
    val modalidadPago: String = "",
    val metodoPago: String = "",
    val cuentaPagoDestino: String = "",
    val montoPagadoUsd: Double = 0.0,
    val montoPagadoBs: Double = 0.0,
    val tasaEuroBcvUsada: Double = 0.0,
    val referenciaPago: String = "",
    val pagadorDatos: String = "",
    val comprobanteDataUrl: String = "",
    val deliveryCostoUsd: Double = 0.0,
    val deliveryDistanciaKm: Double = 0.0,
    val deliveryDireccion: String = "",
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val envioEmpresa: String = "",
    val envioNombre: String = "",
    val envioApellido: String = "",
    val envioCedula: String = "",
    val envioTelefono: String = "",
    val envioOficina: String = ""
)

private sealed interface WebBatchOp {
    data class Set(val ref: DocumentReference, val data: Map<String, Any>) : WebBatchOp
    data class Update(val ref: DocumentReference, val data: Map<String, Any>) : WebBatchOp
    data class Delete(val ref: DocumentReference) : WebBatchOp
}

class WebStoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Debes iniciar sesión con Google para gestionar tu catálogo web.")
        }
        check(uid == expectedUid) { "La sesión activa no coincide con el usuario solicitado." }
        return uid
    }

    fun observeStoreMeta(expectedUid: String): Flow<WebStoreMeta?> = flow {
        val uid = requireUserId(expectedUid)
        val path = "$COLLECTION_TIENDAS/$uid"
        emitAll(
            db.collection(COLLECTION_TIENDAS).document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            WebStoreMeta::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePendingWebOrders(expectedUid: String): Flow<List<IncomingWebOrder>> = flow {
        val uid = requireUserId(expectedUid)
        val path = "$COLLECTION_TIENDAS/$uid/$SUB_PEDIDOS_WEB"
        emitAll(
            db.collection(COLLECTION_TIENDAS).document(uid)
                .collection(SUB_PEDIDOS_WEB)
                .snapshots()
                .map { querySnapshot ->
                    querySnapshot.documents
                        .mapNotNull(::parsePendingOrder)
                        .sortedBy { it.createdAtMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchPendingWebOrders(expectedUid: String): Result<List<IncomingWebOrder>> {
        val path = "$COLLECTION_TIENDAS/$expectedUid/$SUB_PEDIDOS_WEB"
        return try {
            val uid = requireUserId(expectedUid)
            val snap = db.collection(COLLECTION_TIENDAS).document(uid)
                .collection(SUB_PEDIDOS_WEB)
                .get()
                .await()
            val orders = snap.documents
                .mapNotNull(::parsePendingOrder)
                .sortedBy { it.createdAtMillis }
            Result.success(orders)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(e, OperationType.LIST, path)
            }
            Result.failure(e)
        }
    }

    /**
     * Publishes ONLY public storefront fields (nombre, genero, precioVenta).
     * Never writes recipes, material costs, profit margins, local imagenPath, or owner email.
     */
    suspend fun publishStoreCatalog(
        expectedUid: String,
        config: TallerConfig,
        metodosCobro: MetodosCobroConfig = MetodosCobroConfig(),
        opcionesCatalogo: OpcionesCatalogoConfig = defaultOpcionesCatalogoConfig(),
        productos: List<ProductoEntity>,
        activa: Boolean
    ): Result<Unit> {
        var activePath = "$COLLECTION_TIENDAS/$expectedUid"
        var activeOp = OperationType.WRITE
        return try {
            val uid = requireUserId(expectedUid)
            val storeRef = db.collection(COLLECTION_TIENDAS).document(uid)
            val catalogCol = storeRef.collection(SUB_CATALOGO)

            activeOp = OperationType.GET
            activePath = storeRef.path
            val storeExists = storeRef.get().await().exists()

            activeOp = OperationType.LIST
            activePath = catalogCol.path
            val existingCatalogIds = catalogCol.get().await().documents.mapTo(mutableSetOf()) { it.id }

            val validProductos = productos.filter { it.id > 0 }
            val ops = mutableListOf<WebBatchOp>()
            val nextCatalogIds = mutableSetOf<String>()

            for (prod in validProductos) {
                val docId = "prod_${prod.id}"
                nextCatalogIds += docId
                val ref = catalogCol.document(docId)
                val imagenDataUrl = codificarMiniaturaWebBase64(prod.imagenPath)
                val mutableFields = mapOf<String, Any>(
                    "nombre" to sanitizeRequired(prod.nombre, "Producto", 200),
                    "genero" to sanitizeOptional(prod.genero, 60),
                    "precioVenta" to sanitizeNonNegDouble(prod.precioVenta),
                    "disponible" to activa,
                    "imagenDataUrl" to imagenDataUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (docId in existingCatalogIds) {
                    ops += WebBatchOp.Update(ref, mutableFields)
                } else {
                    ops += WebBatchOp.Set(
                        ref,
                        mutableFields + mapOf(
                            "localId" to prod.id.toLong(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            (existingCatalogIds - nextCatalogIds).forEach { staleId ->
                ops += WebBatchOp.Delete(catalogCol.document(staleId))
            }

            // Write header document last so updatedAt/activa mark a completed catalog sync.
            val nombreTrim = config.nombreTaller.trim()
            val nombrePublico = if (
                nombreTrim.isEmpty() ||
                nombreTrim.equals(LEGACY_TALLER_NAME, ignoreCase = true) ||
                nombreTrim.equals("SuiteAtelier", ignoreCase = true) ||
                nombreTrim.equals("Suite Atelier", ignoreCase = true) ||
                nombreTrim.equals("Giulia Modisteria", ignoreCase = true)
            ) {
                DEFAULT_TALLER_NAME
            } else {
                nombreTrim
            }
            val cuentasNacionalesPayload = metodosCobro.cuentasNacionalesActivas
                .take(20)
                .map { c ->
                    mapOf(
                        "banco" to sanitizeRequired(c.banco, "Banco", 80),
                        "titular" to sanitizeOptional(c.titular, 120),
                        "ciRif" to sanitizeOptional(c.ciRif, 40),
                        "numeroCuenta" to sanitizeRequired(c.numeroCuenta, "0000", 40)
                    )
                }
            val pagosMovilesPayload = metodosCobro.pagosMovilesActivos
                .take(20)
                .map { p ->
                    mapOf(
                        "banco" to sanitizeRequired(p.banco, "Banco", 80),
                        "titular" to sanitizeOptional(p.titular, 120),
                        "ciRif" to sanitizeOptional(p.ciRif, 40),
                        "telefono" to sanitizeRequired(p.telefono, "0400", 30)
                    )
                }

            val headerMutableFields = mutableMapOf<String, Any>(
                "nombreTaller" to sanitizeRequired(nombrePublico, DEFAULT_TALLER_NAME, 150),
                "simboloMoneda" to sanitizeRequired(config.simboloMoneda, DEFAULT_CURRENCY, 10),
                "activa" to activa,
                "productosCount" to validProductos.size.toLong(),
                "tasaEuroBcv" to sanitizeNonNegDouble(metodosCobro.tasaEuroBcvEfectiva),
                "tasaEuroBcvActualizada" to sanitizeOptional(metodosCobro.tasaEuroBcvActualizada, 80),
                "cuentasNacionales" to cuentasNacionalesPayload,
                "pagosMoviles" to pagosMovilesPayload,
                "opcionesCatalogoJson" to OpcionesCatalogoSerializer.toJsonString(opcionesCatalogo).take(29000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (metodosCobro.binanceActivoYValido) {
                headerMutableFields["binance"] = mapOf(
                    "email" to sanitizeOptional(metodosCobro.binance.email, 120),
                    "telefono" to sanitizeOptional(metodosCobro.binance.telefono, 40),
                    "payId" to sanitizeOptional(metodosCobro.binance.payId, 80)
                )
            } else if (storeExists) {
                headerMutableFields["binance"] = FieldValue.delete()
            }
            if (config.tieneUbicacionTaller &&
                config.latitudTaller != null &&
                config.longitudTaller != null
            ) {
                headerMutableFields["ubicacionTaller"] = mapOf(
                    "lat" to config.latitudTaller,
                    "lng" to config.longitudTaller,
                    "direccion" to sanitizeOptional(config.direccionTaller, 240)
                )
            } else if (storeExists) {
                headerMutableFields["ubicacionTaller"] = FieldValue.delete()
            }
            val telefonoLimpio = sanitizeOptional(config.telefonoTaller, 40)
            if (telefonoLimpio.isNotEmpty()) {
                headerMutableFields["telefonoTaller"] = telefonoLimpio
            } else if (storeExists) {
                headerMutableFields["telefonoTaller"] = FieldValue.delete()
            }

            if (storeExists) {
                ops += WebBatchOp.Update(storeRef, headerMutableFields)
            } else {
                ops += WebBatchOp.Set(
                    storeRef,
                    headerMutableFields + mapOf(
                        "ownerId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            activeOp = OperationType.WRITE
            for (chunk in ops.chunked(MAX_BATCH_OPS)) {
                val batch = db.batch()
                activePath = chunk.firstOrNull()?.let { op ->
                    when (op) {
                        is WebBatchOp.Set -> op.ref.path
                        is WebBatchOp.Update -> op.ref.path
                        is WebBatchOp.Delete -> op.ref.path
                    }
                } ?: storeRef.path
                for (op in chunk) {
                    when (op) {
                        is WebBatchOp.Set -> batch.set(op.ref, op.data)
                        is WebBatchOp.Update -> batch.update(op.ref, op.data)
                        is WebBatchOp.Delete -> batch.delete(op.ref)
                    }
                }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(e, activeOp, activePath)
            }
            Result.failure(e)
        }
    }

    suspend fun markWebOrderImported(expectedUid: String, orderId: String): Result<Unit> {
        val path = "$COLLECTION_TIENDAS/$expectedUid/$SUB_PEDIDOS_WEB/$orderId"
        return try {
            val uid = requireUserId(expectedUid)
            db.collection(COLLECTION_TIENDAS).document(uid)
                .collection(SUB_PEDIDOS_WEB).document(orderId)
                .update(
                    mapOf(
                        "estado" to ESTADO_IMPORTADO,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(e, OperationType.UPDATE, path)
            }
            Result.failure(e)
        }
    }

    private fun parsePendingOrder(doc: DocumentSnapshot): IncomingWebOrder? {
        val estado = doc.getString("estado") ?: return null
        if (estado != ESTADO_PENDIENTE) return null
        val rawItems = doc.get("items") as? List<*> ?: return null
        val parsedItems = rawItems.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val productoId = (map["productoId"] as? Number)?.toInt() ?: return@mapNotNull null
            val nombre = (map["nombreProducto"] as? String)
                ?.trim()
                ?.take(200)
                ?.takeIf { it.isNotEmpty() }
                ?: return@mapNotNull null
            val cantidad = (map["cantidad"] as? Number)?.toInt()?.coerceIn(1, 500)
                ?: return@mapNotNull null
            val precio = (map["precioUnitario"] as? Number)?.toDouble()
                ?.takeIf { it.isFinite() }
                ?.coerceIn(0.0, 1_000_000_000.0)
                ?: 0.0
            WebOrderItemDto(
                productoId = productoId,
                nombreProducto = nombre,
                cantidad = cantidad,
                precioUnitario = precio
            )
        }
        if (parsedItems.isEmpty()) return null

        val createdAtMillis = doc.getTimestamp(
            "createdAt",
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )?.toDate()?.time ?: System.currentTimeMillis()

        val metodoRaw = doc.getString("metodoEntrega").orEmpty().trim().lowercase()
        val metodoEntrega = when (metodoRaw) {
            "delivery", "retiro", "envio_nacional" -> metodoRaw
            else -> ""
        }

        val modalidadRaw = doc.getString("modalidadPago").orEmpty().trim().lowercase()
        val modalidadPago = when (modalidadRaw) {
            "pago_completo", "abono", "pagar_luego" -> modalidadRaw
            else -> ""
        }

        val metodoPagoRaw = doc.getString("metodoPago").orEmpty().trim().lowercase()
        val metodoPago = when (metodoPagoRaw) {
            "pago_movil", "banco_nacional", "binance" -> metodoPagoRaw
            else -> ""
        }

        val envioEmpresaRaw = doc.getString("envioEmpresa").orEmpty().trim().lowercase()
        val envioEmpresa = when (envioEmpresaRaw) {
            "mrw", "tealca", "zoom" -> envioEmpresaRaw
            else -> ""
        }

        return IncomingWebOrder(
            id = doc.id,
            storeId = doc.getString("storeId").orEmpty(),
            clienteUid = doc.getString("clienteUid").orEmpty(),
            clienteNombre = doc.getString("clienteNombre").orEmpty().trim().take(150),
            clienteTelefono = doc.getString("clienteTelefono").orEmpty().trim().take(40),
            metodoEntrega = metodoEntrega,
            notas = doc.getString("notas").orEmpty().trim().take(500),
            items = parsedItems,
            totalEstimado = (doc.get("totalEstimado") as? Number)?.toDouble()
                ?.takeIf { it.isFinite() }
                ?.coerceAtLeast(0.0)
                ?: 0.0,
            estado = estado,
            createdAtMillis = createdAtMillis,
            modalidadPago = modalidadPago,
            metodoPago = metodoPago,
            cuentaPagoDestino = doc.getString("cuentaPagoDestino").orEmpty().trim().take(160),
            montoPagadoUsd = (doc.get("montoPagadoUsd") as? Number)?.toDouble()
                ?.takeIf { it.isFinite() }
                ?.coerceIn(0.0, 1_000_000_000.0)
                ?: 0.0,
            montoPagadoBs = (doc.get("montoPagadoBs") as? Number)?.toDouble()
                ?.takeIf { it.isFinite() }
                ?.coerceIn(0.0, 1_000_000_000_000.0)
                ?: 0.0,
            tasaEuroBcvUsada = (doc.get("tasaEuroBcvUsada") as? Number)?.toDouble()
                ?.takeIf { it.isFinite() }
                ?.coerceIn(0.0, 1_000_000_000.0)
                ?: 0.0,
            referenciaPago = doc.getString("referenciaPago").orEmpty().trim().take(120),
            pagadorDatos = doc.getString("pagadorDatos").orEmpty().trim().take(220),
            comprobanteDataUrl = doc.getString("comprobanteDataUrl").orEmpty().trim().take(350_000),
            deliveryCostoUsd = (doc.get("deliveryCostoUsd") as? Number)?.toDouble()
                ?.takeIf { it.isFinite() }
                ?.coerceIn(0.0, 1_000_000_000.0)
                ?: 0.0,
            deliveryDistanciaKm = (doc.get("deliveryDistanciaKm") as? Number)?.toDouble()
                ?.takeIf { it.isFinite() }
                ?.coerceIn(0.0, 1_000_000.0)
                ?: 0.0,
            deliveryDireccion = doc.getString("deliveryDireccion").orEmpty().trim().take(300),
            deliveryLat = (doc.get("deliveryLat") as? Number)?.toDouble()?.takeIf { it.isFinite() },
            deliveryLng = (doc.get("deliveryLng") as? Number)?.toDouble()?.takeIf { it.isFinite() },
            envioEmpresa = envioEmpresa,
            envioNombre = doc.getString("envioNombre").orEmpty().trim().take(100),
            envioApellido = doc.getString("envioApellido").orEmpty().trim().take(100),
            envioCedula = doc.getString("envioCedula").orEmpty().trim().take(40),
            envioTelefono = doc.getString("envioTelefono").orEmpty().trim().take(40),
            envioOficina = doc.getString("envioOficina").orEmpty().trim().take(300)
        )
    }

    private fun sanitizeRequired(value: String, fallback: String, maxLen: Int): String =
        value.trim().take(maxLen).ifEmpty { fallback.take(maxLen) }

    private fun sanitizeOptional(value: String, maxLen: Int): String =
        value.trim().take(maxLen)

    private fun sanitizeNonNegDouble(value: Double): Double =
        if (value.isFinite()) value.coerceIn(0.0, 1_000_000_000.0) else 0.0

    companion object {
        private const val COLLECTION_TIENDAS = "tiendas"
        private const val SUB_CATALOGO = "catalogo"
        private const val SUB_PEDIDOS_WEB = "pedidos_web"
        private const val ESTADO_PENDIENTE = "pendiente"
        private const val ESTADO_IMPORTADO = "importado"
        private const val MAX_BATCH_OPS = 450
        private const val DEFAULT_TALLER_NAME = "Giulia Modistería"
        private const val LEGACY_TALLER_NAME = "Taller de Corbatines y Tirantes"
        private const val DEFAULT_CURRENCY = "$"
    }
}
