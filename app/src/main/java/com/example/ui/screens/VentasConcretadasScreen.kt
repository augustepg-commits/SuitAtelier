package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.GastoEntity
import com.example.data.local.PedidoEntity
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusReadyGreen
import com.example.util.exportarVentasYGastosCsv
import com.example.util.formatearFecha
import com.example.util.formatearNumero

@Composable
fun VentasConcretadasScreen(
    ventasConcretadas: List<PedidoEntity>,
    moneda: String,
    nombreTaller: String = "Giulia Modistería",
    gastos: List<GastoEntity> = emptyList(),
    onVerDetalle: (PedidoEntity) -> Unit,
    onEditarVenta: (PedidoEntity) -> Unit,
    onEliminarVenta: (PedidoEntity) -> Unit,
    onVolverAPedidos: () -> Unit,
    onFeedback: (String) -> Unit = {}
) {
    BackHandler(onBack = onVolverAPedidos)

    val context = LocalContext.current
    var ventaPorBorrar by remember { mutableStateOf<PedidoEntity?>(null) }
    var busqueda by remember { mutableStateOf("") }

    val ventasFiltradas = remember(ventasConcretadas, busqueda) {
        val query = busqueda.trim().lowercase().removePrefix("#")
        if (query.isEmpty()) {
            ventasConcretadas
        } else {
            ventasConcretadas.filter { v ->
                v.clienteNombre.lowercase().contains(query) ||
                    v.numeroPedido.toString().contains(query) ||
                    v.notas.lowercase().contains(query) ||
                    v.clienteTelefono.lowercase().contains(query)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ventas_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ventas concretadas",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.extraLarge
                        ) {
                            Text(
                                text = "${ventasConcretadas.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = busqueda,
                        onValueChange = { busqueda = it },
                        placeholder = { Text("Buscar por cliente, #pedido o nota") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (busqueda.isNotEmpty()) {
                                IconButton(onClick = { busqueda = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sales_search_input")
                    )
                }

                if (ventasConcretadas.isNotEmpty() || gastos.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = {
                            exportarVentasYGastosCsv(
                                context = context,
                                nombreTaller = nombreTaller,
                                ventas = ventasConcretadas,
                                gastos = gastos,
                                moneda = moneda
                            ).onSuccess {
                                onFeedback("Reporte CSV listo para compartir.")
                            }.onFailure { err ->
                                onFeedback("No se pudo exportar CSV: ${err.message ?: "error"}")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sales_export_csv_button")
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Exportar CSV (ventas y gastos)")
                    }
                }
            }
        }

        if (ventasConcretadas.isEmpty()) {
            item(key = "ventas_empty") {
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
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Aún sin ventas concretadas",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Cuando marques un pedido como 'Listo' y 'Pago recibido', aparecerá aquí automáticamente.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (ventasFiltradas.isEmpty()) {
            item(key = "ventas_no_results") {
                OutlinedCard(
                    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Sin resultados",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "No encontramos ventas que coincidan con \"$busqueda\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(ventasFiltradas, key = { it.id }) { venta ->
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("completed_sale_card_${venta.numeroPedido}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onVerDetalle(venta) }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pedido #${venta.numeroPedido} • $moneda${formatearNumero(venta.totalVenta)}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Surface(
                                color = StatusReadyGreen.copy(alpha = 0.14f),
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = "+$moneda${formatearNumero(venta.gananciaNeta)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusReadyGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "${venta.clienteNombre} (${venta.clienteTelefono})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (venta.notas.isNotBlank()) {
                            Text(
                                text = "Nota: ${venta.notas}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            text = "Concretado: ${formatearFecha(venta.fechaConcretadoMillis ?: venta.fechaCreacionMillis)} • Toca para ver ítems",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onEditarVenta(venta) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("edit_completed_sale_${venta.numeroPedido}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Editar")
                            }
                            OutlinedButton(
                                onClick = { ventaPorBorrar = venta },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusPendingRed),
                                border = BorderStroke(1.dp, StatusPendingRed.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("delete_completed_sale_${venta.numeroPedido}")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Borrar")
                            }
                        }
                    }
                }
            }
        }
    }

    val ventaAEliminar = ventaPorBorrar
    if (ventaAEliminar != null) {
        AlertDialog(
            onDismissRequest = { ventaPorBorrar = null },
            title = {
                Text(
                    text = "¿Borrar Venta #${ventaAEliminar.numeroPedido}?",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = "Se eliminará esta venta de los registros y se devolverán al inventario los materiales que descontó."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarVenta(ventaAEliminar)
                        ventaPorBorrar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusPendingRed),
                    modifier = Modifier.testTag("confirm_delete_completed_sale_button")
                ) {
                    Text("Sí, borrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { ventaPorBorrar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

