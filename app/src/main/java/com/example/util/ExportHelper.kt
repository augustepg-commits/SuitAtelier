package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.GastoEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun csvEscape(valor: String): String {
    val limpio = valor.replace("\r", " ").replace("\n", " ")
    return if (limpio.contains(',') || limpio.contains('"') || limpio.contains(';')) {
        "\"${limpio.replace("\"", "\"\"")}\""
    } else {
        limpio
    }
}

fun exportarVentasYGastosCsv(
    context: Context,
    nombreTaller: String,
    ventas: List<PedidoEntity>,
    gastos: List<GastoEntity>,
    moneda: String
): Result<Uri> = runCatching {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    val file = File(dir, "reporte_${stamp}.csv")

    val totalVentas = ventas.sumOf { it.totalVenta }
    val totalMateriales = ventas.sumOf { it.totalCostoMateriales }
    val gananciaBruta = ventas.sumOf { it.gananciaNeta }
    val totalGastos = gastos.sumOf { it.monto }
    val gananciaReal = gananciaBruta - totalGastos

    val sb = StringBuilder()
    sb.append('\uFEFF') // UTF-8 BOM para Excel
    sb.appendLine("Reporte Financiero,${csvEscape(nombreTaller)},Fecha,${csvEscape(formatearFecha(System.currentTimeMillis()))}")
    sb.appendLine("Moneda,${csvEscape(moneda)}")
    sb.appendLine()
    sb.appendLine("RESUMEN")
    sb.appendLine("Concepto,Monto")
    sb.appendLine("Ventas concretadas,${formatearNumero(totalVentas)}")
    sb.appendLine("Costo materiales,${formatearNumero(totalMateriales)}")
    sb.appendLine("Ganancia bruta (ventas - materiales),${formatearNumero(gananciaBruta)}")
    sb.appendLine("Gastos operativos,${formatearNumero(totalGastos)}")
    sb.appendLine("Ganancia neta REAL,${formatearNumero(gananciaReal)}")
    sb.appendLine()
    sb.appendLine("VENTAS CONCRETADAS")
    sb.appendLine("Pedido,Fecha,Cliente,Telefono,Entrega,TotalVenta,CostoMateriales,Ganancia,Notas")
    for (v in ventas) {
        sb.appendLine(
            listOf(
                "#${v.numeroPedido}",
                csvEscape(formatearFecha(v.fechaConcretadoMillis ?: v.fechaCreacionMillis)),
                csvEscape(v.clienteNombre),
                csvEscape(v.clienteTelefono),
                csvEscape(etiquetaMetodoEntrega(v.metodoEntrega)),
                formatearNumero(v.totalVenta),
                formatearNumero(v.totalCostoMateriales),
                formatearNumero(v.gananciaNeta),
                csvEscape(v.notas)
            ).joinToString(",")
        )
    }
    sb.appendLine()
    sb.appendLine("GASTOS DEL TALLER")
    sb.appendLine("Fecha,Categoria,Concepto,Monto")
    for (g in gastos) {
        sb.appendLine(
            listOf(
                csvEscape(formatearFecha(g.fechaMillis)),
                csvEscape(g.categoria),
                csvEscape(g.concepto),
                formatearNumero(g.monto)
            ).joinToString(",")
        )
    }

    file.writeText(sb.toString(), Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Reporte $nombreTaller ($stamp)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, "Exportar reporte CSV").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
    uri
}

