package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun parsearDecimal(texto: String): Double? {
    val limpio = texto.trim().replace(",", ".")
    if (limpio.isEmpty()) return null
    return limpio.toDoubleOrNull()
}

fun formatearNumero(valor: Double): String {
    return String.format(Locale.US, "%.2f", valor)
}

fun formatearFecha(millis: Long): String {
    val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return formato.format(Date(millis))
}

fun obtenerNombreMes(millis: Long): String {
    val formato = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("es-ES"))
    return formato.format(Date(millis)).replaceFirstChar { it.uppercase() }
}
