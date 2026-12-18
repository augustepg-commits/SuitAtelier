package com.example

import com.example.data.backup.TallerBackupPayload
import com.example.data.backup.TallerBackupSerializer
import com.example.data.local.MaterialEntity
import com.example.data.local.ProductoEntity
import com.example.data.repository.TallerConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TallerBackupImagesTest {

    @Test
    fun jsonBackup_roundTripsMaterialAndProductImages() {
        val sampleJpeg = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQEASABIAAD/"
        val sampleWebp = "data:image/webp;base64,UklGRh4AAABXRUJQVlA4TBEAAAAvAAAAAAfQ//73v/+BiOh/AAA="

        val payload = TallerBackupPayload(
            version = 1,
            fechaExportacionMillis = 1_700_000_000_000L,
            config = TallerConfig(nombreTaller = "SuiteAtelier", simboloMoneda = "$"),
            materiales = listOf(
                MaterialEntity(
                    id = 1,
                    nombre = "Broche metálico",
                    unidad = "ud",
                    costoUnitario = 0.5,
                    cantidadDisponible = 30.0,
                    imagenPath = "/local/mat_1.png"
                ),
                MaterialEntity(
                    id = 2,
                    nombre = "Liga elástica",
                    unidad = "m",
                    costoUnitario = 1.0,
                    cantidadDisponible = 10.0,
                    imagenPath = ""
                )
            ),
            productos = listOf(
                ProductoEntity(
                    id = 10,
                    nombre = "Corbatín Vino",
                    genero = "Caballero",
                    precioVenta = 14.0,
                    imagenPath = "/local/prod_10.png"
                )
            ),
            recetas = emptyList(),
            pedidos = emptyList(),
            pedidoItems = emptyList(),
            materialImagesBase64 = mapOf(1 to sampleJpeg),
            productoImagesBase64 = mapOf(10 to sampleWebp)
        )

        assertEquals(2, payload.totalImagenesRespaldadas)

        val json = TallerBackupSerializer.toJsonString(payload)
        assertTrue(json.contains("imagenDataUrl"))

        val decoded = TallerBackupSerializer.fromJsonString(json).getOrThrow()
        assertEquals(2, decoded.totalImagenesRespaldadas)
        assertEquals(sampleJpeg, decoded.materialImagesBase64[1])
        assertEquals(null, decoded.materialImagesBase64[2])
        assertEquals(sampleWebp, decoded.productoImagesBase64[10])
    }

    @Test
    fun jsonBackup_backwardCompatibleWithoutImages() {
        val legacyJson = """
            {
              "app": "taller_sastre_giulia_backup",
              "version": 1,
              "fechaExportacionMillis": 1700000000000,
              "config": { "nombreTaller": "SuiteAtelier", "simboloMoneda": "$" },
              "materiales": [
                { "id": 1, "nombre": "Tela", "unidad": "m", "costoUnitario": 4.0, "cantidadDisponible": 5.0, "imagenPath": "/old/path.png" }
              ],
              "productos": [
                { "id": 2, "nombre": "Corbatín", "genero": "Dama", "precioVenta": 10.0, "imagenPath": "/old/prod.png" }
              ],
              "recetas": [],
              "pedidos": [],
              "pedidoItems": []
            }
        """.trimIndent()

        val decoded = TallerBackupSerializer.fromJsonString(legacyJson).getOrThrow()
        assertEquals(0, decoded.totalImagenesRespaldadas)
        assertTrue(decoded.materialImagesBase64.isEmpty())
        assertTrue(decoded.productoImagesBase64.isEmpty())
    }
}
