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

enum class TipoMensajeEstadoPedido(
    val etiquetaCorta: String,
    val tituloDialogo: String
) {
    EN_ESPERA("En espera", "Avisar: en espera"),
    EN_CORTE("En corte", "Avisar: en corte"),
    EN_CONFECCION("Confección", "Avisar: en confección"),
    LISTO("Listo", "Avisar: pedido listo"),
    ABONO_RECIBIDO("Abono", "Confirmar abono recibido"),
    PAGO_RECIBIDO("Pago", "Confirmar pago recibido"),
    PAGO_PENDIENTE("Pago pend.", "Avisar pago pendiente"),
    CONCRETADO("Entregado", "Agradecer compra")
}

data class AvisoEstadoWhatsApp(
    val pedido: PedidoEntity,
    val items: List<PedidoItemEntity>,
    val tipo: TipoMensajeEstadoPedido,
    val mensaje: String
)

private fun resumenItemsCorto(items: List<PedidoItemEntity>, moneda: String): String {
    if (items.isEmpty()) return ""
    val sb = StringBuilder()
    for (item in items) {
        val subtotal = item.precioUnitario * item.cantidad
        sb.appendLine("• ${item.cantidad}x ${item.nombreProducto} — $moneda${formatearNumero(subtotal)}")
    }
    return sb.toString().trimEnd()
}

private fun textoEntregaSugerida(pedido: PedidoEntity): String {
    return when (pedido.metodoEntrega.trim().lowercase()) {
        "delivery" -> if (pedido.direccionEntrega.isNotBlank()) {
            "Podemos coordinar el *Delivery* hacia: ${pedido.direccionEntrega}."
        } else {
            "Podemos coordinar tu *Delivery*."
        }
        "envio_nacional" -> "Pronto te compartiremos los datos para coordinar tu *envío nacional*."
        else -> "Ya puedes pasar a retirarlo en nuestro taller cuando te sea cómodo."
    }
}

fun generarMensajeCambioEstadoPedido(
    nombreTaller: String,
    pedido: PedidoEntity,
    items: List<PedidoItemEntity>,
    moneda: String,
    tipo: TipoMensajeEstadoPedido
): String {
    val taller = nombreTaller.trim().ifEmpty { "Giulia Modistería" }
    val saludo = "Hola *${pedido.clienteNombre}*, te escribimos de *$taller* ✨"
    val detalleItems = resumenItemsCorto(items, moneda)
    val restante = (pedido.totalVenta - pedido.montoAbonado).coerceAtLeast(0.0)
    val sb = StringBuilder()
    sb.appendLine(saludo)
    sb.appendLine()

    when (tipo) {
        TipoMensajeEstadoPedido.EN_ESPERA -> {
            sb.appendLine("🪡 Tu *Pedido #${pedido.numeroPedido}* está registrado y *en espera* de iniciar confección.")
            if (detalleItems.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine(detalleItems)
            }
            sb.appendLine()
            sb.append("Te avisaremos en cuanto comencemos a prepararlo. ¡Gracias por tu confianza!")
        }
        TipoMensajeEstadoPedido.EN_CORTE -> {
            sb.appendLine("✂️ ¡Buenas noticias! Ya estamos cortando las telas de tu *Pedido #${pedido.numeroPedido}*.")
            if (detalleItems.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine(detalleItems)
            }
            sb.appendLine()
            sb.append("Te mantendremos al tanto del siguiente avance.")
        }
        TipoMensajeEstadoPedido.EN_CONFECCION -> {
            sb.appendLine("🧵 Tu *Pedido #${pedido.numeroPedido}* ya está *en confección* en nuestro taller.")
            if (detalleItems.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine(detalleItems)
            }
            sb.appendLine()
            sb.append("Muy pronto te confirmaremos cuando esté listo para entregar.")
        }
        TipoMensajeEstadoPedido.LISTO -> {
            sb.appendLine("🎉 ¡Tu *Pedido #${pedido.numeroPedido}* ya está *LISTO*!")
            if (detalleItems.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine(detalleItems)
            }
            sb.appendLine()
            sb.appendLine(textoEntregaSugerida(pedido))
            if (!pedido.pagoRecibido && restante > 0.0) {
                sb.appendLine()
                sb.appendLine("*Saldo pendiente:* $moneda${formatearNumero(restante)}")
            }
            sb.appendLine()
            sb.append("Escríbenos por aquí para coordinar la entrega. ¡Te esperamos!")
        }
        TipoMensajeEstadoPedido.ABONO_RECIBIDO -> {
            sb.appendLine("💰 Confirmamos la recepción de tu *abono* para el *Pedido #${pedido.numeroPedido}*.")
            sb.appendLine()
            sb.appendLine("*Total del pedido:* $moneda${formatearNumero(pedido.totalVenta)}")
            sb.appendLine("*Monto abonado:* $moneda${formatearNumero(pedido.montoAbonado)}")
            sb.appendLine("*Saldo restante:* $moneda${formatearNumero(restante)}")
            sb.appendLine()
            sb.append("¡Muchas gracias! Seguimos trabajando en tu pedido.")
        }
        TipoMensajeEstadoPedido.PAGO_RECIBIDO -> {
            sb.appendLine("✅ ¡Confirmamos tu *pago completo* del *Pedido #${pedido.numeroPedido}*!")
            sb.appendLine()
            sb.appendLine("*Total cancelado:* $moneda${formatearNumero(pedido.totalVenta)}")
            sb.appendLine("*Saldo pendiente:* $moneda${formatearNumero(0.0)}")
            sb.appendLine()
            val cierre = if (pedido.pedidoListo) {
                textoEntregaSugerida(pedido)
            } else {
                "Tu pedido sigue en marcha y te avisaremos en cuanto esté listo."
            }
            sb.append(cierre)
        }
        TipoMensajeEstadoPedido.PAGO_PENDIENTE -> {
            sb.appendLine("ℹ️ Te escribimos respecto al pago de tu *Pedido #${pedido.numeroPedido}*.")
            sb.appendLine()
            sb.appendLine("Por el momento aún no registramos tu pago como recibido.")
            sb.appendLine("*Total:* $moneda${formatearNumero(pedido.totalVenta)}")
            if (pedido.montoAbonado > 0.0) {
                sb.appendLine("*Abonado:* $moneda${formatearNumero(pedido.montoAbonado)}")
                sb.appendLine("*Restante:* $moneda${formatearNumero(restante)}")
            }
            sb.appendLine()
            sb.append("Si ya realizaste el pago, por favor envíanos el comprobante o referencia por aquí para verificarlo de inmediato. 🙏")
        }
        TipoMensajeEstadoPedido.CONCRETADO -> {
            sb.appendLine("🌟 ¡Tu *Pedido #${pedido.numeroPedido}* ha sido completado con éxito!")
            if (detalleItems.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine(detalleItems)
            }
            sb.appendLine()
            sb.appendLine("*Total cancelado:* $moneda${formatearNumero(pedido.totalVenta)}")
            sb.appendLine()
            sb.append("¡Muchas gracias por preferir a *$taller*! Esperamos atenderte nuevamente pronto. ✨")
        }
    }
    return sb.toString()
}

fun generarTextoReciboWhatsApp(
    nombreTaller: String,
    pedido: PedidoEntity,
    items: List<PedidoItemEntity>,
    moneda: String
): String {
    val taller = nombreTaller.trim().ifEmpty { "Giulia Modistería" }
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
