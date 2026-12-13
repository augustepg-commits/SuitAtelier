package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.TallerBackupPayload
import com.example.data.backup.TallerBackupSerializer
import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.local.RecetaItemEntity
import com.example.data.local.TallerDatabase
import com.example.data.repository.TallerConfig
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Taller Sastre", appName)
  }

  @Test
  fun `backup json round-trip preserves workshop data and partial payments`() {
    val original = TallerBackupPayload(
      version = 1,
      fechaExportacionMillis = 1797128459000L,
      config = TallerConfig(nombreTaller = "Giulia Modisteria", simboloMoneda = "$"),
      materiales = listOf(
        MaterialEntity(id = 1, nombre = "Tela satinada", unidad = "m", costoUnitario = 4.0, cantidadDisponible = 8.5, imagenPath = "/files/tela.png")
      ),
      productos = listOf(
        ProductoEntity(id = 1, nombre = "Corbatín", genero = "Caballero", precioVenta = 15.0, imagenPath = "/files/corbatin.png")
      ),
      recetas = listOf(
        RecetaItemEntity(id = 1, productoId = 1, materialId = 1, cantidadUsada = 0.25)
      ),
      pedidos = listOf(
        PedidoEntity(
          id = 1,
          numeroPedido = 101,
          clienteNombre = "María López",
          clienteTelefono = "555-9876",
          pedidoListo = true,
          pagoRecibido = false,
          montoAbonado = 7.5,
          concretado = false,
          totalVenta = 15.0,
          totalCostoMateriales = 1.0,
          gananciaNeta = 14.0,
          fechaCreacionMillis = 1797128400000L,
          fechaConcretadoMillis = null,
          notas = "Lazo extra ajustado"
        )
      ),
      pedidoItems = listOf(
        PedidoItemEntity(
          id = 1,
          pedidoId = 1,
          productoId = 1,
          nombreProducto = "Corbatín (Caballero)",
          cantidad = 1,
          precioUnitario = 15.0,
          costoMaterialUnitario = 1.0
        )
      )
    )

    val json = TallerBackupSerializer.toJsonString(original)
    val parsedResult = TallerBackupSerializer.fromJsonString(json)

    assertTrue(parsedResult.isSuccess)
    val parsed = parsedResult.getOrThrow()
    assertEquals(original.config, parsed.config)
    assertEquals(original.materiales, parsed.materiales)
    assertEquals(original.productos, parsed.productos)
    assertEquals(original.recetas, parsed.recetas)
    assertEquals(original.pedidos, parsed.pedidos)
    assertEquals(original.pedidoItems, parsed.pedidoItems)
    assertEquals(7.5, parsed.pedidos.first().montoAbonado, 0.001)
    assertEquals("Lazo extra ajustado", parsed.pedidos.first().notas)
  }

  @Test
  fun `deleting inventory material and product recipe cleans database safely`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, TallerDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val dao = db.tallerDao()
      val mat1Id = dao.insertarMaterial(
        MaterialEntity(nombre = "Tela lino", unidad = "m", costoUnitario = 5.0, cantidadDisponible = 10.0)
      ).toInt()
      val mat2Id = dao.insertarMaterial(
        MaterialEntity(nombre = "Hilo", unidad = "ud", costoUnitario = 1.0, cantidadDisponible = 4.0)
      ).toInt()

      dao.guardarProductoConReceta(
        nombre = "Corbatín lino",
        genero = "Caballero",
        precioVenta = 18.0,
        itemsReceta = listOf(mat1Id to 0.3, mat2Id to 1.0)
      )
      val producto = dao.obtenerProductosAhora().single()

      val recetasAfectadas = dao.eliminarMaterialYContarRecetas(mat2Id)
      assertEquals(1, recetasAfectadas)
      assertEquals(listOf(mat1Id), dao.obtenerMaterialesAhora().map { it.id })
      assertEquals(1, dao.obtenerRecetaDeProducto(producto.id).size)

      dao.eliminarProductoConReceta(producto.id)
      assertTrue(dao.obtenerProductosAhora().isEmpty())
      assertTrue(dao.obtenerTodasLasRecetasAhora().isEmpty())
    } finally {
      db.close()
    }
  }
}