fun generarYCompartirReciboPdf(
    context: Context,
    nombreTaller: String,
    pedido: PedidoEntity,
    items: List<PedidoItemEntity>,
    moneda: String
): Result<Uri> = runCatching {
    val taller = nombreTaller.trim().ifEmpty { "Giulia Modistería" }
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, "recibo_pedido_${pedido.numeroPedido}.pdf")

    val pageWidth = 595 // A4 width in pt
    val pageHeight = 842 // A4 height in pt
    val margin = 40f

    val pdf = PdfDocument()
    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
    var page = pdf.startPage(pageInfo)
    var canvas: Canvas = page.canvas

    val brandColor = Color.rgb(108, 88, 68) // Giulia Bronze
    val headerBg = Color.rgb(255, 248, 244) // Cream
    val textDark = Color.rgb(29, 27, 25)
    val textMuted = Color.rgb(110, 100, 92)
    val lineColor = Color.rgb(209, 196, 186)

    val paintBg = Paint().apply { color = headerBg }
    val paintAccent = Paint().apply { color = brandColor }
    val paintLine = Paint().apply {
        color = lineColor
        strokeWidth = 1f
    }
    val paintTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = brandColor
        textSize = 24f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val paintSubtitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textMuted
        textSize = 11f
    }
    val paintSection = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = brandColor
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val paintBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textDark
        textSize = 11.5f
    }
    val paintBodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textDark
        textSize = 11.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val paintTotal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = brandColor
        textSize = 16f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // Header band
    canvas.drawRect(0f, 0f, pageWidth.toFloat(), 110f, paintBg)
    canvas.drawRect(0f, 106f, pageWidth.toFloat(), 110f, paintAccent)
    canvas.drawText(taller, margin, 52f, paintTitle)
    canvas.drawText("RECIBO DE PEDIDO #${pedido.numeroPedido}", margin, 74f, paintSection)
    canvas.drawText(
        "Emitido: ${formatearFecha(pedido.fechaConcretadoMillis ?: pedido.fechaCreacionMillis)}",
        margin,
        92f,
        paintSubtitle
    )

    var y = 142f
    canvas.drawText("DATOS DEL CLIENTE", margin, y, paintSection)
    y += 18f
    canvas.drawText("Cliente: ${pedido.clienteNombre}", margin, y, paintBodyBold)
    y += 16f
    canvas.drawText("Teléfono: ${pedido.clienteTelefono}", margin, y, paintBody)
    y += 16f
    canvas.drawText("Entrega: ${etiquetaMetodoEntrega(pedido.metodoEntrega)}", margin, y, paintBody)
    if (pedido.direccionEntrega.isNotBlank()) {
        y += 16f
        canvas.drawText("Dirección: ${pedido.direccionEntrega.take(80)}", margin, y, paintSubtitle)
    }
    if (pedido.fechaEntregaMillis != null) {
        y += 16f
        canvas.drawText("Fecha de entrega: ${formatearFechaCorta(pedido.fechaEntregaMillis)}", margin, y, paintBodyBold)
    }

    y += 18f
    canvas.drawLine(margin, y, pageWidth - margin, y, paintLine)
    y += 22f

    // Table header
    canvas.drawText("PRODUCTO", margin, y, paintSection)
    canvas.drawText("CANT.", 370f, y, paintSection)
    canvas.drawText("SUBTOTAL", 480f, y, paintSection)
    y += 10f
    canvas.drawLine(margin, y, pageWidth - margin, y, paintLine)
    y += 20f

    for (item in items) {
        if (y > pageHeight - 140f) {
            pdf.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = pdf.startPage(pageInfo)
            canvas = page.canvas
            y = 56f
        }
        val subtotal = item.precioUnitario * item.cantidad
        canvas.drawText(item.nombreProducto.take(46), margin, y, paintBodyBold)
        canvas.drawText("${item.cantidad}", 382f, y, paintBody)
        canvas.drawText("$moneda${formatearNumero(subtotal)}", 480f, y, paintBodyBold)
        y += 16f
        if (item.variante.isNotBlank()) {
            canvas.drawText("   Detalle: ${item.variante.take(70)}", margin, y, paintSubtitle)
            y += 14f
        }
        y += 4f
    }

    if (items.isEmpty()) {
        canvas.drawText("(Sin ítems detallados)", margin, y, paintSubtitle)
        y += 18f
    }

    if (pedido.notas.isNotBlank()) {
        y += 8f
        canvas.drawLine(margin, y, pageWidth - margin, y, paintLine)
        y += 18f
        canvas.drawText("NOTAS", margin, y, paintSection)
        y += 15f
        val chunks = pedido.notas.chunked(82)
        for (chunk in chunks.take(6)) {
            canvas.drawText(chunk, margin, y, paintSubtitle)
            y += 14f
        }
    }

    y += 14f
    canvas.drawLine(margin, y, pageWidth - margin, y, paintLine)
    y += 26f

    canvas.drawText("TOTAL:", 340f, y, paintTotal)
    canvas.drawText("$moneda${formatearNumero(pedido.totalVenta)}", 455f, y, paintTotal)
    y += 22f

    val estadoPago = when {
        pedido.pagoRecibido -> "Pagado completo"
        pedido.montoAbonado > 0.0 -> "Abono registrado ($moneda${formatearNumero(pedido.montoAbonado)})"
        else -> "Pendiente por pagar"
    }
    val saldoPendiente = if (pedido.pagoRecibido) 0.0 else (pedido.totalVenta - pedido.montoAbonado).coerceAtLeast(0.0)
    canvas.drawText("Estado de pago: $estadoPago", margin, y, paintBody)
    y += 16f
    canvas.drawText("Por pagar: $moneda${formatearNumero(saldoPendiente)}", margin, y, paintBodyBold)

    // Footer
    canvas.drawText(
        "Gracias por preferir a $taller",
        margin,
        pageHeight - 40f,
        paintSubtitle
    )

    pdf.finishPage(page)
    FileOutputStream(file).use { out ->
        pdf.writeTo(out)
    }
    pdf.close()

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Recibo Pedido #${pedido.numeroPedido} — $taller")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, "Compartir recibo PDF").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
    uri
}
