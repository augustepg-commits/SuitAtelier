package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GastoEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.ui.components.RuletaCostosChart
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusReadyGreen
import com.example.util.CategoriasGasto
import com.example.util.TipoReporteEstadistica
import com.example.util.construirResumenReporte
import com.example.util.exportarVentasYGastosCsv
import com.example.util.formatearFecha
import com.example.util.formatearNumero
import com.example.util.obtenerNombreMes
import com.example.util.parsearDecimal

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EstadisticasScreen(
    ventasConcretadas: List<PedidoEntity>,
    todosLosItems: List<PedidoItemEntity>,
    moneda: String,
    nombreTaller: String = "Giulia Modistería",
    gastos: List<GastoEntity> = emptyList(),
    onAgregarGasto: (String, String, Double) -> Unit = { _, _, _ -> },
    onEliminarGasto: (GastoEntity) -> Unit = {},
    onVolverAPedidos: () -> Unit,
    onFeedback: (String) -> Unit = {}
) {
    BackHandler(onBack = onVolverAPedidos)

    val context = LocalContext.current
    var tipoReporte by rememberSaveable { mutableStateOf(TipoReporteEstadistica.SEMANAL) }
    var offsetPeriodo by rememberSaveable { mutableIntStateOf(0) }
    var menuDesplegableAbierto by remember { mutableStateOf(false) }
    var productoSeleccionado by rememberSaveable { mutableStateOf<String?>(null) }
    var mostrarPedidosDelPeriodo by rememberSaveable { mutableStateOf(false) }

    var conceptoGasto by remember { mutableStateOf("") }
    var categoriaGasto by remember { mutableStateOf(CategoriasGasto.TODAS.first()) }
    var montoGastoTexto by remember { mutableStateOf("") }
    var avisoGasto by remember { mutableStateOf<String?>(null) }

    val resumenActual = remember(tipoReporte, offsetPeriodo, ventasConcretadas, todosLosItems) {
        construirResumenReporte(
            tipo = tipoReporte,
            offset = offsetPeriodo,
            ventasConcretadas = ventasConcretadas,
            todosLosItems = todosLosItems
        )
    }

    val gastosEnPeriodo = remember(gastos, resumenActual.rango) {
        gastos.filter {
            it.fechaMillis >= resumenActual.rango.inicioMillis &&
                it.fechaMillis < resumenActual.rango.finExclusivoMillis
        }.sumOf { it.monto }
    }
    val gananciaRealPeriodo = resumenActual.gananciaNeta - gastosEnPeriodo

    val vistasPreviasMenu = remember(ventasConcretadas, todosLosItems) {
        TipoReporteEstadistica.entries.associateWith { tipo ->
            construirResumenReporte(
                tipo = tipo,
                offset = 0,
                ventasConcretadas = ventasConcretadas,
                todosLosItems = todosLosItems
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

    // SECCIÓN 1: REPORTES SEMANAL, MENSUAL Y ANUAL CON MENÚ DESPLEGABLE Y RULETA DE COSTOS
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = Icons.Rounded.DonutLarge,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Reportes por período",
                style = MaterialTheme.typography.headlineSmall
            )
        }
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
                .heightIn(min = 48.dp)
                .testTag("stats_export_csv_button")
        ) {
            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("CSV")
        }
    }

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = menuDesplegableAbierto,
                onExpandedChange = { menuDesplegableAbierto = !menuDesplegableAbierto },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = tipoReporte.titulo,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text("Seleccionar reporte") },
                    leadingIcon = {
                        Icon(
                            imageVector = iconoDeReporte(tipoReporte),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuDesplegableAbierto)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("report_period_dropdown")
                )

                ExposedDropdownMenu(
                    expanded = menuDesplegableAbierto,
                    onDismissRequest = { menuDesplegableAbierto = false }
                ) {
                    TipoReporteEstadistica.entries.forEach { opcion ->
                        val preview = vistasPreviasMenu[opcion]
                        val seleccionado = opcion == tipoReporte
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = iconoDeReporte(opcion),
                                    contentDescription = null,
                                    tint = if (seleccionado) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            },
                            text = {
                                Column {
                                    Text(
                                        text = opcion.titulo,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium,
                                        color = if (seleccionado) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (preview != null) {
                                        Text(
                                            text = "${preview.cantidadPedidos} ped. • Costo: $moneda${formatearNumero(preview.totalCostos)} • Venta: $moneda${formatearNumero(preview.totalVentas)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            onClick = {
                                tipoReporte = opcion
                                offsetPeriodo = 0
                                productoSeleccionado = null
                                mostrarPedidosDelPeriodo = false
                                menuDesplegableAbierto = false
                            },
                            modifier = Modifier.testTag("report_option_${opcion.name.lowercase()}")
                        )
                    }
                }
            }

            // Navegador de período (< Semana / Mes / Año >)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            offsetPeriodo -= 1
                            productoSeleccionado = null
                        },
                        modifier = Modifier.testTag("period_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Período anterior"
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = resumenActual.rango.etiqueta,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (offsetPeriodo < 0) {
                            TextButton(
                                onClick = {
                                    offsetPeriodo = 0
                                    productoSeleccionado = null
                                }
                            ) {
                                Text("Actual")
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            if (offsetPeriodo < 0) {
                                offsetPeriodo += 1
                                productoSeleccionado = null
                            }
                        },
                        enabled = offsetPeriodo < 0,
                        modifier = Modifier.testTag("period_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Período siguiente"
                        )
                    }
                }
            }

            // Resumen numérico del reporte seleccionado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EstadisticaMiniTile(
                    titulo = "Ventas",
                    valor = "$moneda${formatearNumero(resumenActual.totalVentas)}",
                    valorColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                EstadisticaMiniTile(
                    titulo = "Costo materiales",
                    valor = "$moneda${formatearNumero(resumenActual.totalCostos)}",
                    valorColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EstadisticaMiniTile(
                    titulo = "Gastos operativos",
                    valor = "$moneda${formatearNumero(gastosEnPeriodo)}",
                    valorColor = StatusPendingRed,
                    modifier = Modifier.weight(1f)
                )
                EstadisticaMiniTile(
                    titulo = "Actividad",
                    valor = "${resumenActual.cantidadPedidos} ped. • ${resumenActual.totalUnidades} ud.",
                    valorColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EstadisticaMiniTile(
                    titulo = "Ganancia bruta",
                    valor = "$moneda${formatearNumero(resumenActual.gananciaNeta)}",
                    valorColor = if (resumenActual.gananciaNeta >= 0.0) StatusReadyGreen else StatusPendingRed,
                    modifier = Modifier.weight(1f)
                )
                EstadisticaMiniTile(
                    titulo = "Ganancia neta REAL",
                    valor = "$moneda${formatearNumero(gananciaRealPeriodo)}",
                    valorColor = if (gananciaRealPeriodo >= 0.0) StatusReadyGreen else StatusPendingRed,
                    modifier = Modifier.weight(1f)
                )
            }

            if (resumenActual.totalDelivery > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EstadisticaMiniTile(
                        titulo = "Confección (sin delivery)",
                        valor = "$moneda${formatearNumero(resumenActual.totalVentasSinDelivery)}",
                        valorColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    EstadisticaMiniTile(
                        titulo = "Delivery cobrado",
                        valor = "$moneda${formatearNumero(resumenActual.totalDelivery)}",
                        valorColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "Ganancia solo de confección (sin delivery ni gastos op.): $moneda${formatearNumero(resumenActual.gananciaConfeccion)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Ruleta de productos y costos (${tipoReporte.etiquetaCorta.lowercase()})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            RuletaCostosChart(
                productos = resumenActual.productos,
                totalCostos = resumenActual.totalCostos,
                totalVentas = resumenActual.totalVentasSinDelivery,
                usaCostoEnRueda = resumenActual.usaCostoEnRueda,
                moneda = moneda,
                productoSeleccionado = productoSeleccionado,
                onSeleccionarProducto = { productoSeleccionado = it },
                animationKey = "${tipoReporte.name}_$offsetPeriodo"
            )

            if (resumenActual.pedidos.isNotEmpty()) {
                OutlinedButton(
                    onClick = { mostrarPedidosDelPeriodo = !mostrarPedidosDelPeriodo },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toggle_period_orders_button")
                ) {
                    Icon(
                        imageVector = if (mostrarPedidosDelPeriodo) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (mostrarPedidosDelPeriodo) {
                            "Ocultar pedidos incluidos (${resumenActual.pedidos.size})"
                        } else {
                            "Ver pedidos incluidos (${resumenActual.pedidos.size})"
                        }
                    )
                }

                AnimatedVisibility(visible = mostrarPedidosDelPeriodo) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (pedido in resumenActual.pedidos) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Pedido #${pedido.numeroPedido} • ${pedido.clienteNombre}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatearFecha(pedido.fechaConcretadoMillis ?: pedido.fechaCreacionMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "$moneda${formatearNumero(pedido.totalVenta)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Costo: $moneda${formatearNumero(pedido.totalCostoMateriales)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )

    // SECCIÓN 2: ESTADÍSTICAS GENERALES (HISTÓRICO COMPLETO)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.AutoGraph,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Estadísticas generales",
            style = MaterialTheme.typography.headlineSmall
        )
    }

    val ingresosTotales = ventasConcretadas.sumOf { it.totalVenta }
    val costosTotales = ventasConcretadas.sumOf { it.totalCostoMateriales }
    val gananciaNetaTotal = ventasConcretadas.sumOf { it.gananciaNeta }
    val gastosTotales = gastos.sumOf { it.monto }
    val gananciaRealTotal = gananciaNetaTotal - gastosTotales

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
                        text = "Ganancia neta REAL (histórica)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }

                Text(
                    text = "$moneda${formatearNumero(gananciaRealTotal)}",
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
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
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
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "Gastos op.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "$moneda${formatearNumero(gastosTotales)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Ventas #",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                        )
                        Text(
                            text = "${ventasConcretadas.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    // SECCIÓN: GASTOS OPERATIVOS DEL TALLER
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.Receipt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Gastos del taller",
            style = MaterialTheme.typography.headlineSmall
        )
    }

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Registra empaques, envíos, publicidad o mantenimiento para calcular tu ganancia neta real.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = conceptoGasto,
                onValueChange = { conceptoGasto = it },
                label = { Text("Concepto (ej. Cajas de cartón, Motorizado)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_concept_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CategoriasGasto.TODAS.forEach { cat ->
                    FilterChip(
                        selected = categoriaGasto == cat,
                        onClick = { categoriaGasto = cat },
                        label = { Text(cat) },
                        modifier = Modifier.testTag("expense_cat_${cat.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = montoGastoTexto,
                    onValueChange = { montoGastoTexto = it },
                    label = { Text("Monto ($moneda)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_amount_input")
                )
                Button(
                    onClick = {
                        val monto = parsearDecimal(montoGastoTexto)
                        if (conceptoGasto.isBlank()) {
                            avisoGasto = "Escribe el concepto del gasto."
                        } else if (monto == null || monto <= 0.0) {
                            avisoGasto = "Escribe un monto mayor a 0."
                        } else {
                            avisoGasto = null
                            onAgregarGasto(conceptoGasto.trim(), categoriaGasto, monto)
                            conceptoGasto = ""
                            montoGastoTexto = ""
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("save_expense_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Agregar")
                }
            }

            if (avisoGasto != null) {
                Text(
                    text = avisoGasto ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusPendingRed,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (gastos.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                gastos.take(8).forEach { gasto ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = gasto.concepto,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${gasto.categoria} • ${formatearFecha(gasto.fechaMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "-$moneda${formatearNumero(gasto.monto)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = StatusPendingRed,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { onEliminarGasto(gasto) },
                            modifier = Modifier.testTag("delete_expense_button_${gasto.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar gasto ${gasto.concepto}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
    val itemsVendidos = todosLosItems.filter {
        it.pedidoId in idsVentasConcretadas && !com.example.util.esItemDelivery(it)
    }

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
    }
}

@Composable
private fun EstadisticaMiniTile(
    titulo: String,
    valor: String,
    valorColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = valorColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun iconoDeReporte(tipo: TipoReporteEstadistica): ImageVector {
    return when (tipo) {
        TipoReporteEstadistica.SEMANAL -> Icons.Rounded.ViewWeek
        TipoReporteEstadistica.MENSUAL -> Icons.Rounded.CalendarMonth
        TipoReporteEstadistica.ANUAL -> Icons.Rounded.DateRange
    }
}
