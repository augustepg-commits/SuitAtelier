package com.example.util

import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.RecetaItemEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.floor

enum class EtapaProduccion(
    val key: String,
    val label: String,
    val esListo: Boolean
) {
    EN_ESPERA("en_espera", "En espera", false),
    EN_CORTE("en_corte", "En corte", false),
    EN_CONFECCION("en_confeccion", "Confección", false),
    LISTO("listo", "Listo", true);

    companion object {
        fun fromKey(key: String, pedidoListoFallback: Boolean = false): EtapaProduccion {
            val found = entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) }
            if (found != null) return found
            return if (pedidoListoFallback) LISTO else EN_ESPERA
        }
    }
}

enum class EstadoFechaEntrega {
    SIN_FECHA,
    VENCIDO,
    HOY,
    PROXIMO,
    FUTURO
}

fun stockMinimoSugerido(unidad: String): Double {
    return when (unidad.trim().lowercase()) {
        "m", "yd" -> 2.0
        "cm" -> 50.0
        "ud", "pza", "unidad" -> 10.0
        "par" -> 5.0
        "rollo", "paq" -> 1.0
        else -> 2.0
    }
}

fun formatearFechaCorta(millis: Long): String {
    val formato = SimpleDateFormat("d MMM", Locale.forLanguageTag("es-ES"))
    return formato.format(Date(millis)).replace(".", "")
}

