package com.example

import com.example.data.local.PedidoEntity
import com.example.data.remote.IncomingWebOrder
import com.example.data.remote.WebOrderItemDto
import com.example.notifications.WebOrderNotificationHelper
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebOrderNotificationHelperTest {

    private fun sampleOrder(
        metodoEntrega: String,
        modalidadPago: String,
        metodoPago: String = "",
        montoPagadoBs: Double = 0.0,
        referenciaPago: String = "",
        envioEmpresa: String = "",
        envioOficina: String = ""
    ) = IncomingWebOrder(
        id = "ord_1",
        storeId = "store_1",
        clienteUid = "",
        clienteNombre = "María Pérez",
        clienteTelefono = "+584121112233",
        metodoEntrega = metodoEntrega,
        notas = "",
        items = listOf(WebOrderItemDto(1, "Corbatín", 2, 15.0)),
        totalEstimado = 30.0,
        estado = "pendiente",
        createdAtMillis = 1797128400000L,
        modalidadPago = modalidadPago,
        metodoPago = metodoPago,
        cuentaPagoDestino = "",
        montoPagadoUsd = 0.0,
        montoPagadoBs = montoPagadoBs,
        tasaEuroBcvUsada = 70.0,
        referenciaPago = referenciaPago,
        envioEmpresa = envioEmpresa,
        envioOficina = envioOficina
    )

    private fun samplePedido(
        pagoRecibido: Boolean,
        montoAbonado: Double,
        totalVenta: Double = 30.0
    ) = PedidoEntity(
        id = 12,
        numeroPedido = 45,
        clienteNombre = "María Pérez",
        clienteTelefono = "+584121112233",
        pedidoListo = false,
        pagoRecibido = pagoRecibido,
        montoAbonado = montoAbonado,
        concretado = false,
        totalVenta = totalVenta,
        totalCostoMateriales = 5.0,
        gananciaNeta = 25.0,
        fechaCreacionMillis = 1797128400000L,
        fechaConcretadoMillis = null,
        notas = "Pedido web"
    )

    @Test
    fun `notification formats delivery and full payment clearly`() {
        val content = WebOrderNotificationHelper.buildOrderNotificationContent(
            pedido = samplePedido(pagoRecibido = true, montoAbonado = 30.0),
            order = sampleOrder(
                metodoEntrega = "delivery",
                modalidadPago = "pago_completo",
                metodoPago = "pago_movil",
                montoPagadoBs = 2100.0,
                referenciaPago = "778899"
            ),
            moneda = "$"
        )

        assertTrue(content.titulo.contains("#45"))
        assertTrue(content.titulo.contains("María Pérez"))
        assertTrue(content.resumenCorto.contains("Delivery"))
        assertTrue(content.resumenCorto.contains("Pagado completo"))
        assertTrue(content.detalleExpandido.contains("Fabricación inmediata"))
        assertTrue(content.detalleExpandido.contains("Pago Móvil"))
        assertTrue(content.detalleExpandido.contains("Ref: 778899"))
    }

    @Test
    fun `notification formats retiro and partial payment clearly`() {
        val content = WebOrderNotificationHelper.buildOrderNotificationContent(
            pedido = samplePedido(pagoRecibido = false, montoAbonado = 15.0),
            order = sampleOrder(
                metodoEntrega = "retiro",
                modalidadPago = "abono",
                metodoPago = "binance",
                referenciaPago = "BIN123"
            ),
            moneda = "$"
        )

        assertTrue(content.resumenCorto.contains("Retiro en persona"))
        assertTrue(content.resumenCorto.contains("Abonado"))
        assertTrue(content.detalleExpandido.contains("Abonado: $15.00"))
        assertTrue(content.detalleExpandido.contains("Resta: $15.00"))
        assertTrue(content.detalleExpandido.contains("Binance"))
    }

    @Test
    fun `notification formats delivery and unpaid order clearly`() {
        val content = WebOrderNotificationHelper.buildOrderNotificationContent(
            pedido = samplePedido(pagoRecibido = false, montoAbonado = 0.0),
            order = sampleOrder(
                metodoEntrega = "delivery",
                modalidadPago = "pagar_luego"
            ),
            moneda = "$"
        )

        assertTrue(content.resumenCorto.contains("Delivery"))
        assertTrue(content.resumenCorto.contains("Sin pago"))
        assertTrue(content.detalleExpandido.contains("No ha pagado aún"))
    }

    @Test
    fun `notification formats national courier mrw and destination office`() {
        val content = WebOrderNotificationHelper.buildOrderNotificationContent(
            pedido = samplePedido(pagoRecibido = true, montoAbonado = 30.0),
            order = sampleOrder(
                metodoEntrega = "envio_nacional",
                modalidadPago = "pago_completo",
                metodoPago = "banco_nacional",
                referenciaPago = "990011",
                envioEmpresa = "mrw",
                envioOficina = "Oficina MRW Chacao"
            ),
            moneda = "$"
        )

        assertTrue(content.resumenCorto.contains("MRW"))
        assertTrue(content.detalleExpandido.contains("Envío nacional (MRW)"))
        assertTrue(content.detalleExpandido.contains("Banco Nacional"))
        assertTrue(content.detalleExpandido.contains("Ref: 990011"))
    }
}
