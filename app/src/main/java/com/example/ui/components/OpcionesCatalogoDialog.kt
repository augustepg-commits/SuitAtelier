package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.ProductoEntity
import com.example.data.local.RecetaItemEntity
import com.example.data.repository.AcabadoColor
import com.example.data.repository.CatalogColorOption
import com.example.data.repository.CatalogoOpcionesCatalog
import com.example.data.repository.CategoriaProducto
import com.example.data.repository.OpcionesCatalogoConfig
import com.example.data.repository.detectarCategoriaProducto
import com.example.util.ProductoMiniatura
import com.example.util.formatearNumero
import com.example.util.parsearDecimal

fun parseHexColor(hex: String): Color {
    val clean = hex.trim().removePrefix("#")
    return runCatching {
        when (clean.length) {
            6 -> Color(android.graphics.Color.parseColor("#$clean"))
            8 -> Color(android.graphics.Color.parseColor("#$clean"))
            else -> Color.Gray
        }
    }.getOrDefault(Color.Gray)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpcionesCatalogoDialog(
    opciones: OpcionesCatalogoConfig,
    productos: List<ProductoEntity> = emptyList(),
    recetas: List<RecetaItemEntity> = emptyList(),
    moneda: String = "$",
    onToggleColorProducto: (ProductoEntity, String, Boolean) -> Unit = { _, _, _ -> },
    onSetTodosColoresProducto: (ProductoEntity, Boolean) -> Unit = { _, _ -> },
    onToggleGeneroProducto: (ProductoEntity, String, Boolean) -> Unit = { _, _, _ -> },
    onTogglePliegueProducto: (ProductoEntity, String, Boolean) -> Unit = { _, _, _ -> },
    onActualizarPrecioBaseProducto: (ProductoEntity, Double) -> Unit = { _, _ -> },
    onGuardarPrecioProductoGenero: (Int, String, Double?) -> Unit = { _, _, _ -> },
    onRestablecerOpcionesProducto: (ProductoEntity) -> Unit = {},
    onAgregarColorPersonalizado: (
        nombre: String,
        acabado: AcabadoColor,
        hex: String,
        productoActivar: ProductoEntity?,
        activarEnTodasCategorias: Boolean
    ) -> String? = { _, _, _, _, _ -> null },
    onEliminarColorPersonalizado: (String) -> Unit = {},
    onCerrar: () -> Unit
) {
    val recetaPorProducto = remember(recetas) { recetas.groupBy { it.productoId } }
    val productosConReceta = remember(productos, recetaPorProducto) {
        productos.filter { (recetaPorProducto[it.id]?.size ?: 0) > 0 }
    }

    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("Colores y opciones por receta")
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onCerrar,
                            modifier = Modifier.testTag("catalog_options_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar colores y opciones"
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Escoge una receta para configurar su precio, público disponible y colores. Cada cambio y cada nueva receta se sincroniza con tu sitio web.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                HorizontalDivider()

                ConfiguracionPorReceta(
                    productosConReceta = productosConReceta,
                    recetaPorProducto = recetaPorProducto,
                    opciones = opciones,
                    moneda = moneda,
                    onToggleColorProducto = onToggleColorProducto,
                    onSetTodosColoresProducto = onSetTodosColoresProducto,
                    onToggleGeneroProducto = onToggleGeneroProducto,
                    onTogglePliegueProducto = onTogglePliegueProducto,
                    onActualizarPrecioBaseProducto = onActualizarPrecioBaseProducto,
                    onGuardarPrecioProductoGenero = onGuardarPrecioProductoGenero,
                    onRestablecerOpcionesProducto = onRestablecerOpcionesProducto,
                    onAgregarColorPersonalizado = onAgregarColorPersonalizado,
                    onEliminarColorPersonalizado = onEliminarColorPersonalizado
                )
            }
        }
    }
}

