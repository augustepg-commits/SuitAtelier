package com.example

import com.example.data.local.ProductoEntity
import com.example.data.repository.AcabadoColor
import com.example.data.repository.CategoriaProducto
import com.example.data.repository.OpcionesCatalogoSerializer
import com.example.data.repository.defaultOpcionesCatalogoConfig
import com.example.data.repository.resolverColorPedido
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
class CatalogoOpcionesCustomColorsTest {

    private val corbatin = ProductoEntity(
        id = 10,
        nombre = "Corbatín clásico",
        genero = "Caballero",
        precioVenta = 12.0
    )

    private val corbata = ProductoEntity(
        id = 20,
        nombre = "Corbata delgada",
        genero = "Caballero",
        precioVenta = 15.0
    )

    @Test
    fun `agregar color solo en receta seleccionada y serializar ida y vuelta`() {
        val base = defaultOpcionesCatalogoConfig()
        val result = base.conColorPersonalizadoAgregado(
            nombre = "Dorado champán",
            acabado = AcabadoColor.SATINADO,
            hex = "#dfc59a",
            productoActivar = corbatin,
            activarEnTodasCategorias = false
        )
        assertTrue(result.isSuccess)
        val (updated, nuevoColor) = result.getOrThrow()

        assertTrue(nuevoColor.esPersonalizado)
        assertEquals("#DFC59A", nuevoColor.hex)
        assertTrue(nuevoColor.id in updated.idsColoresActivosParaProducto(corbatin))
        assertFalse(nuevoColor.id in updated.idsColoresActivosParaProducto(corbata))
        assertFalse(nuevoColor.id in updated.idsActivosPara(CategoriaProducto.CORBATINES))

        val json = OpcionesCatalogoSerializer.toJsonString(updated)
        val parsed = OpcionesCatalogoSerializer.fromJsonString(json).getOrThrow()

        assertEquals(1, parsed.coloresPersonalizados.size)
        assertEquals("Dorado champán", parsed.coloresPersonalizados.first().nombre)
        assertEquals("#DFC59A", parsed.coloresPersonalizados.first().hex)
        assertTrue(parsed.coloresPersonalizados.first().esPersonalizado)
        assertTrue(nuevoColor.id in parsed.idsColoresActivosParaProducto(corbatin))
        assertFalse(nuevoColor.id in parsed.idsColoresActivosParaProducto(corbata))
    }

    @Test
    fun `agregar color en todas las categorias y eliminar limpia referencias`() {
        val base = defaultOpcionesCatalogoConfig()
        val (updated, nuevoColor) = base.conColorPersonalizadoAgregado(
            nombre = "Azul rey oscuro",
            acabado = AcabadoColor.MATE,
            hex = "12286E",
            productoActivar = corbatin,
            activarEnTodasCategorias = true
        ).getOrThrow()

        assertTrue(nuevoColor.id in updated.idsActivosPara(CategoriaProducto.CORBATINES))
        assertTrue(nuevoColor.id in updated.idsActivosPara(CategoriaProducto.TIRANTES))
        assertTrue(nuevoColor.id in updated.idsActivosPara(CategoriaProducto.CORBATAS))

        val match = resolverColorPedido(
            nombreProducto = "Corbatín clásico",
            variante = "Azul rey oscuro (Mate), Caballero",
            coloresExtra = updated.coloresPersonalizados
        )
        assertNotNull(match)
        assertEquals(nuevoColor.id, match!!.id)

        val trasEliminar = updated.conColorPersonalizadoEliminado(nuevoColor.id)
        assertTrue(trasEliminar.coloresPersonalizados.isEmpty())
        assertFalse(nuevoColor.id in trasEliminar.idsActivosPara(CategoriaProducto.CORBATINES))
        assertFalse(nuevoColor.id in trasEliminar.idsColoresActivosParaProducto(corbatin))
    }

    @Test
    fun `rechaza nombres duplicados y hex invalidos`() {
        val base = defaultOpcionesCatalogoConfig()
        val dup = base.conColorPersonalizadoAgregado(
            nombre = "azul marino",
            acabado = AcabadoColor.SATINADO,
            hex = "#112233"
        )
        assertTrue(dup.isFailure)

        val badHex = base.conColorPersonalizadoAgregado(
            nombre = "Verde jade",
            acabado = AcabadoColor.BRILLANTE,
            hex = "#XYZ123"
        )
        assertTrue(badHex.isFailure)
    }
}
