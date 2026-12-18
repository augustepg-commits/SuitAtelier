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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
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
import com.example.data.local.RecetaItemEntity
import com.example.ui.components.SelectorTipoUnidadMaterial
import com.example.ui.components.ShoppingListDialog
import com.example.ui.components.rememberImageSourcePicker
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningAmberContainer
import com.example.util.MaterialMiniatura
import com.example.util.calcularListaCompras
import com.example.util.formatearNumero
import com.example.util.parsearDecimal
import com.example.util.stockMinimoSugerido

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventarioScreen(
    materiales: List<MaterialEntity>,
    pedidosPendientes: List<PedidoEntity> = emptyList(),
    todosLosItems: List<PedidoItemEntity> = emptyList(),
    recetas: List<RecetaItemEntity> = emptyList(),
    nombreTaller: String = "Giulia Modisteria",
    moneda: String,
    onAgregarMaterial: (String, String, Double, Double, Uri?, Double) -> Unit,
    onAbrirEditar: (MaterialEntity) -> Unit,
    onFeedback: (String) -> Unit = {}
) {
    var nombre by remember { mutableStateOf("") }
    var unidadSeleccionada by remember { mutableStateOf("m") }
    var unidadCantidadTexto by remember { mutableStateOf("") }
    var costoTexto by remember { mutableStateOf("") }
    var stockMinimoTexto by remember { mutableStateOf(formatearNumero(stockMinimoSugerido("m"))) }
    var stockMinEditadoManual by remember { mutableStateOf(false) }
    var imagenUriSeleccionada by remember { mutableStateOf<Uri?>(null) }
    var avisoForm by remember { mutableStateOf<String?>(null) }

    var busqueda by remember { mutableStateOf("") }
    var soloStockBajo by remember { mutableStateOf(false) }
    var mostrarListaCompras by remember { mutableStateOf(false) }

    val imageSourcePicker = rememberImageSourcePicker { uri ->
        imagenUriSeleccionada = uri
    }

    val materialesBajos = remember(materiales) {
        materiales.count { it.cantidadDisponible <= it.stockMinimo + 1e-9 }
    }

    val listaCompras = remember(materiales, pedidosPendientes, todosLosItems, recetas) {
        calcularListaCompras(
            materiales = materiales,
            pedidosPendientes = pedidosPendientes,
            todosLosItems = todosLosItems,
            recetas = recetas
        )
    }

    val materialesFiltrados = remember(materiales, busqueda, soloStockBajo) {
        val query = busqueda.trim().lowercase()
        materiales.filter { mat ->
            val coincideBusqueda = query.isEmpty() ||
                mat.nombre.lowercase().contains(query) ||
                mat.unidad.lowercase().contains(query)
            val coincideFiltro = !soloStockBajo || mat.cantidadDisponible <= mat.stockMinimo + 1e-9
            coincideBusqueda && coincideFiltro
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "inv_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text("Buscar material por nombre o unidad") },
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
                        .testTag("inventory_search_input")
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = !soloStockBajo,
                        onClick = { soloStockBajo = false },
                        label = { Text("Todos (${materiales.size})") },
                        modifier = Modifier.testTag("inventory_filter_all_chip")
                    )
                    FilterChip(
                        selected = soloStockBajo,
                        onClick = { soloStockBajo = true },
                        label = { Text("Stock bajo ($materialesBajos)") },
                        modifier = Modifier.testTag("inventory_filter_low_chip")
                    )
                    FilledTonalButton(
                        onClick = { mostrarListaCompras = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_shopping_list_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (listaCompras.isNotEmpty()) {
                                "Lista de compras (${listaCompras.size})"
                            } else {
                                "Lista de compras"
                            }
                        )
                    }
                }
            }
        }

        if (materiales.isEmpty()) {
            item(key = "inv_empty") {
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
            }
        } else if (materialesFiltrados.isEmpty()) {
            item(key = "inv_no_results") {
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
                            text = if (soloStockBajo) {
                                "No hay materiales con stock bajo que coincidan."
                            } else {
                                "Prueba con otro nombre de material."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(materialesFiltrados, key = { it.id }) { mat ->
                val esBajo = mat.cantidadDisponible <= mat.stockMinimo + 1e-9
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
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                    text = "Mín: ${formatearNumero(mat.stockMinimo)} ${mat.unidad}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Costo: $moneda${formatearNumero(mat.costoUnitario)}/${mat.unidad}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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

        item(key = "inv_new_form") {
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
                        onSeleccionarUnidad = { nuevaUnidad ->
                            unidadSeleccionada = nuevaUnidad
                            if (!stockMinEditadoManual) {
                                stockMinimoTexto = formatearNumero(stockMinimoSugerido(nuevaUnidad))
                            }
                        },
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

                    OutlinedTextField(
                        value = stockMinimoTexto,
                        onValueChange = {
                            stockMinimoTexto = it
                            stockMinEditadoManual = true
                        },
                        label = { Text("Stock mínimo de alerta ($unidadSeleccionada)") },
                        supportingText = { Text("Te avisaremos y saldrá en la lista de compras al llegar a este nivel.") },
                        suffix = { Text(unidadSeleccionada) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_material_min_stock_input")
                    )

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
                            val stockMin = parsearDecimal(stockMinimoTexto) ?: stockMinimoSugerido(unidadSeleccionada)
                            if (nombre.isBlank()) {
                                avisoForm = "Escribe el nombre del material."
                            } else if (cant == null || cant < 0.0) {
                                avisoForm = "Escribe un número válido en cantidad ($unidadSeleccionada)."
                            } else if (costo == null || costo < 0.0) {
                                avisoForm = "Escribe un costo unitario válido."
                            } else if (stockMin < 0.0) {
                                avisoForm = "El stock mínimo no puede ser negativo."
                            } else {
                                avisoForm = null
                                onAgregarMaterial(nombre, unidadSeleccionada, costo, cant, imagenUriSeleccionada, stockMin)
                                nombre = ""
                                unidadSeleccionada = "m"
                                unidadCantidadTexto = ""
                                costoTexto = ""
                                stockMinEditadoManual = false
                                stockMinimoTexto = formatearNumero(stockMinimoSugerido("m"))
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
    }

    if (mostrarListaCompras) {
        ShoppingListDialog(
            nombreTaller = nombreTaller,
            items = listaCompras,
            onCerrar = { mostrarListaCompras = false },
            onFeedback = onFeedback
        )
    }
}

