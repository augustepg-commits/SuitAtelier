package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningAmberContainer
import com.example.util.ProductoMiniatura
import com.example.util.formatearFecha
import com.example.util.formatearNumero
import com.example.util.parsearDecimal

@Composable
fun PedidosScreen(
    productos: List<ProductoEntity>,
    pedidosPendientes: List<PedidoEntity>,
    todosLosItems: List<PedidoItemEntity>,
    moneda: String,
    onCrearPedido: (String, String, List<Pair<ProductoEntity, Int>>) -> Unit,
    onCambiarEstado: (PedidoEntity, Boolean, Boolean) -> Unit,
    onMarcarPagoNoRecibido: (PedidoEntity) -> Unit,
    onActualizarAbono: (PedidoEntity, Double) -> Unit,
    onVerDetalle: (PedidoEntity) -> Unit,
    onEditarPedido: (PedidoEntity) -> Unit,
    onAbrirNotas: (PedidoEntity) -> Unit
) {
    var clienteNombre by remember { mutableStateOf("") }
    var clienteTelefono by remember { mutableStateOf("") }
    val cantidadesCarrito = remember(productos.size) { mutableStateMapOf<Int, Int>() }
    var avisoPedido by remember { mutableStateOf<String?>(null) }

    val totalEstimado = productos.sumOf { prod ->
        (cantidadesCarrito[prod.id] ?: 0) * prod.precioVenta
    }
    val totalPiezas = cantidadesCarrito.values.sum()

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Registrar nuevo pedido",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            OutlinedTextField(
                value = clienteNombre,
                onValueChange = { clienteNombre = it },
                label = { Text("Nombre del cliente") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_client_name_input")
            )

            OutlinedTextField(
                value = clienteTelefono,
                onValueChange = { clienteTelefono = it },
                label = { Text("Número de teléfono") },
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_client_phone_input")
            )

            Text(
                text = "Añadir productos al pedido",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            for (prod in productos) {
                val cantActual = cantidadesCarrito[prod.id] ?: 0
                Surface(
                    color = if (cantActual > 0) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (cantActual > 0) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProductoMiniatura(
                            imagenPath = prod.imagenPath,
                            contentDescription = prod.nombre,
                            size = 46.dp
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${prod.nombre} (${prod.genero})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$moneda${formatearNumero(prod.precioVenta)} c/u",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactQuantityButton(
                                icon = Icons.Rounded.Remove,
                                contentDescription = "Quitar ${prod.nombre}",
                                onClick = {
                                    if (cantActual > 0) cantidadesCarrito[prod.id] = cantActual - 1
                                },
                                modifier = Modifier.testTag("decrement_product_${prod.id}")
                            )
                            Text(
                                text = "$cantActual",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(min = 20.dp)
                            )
                            CompactQuantityButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = "Agregar ${prod.nombre}",
                                onClick = { cantidadesCarrito[prod.id] = cantActual + 1 },
                                modifier = Modifier.testTag("increment_product_${prod.id}")
                            )
                        }
                    }
                }
            }

            if (avisoPedido != null) {
                Text(
                    text = avisoPedido ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusPendingRed
                )
            }

            Button(
                onClick = {
                    val seleccion = productos.mapNotNull { p ->
                        val c = cantidadesCarrito[p.id] ?: 0
                        if (c > 0) p to c else null
                    }
                    if (seleccion.isEmpty()) {
                        avisoPedido = "Añade al menos 1 producto con el botón '+'."
                    } else {
                        avisoPedido = null
                        onCrearPedido(clienteNombre, clienteTelefono, seleccion)
                        clienteNombre = ""
                        clienteTelefono = ""
                        cantidadesCarrito.clear()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_order_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (totalPiezas > 0) {
                        "Guardar Pedido ($totalPiezas) • $moneda${formatearNumero(totalEstimado)}"
                    } else {
                        "Guardar Pedido"
                    }
                )
            }
        }
    }

    Spacer(Modifier.height(4.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Pedidos pendientes",
            style = MaterialTheme.typography.headlineSmall
        )
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Text(
                text = "${pedidosPendientes.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }

    if (pedidosPendientes.isEmpty()) {
        OutlinedCard(
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PendingActions,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Sin pedidos pendientes",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "No hay pedidos pendientes por preparar ni cobrar. Registra uno arriba cuando llegue un cliente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        for (pedido in pedidosPendientes) {
            val resumenCantidad = todosLosItems
                .filter { it.pedidoId == pedido.id }
                .sumOf { it.cantidad }

            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pending_order_card_${pedido.numeroPedido}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onVerDetalle(pedido) }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.extraSmall
                                ) {
                                    Text(
                                        text = "#${pedido.numeroPedido}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "$moneda${formatearNumero(pedido.totalVenta)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = "${pedido.clienteNombre} • ${pedido.clienteTelefono}",
                                style = MaterialTheme.typography.titleSmall
                            )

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
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (tieneNota) {
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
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

                            Text(
                                text = "${formatearFecha(pedido.fechaCreacionMillis)} • $resumenCantidad ítem(s) (toca para detalle)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = { onEditarPedido(pedido) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("edit_order_button_${pedido.numeroPedido}")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Editar")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Fila 1: Pedido (En preparación [Rojo] / Listo [Verde])
                    Text(
                        text = "Estado del pedido",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val prepColor by animateColorAsState(
                            targetValue = if (!pedido.pedidoListo) StatusPendingRed else MaterialTheme.colorScheme.surfaceContainer,
                            label = "prepColor"
                        )
                        val listoColor by animateColorAsState(
                            targetValue = if (pedido.pedidoListo) StatusReadyGreen else MaterialTheme.colorScheme.surfaceContainer,
                            label = "listoColor"
                        )

                        Button(
                            onClick = { onCambiarEstado(pedido, false, pedido.pagoRecibido) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = prepColor,
                                contentColor = if (!pedido.pedidoListo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("order_preparing_btn_${pedido.numeroPedido}")
                        ) {
                            Icon(Icons.Rounded.HourglassTop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "En preparación",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = { onCambiarEstado(pedido, true, pedido.pagoRecibido) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = listoColor,
                                contentColor = if (pedido.pedidoListo) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("order_ready_btn_${pedido.numeroPedido}")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Pedido Listo",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Fila 2: Pago (Pago no recibido [Rojo] / Abono [Ámbar con input] / Pago recibido [Verde])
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

                        // Botón central: Abono con campo de texto integrado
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
                }
            }
        }
    }
}

@Composable
private fun CompactQuantityButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 36.dp, height = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
