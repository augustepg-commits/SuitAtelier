package com.example.util

import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TipoReporteEstadistica(
    val titulo: String,
    val etiquetaCorta: String
) {
    SEMANAL("Reporte semanal", "Semanal"),
    MENSUAL("Reporte mensual", "Mensual"),
    ANUAL("Reporte anual", "Anual")
}

data class RangoPeriodoEstadistica(
    val inicioMillis: Long,
    val finExclusivoMillis: Long,
    val etiqueta: String
)

data class ProductoReporteItem(
    val nombreProducto: String,
    val unidadesVendidas: Int,
    val costoTotal: Double,
    val ventaTotal: Double,
    val gananciaTotal: Double,
    val porcentajeCosto: Double,
    val porcentajeRueda: Double,
    val colorIndex: Int
)

data class ResumenReporteEstadistica(
    val tipo: TipoReporteEstadistica,
    val rango: RangoPeriodoEstadistica,
    val pedidos: List<PedidoEntity>,
    val cantidadPedidos: Int,
    val totalUnidades: Int,
    val totalVentas: Double,
    val totalCostos: Double,
    val gananciaNeta: Double,
    val productos: List<ProductoReporteItem>,
    val usaCostoEnRueda: Boolean,
    val totalDelivery: Double = 0.0,
    val totalVentasSinDelivery: Double = totalVentas,
    val gananciaConfeccion: Double = gananciaNeta
)

fun esItemDelivery(item: PedidoItemEntity): Boolean {
    return item.productoId == 0 && item.nombreProducto.trim().equals("Delivery", ignoreCase = true)
}

