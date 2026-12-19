package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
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
import com.example.data.repository.OpcionesCatalogoConfig
import com.example.data.repository.defaultOpcionesCatalogoConfig
import com.example.data.repository.esGeneroVarios
import com.example.ui.components.rememberImageSourcePicker
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusPendingRedContainer
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusReadyGreenContainer
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningAmberContainer
import com.example.util.ProductoMiniatura
import com.example.util.calcularCapacidadProduccion
import com.example.util.formatearNumero
import com.example.util.parsearDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductosScreen(
    materiales: List<MaterialEntity>,
    productos: List<ProductoEntity>,
    recetas: List<RecetaItemEntity>,
    moneda: String,
    opcionesCatalogo: OpcionesCatalogoConfig = defaultOpcionesCatalogoConfig(),
    onCrearProducto: (String, String, Double, Uri?, List<Pair<Int, Double>>) -> Unit,
    onAbrirEditarProducto: (ProductoEntity) -> Unit,
    onAbrirOpcionesCatalogo: () -> Unit = {}
) {
    var nombreProd by remember { mutableStateOf("") }
    var genero by remember { mutableStateOf("Caballero") }
    var precioTexto by remember { mutableStateOf("") }
    var imagenUriSeleccionada by remember { mutableStateOf<Uri?>(null) }
    val cantidadesPorMaterial = remember(materiales.size) { mutableStateMapOf<Int, String>() }
    var avisoProd by remember { mutableStateOf<String?>(null) }

    var busqueda by remember { mutableStateOf("") }
    var generoFiltro by remember { mutableStateOf("Todos") }

    val imageSourcePicker = rememberImageSourcePicker { uri ->
        imagenUriSeleccionada = uri
    }

    val materialesPorId = remember(materiales) { materiales.associateBy { it.id } }

    val productosFiltrados = remember(productos, busqueda, generoFiltro, opcionesCatalogo) {
        val query = busqueda.trim().lowercase()
        productos.filter { prod ->
            val generosProd = opcionesCatalogo.generosHabilitadosParaProducto(prod)
            val coincideGenero = when {
                generoFiltro == "Todos" -> true
                prod.genero.equals(generoFiltro, ignoreCase = true) -> true
                opcionesCatalogo.tieneOpcionesPersonalizadas(prod.id) || esGeneroVarios(prod.genero) ->
                    generosProd.any { it.equals(generoFiltro, ignoreCase = true) }
                else -> false
            }
            val coincideTexto = query.isEmpty() ||
                prod.nombre.lowercase().contains(query) ||
                prod.genero.lowercase().contains(query) ||
                generosProd.any { it.lowercase().contains(query) }
            coincideGenero && coincideTexto
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "prod_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Productos",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onAbrirOpcionesCatalogo,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("products_open_catalog_options_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Colores y opciones")
                        }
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
                }

                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text("Buscar producto por nombre") },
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
                        .fillMaxWidth()
                        .testTag("products_search_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Todos", "Caballero", "Dama", "Niño", "Niña").forEach { opcion ->
                        FilterChip(
                            selected = generoFiltro == opcion,
                            onClick = { generoFiltro = opcion },
                            label = { Text(opcion) },
                            modifier = Modifier.testTag("products_filter_${opcion.lowercase()}")
                        )
                    }
                }
            }
        }

        if (productos.isEmpty()) {
            item(key = "prod_empty") {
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
            }
        } else if (productosFiltrados.isEmpty()) {
            item(key = "prod_no_results") {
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
                            text = "Ningún producto coincide con tu búsqueda o filtro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(productosFiltrados, key = { it.id }) { prod ->
                val recetaDeProd = remember(recetas, prod.id) { recetas.filter { it.productoId == prod.id } }
                val costoEstimado = remember(recetaDeProd, materialesPorId) {
                    recetaDeProd.sumOf { r ->
                        val mat = materialesPorId[r.materialId]
                        if (mat != null) r.cantidadUsada * mat.costoUnitario else 0.0
                    }
                }
                val margenEstimado = prod.precioVenta - costoEstimado
                val capacidad = remember(prod.id, recetas, materialesPorId) {
                    calcularCapacidadProduccion(prod.id, recetas, materialesPorId)
                }

                val capBgColor = when {
                    capacidad.sinReceta -> MaterialTheme.colorScheme.surfaceContainer
                    capacidad.maxUnidades == 0 -> StatusPendingRedContainer
                    capacidad.maxUnidades <= 3 -> StatusWarningAmberContainer
                    else -> StatusReadyGreenContainer
                }
                val capTextColor = when {
                    capacidad.sinReceta -> MaterialTheme.colorScheme.onSurfaceVariant
                    capacidad.maxUnidades == 0 -> StatusPendingRed
                    capacidad.maxUnidades <= 3 -> StatusWarningAmber
                    else -> StatusReadyGreen
                }
                val capTexto = when {
                    capacidad.sinReceta -> "Sin receta"
                    capacidad.maxUnidades == 0 -> "Agotado • Falta ${capacidad.materialCuelloBotella?.nombre ?: "material"}"
                    capacidad.maxUnidades <= 3 -> "Puedes hacer ${capacidad.maxUnidades} ud • Limita ${capacidad.materialCuelloBotella?.nombre ?: "material"}"
                    else -> "Puedes hacer ${capacidad.maxUnidades} ud"
                }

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
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = prod.nombre,
                                style = MaterialTheme.typography.titleMedium
                            )

                            val tieneCustomOpciones = opcionesCatalogo.tieneOpcionesPersonalizadas(prod.id)
                            val generosActivosProd = opcionesCatalogo.generosHabilitadosParaProducto(prod)
                            val coloresActivosProd = opcionesCatalogo.idsColoresActivosParaProducto(prod)
                            val etiquetaGenero = when {
                                tieneCustomOpciones || esGeneroVarios(prod.genero) ->
                                    if (generosActivosProd.isNotEmpty()) generosActivosProd.joinToString(", ") else "Sin público"
                                else -> prod.genero
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = etiquetaGenero,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    color = capBgColor,
                                    shape = MaterialTheme.shapes.extraSmall
                                ) {
                                    Text(
                                        text = capTexto,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = capTextColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (tieneCustomOpciones) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.extraSmall
                                    ) {
                                        Text(
                                            text = "${coloresActivosProd.size} col • ${generosActivosProd.size} púb",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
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

        item(key = "prod_new_form") {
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

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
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
                        FilterChip(
                            selected = esGeneroVarios(genero),
                            onClick = { genero = "Varios" },
                            label = { Text("Varios públicos") },
                            modifier = Modifier.testTag("gender_varios_chip")
                        )
                    }
                    Text(
                        text = "Tip: si una misma receta sirve para varios públicos y colores, créala como 'Varios públicos' y ajústala en Colores y opciones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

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
                                onClick = { imageSourcePicker.abrirSelector() },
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
    }
}