@Composable
private fun ConfiguracionPorReceta(
    productosConReceta: List<ProductoEntity>,
    recetaPorProducto: Map<Int, List<RecetaItemEntity>>,
    opciones: OpcionesCatalogoConfig,
    moneda: String,
    onToggleColorProducto: (ProductoEntity, String, Boolean) -> Unit,
    onSetTodosColoresProducto: (ProductoEntity, Boolean) -> Unit,
    onToggleGeneroProducto: (ProductoEntity, String, Boolean) -> Unit,
    onTogglePliegueProducto: (ProductoEntity, String, Boolean) -> Unit,
    onActualizarPrecioBaseProducto: (ProductoEntity, Double) -> Unit,
    onGuardarPrecioProductoGenero: (Int, String, Double?) -> Unit,
    onRestablecerOpcionesProducto: (ProductoEntity) -> Unit,
    onAgregarColorPersonalizado: (
        nombre: String,
        acabado: AcabadoColor,
        hex: String,
        productoActivar: ProductoEntity?,
        activarEnTodasCategorias: Boolean
    ) -> String?,
    onEliminarColorPersonalizado: (String) -> Unit
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    var productoSeleccionadoId by rememberSaveable {
        mutableIntStateOf(productosConReceta.firstOrNull()?.id ?: -1)
    }
    var resetEpoch by rememberSaveable { mutableIntStateOf(0) }
    var mostrarAgregarColor by rememberSaveable { mutableStateOf(false) }
    var colorAEliminar by remember { mutableStateOf<CatalogColorOption?>(null) }

    val productosFiltrados = remember(productosConReceta, busqueda) {
        val q = busqueda.trim().lowercase()
        if (q.isEmpty()) productosConReceta
        else productosConReceta.filter {
            it.nombre.lowercase().contains(q) || it.genero.lowercase().contains(q)
        }
    }

    val productoSeleccionado = remember(productosConReceta, productosFiltrados, productoSeleccionadoId) {
        productosConReceta.firstOrNull { it.id == productoSeleccionadoId }
            ?: productosFiltrados.firstOrNull()
            ?: productosConReceta.firstOrNull()
    }

    if (productosConReceta.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checkroom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "Sin artículos con receta creada",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Crea un producto con su receta en la pestaña Productos para configurar aquí su precio, colores y el público disponible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    val prod = productoSeleccionado ?: return
    val coloresActivosIds = opciones.idsColoresActivosParaProducto(prod)
    val generosActivosIds = opciones.idsGenerosActivosParaProducto(prod)
    val plieguesActivosIds = opciones.idsPlieguesActivosParaProducto(prod)
    val tieneCustom = opciones.tieneOpcionesPersonalizadas(prod.id)
    val categoriaDetectada = remember(prod.nombre) { detectarCategoriaProducto(prod.nombre) }
    val mostrarPliegues = categoriaDetectada == CategoriaProducto.CORBATINES ||
        opciones.overridePara(prod.id)?.pliegues != null
    val cantidadMateriales = recetaPorProducto[prod.id]?.size ?: 0

    var precioBaseInput by remember(prod.id, resetEpoch) {
        mutableStateOf(formatearNumero(prod.precioVenta))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "recipe_selector_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. Escoge una receta (${productosConReceta.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (productosConReceta.size > 4) {
                    OutlinedTextField(
                        value = busqueda,
                        onValueChange = { busqueda = it },
                        placeholder = { Text("Buscar artículo con receta") },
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
                            .testTag("recipe_options_search_input")
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(productosFiltrados, key = { "selector_${it.id}" }) { item ->
                        val seleccionado = item.id == prod.id
                        val personalizado = opciones.tieneOpcionesPersonalizadas(item.id)
                        val colsCount = opciones.idsColoresActivosParaProducto(item).size
                        val gensCount = opciones.idsGenerosActivosParaProducto(item).size
                        OutlinedCard(
                            onClick = { productoSeleccionadoId = item.id },
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = if (seleccionado) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            ),
                            border = BorderStroke(
                                width = if (seleccionado) 1.5.dp else 1.dp,
                                color = if (seleccionado) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .widthIn(min = 175.dp, max = 230.dp)
                                .heightIn(min = 68.dp)
                                .testTag("select_recipe_card_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProductoMiniatura(
                                    imagenPath = item.imagenPath,
                                    contentDescription = item.nombre,
                                    size = 38.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.nombre,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$moneda${formatearNumero(item.precioVenta)} • $colsCount col • $gensCount púb",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (personalizado) "Personalizado" else "Predeterminado",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (personalizado) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "recipe_active_summary_${prod.id}") {
            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProductoMiniatura(
                            imagenPath = prod.imagenPath,
                            contentDescription = prod.nombre,
                            size = 46.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = prod.nombre,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$cantidadMateriales material(es) en receta • ${if (tieneCustom) "Opciones personalizadas" else "Opciones predeterminadas"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (tieneCustom) {
                            OutlinedButton(
                                onClick = {
                                    onRestablecerOpcionesProducto(prod)
                                    resetEpoch += 1
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("reset_recipe_options_${prod.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Restablecer")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = precioBaseInput,
                        onValueChange = { nuevo ->
                            precioBaseInput = nuevo
                            val parsed = parsearDecimal(nuevo)
                            if (parsed != null && parsed > 0.0) {
                                onActualizarPrecioBaseProducto(prod, parsed)
                            }
                        },
                        label = { Text("Precio base de esta receta") },
                        prefix = { Text(moneda) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recipe_base_price_${prod.id}")
                    )
                }
            }
        }

        item(key = "recipe_genders_header_${prod.id}") {
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "2. Público y precio por público",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Activa los públicos disponibles para esta receta y, si lo deseas, ajusta un precio diferente para cada uno.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(CatalogoOpcionesCatalog.GENEROS_DISPONIBLES, key = { "rec_${prod.id}_gen_$it" }) { genero ->
            val activo = genero in generosActivosIds
            val precioDirecto = opciones.obtenerPrecioDirectoProducto(prod.id, genero)
            val precioHeredado = categoriaDetectada?.let { opciones.obtenerPrecioOverride(it, genero) }
            val placeholderTexto = if (precioHeredado != null) {
                "Predet. ($moneda${formatearNumero(precioHeredado)})"
            } else {
                "Base ($moneda${formatearNumero(prod.precioVenta)})"
            }
            var precioInput by remember(prod.id, genero, resetEpoch) {
                mutableStateOf(precioDirecto?.let { formatearNumero(it) }.orEmpty())
            }

            OutlinedCard(
                colors = CardDefaults.outlinedCardColors(
                    containerColor = if (activo) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    }
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (activo) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleGeneroProducto(prod, genero, !activo) }
                    .testTag("recipe_gender_toggle_${prod.id}_${genero.lowercase()}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = genero,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (activo) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Text(
                                text = if (activo) "Visible en web y pedidos" else "Oculto para esta receta",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = activo,
                            onCheckedChange = { onToggleGeneroProducto(prod, genero, it) }
                        )
                    }
                    if (activo) {
                        OutlinedTextField(
                            value = precioInput,
                            onValueChange = { nuevo ->
                                precioInput = nuevo
                                val parsed = parsearDecimal(nuevo)
                                onGuardarPrecioProductoGenero(
                                    prod.id,
                                    genero,
                                    if (parsed != null && parsed > 0.0) parsed else null
                                )
                            },
                            label = { Text("Precio para $genero (opcional)") },
                            placeholder = { Text(placeholderTexto) },
                            prefix = { Text(moneda) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recipe_price_${prod.id}_${genero.lowercase()}")
                        )
                    }
                }
            }
        }

        if (mostrarPliegues) {
            item(key = "recipe_pleats_header_${prod.id}") {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Pliegues disponibles",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Elige si ofreces este corbatín en 1 pliegue, 2 pliegues o ambos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES, key = { "rec_${prod.id}_pli_$it" }) { pliegue ->
                val activo = pliegue in plieguesActivosIds
                OptionToggleCard(
                    titulo = "Corbatín de $pliegue",
                    subtitulo = if (activo) "Visible al pedir esta receta" else "Oculto por ahora",
                    activo = activo,
                    tag = "recipe_pleat_toggle_${prod.id}_${pliegue.replace(" ", "_")}",
                    onToggle = { onTogglePliegueProducto(prod, pliegue, it) }
                )
            }
        }

        item(key = "recipe_colors_actions_${prod.id}") {
            Column(
                modifier = Modifier.padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "3. Colores disponibles",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = { mostrarAgregarColor = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("recipe_add_custom_color_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Agregar color")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val totalColores = opciones.todosLosColores().size
                    val customCount = opciones.coloresPersonalizados.size
                    val sufijoCustom = if (customCount > 0) " ($customCount propio${if (customCount == 1) "" else "s"})" else ""
                    Text(
                        text = "${coloresActivosIds.size} de $totalColores activos$sufijoCustom",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = { onSetTodosColoresProducto(prod, true) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("recipe_enable_all_colors_${prod.id}")
                        ) {
                            Text("Todos")
                        }
                        TextButton(
                            onClick = { onSetTodosColoresProducto(prod, false) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("recipe_disable_all_colors_${prod.id}")
                        ) {
                            Text("Ninguno")
                        }
                    }
                }
            }
        }

        AcabadoColor.entries.forEach { acabado ->
            val coloresAcabado = opciones.coloresPorAcabado(acabado)
            val activosAcabado = coloresAcabado.count { it.id in coloresActivosIds }
            item(key = "rec_${prod.id}_header_${acabado.key}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = acabado.label.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$activosAcabado / ${coloresAcabado.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(coloresAcabado, key = { "rec_${prod.id}_${it.id}" }) { colorOpt ->
                val estaActivo = colorOpt.id in coloresActivosIds
                ColorToggleRow(
                    colorOpt = colorOpt,
                    activo = estaActivo,
                    categoriaKey = "rec_${prod.id}",
                    onToggle = { nuevo -> onToggleColorProducto(prod, colorOpt.id, nuevo) },
                    onDeleteCustom = if (colorOpt.esPersonalizado) {
                        { colorAEliminar = colorOpt }
                    } else null
                )
            }
        }
    }

    if (mostrarAgregarColor) {
        DialogoAgregarColor(
            nombreProductoActivo = prod.nombre,
            onAgregar = { nombre, acabado, hex, activarEnTodas ->
                onAgregarColorPersonalizado(nombre, acabado, hex, prod, activarEnTodas)
            },
            onCerrar = { mostrarAgregarColor = false }
        )
    }

    val targetEliminar = colorAEliminar
    if (targetEliminar != null) {
        AlertDialog(
            onDismissRequest = { colorAEliminar = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("¿Eliminar \"${targetEliminar.nombre}\"?") },
            text = {
                Text(
                    "Se quitará este color personalizado del catálogo y de todas las recetas en la app y en tu sitio web."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEliminarColorPersonalizado(targetEliminar.id)
                        colorAEliminar = null
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_delete_custom_color_btn")
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { colorAEliminar = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ColorToggleRow(
    colorOpt: CatalogColorOption,
    activo: Boolean,
    categoriaKey: String,
    onToggle: (Boolean) -> Unit,
    onDeleteCustom: (() -> Unit)? = null
) {
    val swatchColor = parseHexColor(colorOpt.hex)
    val esMuyClaro = swatchColor.luminance() > 0.85f
    val borderColor = if (esMuyClaro) {
        MaterialTheme.colorScheme.outline
    } else {
        Color.Black.copy(alpha = 0.14f)
    }

    OutlinedCard(
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (activo) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (activo) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!activo) }
            .testTag("color_toggle_${categoriaKey}_${colorOpt.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(swatchColor.copy(alpha = if (activo) 1f else 0.35f))
                        .border(1.dp, borderColor, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (activo) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (swatchColor.luminance() > 0.55f) Color(0xFF1F1A17) else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = colorOpt.nombre,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (activo) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (activo) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    val etiquetaOrigen = if (colorOpt.esPersonalizado) " • Propio" else ""
                    val etiquetaEstado = if (activo) "Disponible" else "Oculto"
                    Text(
                        text = "${colorOpt.acabado.label}$etiquetaOrigen • $etiquetaEstado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDeleteCustom != null) {
                    IconButton(
                        onClick = onDeleteCustom,
                        modifier = Modifier.testTag("delete_custom_color_${colorOpt.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar color ${colorOpt.nombre}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Switch(
                    checked = activo,
                    onCheckedChange = onToggle
                )
            }
        }
    }
}

@Composable
private fun OptionToggleCard(
    titulo: String,
    subtitulo: String,
    activo: Boolean,
    tag: String,
    onToggle: (Boolean) -> Unit
) {
    OutlinedCard(
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (activo) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (activo) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!activo) }
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (activo) FontWeight.SemiBold else FontWeight.Normal
                )
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = activo,
                onCheckedChange = onToggle
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchChip(
    colorOpt: CatalogColorOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatchColor = parseHexColor(colorOpt.hex)
    val esMuyClaro = swatchColor.luminance() > 0.85f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                        width = 1.dp,
                        color = if (esMuyClaro) MaterialTheme.colorScheme.outline else Color.Black.copy(alpha = 0.16f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (swatchColor.luminance() > 0.55f) Color(0xFF1F1A17) else Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Text(
                text = colorOpt.nombre,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
