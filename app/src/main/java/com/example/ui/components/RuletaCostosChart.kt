package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PieChartOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.util.ProductoReporteItem
import com.example.util.formatearNumero
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

val RuletaPaletaColores = listOf(
    Color(0xFFC85A32), // Terracota cálido
    Color(0xFF1D7A74), // Verde azulado taller
    Color(0xFFD99B26), // Dorado ocre
    Color(0xFF4A6FA5), // Azul cobalto
    Color(0xFF8C4A7E), // Ciruela sastre
    Color(0xFF3E8E5A), // Verde esmeralda
    Color(0xFFD1495B), // Coral frambuesa
    Color(0xFF5C58A6), // Índigo profundo
    Color(0xFF7B9E36), // Oliva vivo
    Color(0xFF008BA3), // Cian petróleo
    Color(0xFFA6633C), // Bronce costura
    Color(0xFF6B705C)  // Salvia oscuro
)

fun colorParaProductoRuleta(index: Int): Color {
    return RuletaPaletaColores[index % RuletaPaletaColores.size]
}

private data class SegmentoRuleta(
    val item: ProductoReporteItem,
    val startAngle: Float,
    val sweepAngle: Float,
    val color: Color
)

@Composable
fun RuletaCostosChart(
    productos: List<ProductoReporteItem>,
    totalCostos: Double,
    totalVentas: Double,
    usaCostoEnRueda: Boolean,
    moneda: String,
    productoSeleccionado: String?,
    onSeleccionarProducto: (String?) -> Unit,
    animationKey: Any,
    modifier: Modifier = Modifier
) {
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(animationKey, productos) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
        )
    }

    val segmentos = remember(productos) {
        val positivos = productos.filter { it.porcentajeRueda > 0.0 }
        if (positivos.isEmpty()) {
            emptyList()
        } else {
            var currentAngle = -90f
            positivos.mapIndexed { idx, prod ->
                val rawSweep = ((prod.porcentajeRueda / 100.0) * 360.0).toFloat()
                val sweep = if (idx == positivos.lastIndex) {
                    (270f - currentAngle).coerceAtLeast(0f)
                } else {
                    rawSweep.coerceAtLeast(0f)
                }
                val seg = SegmentoRuleta(
                    item = prod,
                    startAngle = currentAngle,
                    sweepAngle = sweep,
                    color = colorParaProductoRuleta(prod.colorIndex)
                )
                currentAngle += sweep
                seg
            }
        }
    }

    val itemSeleccionado = remember(productos, productoSeleccionado) {
        if (productoSeleccionado == null) null
        else productos.firstOrNull { it.nombreProducto == productoSeleccionado }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (productos.isEmpty()) {
            Box(
                modifier = Modifier
                    .size(204.dp)
                    .testTag("cost_wheel_empty"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 28.dp.toPx()
                    val inset = strokeWidth / 2f + 6.dp.toPx()
                    drawArc(
                        color = outlineColor.copy(alpha = 0.65f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        style = Stroke(
                            width = strokeWidth,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                        )
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PieChartOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "Sin ventas",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "No hay productos concretados en este período",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(228.dp)
                    .testTag("cost_wheel_canvas")
                    .pointerInput(segmentos, productoSeleccionado) {
                        detectTapGestures { tapOffset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = tapOffset.x - cx
                            val dy = tapOffset.y - cy
                            val distancia = hypot(dx, dy)
                            val radioMax = min(size.width, size.height) / 2f
                            val radioMin = radioMax * 0.42f

                            if (distancia < radioMin) {
                                onSeleccionarProducto(null)
                                return@detectTapGestures
                            }

                            var anguloDesdeArriba = Math.toDegrees(
                                atan2(dy.toDouble(), dx.toDouble())
                            ).toFloat() + 90f
                            if (anguloDesdeArriba < 0f) anguloDesdeArriba += 360f

                            val encontrado = segmentos.firstOrNull { seg ->
                                val inicioRel = seg.startAngle + 90f
                                val finRel = inicioRel + seg.sweepAngle
                                anguloDesdeArriba >= inicioRel && anguloDesdeArriba <= finRel
                            }

                            if (encontrado != null) {
                                val nombre = encontrado.item.nombreProducto
                                onSeleccionarProducto(if (productoSeleccionado == nombre) null else nombre)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseStroke = 36.dp.toPx()
                    val selectedExtra = 7.dp.toPx()
                    val insetBase = (baseStroke + selectedExtra) / 2f + 4.dp.toPx()
                    val arcSize = Size(
                        width = size.width - insetBase * 2f,
                        height = size.height - insetBase * 2f
                    )
                    val topLeftBase = Offset(insetBase, insetBase)

                    // Base ring track
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeftBase,
                        size = arcSize,
                        style = Stroke(width = baseStroke)
                    )

                    val gapDeg = if (segmentos.size > 1) 2.2f else 0f
                    val progress = animProgress.value

                    for (seg in segmentos) {
                        val isSelected = itemSeleccionado?.nombreProducto == seg.item.nombreProducto
                        val hasSelection = itemSeleccionado != null
                        val drawSweep = (seg.sweepAngle * progress - if (seg.sweepAngle > gapDeg * 1.6f) gapDeg else 0f)
                            .coerceAtLeast(0f)

                        if (drawSweep <= 0f) continue

                        val stroke = if (isSelected) baseStroke + selectedExtra else baseStroke
                        val alpha = if (!hasSelection || isSelected) 1f else 0.38f

                        drawArc(
                            color = seg.color.copy(alpha = alpha),
                            startAngle = seg.startAngle + (gapDeg / 2f),
                            sweepAngle = drawSweep,
                            useCenter = false,
                            topLeft = topLeftBase,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Butt)
                        )
                    }
                }

                // Center summary inside wheel hole
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .padding(horizontal = 46.dp)
                ) {
                    if (itemSeleccionado != null) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(colorParaProductoRuleta(itemSeleccionado.colorIndex))
                        )
                        Text(
                            text = itemSeleccionado.nombreProducto,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$moneda${formatearNumero(itemSeleccionado.costoTotal)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val pctTexto = if (usaCostoEnRueda) {
                            "${String.format(Locale.US, "%.1f", itemSeleccionado.porcentajeCosto)}% costo"
                        } else {
                            "${String.format(Locale.US, "%.1f", itemSeleccionado.porcentajeRueda)}% venta"
                        }
                        Text(
                            text = "$pctTexto • ${itemSeleccionado.unidadesVendidas} ud.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = if (usaCostoEnRueda) "Costo total" else "Ventas",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$moneda${formatearNumero(if (usaCostoEnRueda) totalCostos else totalVentas)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${productos.size} producto(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = if (usaCostoEnRueda) {
                    "Toca un color de la rueda o un producto para ver su participación en el costo"
                } else {
                    "Costo en materiales $moneda${formatearNumero(0.0)} — rueda proporcional a ventas"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (prod in productos) {
                    val color = colorParaProductoRuleta(prod.colorIndex)
                    val seleccionado = productoSeleccionado == prod.nombreProducto
                    Surface(
                        color = if (seleccionado) {
                            color.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            width = if (seleccionado) 1.5.dp else 1.dp,
                            color = if (seleccionado) color else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                onSeleccionarProducto(if (seleccionado) null else prod.nombreProducto)
                            }
                            .testTag("wheel_legend_${prod.colorIndex}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = prod.nombreProducto,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${prod.unidadesVendidas} ud. • Venta: $moneda${formatearNumero(prod.ventaTotal)} • Gan.: $moneda${formatearNumero(prod.gananciaTotal)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.width(10.dp))

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$moneda${formatearNumero(prod.costoTotal)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = color.copy(alpha = 0.16f),
                                    shape = MaterialTheme.shapes.extraSmall
                                ) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", prod.porcentajeCosto)}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = color,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
