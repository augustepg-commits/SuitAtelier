package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusReadyGreen
import com.example.util.formatearFecha
import com.example.util.formatearNumero
import com.example.util.obtenerNombreMes

@Composable
fun EstadisticasScreen(
    ventasConcretadas: List<PedidoEntity>,
    todosLosItems: List<PedidoItemEntity>,
    moneda: String,
    onVerDetalle: (PedidoEntity) -> Unit,
    onEditarVenta: (PedidoEntity) -> Unit,
    onEliminarVenta: (PedidoEntity) -> Unit,
    onVolverAPedidos: () -> Unit
) {
    BackHandler(onBack = onVolverAPedidos)

    var ventaPorBorrar by remember { mutableStateOf<PedidoEntity?>(null) }

    val ingresosTotales = ventasConcretadas.sumOf { it.totalVenta }
    val costosTotales = ventasConcretadas.sumOf { it.totalCostoMateriales }
    val gananciaNetaTotal = ventasConcretadas.sumOf { it.gananciaNeta }

    ElevatedCard(
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondary,
                            MaterialTheme.colorScheme.primary
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoGraph,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Ganancia neta concretada",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }

                Text(
                    text = "$moneda${formatearNumero(gananciaNetaTotal)}",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onPrimary
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Ventas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "$moneda${formatearNumero(ingresosTotales)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "Materiales",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "$moneda${formatearNumero(costosTotales)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Concretados",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "${ventasConcretadas.size}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    // Ranking de productos más vendidos
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Productos más vendidos",
            style = MaterialTheme.typography.headlineSmall
        )
    }

    val idsVentasConcretadas = ventasConcretadas.map { it.id }.toSet()
    val itemsVendidos = todosLosItems.filter { it.pedidoId in idsVentasConcretadas }

    val rankingProductos = itemsVendidos
        .groupBy { it.nombreProducto }
        .mapValues { entry -> entry.value.sumOf { it.cantidad } }
        .toList()
        .sortedByDescending { it.second }

    val maxUnidades = rankingProductos.firstOrNull()?.second?.coerceAtLeast(1) ?: 1

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (rankingProductos.isEmpty()) {
                Text(
                    text = "Aún no hay productos vendidos concretados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                rankingProductos.take(5).forEachIndexed { index, (nombreProd, totalUnidades) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = if (index == 0) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = nombreProd,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                            Text(
                                text = "$totalUnidades ud.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { totalUnidades.toFloat() / maxUnidades.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(MaterialTheme.shapes.extraSmall),
                            color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    }
                }
            }
        }
    }

    // Ranking de épocas con más ventas
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Épocas con más ventas",
            style = MaterialTheme.typography.headlineSmall
        )
    }

    val rankingEpocas = ventasConcretadas
        .groupBy { obtenerNombreMes(it.fechaConcretadoMillis ?: it.fechaCreacionMillis) }
        .mapValues { entry ->
            val cantidadPedidos = entry.value.size
            val montoMes = entry.value.sumOf { it.totalVenta }
            cantidadPedidos to montoMes
        }
        .toList()
        .sortedByDescending { it.second.second }

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (rankingEpocas.isEmpty()) {
                Text(
                    text = "Aún no hay historial por meses.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                for ((mes, datos) in rankingEpocas) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = mes, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${datos.first} pedido(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "$moneda${formatearNumero(datos.second)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (mes != rankingEpocas.last().first) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    // Historial de ventas concretadas
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Ventas concretadas",
            style = MaterialTheme.typography.headlineSmall
        )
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

    if (ventasConcretadas.isEmpty()) {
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
                    text = "Cuando marques un pedido como 'Pedido Listo' y 'Pago recibido', aparecerá aquí automáticamente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        for (venta in ventasConcretadas) {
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
                    text = "Se eliminará esta venta de las estadísticas y se devolverán al inventario los materiales que descontó."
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
