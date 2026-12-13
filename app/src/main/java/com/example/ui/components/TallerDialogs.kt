package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.util.formatearFecha
import com.example.util.formatearNumero
import com.example.util.parsearDecimal

@Composable
fun DialogoDetallePedido(
    pedido: PedidoEntity,
    items: List<PedidoItemEntity>,
    moneda: String,
    onCerrar: () -> Unit
) {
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
                            Text(
                                text = "${item.cantidad}x ${item.nombreProducto}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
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
        }
    )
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
    onGuardar: (String, String, List<Pair<ProductoEntity, Int>>) -> Unit,
    onEliminar: () -> Unit,
    onDevolverAPendientes: (() -> Unit)? = null
) {
    var cliente by remember(pedido.id) { mutableStateOf(pedido.clienteNombre) }
    var telefono by remember(pedido.id) { mutableStateOf(pedido.clienteTelefono) }
    val cantidades = remember(pedido.id) {
        mutableStateMapOf<Int, Int>().apply {
            for (item in itemsActuales) {
                put(item.productoId, item.cantidad)
            }
        }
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
                Text(
                    text = "Productos del pedido",
                    style = MaterialTheme.typography.titleSmall
                )
                for (prod in productos) {
                    val c = cantidades[prod.id] ?: 0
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = { if (c > 0) cantidades[prod.id] = c - 1 },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Restar ${prod.nombre}")
                            }
                            Text(
                                text = "$c",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            FilledTonalIconButton(
                                onClick = { cantidades[prod.id] = c + 1 },
                                modifier = Modifier.size(40.dp)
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
                    val nuevos = productos.mapNotNull { p ->
                        val c = cantidades[p.id] ?: 0
                        if (c > 0) p to c else null
                    }
                    if (nuevos.isEmpty()) {
                        errorMsg = "Deja al menos 1 producto."
                    } else {
                        onGuardar(cliente, telefono, nuevos)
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
    onGuardarCambios: (String, String, Double, Double) -> Unit,
    onEliminar: () -> Unit
) {
    var nombre by remember(material.id) { mutableStateOf(material.nombre) }
    var unidad by remember(material.id) { mutableStateOf(material.unidad) }
    var costoTexto by remember(material.id) { mutableStateOf(formatearNumero(material.costoUnitario)) }
    var cantidadTexto by remember(material.id) { mutableStateOf(formatearNumero(material.cantidadDisponible)) }
    var errorMsg by remember(material.id) { mutableStateOf<String?>(null) }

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
                OutlinedTextField(
                    value = unidad,
                    onValueChange = { unidad = it },
                    label = { Text("Unidad (m, ud...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costoTexto,
                    onValueChange = { costoTexto = it },
                    label = { Text("Costo por unidad") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cantidadTexto,
                    onValueChange = { cantidadTexto = it },
                    label = { Text("Cantidad disponible") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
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
                    val cant = parsearDecimal(cantidadTexto)
                    if (nombre.isBlank()) {
                        errorMsg = "El nombre no puede estar vacío."
                    } else if (costo == null || costo < 0.0) {
                        errorMsg = "Costo inválido."
                    } else if (cant == null || cant < 0.0) {
                        errorMsg = "Cantidad inválida."
                    } else {
                        onGuardarCambios(nombre, unidad, costo, cant)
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

@Composable
fun DialogoEditarProductoReceta(
    producto: ProductoEntity,
    materiales: List<MaterialEntity>,
    recetaInicial: Map<Int, String>,
    onCerrar: () -> Unit,
    onGuardarCambios: (String, String, Double, List<Pair<Int, Double>>) -> Unit,
    onEliminar: () -> Unit
) {
    var nombre by remember(producto.id) { mutableStateOf(producto.nombre) }
    var genero by remember(producto.id) { mutableStateOf(producto.genero) }
    var precioTexto by remember(producto.id) { mutableStateOf(formatearNumero(producto.precioVenta)) }
    val cantidadesEditadas = remember(producto.id, recetaInicial) {
        mutableStateMapOf<Int, String>().apply {
            for (mat in materiales) {
                put(mat.id, recetaInicial[mat.id] ?: "")
            }
        }
    }
    var errorMsg by remember(producto.id) { mutableStateOf<String?>(null) }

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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                }
                OutlinedTextField(
                    value = precioTexto,
                    onValueChange = { precioTexto = it },
                    label = { Text("Precio de venta") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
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
                            onGuardarCambios(nombre, genero, precio, items)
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
