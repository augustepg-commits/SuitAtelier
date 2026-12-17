package com.example

import com.example.util.CountryCallingCodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CountryCallingCodesTest {

    @Test
    fun venezuelaEsPredeterminadoYContienePaisesSugeridosYTodosLosPaises() {
        assertEquals("+58", CountryCallingCodes.defaultCountry.code)
        assertEquals("VE", CountryCallingCodes.defaultCountry.iso)
        assertTrue(CountryCallingCodes.suggested.any { it.code == "+57" })
        assertTrue(CountryCallingCodes.all.size > 150)
        assertTrue(CountryCallingCodes.all.any { it.nameEs == "España" && it.code == "+34" })
    }

    @Test
    fun formateaTelefonoConPrefijoYQuitaCeroInicialEnVenezuela() {
        assertEquals(
            "+58 414 1234567",
            CountryCallingCodes.formatearTelefonoConCodigo("+58", "0414 1234567")
        )
        assertEquals(
            "+58 4121234567",
            CountryCallingCodes.formatearTelefonoConCodigo("+58", "4121234567")
        )
        assertEquals(
            "+57 300 1234567",
            CountryCallingCodes.formatearTelefonoConCodigo("+57", "300 1234567")
        )
        assertEquals(
            "+57 3009998877",
            CountryCallingCodes.formatearTelefonoConCodigo("+58", "+57 3009998877")
        )
        assertEquals(
            "",
            CountryCallingCodes.formatearTelefonoConCodigo("+58", "   ")
        )
    }
}
