package com.example

import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.util.TipoReporteEstadistica
import com.example.util.construirResumenReporte
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class EstadisticasReportCalculatorTest {

    private fun millis(anio: Int, mesZeroBased: Int, dia: Int, hora: Int = 12): Long {
        return Calendar.getInstance(Locale.forLanguageTag("es-ES")).apply {
            set(anio, mesZeroBased, dia, hora, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun separaCorrectamenteSemanalMensualYAnual() {
        // Domingo 13 de diciembre de 2026 (semana Lun 7 dic - Dom 13 dic)
        val ref = millis(2026, Calendar.DECEMBER, 13, 10)
        val enSemana = millis(2026, Calendar.DECEMBER, 9, 15)
        val otraSemanaMismoMes = millis(2026, Calendar.DECEMBER, 2, 11)
        val otroMesMismoAnio = millis(2026, Calendar.OCTOBER, 20, 14)
        val otroAnio = millis(2025, Calendar.DECEMBER, 10, 10)

        val pedidos = listOf(
            PedidoEntity(
                id = 1, numeroPedido = 1, clienteNombre = "Ana", clienteTelefono = "1",
                concretado = true, totalVenta = 100.0, totalCostoMateriales = 40.0,
                gananciaNeta = 60.0, fechaCreacionMillis = enSemana, fechaConcretadoMillis = enSemana
            ),
            PedidoEntity(
                id = 2, numeroPedido = 2, clienteNombre = "Luis", clienteTelefono = "2",
                concretado = true, totalVenta = 80.0, totalCostoMateriales = 20.0,
                gananciaNeta = 60.0, fechaCreacionMillis = otraSemanaMismoMes, fechaConcretadoMillis = otraSemanaMismoMes
            ),
            PedidoEntity(
                id = 3, numeroPedido = 3, clienteNombre = "Sofía", clienteTelefono = "3",
                concretado = true, totalVenta = 50.0, totalCostoMateriales = 20.0,
                gananciaNeta = 30.0, fechaCreacionMillis = otroMesMismoAnio, fechaConcretadoMillis = otroMesMismoAnio
            ),
            PedidoEntity(
                id = 4, numeroPedido = 4, clienteNombre = "Carlos", clienteTelefono = "4",
                concretado = true, totalVenta = 300.0, totalCostoMateriales = 100.0,
                gananciaNeta = 200.0, fechaCreacionMillis = otroAnio, fechaConcretadoMillis = otroAnio
            )
        )

        val items = listOf(
            PedidoItemEntity(1, pedidoId = 1, productoId = 10, nombreProducto = "Corbatín A", cantidad = 2, precioUnitario = 50.0, costoMaterialUnitario = 20.0),
            PedidoItemEntity(2, pedidoId = 2, productoId = 11, nombreProducto = "Tirante B", cantidad = 1, precioUnitario = 80.0, costoMaterialUnitario = 20.0),
            PedidoItemEntity(3, pedidoId = 3, productoId = 10, nombreProducto = "Corbatín A", cantidad = 1, precioUnitario = 50.0, costoMaterialUnitario = 20.0),
            PedidoItemEntity(4, pedidoId = 4, productoId = 12, nombreProducto = "Corbatín C", cantidad = 3, precioUnitario = 100.0, costoMaterialUnitario = 33.3333)
        )

        val semanal = construirResumenReporte(TipoReporteEstadistica.SEMANAL, 0, pedidos, items, ref)
        assertEquals(1, semanal.cantidadPedidos)
        assertEquals(40.0, semanal.totalCostos, 0.01)
        assertEquals(100.0, semanal.productos.first().porcentajeCosto, 0.01)

        val mensual = construirResumenReporte(TipoReporteEstadistica.MENSUAL, 0, pedidos, items, ref)
        assertEquals(2, mensual.cantidadPedidos)
        assertEquals(60.0, mensual.totalCostos, 0.01)
        assertEquals(2, mensual.productos.size)
        // Corbatín A = $40 (66.67%), Tirante B = $20 (33.33%)
        assertEquals("Corbatín A", mensual.productos[0].nombreProducto)
        assertEquals(66.666, mensual.productos[0].porcentajeCosto, 0.05)
        assertEquals(33.333, mensual.productos[1].porcentajeCosto, 0.05)

        val anual = construirResumenReporte(TipoReporteEstadistica.ANUAL, 0, pedidos, items, ref)
        assertEquals(3, anual.cantidadPedidos)
        assertEquals(80.0, anual.totalCostos, 0.01)
        assertTrue(anual.usaCostoEnRueda)

        val anualAnterior = construirResumenReporte(TipoReporteEstadistica.ANUAL, -1, pedidos, items, ref)
        assertEquals(1, anualAnterior.cantidadPedidos)
        assertEquals("Año 2025", anualAnterior.rango.etiqueta)
    }

    @Test
    fun productosSinCostoUsanVentasParaLaRueda() {
        val ref = millis(2026, Calendar.DECEMBER, 13, 10)
        val pedidos = listOf(
            PedidoEntity(
                id = 1, numeroPedido = 1, clienteNombre = "Ana", clienteTelefono = "1",
                concretado = true, totalVenta = 100.0, totalCostoMateriales = 0.0,
                gananciaNeta = 100.0, fechaCreacionMillis = ref, fechaConcretadoMillis = ref
            )
        )
        val items = listOf(
            PedidoItemEntity(1, pedidoId = 1, productoId = 10, nombreProducto = "Corbatín X", cantidad = 1, precioUnitario = 75.0, costoMaterialUnitario = 0.0),
            PedidoItemEntity(2, pedidoId = 1, productoId = 11, nombreProducto = "Tirante Y", cantidad = 1, precioUnitario = 25.0, costoMaterialUnitario = 0.0)
        )

        val resumen = construirResumenReporte(TipoReporteEstadistica.SEMANAL, 0, pedidos, items, ref)
        assertFalse(resumen.usaCostoEnRueda)
        assertEquals(75.0, resumen.productos[0].porcentajeRueda, 0.01)
        assertEquals(25.0, resumen.productos[1].porcentajeRueda, 0.01)
    }

    @Test
    fun separaDeliveryDeProductosYGananciaConfeccion() {
        val ref = millis(2026, Calendar.DECEMBER, 13, 10)
        val pedidos = listOf(
            PedidoEntity(
                id = 1, numeroPedido = 1, clienteNombre = "María", clienteTelefono = "1",
                concretado = true, totalVenta = 55.0, totalCostoMateriales = 20.0,
                gananciaNeta = 35.0, fechaCreacionMillis = ref, fechaConcretadoMillis = ref
            )
        )
        val items = listOf(
            PedidoItemEntity(1, pedidoId = 1, productoId = 10, nombreProducto = "Corbatín Gala", cantidad = 2, precioUnitario = 25.0, costoMaterialUnitario = 10.0),
            PedidoItemEntity(2, pedidoId = 1, productoId = 0, nombreProducto = "Delivery", cantidad = 1, precioUnitario = 5.0, costoMaterialUnitario = 0.0)
        )

        val resumen = construirResumenReporte(TipoReporteEstadistica.SEMANAL, 0, pedidos, items, ref)
        assertEquals(2, resumen.totalUnidades)
        assertEquals(1, resumen.productos.size)
        assertEquals("Corbatín Gala", resumen.productos.first().nombreProducto)
        assertEquals(5.0, resumen.totalDelivery, 0.01)
        assertEquals(50.0, resumen.totalVentasSinDelivery, 0.01)
        assertEquals(30.0, resumen.gananciaConfeccion, 0.01)
        assertEquals(55.0, resumen.totalVentas, 0.01)
    }
}
