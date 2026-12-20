package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.backup.TallerBackupPayload
import com.example.data.local.GastoEntity
import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.local.RecetaItemEntity
import com.example.data.repository.MetodosCobroSerializer
import com.example.data.repository.OpcionesCatalogoSerializer
import com.example.data.repository.TallerConfig
import com.example.util.esDataUrlImagenValida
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
data class CloudBackupMeta(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nombreTaller: String = "",
    val simboloMoneda: String = "$",
    val materialesCount: Long = 0L,
    val productosCount: Long = 0L,
    val pedidosCount: Long = 0L,
    val imagenesCount: Long? = null,
    val gastosCount: Long? = null,
    val email: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

private sealed interface BatchOp {
    data class Set(val ref: DocumentReference, val data: Map<String, Any>) : BatchOp
    data class Update(val ref: DocumentReference, val data: Map<String, Any>) : BatchOp
    data class Delete(val ref: DocumentReference) : BatchOp
}

class CloudBackupRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Debes iniciar sesión con Google para acceder a tu respaldo en la nube.")
        }
        if (expectedUid != null) {
            check(uid == expectedUid) { "La sesión activa no coincide con el usuario solicitado." }
        }
        return uid
    }

    fun observeBackupMeta(expectedUid: String): Flow<CloudBackupMeta?> = flow {
        val uid = requireUserId(expectedUid)
        val path = "$COLLECTION_USERS/$uid"
        emitAll(
            db.collection(COLLECTION_USERS).document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CloudBackupMeta::class.java,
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

    suspend fun obtenerMetaRespaldo(expectedUid: String): Result<CloudBackupMeta?> {
        val path = "$COLLECTION_USERS/$expectedUid"
        return try {
            val uid = requireUserId(expectedUid)
            val snapshot = db.collection(COLLECTION_USERS).document(uid).get().await()
            val meta = if (snapshot.exists()) {
                snapshot.toObject(
                    CloudBackupMeta::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            Result.success(meta)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(e, OperationType.GET, path)
            }
            Result.failure(e)
        }
    }

    suspend fun subirRespaldoCompleto(
        expectedUid: String,
        payload: TallerBackupPayload,
        email: String?
    ): Result<Unit> {
        var activePath = "$COLLECTION_USERS/$expectedUid"
        var activeOp = OperationType.WRITE
        return try {
            val uid = requireUserId(expectedUid)
            val userRef = db.collection(COLLECTION_USERS).document(uid)

            activePath = userRef.path
            activeOp = OperationType.GET
            val userExists = userRef.get().await().exists()

            val existingMaterialIds = fetchExistingIds(userRef, SUB_MATERIALES) { op, p ->
                activeOp = op; activePath = p
            }
            val existingProductoIds = fetchExistingIds(userRef, SUB_PRODUCTOS) { op, p ->
                activeOp = op; activePath = p
            }
            val existingRecetaIds = fetchExistingIds(userRef, SUB_RECETAS) { op, p ->
                activeOp = op; activePath = p
            }
            val existingPedidoIds = fetchExistingIds(userRef, SUB_PEDIDOS) { op, p ->
                activeOp = op; activePath = p
            }
            val existingItemIds = fetchExistingIds(userRef, SUB_PEDIDO_ITEMS) { op, p ->
                activeOp = op; activePath = p
            }
            val existingGastoIds = fetchExistingIds(userRef, SUB_GASTOS) { op, p ->
                activeOp = op; activePath = p
            }

            val validMateriales = payload.materiales.filter { it.id > 0 }
            val validProductos = payload.productos.filter { it.id > 0 }
            val materialIdSet = validMateriales.map { it.id }.toSet()
            val productoIdSet = validProductos.map { it.id }.toSet()
            val validRecetas = payload.recetas.filter {
                it.id > 0 && it.productoId in productoIdSet && it.materialId in materialIdSet
            }
            val validPedidos = payload.pedidos.filter { it.id > 0 }
            val pedidoIdSet = validPedidos.map { it.id }.toSet()
            val validItems = payload.pedidoItems.filter { it.id > 0 && it.pedidoId in pedidoIdSet }
            val validGastos = payload.gastos.filter { it.id > 0 }

            val ops = mutableListOf<BatchOp>()

            // Materiales
            val matCol = userRef.collection(SUB_MATERIALES)
            val nextMaterialIds = mutableSetOf<String>()
            var totalImagenesSubidas = 0
            for (m in validMateriales) {
                val docId = "mat_${m.id}"
                nextMaterialIds += docId
                val ref = matCol.document(docId)
                val encodedImage = payload.materialImagesBase64[m.id]?.trim().orEmpty()
                    .takeIf { esDataUrlImagenValida(it) }
                val mutableFields = mutableMapOf<String, Any>(
                    "nombre" to sanitizeRequired(m.nombre, "Material", 200),
                    "unidad" to sanitizeRequired(m.unidad, "ud", 40),
                    "costoUnitario" to sanitizeNonNegDouble(m.costoUnitario),
                    "cantidadDisponible" to sanitizeNonNegDouble(m.cantidadDisponible),
                    "imagenPath" to sanitizeOptional(m.imagenPath, 500),
                    "stockMinimo" to sanitizeNonNegDouble(m.stockMinimo),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (m.imagenPath.isBlank()) {
                    mutableFields["imagenDataUrl"] = ""
                } else if (encodedImage != null) {
                    mutableFields["imagenDataUrl"] = encodedImage
                    totalImagenesSubidas++
                }
                if (docId in existingMaterialIds) {
                    ops += BatchOp.Update(ref, mutableFields)
                } else {
                    if ("imagenDataUrl" !in mutableFields) {
                        mutableFields["imagenDataUrl"] = ""
                    }
                    mutableFields["localId"] = m.id.toLong()
                    mutableFields["createdAt"] = FieldValue.serverTimestamp()
                    ops += BatchOp.Set(ref, mutableFields)
                }
            }
            (existingMaterialIds - nextMaterialIds).forEach { staleId ->
                ops += BatchOp.Delete(matCol.document(staleId))
            }

            // Productos
            val prodCol = userRef.collection(SUB_PRODUCTOS)
            val nextProductoIds = mutableSetOf<String>()
            for (p in validProductos) {
                val docId = "prod_${p.id}"
                nextProductoIds += docId
                val ref = prodCol.document(docId)
                val encodedImage = payload.productoImagesBase64[p.id]?.trim().orEmpty()
                    .takeIf { esDataUrlImagenValida(it) }
                val mutableFields = mutableMapOf<String, Any>(
                    "nombre" to sanitizeRequired(p.nombre, "Producto", 200),
                    "genero" to sanitizeOptional(p.genero, 60),
                    "precioVenta" to sanitizeNonNegDouble(p.precioVenta),
                    "imagenPath" to sanitizeOptional(p.imagenPath, 500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (p.imagenPath.isBlank()) {
                    mutableFields["imagenDataUrl"] = ""
                } else if (encodedImage != null) {
                    mutableFields["imagenDataUrl"] = encodedImage
                    totalImagenesSubidas++
                }
                if (docId in existingProductoIds) {
                    ops += BatchOp.Update(ref, mutableFields)
                } else {
                    if ("imagenDataUrl" !in mutableFields) {
                        mutableFields["imagenDataUrl"] = ""
                    }
                    mutableFields["localId"] = p.id.toLong()
                    mutableFields["createdAt"] = FieldValue.serverTimestamp()
                    ops += BatchOp.Set(ref, mutableFields)
                }
            }
            (existingProductoIds - nextProductoIds).forEach { staleId ->
                ops += BatchOp.Delete(prodCol.document(staleId))
            }

            // Recetas
            val recCol = userRef.collection(SUB_RECETAS)
            val nextRecetaIds = mutableSetOf<String>()
            for (r in validRecetas) {
                val docId = "rec_${r.id}"
                nextRecetaIds += docId
                val ref = recCol.document(docId)
                val mutableFields = mapOf<String, Any>(
                    "productoId" to r.productoId.toLong(),
                    "materialId" to r.materialId.toLong(),
                    "cantidadUsada" to sanitizeNonNegDouble(r.cantidadUsada),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (docId in existingRecetaIds) {
                    ops += BatchOp.Update(ref, mutableFields)
                } else {
                    ops += BatchOp.Set(
                        ref,
                        mutableFields + mapOf(
                            "localId" to r.id.toLong(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            (existingRecetaIds - nextRecetaIds).forEach { staleId ->
                ops += BatchOp.Delete(recCol.document(staleId))
            }

            // Pedidos
            val pedCol = userRef.collection(SUB_PEDIDOS)
            val nextPedidoIds = mutableSetOf<String>()
            for (ped in validPedidos) {
                val docId = "ped_${ped.id}"
                nextPedidoIds += docId
                val ref = pedCol.document(docId)
                val baseFields = mutableMapOf<String, Any>(
                    "numeroPedido" to ped.numeroPedido.coerceAtLeast(0).toLong(),
                    "clienteNombre" to sanitizeOptional(ped.clienteNombre, 200),
                    "clienteTelefono" to sanitizeOptional(ped.clienteTelefono, 50),
                    "notas" to sanitizeOptional(ped.notas, 2000),
                    "pedidoListo" to ped.pedidoListo,
                    "pagoRecibido" to ped.pagoRecibido,
                    "montoAbonado" to sanitizeNonNegDouble(ped.montoAbonado),
                    "concretado" to ped.concretado,
                    "totalVenta" to sanitizeNonNegDouble(ped.totalVenta),
                    "totalCostoMateriales" to sanitizeNonNegDouble(ped.totalCostoMateriales),
                    "gananciaNeta" to sanitizeSignedDouble(ped.gananciaNeta),
                    "fechaCreacionMillis" to sanitizeMillis(ped.fechaCreacionMillis),
                    "etapaProduccion" to sanitizeEtapaProduccion(ped.etapaProduccion, ped.pedidoListo),
                    "metodoEntrega" to sanitizeMetodoEntrega(ped.metodoEntrega),
                    "direccionEntrega" to sanitizeOptional(ped.direccionEntrega, 300),
                    "comprobantePath" to sanitizeOptional(ped.comprobantePath, 500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val fechaConcretado = ped.fechaConcretadoMillis
                val fechaEntrega = ped.fechaEntregaMillis
                if (docId in existingPedidoIds) {
                    if (fechaConcretado != null) {
                        baseFields["fechaConcretadoMillis"] = sanitizeMillis(fechaConcretado)
                    } else {
                        baseFields["fechaConcretadoMillis"] = FieldValue.delete()
                    }
                    if (fechaEntrega != null) {
                        baseFields["fechaEntregaMillis"] = sanitizeMillis(fechaEntrega)
                    } else {
                        baseFields["fechaEntregaMillis"] = FieldValue.delete()
                    }
                    ops += BatchOp.Update(ref, baseFields)
                } else {
                    if (fechaConcretado != null) {
                        baseFields["fechaConcretadoMillis"] = sanitizeMillis(fechaConcretado)
                    }
                    if (fechaEntrega != null) {
                        baseFields["fechaEntregaMillis"] = sanitizeMillis(fechaEntrega)
                    }
                    baseFields["localId"] = ped.id.toLong()
                    baseFields["createdAt"] = FieldValue.serverTimestamp()
                    ops += BatchOp.Set(ref, baseFields)
                }
            }
            (existingPedidoIds - nextPedidoIds).forEach { staleId ->
                ops += BatchOp.Delete(pedCol.document(staleId))
            }

            // Pedido items
            val itemCol = userRef.collection(SUB_PEDIDO_ITEMS)
            val nextItemIds = mutableSetOf<String>()
            for (item in validItems) {
                val docId = "item_${item.id}"
                nextItemIds += docId
                val ref = itemCol.document(docId)
                val mutableFields = mapOf<String, Any>(
                    "pedidoId" to item.pedidoId.toLong(),
                    "productoId" to item.productoId.coerceAtLeast(0).toLong(),
                    "nombreProducto" to sanitizeRequired(item.nombreProducto, "Producto", 200),
                    "cantidad" to item.cantidad.coerceIn(1, 1_000_000).toLong(),
                    "precioUnitario" to sanitizeNonNegDouble(item.precioUnitario),
                    "costoMaterialUnitario" to sanitizeNonNegDouble(item.costoMaterialUnitario),
                    "variante" to sanitizeOptional(item.variante, 200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (docId in existingItemIds) {
                    ops += BatchOp.Update(ref, mutableFields)
                } else {
                    ops += BatchOp.Set(
                        ref,
                        mutableFields + mapOf(
                            "localId" to item.id.toLong(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            (existingItemIds - nextItemIds).forEach { staleId ->
                ops += BatchOp.Delete(itemCol.document(staleId))
            }

            // Gastos operativos
            val gastoCol = userRef.collection(SUB_GASTOS)
            val nextGastoIds = mutableSetOf<String>()
            for (g in validGastos) {
                val docId = "gasto_${g.id}"
                nextGastoIds += docId
                val ref = gastoCol.document(docId)
                val mutableFields = mapOf<String, Any>(
                    "concepto" to sanitizeRequired(g.concepto, "Gasto", 200),
                    "categoria" to sanitizeRequired(g.categoria, "Otros", 80),
                    "monto" to sanitizeNonNegDouble(g.monto),
                    "fechaMillis" to sanitizeMillis(g.fechaMillis),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (docId in existingGastoIds) {
                    ops += BatchOp.Update(ref, mutableFields)
                } else {
                    ops += BatchOp.Set(
                        ref,
                        mutableFields + mapOf(
                            "localId" to g.id.toLong(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            (existingGastoIds - nextGastoIds).forEach { staleId ->
                ops += BatchOp.Delete(gastoCol.document(staleId))
            }

            // Metadata document written last so updatedAt marks a finished backup
            val cleanEmail = email?.trim()?.take(254)?.takeIf { it.isNotEmpty() }
            val metodosCobroJson = payload.metodosCobro?.let {
                MetodosCobroSerializer.toJsonString(it).take(30000)
            }
            val opcionesCatalogoJson = payload.opcionesCatalogo?.let {
                OpcionesCatalogoSerializer.toJsonString(it).take(30000)
            }
            val telefonoTallerLimpio = sanitizeOptional(payload.config.telefonoTaller, 40)
            val ubicacionTallerJson = if (payload.config.tieneUbicacionTaller || payload.config.direccionTaller.isNotBlank()) {
                org.json.JSONObject().apply {
                    if (payload.config.latitudTaller != null && payload.config.longitudTaller != null) {
                        put("lat", payload.config.latitudTaller)
                        put("lng", payload.config.longitudTaller)
                    }
                    put("direccion", payload.config.direccionTaller.take(240))
                }.toString().take(2000)
            } else {
                null
            }
            val metaFields = mutableMapOf<String, Any>(
                "nombreTaller" to sanitizeRequired(payload.config.nombreTaller, DEFAULT_TALLER_NAME, 150),
                "simboloMoneda" to sanitizeRequired(payload.config.simboloMoneda, DEFAULT_CURRENCY, 10),
                "materialesCount" to validMateriales.size.toLong(),
                "productosCount" to validProductos.size.toLong(),
                "pedidosCount" to validPedidos.size.toLong(),
                "imagenesCount" to totalImagenesSubidas.toLong(),
                "gastosCount" to validGastos.size.toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!metodosCobroJson.isNullOrBlank()) {
                metaFields["metodosCobroJson"] = metodosCobroJson
            }
            if (!opcionesCatalogoJson.isNullOrBlank()) {
                metaFields["opcionesCatalogoJson"] = opcionesCatalogoJson
            }
            if (telefonoTallerLimpio.isNotEmpty()) {
                metaFields["telefonoTaller"] = telefonoTallerLimpio
            } else if (userExists) {
                metaFields["telefonoTaller"] = FieldValue.delete()
            }
            if (!ubicacionTallerJson.isNullOrBlank()) {
                metaFields["ubicacionTallerJson"] = ubicacionTallerJson
            } else if (userExists) {
                metaFields["ubicacionTallerJson"] = FieldValue.delete()
            }
            if (userExists) {
                if (cleanEmail != null) {
                    metaFields["email"] = cleanEmail
                } else {
                    metaFields["email"] = FieldValue.delete()
                }
                ops += BatchOp.Update(userRef, metaFields)
            } else {
                if (cleanEmail != null) {
                    metaFields["email"] = cleanEmail
                }
                metaFields["userId"] = uid
                metaFields["createdAt"] = FieldValue.serverTimestamp()
                ops += BatchOp.Set(userRef, metaFields)
            }

            activeOp = OperationType.WRITE
            for (chunk in chunkOpsByCountAndSize(ops)) {
                val batch = db.batch()
                activePath = chunk.firstOrNull()?.let { op ->
                    when (op) {
                        is BatchOp.Set -> op.ref.path
                        is BatchOp.Update -> op.ref.path
                        is BatchOp.Delete -> op.ref.path
                    }
                } ?: userRef.path
                for (op in chunk) {
                    when (op) {
                        is BatchOp.Set -> batch.set(op.ref, op.data)
                        is BatchOp.Update -> batch.update(op.ref, op.data)
                        is BatchOp.Delete -> batch.delete(op.ref)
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

    suspend fun descargarRespaldoCompleto(expectedUid: String): Result<TallerBackupPayload?> {
        var activePath = "$COLLECTION_USERS/$expectedUid"
        var activeOp = OperationType.GET
        return try {
            val uid = requireUserId(expectedUid)
            val userRef = db.collection(COLLECTION_USERS).document(uid)

            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                return Result.success(null)
            }

            val rawNombre = userSnap.getString("nombreTaller")?.trim().orEmpty()
            val ubicacionObj = userSnap.getString("ubicacionTallerJson")
                ?.takeIf { it.isNotBlank() }
                ?.let { rawJson -> runCatching { org.json.JSONObject(rawJson) }.getOrNull() }
            val latCloud = ubicacionObj?.optDouble("lat", Double.NaN)?.takeIf { it.isFinite() }
            val lngCloud = ubicacionObj?.optDouble("lng", Double.NaN)?.takeIf { it.isFinite() }
            val direccionCloud = ubicacionObj?.optString("direccion", "").orEmpty().trim().take(240)
            val config = TallerConfig(
                nombreTaller = if (
                    rawNombre.isEmpty() ||
                    rawNombre.equals("Taller de Corbatines y Tirantes", ignoreCase = true) ||
                    rawNombre.equals("SuiteAtelier", ignoreCase = true) ||
                    rawNombre.equals("Suite Atelier", ignoreCase = true) ||
                    rawNombre.equals("Giulia Modisteria", ignoreCase = true)
                ) {
                    DEFAULT_TALLER_NAME
                } else {
                    rawNombre
                },
                simboloMoneda = userSnap.getString("simboloMoneda")
                    ?.takeIf { it.isNotBlank() } ?: DEFAULT_CURRENCY,
                latitudTaller = latCloud,
                longitudTaller = lngCloud,
                direccionTaller = direccionCloud,
                telefonoTaller = userSnap.getString("telefonoTaller").orEmpty().trim().take(40)
            )
            val updatedAtMillis = userSnap.getTimestamp(
                "updatedAt",
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toDate()?.time ?: System.currentTimeMillis()
            val metodosCobro = userSnap.getString("metodosCobroJson")
                ?.takeIf { it.isNotBlank() }
                ?.let { MetodosCobroSerializer.fromJsonString(it).getOrNull() }
            val opcionesCatalogo = userSnap.getString("opcionesCatalogoJson")
                ?.takeIf { it.isNotBlank() }
                ?.let { OpcionesCatalogoSerializer.fromJsonString(it).getOrNull() }
            val tieneGastosEnNube = userSnap.contains("gastosCount")

            activeOp = OperationType.LIST
            activePath = "${userRef.path}/$SUB_MATERIALES"
            val materialImages = mutableMapOf<Int, String>()
            val materiales = userRef.collection(SUB_MATERIALES).get().await().documents.mapNotNull { doc ->
                val localId = doc.readInt("localId") ?: return@mapNotNull null
                if (localId <= 0) return@mapNotNull null
                val imgDataUrl = doc.getString("imagenDataUrl")?.trim().orEmpty()
                if (imgDataUrl.isNotEmpty() && esDataUrlImagenValida(imgDataUrl)) {
                    materialImages[localId] = imgDataUrl
                }
                MaterialEntity(
                    id = localId,
                    nombre = doc.getString("nombre")?.takeIf { it.isNotBlank() } ?: "Material",
                    unidad = doc.getString("unidad")?.takeIf { it.isNotBlank() } ?: "ud",
                    costoUnitario = doc.readDouble("costoUnitario"),
                    cantidadDisponible = doc.readDouble("cantidadDisponible"),
                    imagenPath = doc.getString("imagenPath").orEmpty(),
                    stockMinimo = if (doc.contains("stockMinimo")) {
                        doc.readDouble("stockMinimo").coerceAtLeast(0.0)
                    } else {
                        2.0
                    }
                )
            }

            activePath = "${userRef.path}/$SUB_PRODUCTOS"
            val productoImages = mutableMapOf<Int, String>()
            val productos = userRef.collection(SUB_PRODUCTOS).get().await().documents.mapNotNull { doc ->
                val localId = doc.readInt("localId") ?: return@mapNotNull null
                if (localId <= 0) return@mapNotNull null
                val imgDataUrl = doc.getString("imagenDataUrl")?.trim().orEmpty()
                if (imgDataUrl.isNotEmpty() && esDataUrlImagenValida(imgDataUrl)) {
                    productoImages[localId] = imgDataUrl
                }
                ProductoEntity(
                    id = localId,
                    nombre = doc.getString("nombre")?.takeIf { it.isNotBlank() } ?: "Producto",
                    genero = doc.getString("genero").orEmpty(),
                    precioVenta = doc.readDouble("precioVenta"),
                    imagenPath = doc.getString("imagenPath").orEmpty()
                )
            }

            val materialIds = materiales.map { it.id }.toSet()
            val productoIds = productos.map { it.id }.toSet()

            activePath = "${userRef.path}/$SUB_RECETAS"
            val recetas = userRef.collection(SUB_RECETAS).get().await().documents.mapNotNull { doc ->
                val localId = doc.readInt("localId") ?: return@mapNotNull null
                val productoId = doc.readInt("productoId") ?: return@mapNotNull null
                val materialId = doc.readInt("materialId") ?: return@mapNotNull null
                if (localId <= 0 || productoId !in productoIds || materialId !in materialIds) {
                    return@mapNotNull null
                }
                RecetaItemEntity(
                    id = localId,
                    productoId = productoId,
                    materialId = materialId,
                    cantidadUsada = doc.readDouble("cantidadUsada")
                )
            }

            activePath = "${userRef.path}/$SUB_PEDIDOS"
            val pedidos = userRef.collection(SUB_PEDIDOS).get().await().documents.mapNotNull { doc ->
                val localId = doc.readInt("localId") ?: return@mapNotNull null
                if (localId <= 0) return@mapNotNull null
                PedidoEntity(
                    id = localId,
                    numeroPedido = doc.readInt("numeroPedido") ?: localId,
                    clienteNombre = doc.getString("clienteNombre").orEmpty(),
                    clienteTelefono = doc.getString("clienteTelefono").orEmpty(),
                    notas = doc.getString("notas").orEmpty(),
                    pedidoListo = doc.getBoolean("pedidoListo") ?: false,
                    pagoRecibido = doc.getBoolean("pagoRecibido") ?: false,
                    montoAbonado = doc.readDouble("montoAbonado"),
                    concretado = doc.getBoolean("concretado") ?: false,
                    totalVenta = doc.readDouble("totalVenta"),
                    totalCostoMateriales = doc.readDouble("totalCostoMateriales"),
                    gananciaNeta = doc.readDouble("gananciaNeta"),
                    fechaCreacionMillis = doc.readLong("fechaCreacionMillis") ?: System.currentTimeMillis(),
                    fechaConcretadoMillis = doc.readLong("fechaConcretadoMillis"),
                    fechaEntregaMillis = doc.readLong("fechaEntregaMillis"),
                    etapaProduccion = sanitizeEtapaProduccion(
                        doc.getString("etapaProduccion").orEmpty(),
                        doc.getBoolean("pedidoListo") ?: false
                    ),
                    metodoEntrega = sanitizeMetodoEntrega(doc.getString("metodoEntrega").orEmpty()),
                    direccionEntrega = doc.getString("direccionEntrega").orEmpty(),
                    comprobantePath = doc.getString("comprobantePath").orEmpty()
                )
            }

            val pedidoIds = pedidos.map { it.id }.toSet()

            activePath = "${userRef.path}/$SUB_PEDIDO_ITEMS"
            val pedidoItems = userRef.collection(SUB_PEDIDO_ITEMS).get().await().documents.mapNotNull { doc ->
                val localId = doc.readInt("localId") ?: return@mapNotNull null
                val pedidoId = doc.readInt("pedidoId") ?: return@mapNotNull null
                if (localId <= 0 || pedidoId !in pedidoIds) return@mapNotNull null
                PedidoItemEntity(
                    id = localId,
                    pedidoId = pedidoId,
                    productoId = doc.readInt("productoId") ?: 0,
                    nombreProducto = doc.getString("nombreProducto")?.takeIf { it.isNotBlank() } ?: "Producto",
                    cantidad = (doc.readInt("cantidad") ?: 1).coerceAtLeast(1),
                    precioUnitario = doc.readDouble("precioUnitario"),
                    costoMaterialUnitario = doc.readDouble("costoMaterialUnitario"),
                    variante = doc.getString("variante").orEmpty()
                )
            }

            activePath = "${userRef.path}/$SUB_GASTOS"
            val gastos = userRef.collection(SUB_GASTOS).get().await().documents.mapNotNull { doc ->
                val localId = doc.readInt("localId") ?: return@mapNotNull null
                if (localId <= 0) return@mapNotNull null
                GastoEntity(
                    id = localId,
                    concepto = doc.getString("concepto")?.takeIf { it.isNotBlank() } ?: "Gasto",
                    categoria = doc.getString("categoria")?.takeIf { it.isNotBlank() } ?: "Otros",
                    monto = doc.readDouble("monto"),
                    fechaMillis = doc.readLong("fechaMillis") ?: System.currentTimeMillis()
                )
            }

            Result.success(
                TallerBackupPayload(
                    version = 1,
                    fechaExportacionMillis = updatedAtMillis,
                    config = config,
                    materiales = materiales,
                    productos = productos,
                    recetas = recetas,
                    pedidos = pedidos,
                    pedidoItems = pedidoItems,
                    metodosCobro = metodosCobro,
                    materialImagesBase64 = materialImages,
                    productoImagesBase64 = productoImages,
                    gastos = gastos,
                    incluyeGastos = tieneGastosEnNube || gastos.isNotEmpty(),
                    opcionesCatalogo = opcionesCatalogo
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(e, activeOp, activePath)
            }
            Result.failure(e)
        }
    }

    private suspend fun fetchExistingIds(
        userRef: DocumentReference,
        subcollection: String,
        onTrack: (OperationType, String) -> Unit
    ): Set<String> {
        val col = userRef.collection(subcollection)
        onTrack(OperationType.LIST, col.path)
        return col.get().await().documents.mapTo(mutableSetOf()) { it.id }
    }

    private fun DocumentSnapshot.readInt(field: String): Int? =
        (get(field) as? Number)?.toInt()

    private fun DocumentSnapshot.readLong(field: String): Long? =
        (get(field) as? Number)?.toLong()

    private fun DocumentSnapshot.readDouble(field: String): Double =
        (get(field) as? Number)?.toDouble()?.takeIf { it.isFinite() } ?: 0.0

    private fun sanitizeRequired(value: String, fallback: String, maxLen: Int): String =
        value.trim().take(maxLen).ifEmpty { fallback.take(maxLen) }

    private fun sanitizeOptional(value: String, maxLen: Int): String =
        value.trim().take(maxLen)

    private fun sanitizeNonNegDouble(value: Double): Double =
        if (value.isFinite()) value.coerceIn(0.0, 1_000_000_000.0) else 0.0

    private fun sanitizeSignedDouble(value: Double): Double =
        if (value.isFinite()) value.coerceIn(-1_000_000_000.0, 1_000_000_000.0) else 0.0

    private fun sanitizeMillis(value: Long): Long =
        value.coerceIn(0L, 9_999_999_999_999L)

    private fun sanitizeEtapaProduccion(raw: String, pedidoListo: Boolean): String = when (raw.trim().lowercase()) {
        "en_espera", "en_corte", "en_confeccion", "listo" -> raw.trim().lowercase()
        else -> if (pedidoListo) "listo" else "en_espera"
    }

    private fun sanitizeMetodoEntrega(raw: String): String = when (raw.trim().lowercase()) {
        "delivery", "envio_nacional", "retiro" -> raw.trim().lowercase()
        else -> "retiro"
    }

    private fun estimateOpBytes(op: BatchOp): Int {
        val data = when (op) {
            is BatchOp.Set -> op.data
            is BatchOp.Update -> op.data
            is BatchOp.Delete -> return 128
        }
        var total = 256
        for ((k, v) in data) {
            total += k.length
            total += when (v) {
                is String -> v.length
                is Number, is Boolean -> 16
                else -> 64
            }
        }
        return total
    }

    private fun chunkOpsByCountAndSize(ops: List<BatchOp>): List<List<BatchOp>> {
        if (ops.isEmpty()) return emptyList()
        val chunks = mutableListOf<List<BatchOp>>()
        var current = mutableListOf<BatchOp>()
        var currentBytes = 0
        for (op in ops) {
            val opBytes = estimateOpBytes(op)
            if (current.isNotEmpty() &&
                (current.size >= MAX_BATCH_OPS || currentBytes + opBytes > MAX_BATCH_BYTES)
            ) {
                chunks += current
                current = mutableListOf()
                currentBytes = 0
            }
            current += op
            currentBytes += opBytes
        }
        if (current.isNotEmpty()) {
            chunks += current
        }
        return chunks
    }

    companion object {
        private const val COLLECTION_USERS = "users"
        private const val SUB_MATERIALES = "materiales"
        private const val SUB_PRODUCTOS = "productos"
        private const val SUB_RECETAS = "recetas"
        private const val SUB_PEDIDOS = "pedidos"
        private const val SUB_PEDIDO_ITEMS = "pedido_items"
        private const val SUB_GASTOS = "gastos"
        private const val MAX_BATCH_OPS = 450
        private const val MAX_BATCH_BYTES = 4_000_000
        private const val DEFAULT_TALLER_NAME = "Giulia Modistería"
        private const val DEFAULT_CURRENCY = "$"
    }
}
