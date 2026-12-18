package com.example

import com.example.util.WorkshopLocationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkshopLocationHelperTest {

    @Test
    fun `parsearCoordenadas parses direct lat lng and google maps urls`() {
        val direct = WorkshopLocationHelper.parsearCoordenadas("10.480594, -66.903606")
        assertNotNull(direct)
        assertEquals(10.480594, direct!!.latitud, 0.000001)
        assertEquals(-66.903606, direct.longitud, 0.000001)

        val atUrl = WorkshopLocationHelper.parsearCoordenadas(
            "https://www.google.com/maps/place/Chacao/@10.4959,-66.8535,17z/data=!3m1!4b1"
        )
        assertNotNull(atUrl)
        assertEquals(10.4959, atUrl!!.latitud, 0.0001)
        assertEquals(-66.8535, atUrl.longitud, 0.0001)

        val queryUrl = WorkshopLocationHelper.parsearCoordenadas(
            "https://maps.google.com/?q=10.16202,-67.99123"
        )
        assertNotNull(queryUrl)
        assertEquals(10.16202, queryUrl!!.latitud, 0.00001)
        assertEquals(-67.99123, queryUrl.longitud, 0.00001)

        val dataUrl = WorkshopLocationHelper.parsearCoordenadas(
            "https://www.google.com/maps/place/X/data=!3d10.6427!4d-71.6125"
        )
        assertNotNull(dataUrl)
        assertEquals(10.6427, dataUrl!!.latitud, 0.0001)
        assertEquals(-71.6125, dataUrl.longitud, 0.0001)
    }

    @Test
    fun `coordenadasValidas and parsearCoordenadas reject invalid and zero coordinates`() {
        assertFalse(WorkshopLocationHelper.coordenadasValidas(0.0, 0.0))
        assertFalse(WorkshopLocationHelper.coordenadasValidas(95.0, -66.9))
        assertFalse(WorkshopLocationHelper.coordenadasValidas(10.4, 190.0))
        assertFalse(WorkshopLocationHelper.coordenadasValidas(Double.NaN, -66.9))
        assertTrue(WorkshopLocationHelper.coordenadasValidas(10.4806, -66.9036))

        assertNull(WorkshopLocationHelper.parsearCoordenadas("0, 0"))
        assertNull(WorkshopLocationHelper.parsearCoordenadas("Av. Francisco de Miranda, Chacao"))
        assertNull(WorkshopLocationHelper.parsearCoordenadas(""))
    }

    @Test
    fun `formatearCoordenadas outputs 6 decimals with dot separator`() {
        assertEquals(
            "10.480594, -66.903606",
            WorkshopLocationHelper.formatearCoordenadas(10.480594, -66.903606)
        )
        assertEquals("", WorkshopLocationHelper.formatearCoordenadas(0.0, 0.0))
    }
}
