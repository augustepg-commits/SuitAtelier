package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.MaterialEntity
import com.example.ui.components.SelectorTipoUnidadMaterial
import com.example.ui.components.rememberImageSourcePicker
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningAmberContainer
import com.example.util.MaterialMiniatura
import com.example.util.formatearNumero
import com.example.util.parsearDecimal

@Composable
fun InventarioScreen(
    materiales: List<MaterialEntity>,
    moneda: String,
    onAgregarMaterial: (String, String, Double, Double, Uri?) -> Unit,
    onAbrirEditar: (MaterialEntity) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var unidadSeleccionada by remember { mutableStateOf("m") }
    var unidadCantidadTexto by remember { mutableStateOf("") }
    var costoTexto by remember { mutableStateOf("") }
    var imagenUriSeleccionada by remember { mutableStateOf<Uri?>(null) }
    var avisoForm by remember { mutableStateOf<String?>(null) }

    val imageSourcePicker = rememberImageSourcePicker { uri ->
        imagenUriSeleccionada = uri
    }

    val materialesBajos = materiales.count { it.cantidadDisponible <= 2.0 }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Inventario actual",
            style = MaterialTheme.typography.headlineSmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (materialesBajos > 0) {
                Surface(
                    color = StatusWarningAmberContainer,
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = StatusWarningAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$materialesBajos bajo(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusWarningAmber
                        )
                    }
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Text(
                    text = "${materiales.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (materiales.isEmpty()) {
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
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Inventario vacío",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Agrega telas, ligas, broches o hilos abajo para calcular costos y descontarlos al vender.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        for (mat in materiales) {
            val esBajo = mat.cantidadDisponible <= 2.0
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("material_card_${mat.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MaterialMiniatura(
                        imagenPath = mat.imagenPath,
                        contentDescription = mat.nombre,
                        size = 48.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = mat.nombre,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (esBajo) StatusWarningAmberContainer else MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = "Queda: ${formatearNumero(mat.cantidadDisponible)} ${mat.unidad}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (esBajo) StatusWarningAmber else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "Costo: $moneda${formatearNumero(mat.costoUnitario)}/${mat.unidad}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { onAbrirEditar(mat) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_material_button_${mat.id}")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Editar")
                    }
                }
            }
        }
    }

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
                    imageVector = Icons.Rounded.AddCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Agregar nuevo material",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre (ej. Tela raso, Liga 2cm, Hebilla)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_material_name_input")
            )

            SelectorTipoUnidadMaterial(
                unidadSeleccionada = unidadSeleccionada,
                onSeleccionarUnidad = { unidadSeleccionada = it },
                modifier = Modifier.fillMaxWidth(),
                testTag = "new_material_unit_type_button"
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = unidadCantidadTexto,
                    onValueChange = { unidadCantidadTexto = it },
                    label = { Text("Cantidad ($unidadSeleccionada)") },
                    placeholder = {
                        Text(
                            if (unidadSeleccionada == "m" || unidadSeleccionada == "cm" || unidadSeleccionada == "yd") {
                                "Ej. 10"
                            } else {
                                "Ej. 20"
                            }
                        )
                    },
                    suffix = { Text(unidadSeleccionada) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_material_unit_input")
                )
                OutlinedTextField(
                    value = costoTexto,
                    onValueChange = { costoTexto = it },
                    label = { Text("Costo unitario") },
                    placeholder = { Text("Ej. 4.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_material_cost_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MaterialMiniatura(
                    imagenPath = "",
                    uriPreview = imagenUriSeleccionada,
                    contentDescription = "Vista previa de imagen del material",
                    size = 52.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(
                        onClick = { imageSourcePicker.abrirSelector() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pick_new_material_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (imagenUriSeleccionada != null) "Cambiar imagen" else "Agregar imagen")
                    }
                    if (imagenUriSeleccionada != null) {
                        TextButton(
                            onClick = { imagenUriSeleccionada = null },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("clear_new_material_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Quitar imagen")
                        }
                    }
                }
            }

            if (avisoForm != null) {
                Text(
                    text = avisoForm ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusPendingRed
                )
            }

            Button(
                onClick = {
                    val costo = parsearDecimal(costoTexto)
                    val cant = parsearDecimal(unidadCantidadTexto)
                    if (nombre.isBlank()) {
                        avisoForm = "Escribe el nombre del material."
                    } else if (cant == null || cant < 0.0) {
                        avisoForm = "Escribe un número válido en cantidad ($unidadSeleccionada)."
                    } else if (costo == null || costo < 0.0) {
                        avisoForm = "Escribe un costo unitario válido."
                    } else {
                        avisoForm = null
                        onAgregarMaterial(nombre, unidadSeleccionada, costo, cant, imagenUriSeleccionada)
                        nombre = ""
                        unidadSeleccionada = "m"
                        unidadCantidadTexto = ""
                        costoTexto = ""
                        imagenUriSeleccionada = null
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_new_material_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Guardar material nuevo")
            }
        }
    }
}