fun calcularRangoPeriodo(
    tipo: TipoReporteEstadistica,
    offset: Int,
    referenciaMillis: Long = System.currentTimeMillis()
): RangoPeriodoEstadistica {
    val localeEs = Locale.forLanguageTag("es-ES")
    val inicio = Calendar.getInstance(localeEs).apply {
        timeInMillis = referenciaMillis
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val fin = Calendar.getInstance(localeEs)

    when (tipo) {
        TipoReporteEstadistica.SEMANAL -> {
            val dayOfWeek = inicio.get(Calendar.DAY_OF_WEEK)
            val diffFromMonday = when (dayOfWeek) {
                Calendar.SUNDAY -> 6
                else -> dayOfWeek - Calendar.MONDAY
            }
            inicio.add(Calendar.DAY_OF_YEAR, -diffFromMonday + (offset * 7))
            fin.timeInMillis = inicio.timeInMillis
            fin.add(Calendar.DAY_OF_YEAR, 7)

            val ultimoDia = Calendar.getInstance(localeEs).apply {
                timeInMillis = fin.timeInMillis - 1L
            }
            val fmtDiaMes = SimpleDateFormat("d MMM", localeEs)
            val fmtAnio = SimpleDateFormat("yyyy", localeEs)
            val rangoTexto = "${fmtDiaMes.format(Date(inicio.timeInMillis))} – ${fmtDiaMes.format(Date(ultimoDia.timeInMillis))}"
            val etiqueta = when (offset) {
                0 -> "Esta semana ($rangoTexto)"
                -1 -> "Semana pasada ($rangoTexto)"
                else -> "$rangoTexto ${fmtAnio.format(Date(ultimoDia.timeInMillis))}"
            }
            return RangoPeriodoEstadistica(
                inicioMillis = inicio.timeInMillis,
                finExclusivoMillis = fin.timeInMillis,
                etiqueta = etiqueta
            )
        }

        TipoReporteEstadistica.MENSUAL -> {
            inicio.set(Calendar.DAY_OF_MONTH, 1)
            inicio.add(Calendar.MONTH, offset)
            fin.timeInMillis = inicio.timeInMillis
            fin.add(Calendar.MONTH, 1)

            val fmtMes = SimpleDateFormat("MMMM yyyy", localeEs)
            val etiqueta = fmtMes.format(Date(inicio.timeInMillis))
                .replaceFirstChar { it.uppercase() }
            return RangoPeriodoEstadistica(
                inicioMillis = inicio.timeInMillis,
                finExclusivoMillis = fin.timeInMillis,
                etiqueta = etiqueta
            )
        }

        TipoReporteEstadistica.ANUAL -> {
            inicio.set(Calendar.MONTH, Calendar.JANUARY)
            inicio.set(Calendar.DAY_OF_MONTH, 1)
            inicio.add(Calendar.YEAR, offset)
            fin.timeInMillis = inicio.timeInMillis
            fin.add(Calendar.YEAR, 1)

            val anio = inicio.get(Calendar.YEAR)
            return RangoPeriodoEstadistica(
                inicioMillis = inicio.timeInMillis,
                finExclusivoMillis = fin.timeInMillis,
                etiqueta = "Año $anio"
            )
        }
    }
}

fun construirResumenReporte(
    tipo: TipoReporteEstadistica,
    offset: Int,
    ventasConcretadas: List<PedidoEntity>,
    todosLosItems: List<PedidoItemEntity>,
    referenciaMillis: Long = System.currentTimeMillis()
): ResumenReporteEstadistica {
    val rango = calcularRangoPeriodo(
        tipo = tipo,
        offset = offset,
        referenciaMillis = referenciaMillis
    )

    val pedidosEnPeriodo = ventasConcretadas
        .filter { pedido ->
            val fechaEfectiva = pedido.fechaConcretadoMillis ?: pedido.fechaCreacionMillis
            fechaEfectiva >= rango.inicioMillis && fechaEfectiva < rango.finExclusivoMillis
        }
        .sortedByDescending { it.fechaConcretadoMillis ?: it.fechaCreacionMillis }

    val idsPedidos = pedidosEnPeriodo.map { it.id }.toSet()
    val itemsEnPeriodo = todosLosItems.filter { it.pedidoId in idsPedidos }
    val itemsDelivery = itemsEnPeriodo.filter(::esItemDelivery)
    val itemsConfeccion = itemsEnPeriodo.filterNot(::esItemDelivery)
    val totalDelivery = itemsDelivery.sumOf { it.precioUnitario * it.cantidad }

    val agrupados = itemsConfeccion
        .groupBy { it.nombreProducto }
        .map { (nombre, items) ->
            val unidades = items.sumOf { it.cantidad }
            val costo = items.sumOf { it.costoMaterialUnitario * it.cantidad }
            val venta = items.sumOf { it.precioUnitario * it.cantidad }
            Triple(nombre, unidades, costo to venta)
        }
        .sortedWith(
            compareByDescending<Triple<String, Int, Pair<Double, Double>>> { it.third.first }
                .thenByDescending { it.third.second }
                .thenByDescending { it.second }
        )

    val sumaCostosItems = agrupados.sumOf { it.third.first }
    val sumaVentasItems = agrupados.sumOf { it.third.second }
    val sumaUnidadesItems = agrupados.sumOf { it.second }
    val usaCostoEnRueda = sumaCostosItems > 0.0

    val productos = agrupados.mapIndexed { index, (nombre, unidades, montos) ->
        val costo = montos.first
        val venta = montos.second
        val ganancia = venta - costo
        val porcentajeCosto = if (sumaCostosItems > 0.0) {
            (costo / sumaCostosItems) * 100.0
        } else {
            0.0
        }
        val porcentajeRueda = when {
            sumaCostosItems > 0.0 -> (costo / sumaCostosItems) * 100.0
            sumaVentasItems > 0.0 -> (venta / sumaVentasItems) * 100.0
            sumaUnidadesItems > 0 -> (unidades.toDouble() / sumaUnidadesItems.toDouble()) * 100.0
            else -> 0.0
        }

        ProductoReporteItem(
            nombreProducto = nombre,
            unidadesVendidas = unidades,
            costoTotal = costo,
            ventaTotal = venta,
            gananciaTotal = ganancia,
            porcentajeCosto = porcentajeCosto,
            porcentajeRueda = porcentajeRueda,
            colorIndex = index
        )
    }

    val totalVentasPeriodo = pedidosEnPeriodo.sumOf { it.totalVenta }
    val totalCostosPeriodo = pedidosEnPeriodo.sumOf { it.totalCostoMateriales }
    val gananciaNetaPeriodo = pedidosEnPeriodo.sumOf { it.gananciaNeta }
    val totalVentasSinDelivery = (totalVentasPeriodo - totalDelivery).coerceAtLeast(0.0)
    val gananciaConfeccion = totalVentasSinDelivery - totalCostosPeriodo

    return ResumenReporteEstadistica(
        tipo = tipo,
        rango = rango,
        pedidos = pedidosEnPeriodo,
        cantidadPedidos = pedidosEnPeriodo.size,
        totalUnidades = itemsConfeccion.sumOf { it.cantidad },
        totalVentas = totalVentasPeriodo,
        totalCostos = totalCostosPeriodo,
        gananciaNeta = gananciaNetaPeriodo,
        productos = productos,
        usaCostoEnRueda = usaCostoEnRueda,
        totalDelivery = totalDelivery,
        totalVentasSinDelivery = totalVentasSinDelivery,
        gananciaConfeccion = gananciaConfeccion
    )
}
