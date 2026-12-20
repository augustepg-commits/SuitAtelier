package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.repository.resolverColorPedido
import com.example.ui.theme.PendingOrderDarkAccents
import com.example.ui.theme.PendingOrderLightAccents
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusPendingRedContainer
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusReadyGreenContainer
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningAmberContainer
import com.example.util.EstadoFechaEntrega
import com.example.util.EtapaProduccion
import com.example.util.ProductoMiniatura
import com.example.util.etiquetaFechaEntrega
import com.example.util.evaluarUrgenciaEntrega
import com.example.util.formatearFecha
import com.example.util.formatearNumero
import com.example.util.normalizarFechaDatePickerUtcALocal
import com.example.util.parsearDecimal
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PedidoPendienteCard(
    pedido: PedidoEntity,
    itemsPedido: List<PedidoItemEntity>,
    resumenCantidad: Int,
    moneda: String,
    productos: List<ProductoEntity> = emptyList(),
    coloresPersonalizados: List<com.example.data.repository.CatalogColorOption> = emptyList(),
    onCambiarEstado: (PedidoEntity, Boolean, Boolean) -> Unit,
    onMarcarPagoNoRecibido: (PedidoEntity) -> Unit,
    onActualizarAbono: (PedidoEntity, Double) -> Unit,
    onVerDetalle: (PedidoEntity) -> Unit,
    onEditarPedido: (PedidoEntity) -> Unit,
    onAbrirNotas: (PedidoEntity) -> Unit,
    onEnviarWhatsApp: (PedidoEntity) -> Unit,
    onCambiarEtapa: (PedidoEntity, EtapaProduccion) -> Unit = { p, etapa ->
        onCambiarEstado(p, etapa.esListo, p.pagoRecibido)
    },
    onActualizarFechaEntrega: (PedidoEntity, Long?) -> Unit = { _, _ -> },
    onEliminarPedido: ((PedidoEntity) -> Unit)? = null
) {
    val paletteList = if (isSystemInDarkTheme()) PendingOrderDarkAccents else PendingOrderLightAccents
    val cardAccent = paletteList[abs(pedido.numeroPedido) % paletteList.size]
    var mostrarDatePicker by remember(pedido.id) { mutableStateOf(false) }
    val productosPorId = remember(productos) { productos.associateBy { it.id } }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        border = BorderStroke(2.dp, cardAccent.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_order_card_${pedido.numeroPedido}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onVerDetalle(pedido) }
        ) {
            // Franja superior de color distintivo para identificar rápido cada pedido
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(cardAccent.accent)
            )
            // Encabezado sólido con color de acento propio por pedido
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardAccent.headerBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = cardAccent.accent,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = "#${pedido.numeroPedido}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "$moneda${formatearNumero(pedido.totalVenta)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = cardAccent.onHeader
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onEliminarPedido != null) {
                        IconButton(
                            onClick = { onEliminarPedido(pedido) },
                            modifier = Modifier.testTag("quick_delete_order_btn_${pedido.numeroPedido}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar pedido #${pedido.numeroPedido}",
                                tint = StatusPendingRed
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onEditarPedido(pedido) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(1.2.dp, cardAccent.accent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_order_button_${pedido.numeroPedido}")
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = cardAccent.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Editar", color = cardAccent.onHeader)
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = cardAccent.border.copy(alpha = 0.6f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${pedido.clienteNombre} • ${pedido.clienteTelefono}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cardAccent.onHeader
                )

                val metodoEntregaNorm = pedido.metodoEntrega.trim().lowercase(Locale.ROOT)
                val esDelivery = when (metodoEntregaNorm) {
                    "delivery" -> true
                    "envio_nacional", "retiro" -> false
                    else -> pedido.notas.contains("Delivery", ignoreCase = true)
                }
                val esEnvioNacional = when (metodoEntregaNorm) {
                    "envio_nacional" -> true
                    "delivery", "retiro" -> false
                    else -> pedido.notas.contains("Envío nacional", ignoreCase = true) ||
                        pedido.notas.contains("Envio nacional", ignoreCase = true)
                }
                val esRetiro = !esDelivery && !esEnvioNacional &&
                    (metodoEntregaNorm == "retiro" ||
                        pedido.notas.contains("Retiro en persona", ignoreCase = true))
                val empresaEnvioLabel = when {
                    !esEnvioNacional -> ""
                    pedido.direccionEntrega.contains("MRW", ignoreCase = true) || pedido.notas.contains("MRW", ignoreCase = true) -> "MRW"
                    pedido.direccionEntrega.contains("Tealca", ignoreCase = true) || pedido.notas.contains("Tealca", ignoreCase = true) -> "Tealca"
                    pedido.direccionEntrega.contains("Zoom", ignoreCase = true) || pedido.notas.contains("Zoom", ignoreCase = true) -> "Zoom"
                    else -> ""
                }
                val fabricacionInmediata = pedido.notas.contains("Fabricación inmediata", ignoreCase = true)
                val esAbonadoBadge = !pedido.pagoRecibido && pedido.montoAbonado > 0.0
                val urgenciaEntrega = evaluarUrgenciaEntrega(pedido.fechaEntregaMillis)
                val textoFechaEntrega = etiquetaFechaEntrega(pedido.fechaEntregaMillis)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val (fechaBg, fechaFg) = when (urgenciaEntrega) {
                        EstadoFechaEntrega.VENCIDO -> StatusPendingRedContainer to StatusPendingRed
                        EstadoFechaEntrega.HOY -> StatusWarningAmberContainer to StatusWarningAmber
                        EstadoFechaEntrega.PROXIMO -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                        EstadoFechaEntrega.FUTURO -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                        EstadoFechaEntrega.SIN_FECHA -> MaterialTheme.colorScheme.surfaceContainerLow to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable { mostrarDatePicker = true }
                            .testTag("order_due_date_badge_${pedido.numeroPedido}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = fechaBg,
                            shape = CircleShape,
                            border = if (urgenciaEntrega == EstadoFechaEntrega.SIN_FECHA) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            } else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Event,
                                    contentDescription = "Cambiar fecha de entrega",
                                    tint = fechaFg,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (textoFechaEntrega.isNotEmpty()) textoFechaEntrega else "Fijar entrega",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = fechaFg
                                )
                            }
                        }
                    }
                    if (pedido.comprobantePath.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable { onVerDetalle(pedido) }
                                .testTag("order_receipt_badge_${pedido.numeroPedido}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = if (pedido.pagoRecibido) StatusReadyGreenContainer else StatusWarningAmberContainer,
                                shape = CircleShape
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ReceiptLong,
                                        contentDescription = "Ver comprobante de pago",
                                        tint = if (pedido.pagoRecibido) StatusReadyGreen else StatusWarningAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (pedido.pagoRecibido) "Comprobante" else "Ver comprobante",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pedido.pagoRecibido) StatusReadyGreen else StatusWarningAmber
                                    )
                                }
                            }
                        }
                    }
                    if (esDelivery || esEnvioNacional || esRetiro) {
                        val badgeBg = when {
                            esDelivery -> StatusWarningAmberContainer
                            esEnvioNacional -> MaterialTheme.colorScheme.secondaryContainer
                            else -> StatusReadyGreenContainer
                        }
                        val badgeFg = when {
                            esDelivery -> StatusWarningAmber
                            esEnvioNacional -> MaterialTheme.colorScheme.secondary
                            else -> StatusReadyGreen
                        }
                        val badgeIcon = if (esRetiro) Icons.Rounded.Storefront else Icons.Rounded.LocalShipping
                        val badgeTexto = when {
                            esDelivery -> "Delivery"
                            esEnvioNacional -> if (empresaEnvioLabel.isNotEmpty()) {
                                "Envío • $empresaEnvioLabel"
                            } else {
                                "Envío nacional"
                            }
                            else -> "Retiro en persona"
                        }
                        Surface(
                            color = badgeBg,
                            shape = CircleShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = null,
                                    tint = badgeFg,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = badgeTexto,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeFg
                                )
                            }
                        }
                    }

                    val badgePagoBg = when {
                        pedido.pagoRecibido -> StatusReadyGreenContainer
                        esAbonadoBadge -> StatusWarningAmberContainer
                        else -> StatusPendingRedContainer
                    }
                    val badgePagoFg = when {
                        pedido.pagoRecibido -> StatusReadyGreen
                        esAbonadoBadge -> StatusWarningAmber
                        else -> StatusPendingRed
                    }
                    val badgePagoIcon = when {
                        pedido.pagoRecibido -> Icons.Rounded.CheckCircle
                        esAbonadoBadge -> Icons.Rounded.AccountBalanceWallet
                        else -> Icons.Rounded.Schedule
                    }
                    val badgePagoTexto = when {
                        pedido.pagoRecibido -> "Pagado"
                        esAbonadoBadge -> "Abonado $moneda${formatearNumero(pedido.montoAbonado)}"
                        else -> "Sin pago"
                    }
                    Surface(
                        color = badgePagoBg,
                        shape = CircleShape,
                        modifier = Modifier.testTag("order_payment_badge_${pedido.numeroPedido}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = badgePagoIcon,
                                contentDescription = null,
                                tint = badgePagoFg,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = badgePagoTexto,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = badgePagoFg
                            )
                        }
                    }

                    if (fabricacionInmediata) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Fabricación inmediata",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { onAbrirNotas(pedido) }
                        .testTag("order_notes_btn_${pedido.numeroPedido}"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val tieneNota = pedido.notas.isNotBlank()
                    Surface(
                        color = if (tieneNota) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (tieneNota) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (tieneNota) Icons.Rounded.StickyNote2 else Icons.Rounded.NoteAdd,
                                contentDescription = if (tieneNota) "Editar nota del pedido" else "Añadir nota al pedido",
                                tint = if (tieneNota) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (tieneNota) "Nota: ${pedido.notas}" else "Añadir nota",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (tieneNota) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (itemsPedido.isNotEmpty()) {
                    Surface(
                        color = cardAccent.itemBg,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, cardAccent.border.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_order_items_box_${pedido.numeroPedido}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = cardAccent.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Qué pidió ($resumenCantidad pza.):",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = cardAccent.accent
                                )
                            }
                            for (item in itemsPedido) {
                                val productoMatch = remember(item.productoId, item.nombreProducto, productosPorId, productos) {
                                    resolverProductoParaItem(
                                        item = item,
                                        productosPorId = productosPorId,
                                        productos = productos
                                    )
                                }
                                val colorPedido = remember(item.nombreProducto, item.variante, coloresPersonalizados) {
                                    resolverColorPedido(item.nombreProducto, item.variante, coloresPersonalizados)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = cardAccent.accent.copy(alpha = 0.14f),
                                            shape = MaterialTheme.shapes.extraSmall
                                        ) {
                                            Text(
                                                text = "${item.cantidad}×",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = cardAccent.accent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("pending_order_item_thumb_${pedido.numeroPedido}_${item.id}")
                                        ) {
                                            ProductoMiniatura(
                                                imagenPath = productoMatch?.imagenPath.orEmpty(),
                                                contentDescription = if (colorPedido != null) {
                                                    "${item.nombreProducto}, color ${colorPedido.nombre}"
                                                } else {
                                                    item.nombreProducto
                                                },
                                                size = 30.dp,
                                                modifier = Modifier.align(Alignment.Center)
                                            )
                                            if (colorPedido != null) {
                                                val colorSwatch = parseHexColor(colorPedido.hex)
                                                val bordeInterno = if (colorSwatch.luminance() > 0.72f) {
                                                    Color.Black.copy(alpha = 0.35f)
                                                } else {
                                                    Color.Black.copy(alpha = 0.18f)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .size(13.dp)
                                                        .clip(CircleShape)
                                                        .background(cardAccent.itemBg)
                                                        .padding(1.5.dp)
                                                        .semantics {
                                                            contentDescription = "Color ${colorPedido.nombre}"
                                                        }
                                                        .testTag("pending_order_item_color_${pedido.numeroPedido}_${item.id}")
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(CircleShape)
                                                            .background(colorSwatch)
                                                            .border(0.75.dp, bordeInterno, CircleShape)
                                                    )
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.nombreProducto,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.variante.isNotBlank()) {
                                                Text(
                                                    text = item.variante,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cardAccent.accent,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "$moneda${formatearNumero(item.precioUnitario * item.cantidad)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "${formatearFecha(pedido.fechaCreacionMillis)} • $resumenCantidad ítem(s) (toca para más detalle)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = cardAccent.border.copy(alpha = 0.4f))

                if (pedido.direccionEntrega.isNotBlank()) {
                    Text(
                        text = "📍 ${pedido.direccionEntrega}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val etapaActual = EtapaProduccion.fromKey(pedido.etapaProduccion, pedido.pedidoListo)
                Text(
                    text = "Etapa de producción",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EtapaProduccion.entries.forEach { etapa ->
                        val seleccionada = etapa == etapaActual
                        val chipColor = when {
                            seleccionada && etapa == EtapaProduccion.LISTO -> StatusReadyGreen
                            seleccionada && etapa == EtapaProduccion.EN_CONFECCION -> MaterialTheme.colorScheme.primary
                            seleccionada && etapa == EtapaProduccion.EN_CORTE -> StatusWarningAmber
                            seleccionada -> StatusPendingRed
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        }
                        FilterChip(
                            selected = seleccionada,
                            onClick = { onCambiarEtapa(pedido, etapa) },
                            label = {
                                Text(
                                    text = etapa.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipColor,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("order_stage_${etapa.key}_${pedido.numeroPedido}")
                        )
                    }
                }

            val tieneAbonoActivo = !pedido.pagoRecibido && pedido.montoAbonado > 0.0
            val esPagoNoRecibido = !pedido.pagoRecibido && pedido.montoAbonado <= 0.0
            val focusManager = LocalFocusManager.current
            val abonoFocusRequester = remember(pedido.id) { FocusRequester() }
            var abonoFocused by remember(pedido.id) { mutableStateOf(false) }
            var abonoTexto by remember(pedido.id) {
                mutableStateOf(
                    if (pedido.montoAbonado > 0.0 && !pedido.pagoRecibido) {
                        formatearNumero(pedido.montoAbonado)
                    } else {
                        ""
                    }
                )
            }

            LaunchedEffect(pedido.montoAbonado, pedido.pagoRecibido, abonoFocused) {
                if (!abonoFocused) {
                    abonoTexto = if (!pedido.pagoRecibido && pedido.montoAbonado > 0.0) {
                        formatearNumero(pedido.montoAbonado)
                    } else {
                        ""
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Estado del pago",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tieneAbonoActivo) {
                    val restante = (pedido.totalVenta - pedido.montoAbonado).coerceAtLeast(0.0)
                    Surface(
                        color = StatusWarningAmberContainer,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = "Abonado: $moneda${formatearNumero(pedido.montoAbonado)} • Resta: $moneda${formatearNumero(restante)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusWarningAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pagoPendienteColor by animateColorAsState(
                    targetValue = if (esPagoNoRecibido) StatusPendingRed else MaterialTheme.colorScheme.surfaceContainer,
                    label = "pagoPendienteColor"
                )
                val abonoBgColor by animateColorAsState(
                    targetValue = if (tieneAbonoActivo || abonoFocused) StatusWarningAmber else MaterialTheme.colorScheme.surfaceContainer,
                    label = "abonoBgColor"
                )
                val pagoRecibidoColor by animateColorAsState(
                    targetValue = if (pedido.pagoRecibido) StatusReadyGreen else MaterialTheme.colorScheme.surfaceContainer,
                    label = "pagoRecibidoColor"
                )

                Button(
                    onClick = {
                        abonoTexto = ""
                        focusManager.clearFocus()
                        onMarcarPagoNoRecibido(pedido)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = pagoPendienteColor,
                        contentColor = if (esPagoNoRecibido) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("payment_pending_btn_${pedido.numeroPedido}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Pago no recibido",
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val abonoActivoVisual = tieneAbonoActivo || abonoFocused
                Surface(
                    color = abonoBgColor,
                    contentColor = if (abonoActivoVisual) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (abonoActivoVisual) StatusWarningAmber else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(58.dp)
                        .clickable { abonoFocusRequester.requestFocus() }
                        .testTag("payment_abono_btn_${pedido.numeroPedido}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Abono",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (abonoActivoVisual) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (abonoActivoVisual) {
                                        Color.White.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    shape = MaterialTheme.shapes.extraSmall
                                )
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = moneda,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (abonoActivoVisual) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(3.dp))
                            BasicTextField(
                                value = abonoTexto,
                                onValueChange = { nuevo ->
                                    val filtrado = nuevo.filter { it.isDigit() || it == '.' || it == ',' }
                                    abonoTexto = filtrado
                                    val monto = parsearDecimal(filtrado) ?: 0.0
                                    onActualizarAbono(pedido, monto)
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.labelMedium.copy(
                                    color = if (abonoActivoVisual) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(
                                    if (abonoActivoVisual) Color.White else MaterialTheme.colorScheme.primary
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
                                ),
                                decorationBox = { innerTextField ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (abonoTexto.isEmpty()) {
                                            Text(
                                                text = "0.00",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (abonoActivoVisual) {
                                                    Color.White.copy(alpha = 0.7f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                }
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(abonoFocusRequester)
                                    .onFocusChanged { abonoFocused = it.isFocused }
                                    .testTag("payment_abono_input_${pedido.numeroPedido}")
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        onCambiarEstado(pedido, pedido.pedidoListo, true)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = pagoRecibidoColor,
                        contentColor = if (pedido.pagoRecibido) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("payment_received_btn_${pedido.numeroPedido}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Paid, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Pago recibido",
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Botón compacto inferior para enviar recibo por WhatsApp acorde a la paleta del taller
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .clickable { onEnviarWhatsApp(pedido) }
                        .testTag("whatsapp_receipt_btn_${pedido.numeroPedido}")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 7.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_whatsapp),
                                    contentDescription = "Enviar recibo por WhatsApp",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            }
        }
    }

    if (mostrarDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = pedido.fechaEntregaMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val utc = datePickerState.selectedDateMillis
                        if (utc != null) {
                            onActualizarFechaEntrega(pedido, normalizarFechaDatePickerUtcALocal(utc))
                        }
                        mostrarDatePicker = false
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                Row {
                    if (pedido.fechaEntregaMillis != null) {
                        TextButton(
                            onClick = {
                                onActualizarFechaEntrega(pedido, null)
                                mostrarDatePicker = false
                            }
                        ) {
                            Text("Quitar", color = StatusPendingRed)
                        }
                    }
                    TextButton(onClick = { mostrarDatePicker = false }) {
                        Text("Cancelar")
                    }
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private val DIACRITICS_PRODUCTO_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()

private fun normalizarNombreProductoBusqueda(raw: String): String {
    if (raw.isBlank()) return ""
    val nfd = Normalizer.normalize(raw, Normalizer.Form.NFD)
    return DIACRITICS_PRODUCTO_REGEX.replace(nfd, "")
        .lowercase(Locale.ROOT)
        .replace("\\s+".toRegex(), " ")
        .trim()
}

private fun resolverProductoParaItem(
    item: PedidoItemEntity,
    productosPorId: Map<Int, ProductoEntity>,
    productos: List<ProductoEntity>
): ProductoEntity? {
    if (item.productoId > 0) {
        productosPorId[item.productoId]?.let { return it }
    }
    if (productos.isEmpty()) return null
    val baseItem = normalizarNombreProductoBusqueda(item.nombreProducto.substringBefore(" ("))
    if (baseItem.isEmpty()) return null
    val textoCompleto = normalizarNombreProductoBusqueda("${item.nombreProducto} ${item.variante}")

    val exactMatches = productos.filter {
        normalizarNombreProductoBusqueda(it.nombre) == baseItem
    }
    if (exactMatches.isNotEmpty()) {
        return exactMatches
            .sortedByDescending { prod ->
                var score = 0
                if (prod.imagenPath.isNotBlank()) score += 10
                val genNorm = normalizarNombreProductoBusqueda(prod.genero)
                if (genNorm.isNotEmpty() && textoCompleto.contains(genNorm)) score += 5
                score
            }
            .firstOrNull()
    }

    return productos
        .filter { prod ->
            val nombreNorm = normalizarNombreProductoBusqueda(prod.nombre)
            nombreNorm.isNotEmpty() && (baseItem.startsWith(nombreNorm) || nombreNorm.startsWith(baseItem))
        }
        .sortedByDescending { prod ->
            var score = normalizarNombreProductoBusqueda(prod.nombre).length
            if (prod.imagenPath.isNotBlank()) score += 100
            score
        }
        .firstOrNull()
}

