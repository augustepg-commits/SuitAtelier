package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.PedidoEntity
import com.example.data.remote.IncomingWebOrder
import com.example.util.formatearNumero
import kotlinx.coroutines.sync.Mutex

data class WebOrderNotificationContent(
    val titulo: String,
    val resumenCorto: String,
    val detalleExpandido: String
)

object WebOrderImportLock {
    val mutex = Mutex()
}

object WebOrderNotificationHelper {

    const val CHANNEL_ID = "web_orders_channel"
    const val EXTRA_OPEN_PEDIDOS_PENDIENTES = "extra_open_pedidos_pendientes"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_web_orders_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_web_orders_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun buildOrderNotificationContent(
        pedido: PedidoEntity,
        order: IncomingWebOrder,
        moneda: String
    ): WebOrderNotificationContent {
        val cliente = pedido.clienteNombre.ifBlank { order.clienteNombre.ifBlank { "Cliente" } }
        val titulo = "Nuevo pedido web #${pedido.numeroPedido} • $cliente"

        val etiquetaEmpresaEnvio = when (order.envioEmpresa.trim().lowercase()) {
            "mrw" -> "MRW"
            "tealca" -> "Tealca"
            "zoom" -> "Zoom"
            else -> ""
        }
        val etiquetaEntrega = when (order.metodoEntrega.trim().lowercase()) {
            "delivery" -> if (order.deliveryCostoUsd > 0.0) {
                "🚚 Con Delivery ($moneda${formatearNumero(order.deliveryCostoUsd)})"
            } else {
                "🚚 Con Delivery"
            }
            "retiro" -> "🏪 Retiro en persona"
            "envio_nacional" -> if (etiquetaEmpresaEnvio.isNotEmpty()) {
                "📦 Envío nacional ($etiquetaEmpresaEnvio)"
            } else {
                "📦 Envío nacional"
            }
            else -> when {
                pedido.notas.contains("Delivery", ignoreCase = true) -> "🚚 Con Delivery"
                pedido.notas.contains("Envío nacional", ignoreCase = true) -> "📦 Envío nacional"
                pedido.notas.contains("Retiro en persona", ignoreCase = true) -> "🏪 Retiro en persona"
                else -> "📦 Entrega por definir"
            }
        }

        val etiquetaCanal = when (order.metodoPago.trim().lowercase()) {
            "pago_movil" -> "Pago Móvil"
            "banco_nacional" -> "Banco Nacional"
            "binance" -> "Binance"
            else -> ""
        }

        val totalTexto = "$moneda${formatearNumero(pedido.totalVenta)}"
        val restante = (pedido.totalVenta - pedido.montoAbonado).coerceAtLeast(0.0)

        val estadoPagoCorto = when {
            pedido.pagoRecibido -> "✅ Pagado completo"
            pedido.montoAbonado > 0.0 -> "🟡 Abonado $moneda${formatearNumero(pedido.montoAbonado)}"
            else -> "🔴 Sin pago"
        }

        val detallePagoLine = buildString {
            when {
                pedido.pagoRecibido -> {
                    append("✅ Pago completo recibido ($totalTexto) — ⚡ Fabricación inmediata")
                }
                pedido.montoAbonado > 0.0 -> {
                    append("🟡 Abonado: $moneda${formatearNumero(pedido.montoAbonado)} • Resta: $moneda${formatearNumero(restante)}")
                }
                else -> {
                    append("🔴 No ha pagado aún (Pagar luego) • Total: $totalTexto")
                }
            }
            if (etiquetaCanal.isNotEmpty()) {
                append("\nMétodo: $etiquetaCanal")
                if (order.montoPagadoBs > 0.0) {
                    append(" (${formatearNumero(order.montoPagadoBs)} Bs.)")
                }
            }
            if (order.referenciaPago.isNotBlank()) {
                append(" • Ref: ${order.referenciaPago.trim()}")
            }
        }

        val itemsResumen = order.items.take(3).joinToString(", ") { "${it.cantidad}x ${it.nombreProducto}" } +
            if (order.items.size > 3) " (+${order.items.size - 3} más)" else ""

        val resumenCorto = "$etiquetaEntrega • $estadoPagoCorto • $totalTexto"
        val detalleExpandido = buildString {
            append("$etiquetaEntrega • Total: $totalTexto\n")
            append(detallePagoLine)
            if (itemsResumen.isNotBlank()) {
                append("\nArtículos: $itemsResumen")
            }
        }

        return WebOrderNotificationContent(
            titulo = titulo,
            resumenCorto = resumenCorto,
            detalleExpandido = detalleExpandido
        )
    }

    @SuppressLint("MissingPermission")
    fun notificarNuevoPedidoWeb(
        context: Context,
        pedido: PedidoEntity,
        order: IncomingWebOrder,
        moneda: String
    ) {
        ensureNotificationChannel(context)
        if (!hasNotificationPermission(context)) return

        val content = buildOrderNotificationContent(pedido, order, moneda)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PEDIDOS_PENDIENTES, true)
        }
        val notificationId = if (pedido.id > 0) pedido.id else (order.id.hashCode() and 0x7FFFFFFF)
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_order)
            .setContentTitle(content.titulo)
            .setContentText(content.resumenCorto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.detalleExpandido))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }
}
