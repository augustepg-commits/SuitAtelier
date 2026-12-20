package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.AcabadoColor
import com.example.data.repository.CatalogoOpcionesCatalog
import java.util.Locale

private val TONOS_RAPIDOS: List<Pair<String, String>> = listOf(
    "Marfil" to "#F5EFE0",
    "Champán" to "#DFC59A",
    "Dorado" to "#C99A2E",
    "Coral" to "#E06D53",
    "Borgoña" to "#6D1A2B",
    "Lavanda" to "#B49FD3",
    "Celeste" to "#7BB4DF",
    "Turquesa" to "#1F8A8C",
    "Oliva" to "#6B7B3A",
    "Mostaza" to "#C7961C",
    "Topo" to "#8C7A6B",
    "Grafito" to "#3D4045"
)

private fun hexToHsv(hex: String): FloatArray {
    val hsv = FloatArray(3)
    val parsed = runCatching { android.graphics.Color.parseColor(hex) }
        .getOrDefault(android.graphics.Color.rgb(201, 154, 46))
    android.graphics.Color.colorToHSV(parsed, hsv)
    return hsv
}

private fun hsvToHex(hue: Float, sat: Float, value: Float): String {
    val argb = android.graphics.Color.HSVToColor(
        floatArrayOf(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
    )
    return String.format(Locale.ROOT, "#%06X", argb and 0xFFFFFF)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoAgregarColor(
    nombreProductoActivo: String?,
    onAgregar: (nombre: String, acabado: AcabadoColor, hex: String, activarEnTodasCategorias: Boolean) -> String?,
    onCerrar: () -> Unit
) {
    val initialHex = "#C99A2E"
    val initialHsv = remember { hexToHsv(initialHex) }

    var nombre by remember { mutableStateOf("") }
    var acabado by remember { mutableStateOf(AcabadoColor.SATINADO) }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember { mutableStateOf(initialHex) }
    var activarEnTodas by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val hexActual = remember(hue, saturation, brightness) {
        hsvToHex(hue, saturation, brightness)
    }
    val previewColor = remember(hexActual) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness)))
    }
    val previewOnColor = if (previewColor.luminance() > 0.55f) Color(0xFF1F1A17) else Color.White
    val esMuyClaro = previewColor.luminance() > 0.85f

    val hueGradientBrush = remember {
        Brush.horizontalGradient(
            colors = (0..6).map { idx ->
                Color(android.graphics.Color.HSVToColor(floatArrayOf(idx * 60f, 0.85f, 0.9f)))
            }
        )
    }
    val satGradientBrush = remember(hue, brightness) {
        Brush.horizontalGradient(
            colors = listOf(
                Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0f, brightness))),
                Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, brightness)))
            )
        )
    }
    val valGradientBrush = remember(hue, saturation) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Black,
                Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, 1f)))
            )
        )
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Nuevo color",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = previewColor,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (esMuyClaro) MaterialTheme.colorScheme.outline else Color.Black.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = nombre.trim().ifBlank { "Vista previa del color" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = previewOnColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${acabado.label} • $hexActual",
                                style = MaterialTheme.typography.labelSmall,
                                color = previewOnColor.copy(alpha = 0.85f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(previewOnColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = previewOnColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = nombre,
                    onValueChange = {
                        nombre = it.take(CatalogoOpcionesCatalog.MAX_NOMBRE_COLOR_LENGTH)
                        if (errorMsg != null) errorMsg = null
                    },
                    label = { Text("Nombre del color") },
                    placeholder = { Text("Ej. Dorado champán") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_color_name_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Acabado de la tela",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AcabadoColor.entries.forEach { op ->
                            FilterChip(
                                selected = acabado == op,
                                onClick = { acabado = op },
                                label = { Text(op.label) },
                                modifier = Modifier.testTag("add_color_finish_${op.key}")
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tonos rápidos",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        TONOS_RAPIDOS.forEach { (etiqueta, hex) ->
                            val swatch = remember(hex) { parseHexColor(hex) }
                            val seleccionado = hexActual.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (seleccionado) 2.5.dp else 1.dp,
                                        color = if (seleccionado) {
                                            MaterialTheme.colorScheme.primary
                                        } else if (swatch.luminance() > 0.85f) {
                                            MaterialTheme.colorScheme.outline
                                        } else {
                                            Color.Black.copy(alpha = 0.16f)
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        val hsv = hexToHsv(hex)
                                        hue = hsv[0]
                                        saturation = hsv[1]
                                        brightness = hsv[2]
                                        hexInput = hex
                                        if (nombre.isBlank()) {
                                            nombre = etiqueta
                                        }
                                        if (errorMsg != null) errorMsg = null
                                    }
                                    .testTag("add_color_preset_${hex.removePrefix("#").lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (seleccionado) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Tono $etiqueta seleccionado",
                                        tint = if (swatch.luminance() > 0.55f) Color(0xFF1F1A17) else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Ajuste fino del tono",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Tono",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(hueGradientBrush)
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            hexInput = hsvToHex(it, saturation, brightness)
                        },
                        valueRange = 0f..360f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_color_hue_slider")
                    )

                    Text(
                        text = "Saturación",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(satGradientBrush)
                    )
                    Slider(
                        value = saturation,
                        onValueChange = {
                            saturation = it
                            hexInput = hsvToHex(hue, it, brightness)
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_color_saturation_slider")
                    )

                    Text(
                        text = "Brillo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(valGradientBrush)
                    )
                    Slider(
                        value = brightness,
                        onValueChange = {
                            brightness = it
                            hexInput = hsvToHex(hue, saturation, it)
                        },
                        valueRange = 0f..1f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_color_brightness_slider")
                    )
                }

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val filtrado = raw.trim().take(7)
                        hexInput = filtrado
                        CatalogoOpcionesCatalog.normalizarHexColor(filtrado)?.let { hexNorm ->
                            val hsv = hexToHsv(hexNorm)
                            hue = hsv[0]
                            saturation = hsv[1]
                            brightness = hsv[2]
                            if (errorMsg != null) errorMsg = null
                        }
                    },
                    label = { Text("Código HEX") },
                    placeholder = { Text("#C99A2E") },
                    singleLine = true,
                    supportingText = {
                        Text("Puedes escribir un código exacto o usar los controles.")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_color_hex_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activarEnTodas = !activarEnTodas }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Activar en todas las categorías",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (activarEnTodas) {
                                    "Visible en corbatines, tirantes y corbatas."
                                } else if (!nombreProductoActivo.isNullOrBlank()) {
                                    "Se activará solo en \"$nombreProductoActivo\"."
                                } else {
                                    "Quedará listo para activarlo por receta."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = activarEnTodas,
                            onCheckedChange = { activarEnTodas = it },
                            modifier = Modifier.testTag("add_color_enable_all_switch")
                        )
                    }
                }

                if (errorMsg != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hexValido = CatalogoOpcionesCatalog.normalizarHexColor(hexInput) ?: hexActual
                    val error = onAgregar(nombre, acabado, hexValido, activarEnTodas)
                    if (error != null) {
                        errorMsg = error
                    } else {
                        onCerrar()
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("add_color_confirm_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Agregar color")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCerrar,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("add_color_cancel_btn")
            ) {
                Text("Cancelar")
            }
        }
    )
}
