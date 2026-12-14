package com.example

import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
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

        val texto = generarTextoReciboWhatsApp("Giulia Modisteria", pedido, itemsEjemplo, "$")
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
        val textoPagado = generarTextoReciboWhatsApp("Giulia Modisteria", pagado, itemsEjemplo, "$")
        assertTrue(textoPagado.contains("Pagado completo"))
        assertTrue(textoPagado.contains("Monto cancelado:* $50.00"))
        assertTrue(textoPagado.contains("Por pagar:* $0.00"))
        assertTrue(textoPagado.contains("Gracias por tu compra"))

        val sinAbono = pagado.copy(pagoRecibido = false, montoAbonado = 0.0, pedidoListo = false)
        val textoSinAbono = generarTextoReciboWhatsApp("Giulia Modisteria", sinAbono, itemsEjemplo, "$")
        assertTrue(textoSinAbono.contains("Pendiente por pagar"))
        assertTrue(textoSinAbono.contains("Monto abonado:* $0.00"))
        assertTrue(textoSinAbono.contains("Por pagar:* $50.00"))
    }
}
