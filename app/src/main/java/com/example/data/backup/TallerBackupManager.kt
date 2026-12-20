package com.example.data.backup

import com.example.data.local.GastoEntity
import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.local.RecetaItemEntity
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.MetodosCobroSerializer
import com.example.data.repository.OpcionesCatalogoConfig
import com.example.data.repository.OpcionesCatalogoSerializer
import com.example.data.repository.TallerConfig
import org.json.JSONArray
import org.json.JSONObject

data class TallerBackupPayload(
    val version: Int,
    val fechaExportacionMillis: Long,
    val config: TallerConfig,
    val materiales: List<MaterialEntity>,
    val productos: List<ProductoEntity>,
    val recetas: List<RecetaItemEntity>,
    val pedidos: List<PedidoEntity>,
    val pedidoItems: List<PedidoItemEntity>,
    val metodosCobro: MetodosCobroConfig? = null,
    val materialImagesBase64: Map<Int, String> = emptyMap(),
    val productoImagesBase64: Map<Int, String> = emptyMap(),
    val gastos: List<GastoEntity> = emptyList(),
    val incluyeGastos: Boolean = false,
    val opcionesCatalogo: OpcionesCatalogoConfig? = null
) {
    val totalImagenesRespaldadas: Int
        get() = materialImagesBase64.count { it.value.isNotBlank() } +
            productoImagesBase64.count { it.value.isNotBlank() }
}

object TallerBackupSerializer {
    private const val BACKUP_FORMAT_TAG = "taller_sastre_giulia_backup"
    private const val CURRENT_VERSION = 1