fun inicioDelDiaLocal(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun normalizarFechaDatePickerUtcALocal(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun evaluarUrgenciaEntrega(
    fechaEntregaMillis: Long?,
    ahoraMillis: Long = System.currentTimeMillis()
): EstadoFechaEntrega {
    if (fechaEntregaMillis == null) return EstadoFechaEntrega.SIN_FECHA
    val hoyInicio = inicioDelDiaLocal(ahoraMillis)
    val entregaInicio = inicioDelDiaLocal(fechaEntregaMillis)
    val diffDias = ((entregaInicio - hoyInicio) / 86_400_000L).toInt()
    return when {
        diffDias < 0 -> EstadoFechaEntrega.VENCIDO
        diffDias == 0 -> EstadoFechaEntrega.HOY
        diffDias <= 2 -> EstadoFechaEntrega.PROXIMO
        else -> EstadoFechaEntrega.FUTURO
    }
}

fun etiquetaFechaEntrega(
    fechaEntregaMillis: Long?,
    ahoraMillis: Long = System.currentTimeMillis()
): String {
    if (fechaEntregaMillis == null) return ""
    val corta = formatearFechaCorta(fechaEntregaMillis)
    return when (evaluarUrgenciaEntrega(fechaEntregaMillis, ahoraMillis)) {
        EstadoFechaEntrega.VENCIDO -> "Vencido ($corta)"
        EstadoFechaEntrega.HOY -> "Entrega HOY"
        EstadoFechaEntrega.PROXIMO -> "Entrega $corta"
        EstadoFechaEntrega.FUTURO -> "Entrega $corta"
        EstadoFechaEntrega.SIN_FECHA -> ""
    }
}

data class CapacidadProduccion(
    val maxUnidades: Int,
    val materialCuelloBotella: MaterialEntity? = null,
    val sinReceta: Boolean = false
)

fun calcularCapacidadProduccion(
    productoId: Int,
    recetas: List<RecetaItemEntity>,
    materialesPorId: Map<Int, MaterialEntity>
): CapacidadProduccion {
    val receta = recetas.filter { it.productoId == productoId && it.cantidadUsada > 0.0 }
    if (receta.isEmpty()) {
        return CapacidadProduccion(maxUnidades = 0, sinReceta = true)
    }
    var minimo = Int.MAX_VALUE
    var cuelloBotella: MaterialEntity? = null
    for (r in receta) {
        val mat = materialesPorId[r.materialId] ?: return CapacidadProduccion(
            maxUnidades = 0,
            materialCuelloBotella = null
        )
        val posibles = floor((mat.cantidadDisponible + 1e-9) / r.cantidadUsada).toInt().coerceAtLeast(0)
        if (posibles < minimo) {
            minimo = posibles
            cuelloBotella = mat
        }
    }
    return CapacidadProduccion(
        maxUnidades = if (minimo == Int.MAX_VALUE) 0 else minimo,
        materialCuelloBotella = cuelloBotella,
        sinReceta = false
    )
}

data class ItemListaCompras(
    val material: MaterialEntity,
    val stockActual: Double,
    val stockMinimo: Double,
    val requeridoPendientes: Double,
    val sugeridoComprar: Double
) {
    val esCriticoPorPedidos: Boolean
        get() = requeridoPendientes > stockActual + 1e-9
}

fun calcularListaCompras(
    materiales: List<MaterialEntity>,
    pedidosPendientes: List<PedidoEntity>,
    todosLosItems: List<PedidoItemEntity>,
    recetas: List<RecetaItemEntity>
): List<ItemListaCompras> {
    val idsPendientes = pedidosPendientes.map { it.id }.toSet()
    val recetasPorProducto = recetas.groupBy { it.productoId }
    val consumoPendientes = mutableMapOf<Int, Double>()

    for (item in todosLosItems) {
        if (item.pedidoId !in idsPendientes || item.productoId <= 0 || item.cantidad <= 0) continue
        val recetaProd = recetasPorProducto[item.productoId].orEmpty()
        for (r in recetaProd) {
            if (r.cantidadUsada > 0.0) {
                consumoPendientes[r.materialId] =
                    (consumoPendientes[r.materialId] ?: 0.0) + (r.cantidadUsada * item.cantidad)
            }
        }
    }

    return materiales.mapNotNull { mat ->
        val requerido = consumoPendientes[mat.id] ?: 0.0
        val objetivo = maxOf(mat.stockMinimo, requerido)
        val faltante = (objetivo - mat.cantidadDisponible).coerceAtLeast(0.0)
        val estaBajoMinimo = mat.cantidadDisponible <= mat.stockMinimo + 1e-9
        val noAlcanzaParaPedidos = requerido > mat.cantidadDisponible + 1e-9
        if (estaBajoMinimo || noAlcanzaParaPedidos) {
            val sugerido = if (faltante > 0.0) faltante else (mat.stockMinimo - mat.cantidadDisponible).coerceAtLeast(0.0)
            ItemListaCompras(
                material = mat,
                stockActual = mat.cantidadDisponible,
                stockMinimo = mat.stockMinimo,
                requeridoPendientes = requerido,
                sugeridoComprar = sugerido
            )
        } else {
            null
        }
    }.sortedWith(
        compareByDescending<ItemListaCompras> { it.esCriticoPorPedidos }
            .thenByDescending { it.sugeridoComprar }
            .thenBy { it.material.nombre.lowercase() }
    )
}

fun generarTextoListaCompras(
    nombreTaller: String,
    items: List<ItemListaCompras>
): String {
    val taller = nombreTaller.trim().ifEmpty { "Giulia Modisteria" }
    val sb = StringBuilder()
    sb.appendLine("🛒 *LISTA DE COMPRAS — $taller*")
    sb.appendLine("Fecha: ${formatearFecha(System.currentTimeMillis())}")
    sb.appendLine("────────────────────")
    if (items.isEmpty()) {
        sb.appendLine("✅ Todo el inventario está en buen nivel.")
        return sb.toString()
    }
    for (item in items) {
        val m = item.material
        val alerta = if (item.esCriticoPorPedidos) " [URGENTE]" else ""
        val comprar = if (item.sugeridoComprar > 0.0) {
            "Comprar: ${formatearNumero(item.sugeridoComprar)} ${m.unidad}"
        } else {
            "En mínimo (${formatearNumero(item.stockActual)} / ${formatearNumero(item.stockMinimo)} ${m.unidad})"
        }
        sb.appendLine("• ${m.nombre}$alerta — $comprar")
        if (item.requeridoPendientes > 0.0) {
            sb.appendLine("   (Stock: ${formatearNumero(item.stockActual)} • Pedidos: ${formatearNumero(item.requeridoPendientes)} ${m.unidad})")
        }
    }
    return sb.toString().trim()
}

fun etiquetaMetodoEntrega(metodoEntrega: String): String {
    return when (metodoEntrega.trim().lowercase()) {
        "delivery" -> "Delivery"
        "envio_nacional" -> "Envío nacional"
        else -> "Retiro en persona"
    }
}

object CategoriasGasto {
    val TODAS = listOf(
        "Empaques",
        "Envíos",
        "Publicidad",
        "Mantenimiento",
        "Otros"
    )
}

object VariantesRapidas {
    val TELAS = listOf("Satinado", "Mate", "Brillante")
    val MODELOS = listOf("Sencillo", "Doble", "Liga", "Tela")
    val PLIEGUES = listOf("Pliegue 1", "Pliegue 2")
    val TONOS_COMUNES = listOf("1", "2", "3", "4", "5", "6", "7", "8", "12", "14", "16", "17", "19", "23", "28")
}
