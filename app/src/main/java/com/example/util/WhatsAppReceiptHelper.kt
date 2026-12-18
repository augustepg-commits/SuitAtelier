package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity

fun normalizarTelefonoWhatsApp(telefono: String): String {
    val soloDigitos = telefono.filter { it.isDigit() }
    return if (soloDigitos.length >= 7) soloDigitos else ""
}

fun generarTextoReciboWhatsApp(
    nombreTaller: String,
    pedido: PedidoEntity,
    items: List<PedidoItemEntity>,
    moneda: String
): String {
    val taller = nombreTaller.trim().ifEmpty { "Giulia Modisteria" }
    val estadoPedido = when {
        pedido.concretado -> "Entregado y completado ✅"
        pedido.pedidoListo -> "Pedido listo para entregar ✅"
        else -> "En preparación 🪡"
    }
    val fechaTexto = formatearFecha(pedido.fechaConcretadoMillis ?: pedido.fechaCreacionMillis)

    val sb = StringBuilder()
    sb.appendLine("🧾 *RECIBO DE PEDIDO*")
    sb.appendLine("*$taller*")
    sb.appendLine("────────────────────")
    sb.appendLine("*Pedido:* #${pedido.numeroPedido}")
    sb.appendLine("*Estado:* $estadoPedido")
    sb.appendLine("*Fecha:* $fechaTexto")
    sb.appendLine("*Cliente:* ${pedido.clienteNombre}")
    sb.appendLine("*Teléfono:* ${pedido.clienteTelefono}")
    sb.appendLine()
    sb.appendLine("*Ítems del pedido:*")

    if (items.isEmpty()) {
        sb.appendLine("• (Detalle no especificado)")
    } else {
        for (item in items) {
            val subtotal = item.precioUnitario * item.cantidad
            sb.appendLine("• ${item.cantidad}x ${item.nombreProducto} — $moneda${formatearNumero(subtotal)}")
        }
    }

    if (pedido.notas.isNotBlank()) {
        sb.appendLine()
        sb.appendLine("*Nota:* ${pedido.notas}")
    }

    sb.appendLine()
    sb.appendLine("────────────────────")
    sb.appendLine("*Total:* $moneda${formatearNumero(pedido.totalVenta)}")

    when {
        pedido.pagoRecibido -> {
            sb.appendLine("*Estado de pago:* Pagado completo ✅")
            sb.appendLine("*Monto cancelado:* $moneda${formatearNumero(pedido.totalVenta)}")
            sb.appendLine("*Por pagar:* $moneda${formatearNumero(0.0)}")
        }
        pedido.montoAbonado > 0.0 -> {
            val restante = (pedido.totalVenta - pedido.montoAbonado).coerceAtLeast(0.0)
            sb.appendLine("*Estado de pago:* Abono registrado")
            sb.appendLine("*Monto abonado:* $moneda${formatearNumero(pedido.montoAbonado)}")
            sb.appendLine("*Por pagar:* $moneda${formatearNumero(restante)}")
        }
        else -> {
            sb.appendLine("*Estado de pago:* Pendiente por pagar")
            sb.appendLine("*Monto abonado:* $moneda${formatearNumero(0.0)}")
            sb.appendLine("*Por pagar:* $moneda${formatearNumero(pedido.totalVenta)}")
        }
    }

    sb.appendLine()
    val mensajeFinal = if (pedido.pagoRecibido || pedido.concretado) {
        "✨ *¡Gracias por tu compra!* ✨"
    } else {
        "✨ *¡Gracias por tu pedido!* Estamos trabajando en él con mucho gusto. ✨"
    }
    sb.append(mensajeFinal)
    return sb.toString()
}

private fun paqueteInstalado(context: Context, packageName: String): Boolean {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, 0)
        }
        true
    }.getOrDefault(false)
}

fun abrirReciboEnWhatsApp(
    context: Context,
    telefono: String,
    textoRecibo: String
): Boolean {
    val digitos = normalizarTelefonoWhatsApp(telefono)
    val paqueteWhatsApp = when {
        paqueteInstalado(context, "com.whatsapp") -> "com.whatsapp"
        paqueteInstalado(context, "com.whatsapp.w4b") -> "com.whatsapp.w4b"
        else -> null
    }

    if (digitos.isNotEmpty()) {
        val uri = Uri.parse("https://wa.me/$digitos?text=${Uri.encode(textoRecibo)}")
        val intentWhatsApp = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (paqueteWhatsApp != null) {
                setPackage(paqueteWhatsApp)
            }
        }
        val abierto = runCatching {
            context.startActivity(intentWhatsApp)
            true
        }.getOrDefault(false)
        if (abierto) return true

        val intentGenerico = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val abiertoNavegador = runCatching {
            context.startActivity(intentGenerico)
            true
        }.getOrDefault(false)
        if (abiertoNavegador) return true
    }

    if (paqueteWhatsApp != null) {
        val sendDirecto = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, textoRecibo)
            setPackage(paqueteWhatsApp)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val abiertoDirecto = runCatching {
            context.startActivity(sendDirecto)
            true
        }.getOrDefault(false)
        if (abiertoDirecto) return true
    }

    return compartirReciboTexto(context, textoRecibo)
}

fun compartirReciboTexto(context: Context, textoRecibo: String): Boolean {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, textoRecibo)
    }
    val chooser = Intent.createChooser(sendIntent, "Enviar recibo del pedido").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}

fun copiarReciboAlPortapapeles(context: Context, textoRecibo: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Recibo de pedido", textoRecibo))
}