    fun toJsonString(payload: TallerBackupPayload): String {
        val root = JSONObject().apply {
            put("app", BACKUP_FORMAT_TAG)
            put("version", payload.version)
            put("fechaExportacionMillis", payload.fechaExportacionMillis)
            put("config", JSONObject().apply {
                put("nombreTaller", payload.config.nombreTaller)
                put("simboloMoneda", payload.config.simboloMoneda)
                if (payload.config.latitudTaller != null && payload.config.longitudTaller != null) {
                    put("latitudTaller", payload.config.latitudTaller)
                    put("longitudTaller", payload.config.longitudTaller)
                }
                if (payload.config.direccionTaller.isNotBlank()) {
                    put("direccionTaller", payload.config.direccionTaller)
                }
                if (payload.config.telefonoTaller.isNotBlank()) {
                    put("telefonoTaller", payload.config.telefonoTaller)
                }
            })
            put("materiales", JSONArray().apply {
                payload.materiales.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("nombre", m.nombre)
                        put("unidad", m.unidad)
                        put("costoUnitario", m.costoUnitario)
                        put("cantidadDisponible", m.cantidadDisponible)
                        put("imagenPath", m.imagenPath)
                        put("stockMinimo", m.stockMinimo)
                        val dataUrl = payload.materialImagesBase64[m.id]?.trim().orEmpty()
                        if (dataUrl.isNotEmpty()) {
                            put("imagenDataUrl", dataUrl)
                        }
                    })
                }
            })
            put("productos", JSONArray().apply {
                payload.productos.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("nombre", p.nombre)
                        put("genero", p.genero)
                        put("precioVenta", p.precioVenta)
                        put("imagenPath", p.imagenPath)
                        val dataUrl = payload.productoImagesBase64[p.id]?.trim().orEmpty()
                        if (dataUrl.isNotEmpty()) {
                            put("imagenDataUrl", dataUrl)
                        }
                    })
                }
            })
            put("recetas", JSONArray().apply {
                payload.recetas.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("productoId", r.productoId)
                        put("materialId", r.materialId)
                        put("cantidadUsada", r.cantidadUsada)
                    })
                }
            })
            put("pedidos", JSONArray().apply {
                payload.pedidos.forEach { ped ->
                    put(JSONObject().apply {
                        put("id", ped.id)
                        put("numeroPedido", ped.numeroPedido)
                        put("clienteNombre", ped.clienteNombre)
                        put("clienteTelefono", ped.clienteTelefono)
                        put("notas", ped.notas)
                        put("pedidoListo", ped.pedidoListo)
                        put("pagoRecibido", ped.pagoRecibido)
                        put("montoAbonado", ped.montoAbonado)
                        put("concretado", ped.concretado)
                        put("totalVenta", ped.totalVenta)
                        put("totalCostoMateriales", ped.totalCostoMateriales)
                        put("gananciaNeta", ped.gananciaNeta)
                        put("fechaCreacionMillis", ped.fechaCreacionMillis)
                        if (ped.fechaConcretadoMillis != null) {
                            put("fechaConcretadoMillis", ped.fechaConcretadoMillis)
                        } else {
                            put("fechaConcretadoMillis", JSONObject.NULL)
                        }
                        if (ped.fechaEntregaMillis != null) {
                            put("fechaEntregaMillis", ped.fechaEntregaMillis)
                        } else {
                            put("fechaEntregaMillis", JSONObject.NULL)
                        }
                        put("etapaProduccion", ped.etapaProduccion)
                        put("metodoEntrega", ped.metodoEntrega)
                        put("direccionEntrega", ped.direccionEntrega)
                    })
                }
            })
            put("pedidoItems", JSONArray().apply {
                payload.pedidoItems.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("pedidoId", item.pedidoId)
                        put("productoId", item.productoId)
                        put("nombreProducto", item.nombreProducto)
                        put("cantidad", item.cantidad)
                        put("precioUnitario", item.precioUnitario)
                        put("costoMaterialUnitario", item.costoMaterialUnitario)
                        put("variante", item.variante)
                    })
                }
            })
            put("gastos", JSONArray().apply {
                payload.gastos.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("concepto", g.concepto)
                        put("categoria", g.categoria)
                        put("monto", g.monto)
                        put("fechaMillis", g.fechaMillis)
                    })
                }
            })
            if (payload.metodosCobro != null) {
                put("metodosCobro", JSONObject(MetodosCobroSerializer.toJsonString(payload.metodosCobro)))
            }
            if (payload.opcionesCatalogo != null) {
                put("opcionesCatalogo", JSONObject(OpcionesCatalogoSerializer.toJsonString(payload.opcionesCatalogo)))
            }
        }
        return root.toString(2)
    }

    fun fromJsonString(jsonText: String): Result<TallerBackupPayload> {
        return runCatching {
            val root = JSONObject(jsonText)
            val appTag = root.optString("app", "")
            if (appTag != BACKUP_FORMAT_TAG) {
                throw IllegalArgumentException("El archivo seleccionado no es un respaldo válido del taller.")
            }

            val version = root.optInt("version", CURRENT_VERSION)
            val fechaExportacion = root.optLong("fechaExportacionMillis", System.currentTimeMillis())

            val configObj = root.optJSONObject("config")
            val latBackup = configObj?.optDouble("latitudTaller", Double.NaN)?.takeIf { it.isFinite() }
            val lngBackup = configObj?.optDouble("longitudTaller", Double.NaN)?.takeIf { it.isFinite() }
            val config = TallerConfig(
                nombreTaller = configObj?.optString("nombreTaller", "Giulia Modistería")
                    ?.takeIf { it.isNotBlank() } ?: "Giulia Modistería",
                simboloMoneda = configObj?.optString("simboloMoneda", "$")
                    ?.takeIf { it.isNotBlank() } ?: "$",
                latitudTaller = latBackup,
                longitudTaller = lngBackup,
                direccionTaller = configObj?.optString("direccionTaller", "").orEmpty().trim().take(240),
                telefonoTaller = configObj?.optString("telefonoTaller", "").orEmpty().trim().take(40)
            )

            val materialImages = mutableMapOf<Int, String>()
            val materialesArr = root.getJSONArray("materiales")
            val materiales = buildList {
                for (i in 0 until materialesArr.length()) {
                    val o = materialesArr.getJSONObject(i)
                    val matId = o.getInt("id")
                    val imgDataUrl = o.optString("imagenDataUrl", "").trim()
                    if (imgDataUrl.isNotEmpty()) {
                        materialImages[matId] = imgDataUrl
                    }
                    add(
                        MaterialEntity(
                            id = matId,
                            nombre = o.getString("nombre"),
                            unidad = o.getString("unidad"),
                            costoUnitario = o.getDouble("costoUnitario"),
                            cantidadDisponible = o.getDouble("cantidadDisponible"),
                            imagenPath = o.optString("imagenPath", ""),
                            stockMinimo = o.optDouble("stockMinimo", 2.0).takeIf { it.isFinite() && it >= 0.0 } ?: 2.0
                        )
                    )
                }
            }

            val productoImages = mutableMapOf<Int, String>()
            val productosArr = root.getJSONArray("productos")
            val productos = buildList {
                for (i in 0 until productosArr.length()) {
                    val o = productosArr.getJSONObject(i)
                    val prodId = o.getInt("id")
                    val imgDataUrl = o.optString("imagenDataUrl", "").trim()
                    if (imgDataUrl.isNotEmpty()) {
                        productoImages[prodId] = imgDataUrl
                    }
                    add(
                        ProductoEntity(
                            id = prodId,
                            nombre = o.getString("nombre"),
                            genero = o.getString("genero"),
                            precioVenta = o.getDouble("precioVenta"),
                            imagenPath = o.optString("imagenPath", "")
                        )
                    )
                }
            }

            val materialIds = materiales.map { it.id }.toSet()
            val productoIds = productos.map { it.id }.toSet()

            val recetasArr = root.getJSONArray("recetas")
            val recetas = buildList {
                for (i in 0 until recetasArr.length()) {
                    val o = recetasArr.getJSONObject(i)
                    val prodId = o.getInt("productoId")
                    val matId = o.getInt("materialId")
                    if (prodId in productoIds && matId in materialIds) {
                        add(
                            RecetaItemEntity(
                                id = o.getInt("id"),
                                productoId = prodId,
                                materialId = matId,
                                cantidadUsada = o.getDouble("cantidadUsada")
                            )
                        )
                    }
                }
            }

            val pedidosArr = root.getJSONArray("pedidos")
            val pedidos = buildList {
                for (i in 0 until pedidosArr.length()) {
                    val o = pedidosArr.getJSONObject(i)
                    val fechaConcretado = if (o.isNull("fechaConcretadoMillis")) {
                        null
                    } else {
                        o.optLong("fechaConcretadoMillis")
                    }
                    val fechaEntrega = if (!o.has("fechaEntregaMillis") || o.isNull("fechaEntregaMillis")) {
                        null
                    } else {
                        o.optLong("fechaEntregaMillis")
                    }
                    add(
                        PedidoEntity(
                            id = o.getInt("id"),
                            numeroPedido = o.getInt("numeroPedido"),
                            clienteNombre = o.getString("clienteNombre"),
                            clienteTelefono = o.getString("clienteTelefono"),
                            notas = o.optString("notas", ""),
                            pedidoListo = o.getBoolean("pedidoListo"),
                            pagoRecibido = o.getBoolean("pagoRecibido"),
                            montoAbonado = o.optDouble("montoAbonado", 0.0),
                            concretado = o.getBoolean("concretado"),
                            totalVenta = o.getDouble("totalVenta"),
                            totalCostoMateriales = o.getDouble("totalCostoMateriales"),
                            gananciaNeta = o.getDouble("gananciaNeta"),
                            fechaCreacionMillis = o.getLong("fechaCreacionMillis"),
                            fechaConcretadoMillis = fechaConcretado,
                            fechaEntregaMillis = fechaEntrega,
                            etapaProduccion = o.optString("etapaProduccion", if (o.getBoolean("pedidoListo")) "listo" else "en_espera")
                                .ifBlank { if (o.getBoolean("pedidoListo")) "listo" else "en_espera" },
                            metodoEntrega = o.optString("metodoEntrega", "retiro").ifBlank { "retiro" },
                            direccionEntrega = o.optString("direccionEntrega", "")
                        )
                    )
                }
            }

            val pedidoIds = pedidos.map { it.id }.toSet()

            val itemsArr = root.getJSONArray("pedidoItems")
            val pedidoItems = buildList {
                for (i in 0 until itemsArr.length()) {
                    val o = itemsArr.getJSONObject(i)
                    val pedId = o.getInt("pedidoId")
                    if (pedId in pedidoIds) {
                        add(
                            PedidoItemEntity(
                                id = o.getInt("id"),
                                pedidoId = pedId,
                                productoId = o.getInt("productoId"),
                                nombreProducto = o.getString("nombreProducto"),
                                cantidad = o.getInt("cantidad"),
                                precioUnitario = o.getDouble("precioUnitario"),
                                costoMaterialUnitario = o.getDouble("costoMaterialUnitario"),
                                variante = o.optString("variante", "")
                            )
                        )
                    }
                }
            }

            val tieneGastos = root.has("gastos") && !root.isNull("gastos")
            val gastosArr = if (tieneGastos) root.optJSONArray("gastos") else null
            val gastos = buildList {
                if (gastosArr != null) {
                    for (i in 0 until gastosArr.length()) {
                        val o = gastosArr.getJSONObject(i)
                        add(
                            GastoEntity(
                                id = o.getInt("id"),
                                concepto = o.optString("concepto", "Gasto"),
                                categoria = o.optString("categoria", "Otros"),
                                monto = o.optDouble("monto", 0.0).takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                                fechaMillis = o.optLong("fechaMillis", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }

            val metodosCobro = root.optJSONObject("metodosCobro")?.let { obj ->
                MetodosCobroSerializer.fromJsonString(obj.toString()).getOrNull()
            }
            val opcionesCatalogo = root.optJSONObject("opcionesCatalogo")?.let { obj ->
                OpcionesCatalogoSerializer.fromJsonString(obj.toString()).getOrNull()
            }

            TallerBackupPayload(
                version = version,
                fechaExportacionMillis = fechaExportacion,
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
                incluyeGastos = tieneGastos,
                opcionesCatalogo = opcionesCatalogo
            )
        }
    }
}
