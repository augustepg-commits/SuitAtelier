package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

data class OpcionUnidadMaterial(
    val codigo: String,
    val nombre: String
)

val OPCIONES_UNIDAD_MATERIAL: List<OpcionUnidadMaterial> = listOf(
    OpcionUnidadMaterial(codigo = "m", nombre = "Metros"),
    OpcionUnidadMaterial(codigo = "cm", nombre = "Centímetros"),
    OpcionUnidadMaterial(codigo = "ud", nombre = "Unidad"),
    OpcionUnidadMaterial(codigo = "par", nombre = "Par"),
    OpcionUnidadMaterial(codigo = "rollo", nombre = "Rollo"),
    OpcionUnidadMaterial(codigo = "paq", nombre = "Paquete"),
    OpcionUnidadMaterial(codigo = "g", nombre = "Gramos"),
    OpcionUnidadMaterial(codigo = "yd", nombre = "Yardas")
)

fun etiquetaUnidadMaterial(codigo: String): String {
    val limpio = codigo.trim()
    val encontrada = OPCIONES_UNIDAD_MATERIAL.firstOrNull {
        it.codigo.equals(limpio, ignoreCase = true)
    }
    return if (encontrada != null) {
        "${encontrada.nombre} (${encontrada.codigo})"
    } else {
        limpio.ifEmpty { "ud" }
    }
}

@Composable
fun SelectorTipoUnidadMaterial(
    unidadSeleccionada: String,
    onSeleccionarUnidad: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "material_unit_type_button"
) {
    var desplegado by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { desplegado = true },
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Straighten,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Tipo de unidad: ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = etiquetaUnidadMaterial(unidadSeleccionada),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = "Elegir tipo de unidad",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        DropdownMenu(
            expanded = desplegado,
            onDismissRequest = { desplegado = false },
            modifier = Modifier.testTag("${testTag}_menu")
        ) {
            OPCIONES_UNIDAD_MATERIAL.forEach { opcion ->
                val seleccionada = opcion.codigo.equals(unidadSeleccionada.trim(), ignoreCase = true)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${opcion.nombre} (${opcion.codigo})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (seleccionada) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (seleccionada) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    },
                    trailingIcon = if (seleccionada) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        onSeleccionarUnidad(opcion.codigo)
                        desplegado = false
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTag}_option_${opcion.codigo}")
                )
            }
        }
    }
}
