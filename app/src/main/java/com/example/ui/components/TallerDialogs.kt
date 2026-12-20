package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import com.example.R
import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.util.EtapaProduccion
import com.example.util.MaterialMiniatura
import com.example.util.ProductoMiniatura
import com.example.util.etiquetaFechaEntrega
import com.example.util.etiquetaMetodoEntrega
import com.example.util.formatearFecha
import com.example.util.formatearNumero
import com.example.util.parsearDecimal
import com.example.util.stockMinimoSugerido

@Composable
fun DialogoDetallePedido(
    pedido: PedidoEntity,
    items: List<PedidoItemEntity>,
    moneda: String,
    onCerrar: () -> Unit,
    onEnviarWhatsApp: (() -> Unit)? = null,
    onConfirmarPago: (() -> Unit)? = null
) {
    var mostrarComprobanteCompleto by remember(pedido.id) { mutableStateOf(false) }
    val comprobanteBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = pedido.comprobantePath) {
        value = if (pedido.comprobantePath.isNotBlank()) {
            com.example.util.cargarComprobanteBitmap(pedido.comprobantePath)
        } else null
    }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = "Pedido #${pedido.numeroPedido}",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = pedido.clienteNombre,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = pedido.clienteTelefono,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Fecha: ${formatearFecha(pedido.fechaConcretadoMillis ?: pedido.fechaCreacionMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val etapaActual = EtapaProduccion.fromKey(pedido.etapaProduccion, pedido.pedidoListo)
                Text(
                    text = "Etapa: ${etapaActual.label}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (etapaActual.esListo) StatusReadyGreen else MaterialTheme.colorScheme.primary
                )
                if (pedido.fechaEntregaMillis != null) {
                    Text(
                        text = etiquetaFechaEntrega(pedido.fechaEntregaMillis),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Text(
                    text = "Entrega: ${etiquetaMetodoEntrega(pedido.metodoEntrega)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (pedido.direccionEntrega.isNotBlank()) {
                    Text(
                        text = "Dirección: ${pedido.direccionEntrega}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "Productos incluidos",
                    style = MaterialTheme.typography.titleSmall
                )

                for (item in items) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.cantidad}x ${item.nombreProducto}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                if (item.variante.isNotBlank()) {
                                    Text(
                                        text = item.variante,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "$moneda${formatearNumero(item.precioUnitario * item.cantidad)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                if (pedido.notas.isNotBlank()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Notas",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.StickyNote2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = pedido.notas,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                val bmpComprobante = comprobanteBitmap
                if (bmpComprobante != null) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Comprobante de pago",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Surface(
                        color = Color.White,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable { mostrarComprobanteCompleto = true }
                            .testTag("detail_receipt_image_preview")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = bmpComprobante,
                                contentDescription = "Comprobante de pago adjunto",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = MaterialTheme.shapes.extraSmall,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomIn,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Ampliar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                if (!pedido.pagoRecibido && onConfirmarPago != null) {
                    Button(
                        onClick = onConfirmarPago,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusReadyGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(top = 4.dp)
                            .testTag("detail_confirm_payment_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Confirmar pago recibido")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total pedido", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "$moneda${formatearNumero(pedido.totalVenta)}",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                if (!pedido.pagoRecibido && pedido.montoAbonado > 0.0) {
                    val restante = (pedido.totalVenta - pedido.montoAbonado).coerceAtLeast(0.0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Abonado",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusWarningAmber
                        )
                        Text(
                            text = "$moneda${formatearNumero(pedido.montoAbonado)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusWarningAmber
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Saldo pendiente",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$moneda${formatearNumero(restante)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Costo materiales",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$moneda${formatearNumero(pedido.totalCostoMateriales)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ganancia neta",
                        style = MaterialTheme.typography.titleSmall,
                        color = StatusReadyGreen
                    )
                    Text(
                        text = "$moneda${formatearNumero(pedido.gananciaNeta)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = StatusReadyGreen
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onCerrar,
                modifier = Modifier.testTag("close_detail_dialog_button")
            ) {
                Text("Cerrar")
            }
        },
        dismissButton = if (onEnviarWhatsApp != null) {
            {
                OutlinedButton(
                    onClick = {
                        onCerrar()
                        onEnviarWhatsApp()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("detail_whatsapp_button")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_whatsapp),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp")
                }
            }
        } else {
            null
        }
    )

    val bmpFull = comprobanteBitmap
    if (mostrarComprobanteCompleto && bmpFull != null) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        val transformState = rememberTransformableState { zoomChange, panChange, _ ->
            scale = (scale * zoomChange).coerceIn(1f, 4f)
            offset = if (scale > 1f) offset + panChange else Offset.Zero
        }
        Dialog(
            onDismissRequest = { mostrarComprobanteCompleto = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
            ) {
                Image(
                    bitmap = bmpFull,
                    contentDescription = "Comprobante de pago ampliado",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                        .transformable(state = transformState)
                )
                IconButton(
                    onClick = { mostrarComprobanteCompleto = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 36.dp, end = 12.dp)
                        .testTag("close_fullscreen_receipt_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar comprobante",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DialogoNotasPedido(
    pedido: PedidoEntity,
    onCerrar: () -> Unit,
    onGuardar: (String) -> Unit
) {
    var notasTexto by remember(pedido.id) { mutableStateOf(pedido.notas) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = if (pedido.concretado) {
                    "Notas de Venta #${pedido.numeroPedido}"
                } else {
                    "Notas del Pedido #${pedido.numeroPedido}"
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${pedido.clienteNombre} • ${pedido.clienteTelefono}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = notasTexto,
                    onValueChange = { notasTexto = it },
                    label = { Text("Notas del pedido") },
                    placeholder = { Text("Ej. Entrega urgente, color especial, medidas...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_notes_input")
                )
                if (pedido.notas.isNotBlank()) {
                    TextButton(
                        onClick = { onGuardar("") },
                        colors = ButtonDefaults.textButtonColors(contentColor = StatusPendingRed),
                        modifier = Modifier.testTag("clear_order_notes_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Borrar nota")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGuardar(notasTexto) },
                modifier = Modifier.testTag("save_order_notes_button")
            ) {
                Text("Guardar nota")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun DialogoEditarPedido(
    pedido: PedidoEntity,
    productos: List<ProductoEntity>,
    itemsActuales: List<PedidoItemEntity>,
    onCerrar: () -> Unit,
    onGuardar: (String, String, List<com.example.data.local.EditedOrderLineInput>) -> Unit,
    onEliminar: () -> Unit,
    onDevolverAPendientes: (() -> Unit)? = null
) {
    var cliente by remember(pedido.id) { mutableStateOf(pedido.clienteNombre) }
    var telefono by remember(pedido.id) { mutableStateOf(pedido.clienteTelefono) }
    val productosPorId = remember(productos) { productos.associateBy { it.id } }
    val lineasExistentes = remember(pedido.id, productos) {
        itemsActuales.mapNotNull { item ->
            val prod = productosPorId[item.productoId] ?: return@mapNotNull null
            Triple(item, prod, item.id)
        }
    }
    val itemsPreservados = remember(pedido.id) {
        itemsActuales.filter { it.productoId <= 0 }
    }
    val cantidadesLineas = remember(pedido.id) {
        mutableStateMapOf<Int, Int>().apply {
            for (item in itemsActuales) {
                if (item.productoId > 0 && productosPorId.containsKey(item.productoId)) {
                    put(item.id, item.cantidad)
                }
            }
        }
    }
    val cantidadesNuevosProductos = remember(pedido.id) {
        mutableStateMapOf<Int, Int>()
    }
    var errorMsg by remember(pedido.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = if (pedido.concretado) {
                    "Editar Venta #${pedido.numeroPedido}"
                } else {
                    "Editar Pedido #${pedido.numeroPedido}"
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = cliente,
                    onValueChange = { cliente = it },
                    label = { Text("Nombre del cliente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = telefono,
                    onValueChange = { telefono = it },
                    label = { Text("Teléfono") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                if (lineasExistentes.isNotEmpty()) {
                    Text(
                        text = "Productos actuales",
                        style = MaterialTheme.typography.titleSmall
                    )
                    for ((item, prod, keyId) in lineasExistentes) {
                        val c = cantidadesLineas[keyId] ?: 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = item.nombreProducto.ifBlank { "${prod.nombre} (${prod.genero})" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                if (item.variante.isNotBlank()) {
                                    Text(
                                        text = item.variante,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalIconButton(
                                    onClick = { if (c > 0) cantidadesLineas[keyId] = c - 1 },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Restar ${item.nombreProducto}")
                                }
                                Text(
                                    text = "$c",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                FilledTonalIconButton(
                                    onClick = { cantidadesLineas[keyId] = c + 1 },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Sumar ${item.nombreProducto}")
                                }
                            }
                        }
                    }
                }
                if (itemsPreservados.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Se mantienen sin cambios",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    for (ext in itemsPreservados) {
                        Text(
                            text = "• ${ext.cantidad}× ${ext.nombreProducto}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider()
                Text(
                    text = "Agregar otros productos",
                    style = MaterialTheme.typography.titleSmall
                )
                for (prod in productos) {
                    val c = cantidadesNuevosProductos[prod.id] ?: 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${prod.nombre} (${prod.genero})",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = { if (c > 0) cantidadesNuevosProductos[prod.id] = c - 1 },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Restar ${prod.nombre}")
                            }
                            Text(
                                text = "$c",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            FilledTonalIconButton(
                                onClick = { cantidadesNuevosProductos[prod.id] = c + 1 },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Sumar ${prod.nombre}")
                            }
                        }
                    }
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = StatusPendingRed,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                if (pedido.concretado && onDevolverAPendientes != null) {
                    TextButton(
                        onClick = onDevolverAPendientes,
                        modifier = Modifier.testTag("return_sale_to_pending_button")
                    ) {
                        Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Devolver a Pedidos pendientes")
                    }
                }
                TextButton(
                    onClick = onEliminar,
                    colors = ButtonDefaults.textButtonColors(contentColor = StatusPendingRed),
                    modifier = Modifier.testTag("delete_order_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pedido.concretado) "Borrar venta y devolver material" else "Eliminar este pedido")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lineasResultado = mutableListOf<com.example.data.local.EditedOrderLineInput>()
                    for ((item, prod, keyId) in lineasExistentes) {
                        val c = cantidadesLineas[keyId] ?: 0
                        if (c > 0) {
                            lineasResultado.add(
                                com.example.data.local.EditedOrderLineInput(
                                    producto = prod,
                                    cantidad = c,
                                    variante = item.variante,
                                    precioUnitarioOverride = item.precioUnitario,
                                    nombreProductoOverride = item.nombreProducto
                                )
                            )
                        }
                    }
                    for (prod in productos) {
                        val c = cantidadesNuevosProductos[prod.id] ?: 0
                        if (c > 0) {
                            lineasResultado.add(
                                com.example.data.local.EditedOrderLineInput(
                                    producto = prod,
                                    cantidad = c
                                )
                            )
                        }
                    }
                    if (lineasResultado.isEmpty()) {
                        errorMsg = "Deja al menos 1 producto."
                    } else {
                        onGuardar(cliente, telefono, lineasResultado)
                    }
                },
                modifier = Modifier.testTag("save_edit_order_button")
            ) {
                Text("Guardar cambios")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun DialogoEditarMaterial(
    material: MaterialEntity,
    onCerrar: () -> Unit,
    onGuardarCambios: (String, String, Double, Double, Uri?, Boolean, Double) -> Unit,
    onEliminar: () -> Unit
) {
    var nombre by remember(material.id) { mutableStateOf(material.nombre) }
    var unidadSeleccionada by remember(material.id) { mutableStateOf(material.unidad.ifBlank { "m" }) }
    var unidadCantidadTexto by remember(material.id) { mutableStateOf(formatearNumero(material.cantidadDisponible)) }
    var costoTexto by remember(material.id) { mutableStateOf(formatearNumero(material.costoUnitario)) }
    var stockMinimoTexto by remember(material.id) { mutableStateOf(formatearNumero(material.stockMinimo)) }
    var nuevaImagenUri by remember(material.id) { mutableStateOf<Uri?>(null) }
    var quitarImagen by remember(material.id) { mutableStateOf(false) }
    var errorMsg by remember(material.id) { mutableStateOf<String?>(null) }

    val imageSourcePicker = rememberImageSourcePicker { uri ->
        nuevaImagenUri = uri
        quitarImagen = false
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = "Editar material",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SelectorTipoUnidadMaterial(
                    unidadSeleccionada = unidadSeleccionada,
                    onSeleccionarUnidad = { unidadSeleccionada = it },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "edit_material_unit_type_button"
                )
                OutlinedTextField(
                    value = unidadCantidadTexto,
                    onValueChange = { unidadCantidadTexto = it },
                    label = { Text("Cantidad ($unidadSeleccionada)") },
                    suffix = { Text(unidadSeleccionada) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costoTexto,
                    onValueChange = { costoTexto = it },
                    label = { Text("Costo unitario") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stockMinimoTexto,
                    onValueChange = { stockMinimoTexto = it },
                    label = { Text("Stock mínimo de alerta ($unidadSeleccionada)") },
                    suffix = { Text(unidadSeleccionada) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_material_min_stock_input")
                )
                val tieneImagenVisible = !quitarImagen && (nuevaImagenUri != null || material.imagenPath.isNotBlank())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MaterialMiniatura(
                        imagenPath = if (quitarImagen) "" else material.imagenPath,
                        uriPreview = if (quitarImagen) null else nuevaImagenUri,
                        contentDescription = "Imagen de ${material.nombre}",
                        size = 48.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { imageSourcePicker.abrirSelector() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (tieneImagenVisible) "Cambiar imagen" else "Agregar imagen")
                        }
                        if (tieneImagenVisible) {
                            TextButton(
                                onClick = {
                                    nuevaImagenUri = null
                                    quitarImagen = true
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Quitar imagen")
                            }
                        }
                    }
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = StatusPendingRed,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onEliminar,
                    colors = ButtonDefaults.textButtonColors(contentColor = StatusPendingRed),
                    modifier = Modifier.testTag("delete_material_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar del inventario")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val costo = parsearDecimal(costoTexto)
                    val cant = parsearDecimal(unidadCantidadTexto)
                    val stockMin = parsearDecimal(stockMinimoTexto) ?: stockMinimoSugerido(unidadSeleccionada)
                    if (nombre.isBlank()) {
                        errorMsg = "El nombre no puede estar vacío."
                    } else if (cant == null || cant < 0.0) {
                        errorMsg = "Cantidad inválida ($unidadSeleccionada)."
                    } else if (costo == null || costo < 0.0) {
                        errorMsg = "Costo inválido."
                    } else if (stockMin < 0.0) {
                        errorMsg = "El stock mínimo no puede ser negativo."
                    } else {
                        onGuardarCambios(
                            nombre,
                            unidadSeleccionada,
                            costo,
                            cant,
                            nuevaImagenUri,
                            quitarImagen,
                            stockMin
                        )
                    }
                },
                modifier = Modifier.testTag("save_edit_material_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoEditarProductoReceta(
    producto: ProductoEntity,
    materiales: List<MaterialEntity>,
    recetaInicial: Map<Int, String>,
    onCerrar: () -> Unit,
    onGuardarCambios: (String, String, Double, Uri?, Boolean, List<Pair<Int, Double>>) -> Unit,
    onEliminar: () -> Unit
) {
    var nombre by remember(producto.id) { mutableStateOf(producto.nombre) }
    var genero by remember(producto.id) { mutableStateOf(producto.genero) }
    var precioTexto by remember(producto.id) { mutableStateOf(formatearNumero(producto.precioVenta)) }
    var nuevaImagenUri by remember(producto.id) { mutableStateOf<Uri?>(null) }
    var quitarImagen by remember(producto.id) { mutableStateOf(false) }
    val cantidadesEditadas = remember(producto.id, recetaInicial) {
        mutableStateMapOf<Int, String>().apply {
            for (mat in materiales) {
                put(mat.id, recetaInicial[mat.id] ?: "")
            }
        }
    }
    var errorMsg by remember(producto.id) { mutableStateOf<String?>(null) }

    val imageSourcePicker = rememberImageSourcePicker { uri ->
        nuevaImagenUri = uri
        quitarImagen = false
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = "Editar producto y receta",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre del producto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = genero == "Caballero",
                        onClick = { genero = "Caballero" },
                        label = { Text("Caballero") }
                    )
                    FilterChip(
                        selected = genero == "Dama",
                        onClick = { genero = "Dama" },
                        label = { Text("Dama") }
                    )
                    FilterChip(
                        selected = genero == "Niño",
                        onClick = { genero = "Niño" },
                        label = { Text("Niño") }
                    )
                    FilterChip(
                        selected = genero == "Niña",
                        onClick = { genero = "Niña" },
                        label = { Text("Niña") }
                    )
                    FilterChip(
                        selected = genero.equals("Varios", ignoreCase = true) ||
                            genero.equals("Unisex", ignoreCase = true),
                        onClick = { genero = "Varios" },
                        label = { Text("Varios públicos") }
                    )
                }
                OutlinedTextField(
                    value = precioTexto,
                    onValueChange = { precioTexto = it },
                    label = { Text("Precio de venta") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                val tieneImagenVisible = !quitarImagen && (nuevaImagenUri != null || producto.imagenPath.isNotBlank())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProductoMiniatura(
                        imagenPath = if (quitarImagen) "" else producto.imagenPath,
                        uriPreview = if (quitarImagen) null else nuevaImagenUri,
                        contentDescription = "Imagen de ${producto.nombre}",
                        size = 48.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { imageSourcePicker.abrirSelector() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (tieneImagenVisible) "Cambiar imagen" else "Agregar imagen")
                        }
                        if (tieneImagenVisible) {
                            TextButton(
                                onClick = {
                                    nuevaImagenUri = null
                                    quitarImagen = true
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Quitar imagen")
                            }
                        }
                    }
                }
                Text(
                    text = "Consumo por unidad (pon 0 o vacío para quitar):",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                for (mat in materiales) {
                    OutlinedTextField(
                        value = cantidadesEditadas[mat.id] ?: "",
                        onValueChange = { cantidadesEditadas[mat.id] = it },
                        label = { Text("${mat.nombre} (${mat.unidad})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = StatusPendingRed,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onEliminar,
                    colors = ButtonDefaults.textButtonColors(contentColor = StatusPendingRed),
                    modifier = Modifier.testTag("delete_recipe_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar esta receta")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val precio = parsearDecimal(precioTexto)
                    if (nombre.isBlank()) {
                        errorMsg = "El nombre no puede estar vacío."
                    } else if (precio == null || precio <= 0.0) {
                        errorMsg = "Escribe un precio válido mayor a 0."
                    } else {
                        val items = mutableListOf<Pair<Int, Double>>()
                        for (mat in materiales) {
                            val cant = parsearDecimal(cantidadesEditadas[mat.id] ?: "")
                            if (cant != null && cant > 0.0) {
                                items.add(mat.id to cant)
                            }
                        }
                        if (items.isEmpty()) {
                            errorMsg = "Deja al menos un material mayor a 0."
                        } else {
                            onGuardarCambios(nombre, genero, precio, nuevaImagenUri, quitarImagen, items)
                        }
                    }
                },
                modifier = Modifier.testTag("save_edit_recipe_button")
            ) {
                Text("Guardar receta")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}
