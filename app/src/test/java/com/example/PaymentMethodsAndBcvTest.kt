package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MaterialEntity
import com.example.data.local.TallerDatabase
import com.example.data.local.WebOrderLineInput
import kotlinx.coroutines.flow.first
import com.example.data.repository.BinanceConfig
import com.example.data.repository.CuentaNacionalConfig
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.MetodosCobroSerializer
import com.example.data.repository.PagoMovilConfig
import com.example.data.repository.defaultMetodosCobroConfig
import com.example.util.BcvEuroRateService
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PaymentMethodsAndBcvTest {

    @Test
    fun `parsearRespuestaJson handles pydolarve and dolarapi formats`() {
        val pydolarveDirect = """{"price": 68.42, "last_update": "18/12/2026, 08:30 AM"}"""
        val q1 = BcvEuroRateService.parsearRespuestaJson(pydolarveDirect, "pydolarve")
        assertNotNull(q1)
        assertEquals(68.42, q1!!.tasa, 0.0001)
        assertEquals("18/12/2026, 08:30 AM", q1.fechaActualizacion)

        val pydolarveNested = """{"monitors":{"bcv":{"price": 69.15, "last_update": "2026-12-18"}}}"""
        val q2 = BcvEuroRateService.parsearRespuestaJson(pydolarveNested, "pydolarve")
        assertNotNull(q2)
        assertEquals(69.15, q2!!.tasa, 0.0001)

        val dolarapiBody = """{"fuente":"oficial","nombre":"Euro BCV","promedio":70.05,"fechaActualizacion":"2026-12-18T12:00:00.000Z"}"""
        val q3 = BcvEuroRateService.parsearRespuestaJson(dolarapiBody, "dolarapi")
        assertNotNull(q3)
        assertEquals(70.05, q3!!.tasa, 0.0001)
        assertEquals("2026-12-18T12:00:00.000Z", q3.fechaActualizacion)
    }

    @Test
    fun `obtenerTasaEuroBcv falls back cleanly when primary endpoint fails`() = runTest {
        val quoteResult = BcvEuroRateService.obtenerTasaEuroBcv { endpoint ->
            when {
                endpoint.contains("pydolarve.org") -> 503 to "Service Unavailable"
                endpoint.contains("ve.dolarapi.com") -> 200 to """{"promedio": 71.25, "fechaActualizacion": "2026-12-18"}"""
                else -> 404 to ""
            }
        }
        assertTrue(quoteResult.isSuccess)
        val quote = quoteResult.getOrThrow()
        assertEquals(71.25, quote.tasa, 0.0001)
        assertEquals("dolarapi", quote.fuente)
    }

    @Test
    fun `defaultMetodosCobroConfig contains preseeded active and inactive accounts and round-trips`() {
        val defaults = defaultMetodosCobroConfig()
        assertEquals(2, defaults.cuentasNacionalesActivas.size)
        assertEquals(4, defaults.pagosMoviles.size)
        assertEquals(2, defaults.pagosMovilesActivos.size)
        assertTrue(defaults.binanceActivoYValido)
        assertEquals("1117874293", defaults.binance.payId)

        val withRates = defaults.copy(
            tasaEuroBcvApi = 68.50,
            tasaEuroBcvManual = 72.0,
            tasaEuroBcvActualizada = "18/12/2026"
        )
        assertEquals(72.0, withRates.tasaEuroBcvEfectiva, 0.0001)
        assertEquals(68.50, withRates.copy(tasaEuroBcvManual = 0.0).tasaEuroBcvEfectiva, 0.0001)

        val json = MetodosCobroSerializer.toJsonString(withRates)
        val parsed = MetodosCobroSerializer.fromJsonString(json).getOrThrow()
        assertEquals(withRates, parsed)
    }

    @Test
    fun `MetodosCobroSerializer filters malformed entries cleanly`() {
        val config = MetodosCobroConfig(
            cuentasNacionales = listOf(
                CuentaNacionalConfig(id = "c1", banco = "Banesco", titular = "Test", ciRif = "V1", numeroCuenta = "0134", activo = true)
            ),
            pagosMoviles = listOf(
                PagoMovilConfig(id = "p1", banco = "Venezuela", titular = "Test", ciRif = "V1", telefono = "0412", activo = false)
            ),
            binance = BinanceConfig(email = "test@mail.com", telefono = "", payId = "999", activo = true)
        )
        val parsed = MetodosCobroSerializer.fromJsonString(MetodosCobroSerializer.toJsonString(config)).getOrThrow()
        assertEquals(1, parsed.cuentasNacionalesActivas.size)
        assertEquals(0, parsed.pagosMovilesActivos.size)
        assertTrue(parsed.binanceActivoYValido)
    }

    @Test
    fun `crearPedidoDesdeWeb handles pago_completo abono and pagar_luego`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TallerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.tallerDao()
            dao.guardarProductoConReceta(
                nombre = "Corbatín seda",
                genero = "Caballero",
                precioVenta = 20.0,
                itemsReceta = emptyList()
            )
            val producto = dao.obtenerProductosAhora().single()

            val fullResult = dao.crearPedidoDesdeWeb(
                clienteNombre = "Carlos Ruiz",
                clienteTelefono = "+584121234567",
                notasCliente = "",
                itemsWeb = listOf(WebOrderLineInput(productoId = producto.id, nombreProducto = producto.nombre, cantidad = 1, precioUnitario = 20.0)),
                metodoEntrega = "delivery",
                modalidadPago = "pago_completo",
                metodoPago = "pago_movil",
                cuentaPagoDestino = "Banesco · 04124431998",
                montoPagadoUsd = 20.0,
                montoPagadoBs = 1400.0,
                tasaEuroBcvUsada = 70.0,
                referenciaPago = "123456"
            ).getOrThrow()

            assertTrue(fullResult.pagoRecibido)
            assertEquals(20.0, fullResult.montoAbonado, 0.001)
            assertTrue(fullResult.notas.contains("Fabricación inmediata"))
            assertTrue(fullResult.notas.contains("Ref: 123456"))

            val abonoResult = dao.crearPedidoDesdeWeb(
                clienteNombre = "Ana Gómez",
                clienteTelefono = "+584149998877",
                notasCliente = "",
                itemsWeb = listOf(WebOrderLineInput(productoId = producto.id, nombreProducto = producto.nombre, cantidad = 1, precioUnitario = 20.0)),
                metodoEntrega = "retiro",
                modalidadPago = "abono",
                metodoPago = "binance",
                cuentaPagoDestino = "Pay ID 1117874293",
                montoPagadoUsd = 10.0,
                montoPagadoBs = 0.0,
                tasaEuroBcvUsada = 70.0,
                referenciaPago = "BIN987"
            ).getOrThrow()

            assertFalse(abonoResult.pagoRecibido)
            assertEquals(10.0, abonoResult.montoAbonado, 0.001)
            assertTrue(abonoResult.notas.contains("Retiro en persona"))
            assertTrue(abonoResult.notas.contains("BIN987"))

            val laterResult = dao.crearPedidoDesdeWeb(
                clienteNombre = "Luis Pérez",
                clienteTelefono = "+584241112233",
                notasCliente = "",
                itemsWeb = listOf(WebOrderLineInput(productoId = producto.id, nombreProducto = producto.nombre, cantidad = 1, precioUnitario = 20.0)),
                metodoEntrega = "retiro",
                modalidadPago = "pagar_luego"
            ).getOrThrow()

            assertFalse(laterResult.pagoRecibido)
            assertEquals(0.0, laterResult.montoAbonado, 0.001)
            assertTrue(laterResult.notas.contains("Pagar luego"))
        } finally {
            db.close()
        }
    }

    @Test
    fun `crearPedidoDesdeWeb adds delivery fee item and persists envio_nacional shipping details`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TallerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.tallerDao()
            val matId = dao.insertarMaterial(
                MaterialEntity(
                    nombre = "Seda",
                    unidad = "m",
                    costoUnitario = 3.0,
                    cantidadDisponible = 50.0
                )
            ).toInt()
            dao.guardarProductoConReceta(
                nombre = "Corbatín seda",
                genero = "Caballero",
                precioVenta = 20.0,
                itemsReceta = listOf(matId to 1.0)
            )
            val producto = dao.obtenerProductosAhora().single()

            val deliveryOrder = dao.crearPedidoDesdeWeb(
                clienteNombre = "Pedro",
                clienteTelefono = "+584121234567",
                notasCliente = "",
                itemsWeb = listOf(WebOrderLineInput(producto.id, producto.nombre, 1, 20.0)),
                metodoEntrega = "delivery",
                modalidadPago = "pago_completo",
                metodoPago = "pago_movil",
                referenciaPago = "REF001",
                deliveryCostoUsd = 4.25,
                deliveryDistanciaKm = 8.5,
                deliveryDireccion = "Av. Principal Las Mercedes"
            ).getOrThrow()

            assertEquals(24.25, deliveryOrder.totalVenta, 0.001)
            assertEquals(24.25, deliveryOrder.montoAbonado, 0.001)
            assertTrue(deliveryOrder.notas.contains("Av. Principal Las Mercedes"))

            // Completes cleanly even though the Delivery line item has productoId = 0
            val completed = dao.cambiarEstadoPedido(
                pedido = deliveryOrder,
                nuevoPedidoListo = true,
                nuevoPagoRecibido = true
            ).getOrThrow()
            assertTrue(completed)
            val concretado = dao.observarVentasConcretadas().first().first { it.id == deliveryOrder.id }
            assertTrue(concretado.concretado)
            assertEquals(24.25, concretado.totalVenta, 0.001)

            val envioOrder = dao.crearPedidoDesdeWeb(
                clienteNombre = "Laura",
                clienteTelefono = "+584145556677",
                notasCliente = "",
                itemsWeb = listOf(WebOrderLineInput(producto.id, producto.nombre, 2, 20.0)),
                metodoEntrega = "envio_nacional",
                modalidadPago = "pagar_luego",
                envioEmpresa = "tealca",
                envioNombre = "Laura",
                envioApellido = "Méndez",
                envioCedula = "V-22333444",
                envioTelefono = "+584145556677",
                envioOficina = "Oficina Tealca Valencia Norte"
            ).getOrThrow()

            assertTrue(envioOrder.notas.contains("Envío nacional (Tealca)"))
            assertTrue(envioOrder.notas.contains("Laura Méndez"))
            assertTrue(envioOrder.notas.contains("V-22333444"))
            assertTrue(envioOrder.notas.contains("Oficina Tealca Valencia Norte"))
        } finally {
            db.close()
        }
    }
}
