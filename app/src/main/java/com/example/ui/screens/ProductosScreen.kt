package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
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
import com.example.data.local.ProductoEntity
import com.example.data.local.RecetaItemEntity
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusReadyGreen
import com.example.util.ProductoMiniatura
import com.example.util.formatearNumero
import com.example.util.parsearDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductosScreen(
    materiales: List<MaterialEntity>,
    productos: List<ProductoEntity>,
    recetas: List<RecetaItemEntity>,
    moneda: String,
    onCrearProducto: (String, String, Double, Uri?, List<Pair<Int, Double>>) -> Unit,
    onAbrirEditarProducto: (ProductoEntity) -> Unit
) {
    var nombreProd by remember { mutableStateOf("") }
    var genero by remember { mutableStateOf("Caballero") }
    var precioTexto by remember { mutableStateOf("") }
    var imagenUriSeleccionada by remember { mutableStateOf<Uri?>(null) }
    val cantidadesPorMaterial = remember(materiales.size) { mutableStateMapOf<Int, String>() }
    var avisoProd by remember { mutableStateOf<String?>(null) }

    val selectorImagenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imagenUriSeleccionada = uri
        }
    }

    val materialesPorId = remember(materiales) { materiales.associateBy { it.id } }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Productos",
            style = MaterialTheme.typography.headlineSmall
        )
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Text(
                text = "${productos.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }

    if (productos.isEmpty()) {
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
                    imageVector = Icons.Rounded.Checkroom,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Sin productos configurados",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Crea un corbatín o tirante abajo e indica cuánto material consume cada unidad.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        for (prod in productos) {
            val recetaDeProd = recetas.filter { it.productoId == prod.id }
            val costoEstimado = recetaDeProd.sumOf { r ->
                val mat = materialesPorId[r.materialId]
                if (mat != null) r.cantidadUsada * mat.costoUnitario else 0.0
            }
            val margenEstimado = prod.precioVenta - costoEstimado
            val resumenReceta = recetaDeProd.mapNotNull { r ->
                val mat = materialesPorId[r.materialId] ?: return@mapNotNull null
                "${formatearNumero(r.cantidadUsada)} ${mat.unidad} ${mat.nombre}"
            }.joinToString(" • ")

            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_card_${prod.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProductoMiniatura(
                        imagenPath = prod.imagenPath,
                        contentDescription = prod.nombre,
                        size = 48.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = prod.nombre,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = prod.genero,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Venta: $moneda${formatearNumero(prod.precioVenta)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Margen: $moneda${formatearNumero(margenEstimado)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = StatusReadyGreen
                            )
                        }

                        if (resumenReceta.isNotEmpty()) {
                            Text(
                                text = resumenReceta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { onAbrirEditarProducto(prod) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_recipe_button_${prod.id}")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Receta")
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
                    text = "Crear receta",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            OutlinedTextField(
                value = nombreProd,
                onValueChange = { nombreProd = it },
                label = { Text("Nombre (ej. Corbatín Caballero, Tirante Dama)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_product_name_input")
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = genero == "Caballero",
                    onClick = { genero = "Caballero" },
                    label = { Text("Caballero") },
                    modifier = Modifier.testTag("gender_caballero_chip")
                )
                FilterChip(
                    selected = genero == "Dama",
                    onClick = { genero = "Dama" },
                    label = { Text("Dama") },
                    modifier = Modifier.testTag("gender_dama_chip")
                )
                FilterChip(
                    selected = genero == "Niño",
                    onClick = { genero = "Niño" },
                    label = { Text("Niño") },
                    modifier = Modifier.testTag("gender_nino_chip")
                )
                FilterChip(
                    selected = genero == "Niña",
                    onClick = { genero = "Niña" },
                    label = { Text("Niña") },
                    modifier = Modifier.testTag("gender_nina_chip")
                )
            }

            OutlinedTextField(
                value = precioTexto,
                onValueChange = { precioTexto = it },
                label = { Text("Precio de venta") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_product_price_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProductoMiniatura(
                    imagenPath = "",
                    uriPreview = imagenUriSeleccionada,
                    contentDescription = "Vista previa de imagen del producto",
                    size = 52.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            selectorImagenLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pick_new_product_image_button")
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
                            modifier = Modifier.testTag("clear_new_product_image_button")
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

            Text(
                text = "¿Cuánto material gasta cada unidad?",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            for (mat in materiales) {
                val valorActual = cantidadesPorMaterial[mat.id] ?: ""
                OutlinedTextField(
                    value = valorActual,
                    onValueChange = { cantidadesPorMaterial[mat.id] = it },
                    label = { Text("${mat.nombre} (${mat.unidad} usados)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_product_material_input_${mat.id}")
                )
            }

            if (avisoProd != null) {
                Text(
                    text = avisoProd ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusPendingRed
                )
            }

            Button(
                onClick = {
                    val precio = parsearDecimal(precioTexto)
                    if (nombreProd.isBlank()) {
                        avisoProd = "Escribe el nombre del producto."
                    } else if (precio == null || precio <= 0.0) {
                        avisoProd = "Escribe un precio de venta mayor a 0."
                    } else {
                        val items = mutableListOf<Pair<Int, Double>>()
                        for (mat in materiales) {
                            val cant = parsearDecimal(cantidadesPorMaterial[mat.id] ?: "")
                            if (cant != null && cant > 0.0) {
                                items.add(mat.id to cant)
                            }
                        }
                        if (items.isEmpty()) {
                            avisoProd = "Indica al menos un material con cantidad mayor a 0."
                        } else {
                            avisoProd = null
                            onCrearProducto(nombreProd, genero, precio, imagenUriSeleccionada, items)
                            nombreProd = ""
                            precioTexto = ""
                            imagenUriSeleccionada = null
                            cantidadesPorMaterial.clear()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_new_product_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Guardar producto y receta")
            }
        }
    }
}
