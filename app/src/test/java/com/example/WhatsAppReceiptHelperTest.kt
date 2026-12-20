package com.example

import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.util.TipoMensajeEstadoPedido
import com.example.util.generarMensajeCambioEstadoPedido
import com.example.util.generarTextoReciboWhatsApp
import com.example.util.normalizarTelefonoWhatsApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppReceiptHelperTest {

    private val itemsEjemplo = listOf(
        PedidoItemEntity(
            id = 1,
            pedidoId = 10,
            productoId = 1,
            nombreProducto = "Corbatín Clásico (Caballero)",
            cantidad = 2,
            precioUnitario = 15.0,
            costoMaterialUnitario = 5.0
        ),
        PedidoItemEntity(
            id = 2,
            pedidoId = 10,
            productoId = 2,
            nombreProducto = "Tirante Infantil (Niño)",
            cantidad = 1,
            precioUnitario = 20.0,
            costoMaterialUnitario = 7.0
        )
    )

    @Test
    fun normalizaTelefonoCorrectamente() {
        assertEquals("584141234567", normalizarTelefonoWhatsApp("+58 (414) 123-4567"))
        assertEquals("", normalizarTelefonoWhatsApp("Sin teléfono"))
        assertEquals("", normalizarTelefonoWhatsApp("12345"))
    }

    @Test
    fun reciboConAbonoIncluyeTodosLosCamposYRestante() {
        val pedido = PedidoEntity(
            id = 10,
            numeroPedido = 7,
            clienteNombre = "Carlos Ruiz",
            clienteTelefono = "+58 414 5551234",
            notas = "Entrega el viernes",
            pedidoListo = false,
            pagoRecibido = false,
            montoAbonado = 20.0,
            totalVenta = 50.0,
            totalCostoMateriales = 17.0,
            gananciaNeta = 33.0
        )

        val texto = generarTextoReciboWhatsApp("Giulia Modistería", pedido, itemsEjemplo, "$")
        assertTrue(texto.contains("#7"))
        assertTrue(texto.contains("En preparación"))
        assertTrue(texto.contains("Carlos Ruiz"))
        assertTrue(texto.contains("+58 414 5551234"))
        assertTrue(texto.contains("2x Corbatín Clásico (Caballero) — $30.00"))
        assertTrue(texto.contains("1x Tirante Infantil (Niño) — $20.00"))
        assertTrue(texto.contains("$50.00"))
        assertTrue(texto.contains("Monto abonado:* $20.00"))
        assertTrue(texto.contains("Por pagar:* $30.00"))
        assertTrue(texto.contains("Gracias por tu pedido"))
    }

    @Test
    fun reciboPagadoCompletoYSinAbono() {
        val pagado = PedidoEntity(
            id = 11,
            numeroPedido = 8,
            clienteNombre = "Ana López",
            clienteTelefono = "+57 300 1112233",
            pedidoListo = true,
            pagoRecibido = true,
            montoAbonado = 50.0,
            totalVenta = 50.0,
            totalCostoMateriales = 17.0,
            gananciaNeta = 33.0
        )
        val textoPagado = generarTextoReciboWhatsApp("Giulia Modistería", pagado, itemsEjemplo, "$")
        assertTrue(textoPagado.contains("Pagado completo"))
        assertTrue(textoPagado.contains("Monto cancelado:* $50.00"))
        assertTrue(textoPagado.contains("Por pagar:* $0.00"))
        assertTrue(textoPagado.contains("Gracias por tu compra"))

        val sinAbono = pagado.copy(pagoRecibido = false, montoAbonado = 0.0, pedidoListo = false)
        val textoSinAbono = generarTextoReciboWhatsApp("Giulia Modistería", sinAbono, itemsEjemplo, "$")
        assertTrue(textoSinAbono.contains("Pendiente por pagar"))
        assertTrue(textoSinAbono.contains("Monto abonado:* $0.00"))
        assertTrue(textoSinAbono.contains("Por pagar:* $50.00"))
    }

    @Test
    fun mensajesCambioEstadoCubrenTodosLosEstados() {
        val base = PedidoEntity(
            id = 12,
            numeroPedido = 15,
            clienteNombre = "Valeria Torres",
            clienteTelefono = "+58 414 0001122",
            metodoEntrega = "delivery",
            direccionEntrega = "Urb. El Bosque, Calle 3",
            pedidoListo = false,
            pagoRecibido = false,
            montoAbonado = 20.0,
            totalVenta = 50.0,
            totalCostoMateriales = 17.0,
            gananciaNeta = 33.0
        )

        val enEspera = generarMensajeCambioEstadoPedido("", base, itemsEjemplo, "$", TipoMensajeEstadoPedido.EN_ESPERA)
        assertTrue(enEspera.contains("Giulia Modistería"))
        assertTrue(enEspera.contains("en espera"))

        val enCorte = generarMensajeCambioEstadoPedido("Giulia Modistería", base, itemsEjemplo, "$", TipoMensajeEstadoPedido.EN_CORTE)
        assertTrue(enCorte.contains("cortando"))

        val enConfeccion = generarMensajeCambioEstadoPedido("Giulia Modistería", base, itemsEjemplo, "$", TipoMensajeEstadoPedido.EN_CONFECCION)
        assertTrue(enConfeccion.contains("en confección"))

        val listo = generarMensajeCambioEstadoPedido("Giulia Modistería", base.copy(pedidoListo = true), itemsEjemplo, "$", TipoMensajeEstadoPedido.LISTO)
        assertTrue(listo.contains("LISTO"))
        assertTrue(listo.contains("Urb. El Bosque"))
        assertTrue(listo.contains("$30.00"))

        val abono = generarMensajeCambioEstadoPedido("Giulia Modistería", base, itemsEjemplo, "$", TipoMensajeEstadoPedido.ABONO_RECIBIDO)
        assertTrue(abono.contains("abono"))
        assertTrue(abono.contains("$20.00"))
        assertTrue(abono.contains("$30.00"))

        val pago = generarMensajeCambioEstadoPedido("Giulia Modistería", base.copy(pagoRecibido = true), itemsEjemplo, "$", TipoMensajeEstadoPedido.PAGO_RECIBIDO)
        assertTrue(pago.contains("pago completo"))
        assertTrue(pago.contains("$50.00"))

        val pendiente = generarMensajeCambioEstadoPedido("Giulia Modistería", base, itemsEjemplo, "$", TipoMensajeEstadoPedido.PAGO_PENDIENTE)
        assertTrue(pendiente.contains("no registramos tu pago"))

        val concretado = generarMensajeCambioEstadoPedido("Giulia Modistería", base.copy(pagoRecibido = true, pedidoListo = true, concretado = true), itemsEjemplo, "$", TipoMensajeEstadoPedido.CONCRETADO)
        assertTrue(concretado.contains("completado con éxito"))
        assertTrue(concretado.contains("Giulia Modistería"))
    }
}
