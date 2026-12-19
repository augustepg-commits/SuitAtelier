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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.repository.AcabadoColor
import com.example.data.repository.CatalogColorOption
import com.example.data.repository.CatalogoOpcionesCatalog
import com.example.data.repository.CategoriaProducto
import com.example.data.repository.OpcionesCatalogoConfig
import com.example.util.formatearNumero
import com.example.util.parsearDecimal

private enum class TabOpcionesCatalogo(val label: String) {
    CORBATINES("Corbatines"),
    TIRANTES("Tirantes"),
    CORBATAS("Corbatas"),
    GENERAL("Público y pliegues")
}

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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OpcionesCatalogoDialog(
    opciones: OpcionesCatalogoConfig,
    moneda: String = "$",
    onToggleColor: (CategoriaProducto, String, Boolean) -> Unit,
    onSetTodosColores: (CategoriaProducto, Boolean) -> Unit,
    onToggleGenero: (String, Boolean) -> Unit,
    onTogglePliegue: (String, Boolean) -> Unit,
    onGuardarPrecioCategoriaGenero: (CategoriaProducto, String, Double?) -> Unit = { _, _, _ -> },
    onCerrar: () -> Unit
) {
    var tabActual by rememberSaveable { mutableStateOf(TabOpcionesCatalogo.CORBATINES) }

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
                            Text("Colores y opciones")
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
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Activa o desactiva solo los colores, públicos y pliegues disponibles. Tus clientes solo verán las opciones encendidas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TabOpcionesCatalogo.entries.forEach { tab ->
                                val countLabel = when (tab) {
                                    TabOpcionesCatalogo.CORBATINES -> " (${opciones.coloresCorbatines.size})"
                                    TabOpcionesCatalogo.TIRANTES -> " (${opciones.coloresTirantes.size})"
                                    TabOpcionesCatalogo.CORBATAS -> " (${opciones.coloresCorbatas.size})"
                                    TabOpcionesCatalogo.GENERAL -> ""
                                }
                                FilterChip(
                                    selected = tabActual == tab,
                                    onClick = { tabActual = tab },
                                    label = { Text("${tab.label}$countLabel") },
                                    modifier = Modifier.testTag("catalog_options_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                when (tabActual) {
                    TabOpcionesCatalogo.CORBATINES -> ListaColoresPorCategoria(
                        categoria = CategoriaProducto.CORBATINES,
                        opciones = opciones,
                        moneda = moneda,
                        activos = opciones.coloresCorbatines,
                        onToggleColor = onToggleColor,
                        onSetTodos = onSetTodosColores,
                        onGuardarPrecio = onGuardarPrecioCategoriaGenero
                    )
                    TabOpcionesCatalogo.TIRANTES -> ListaColoresPorCategoria(
                        categoria = CategoriaProducto.TIRANTES,
                        opciones = opciones,
                        moneda = moneda,
                        activos = opciones.coloresTirantes,
                        onToggleColor = onToggleColor,
                        onSetTodos = onSetTodosColores,
                        onGuardarPrecio = onGuardarPrecioCategoriaGenero
                    )
                    TabOpcionesCatalogo.CORBATAS -> ListaColoresPorCategoria(
                        categoria = CategoriaProducto.CORBATAS,
                        opciones = opciones,
                        moneda = moneda,
                        activos = opciones.coloresCorbatas,
                        onToggleColor = onToggleColor,
                        onSetTodos = onSetTodosColores,
                        onGuardarPrecio = onGuardarPrecioCategoriaGenero
                    )
                    TabOpcionesCatalogo.GENERAL -> ListaGenerosYPliegues(
                        opciones = opciones,
                        onToggleGenero = onToggleGenero,
                        onTogglePliegue = onTogglePliegue
                    )
                }
            }
        }
    }
}

@Composable
private fun PreciosPorPublicoCard(
    categoria: CategoriaProducto,
    opciones: OpcionesCatalogoConfig,
    moneda: String,
    onGuardarPrecio: (CategoriaProducto, String, Double?) -> Unit
) {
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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AttachMoney,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Precios por público (${categoria.label})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Define un precio distinto para Caballero, Dama, Niño o Niña. Si lo dejas vacío, se usa el precio base del producto.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val filas = CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.chunked(2)
            filas.forEach { par ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    par.forEach { genero ->
                        val valorActual = opciones.obtenerPrecioOverride(categoria, genero)
                        var texto by remember(categoria.key, genero) {
                            mutableStateOf(valorActual?.let { formatearNumero(it) }.orEmpty())
                        }
                        val habilitado = genero in opciones.generosActivos
                        OutlinedTextField(
                            value = texto,
                            onValueChange = { nuevo ->
                                texto = nuevo
                                val parsed = parsearDecimal(nuevo)
                                onGuardarPrecio(
                                    categoria,
                                    genero,
                                    if (parsed != null && parsed > 0.0) parsed else null
                                )
                            },
                            label = {
                                Text(if (habilitado) genero else "$genero (oculto)")
                            },
                            placeholder = { Text("Base") },
                            prefix = { Text(moneda) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("price_${categoria.key}_${genero.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListaColoresPorCategoria(
    categoria: CategoriaProducto,
    opciones: OpcionesCatalogoConfig,
    moneda: String,
    activos: Set<String>,
    onToggleColor: (CategoriaProducto, String, Boolean) -> Unit,
    onSetTodos: (CategoriaProducto, Boolean) -> Unit,
    onGuardarPrecio: (CategoriaProducto, String, Double?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "precios_${categoria.key}") {
            PreciosPorPublicoCard(
                categoria = categoria,
                opciones = opciones,
                moneda = moneda,
                onGuardarPrecio = onGuardarPrecio
            )
        }
        item(key = "acciones_${categoria.key}") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${activos.size} de ${CatalogoOpcionesCatalog.PALETA_COLORES.size} colores activos",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { onSetTodos(categoria, true) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("enable_all_colors_${categoria.key}")
                    ) {
                        Text("Activar todos")
                    }
                    TextButton(
                        onClick = { onSetTodos(categoria, false) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("disable_all_colors_${categoria.key}")
                    ) {
                        Text("Ninguno")
                    }
                }
            }
        }

        AcabadoColor.entries.forEach { acabado ->
            val coloresAcabado = CatalogoOpcionesCatalog.coloresPorAcabado(acabado)
            val activosAcabado = coloresAcabado.count { it.id in activos }
            item(key = "header_${categoria.key}_${acabado.key}") {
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

            items(coloresAcabado, key = { "${categoria.key}_${it.id}" }) { colorOpt ->
                val estaActivo = colorOpt.id in activos
                ColorToggleRow(
                    colorOpt = colorOpt,
                    activo = estaActivo,
                    categoriaKey = categoria.key,
                    onToggle = { nuevo -> onToggleColor(categoria, colorOpt.id, nuevo) }
                )
            }
        }
    }
}

@Composable
private fun ColorToggleRow(
    colorOpt: CatalogColorOption,
    activo: Boolean,
    categoriaKey: String,
    onToggle: (Boolean) -> Unit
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
                    Text(
                        text = if (activo) "${colorOpt.acabado.label} • Disponible" else "${colorOpt.acabado.label} • Oculto",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun ListaGenerosYPliegues(
    opciones: OpcionesCatalogoConfig,
    onToggleGenero: (String, Boolean) -> Unit,
    onTogglePliegue: (String, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "section_generos_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Público disponible",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Elige si tienes disponible para caballero, dama, niño o niña.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(CatalogoOpcionesCatalog.GENEROS_DISPONIBLES, key = { "gen_$it" }) { genero ->
            val activo = genero in opciones.generosActivos
            OptionToggleCard(
                titulo = genero,
                subtitulo = if (activo) "Visible para pedidos" else "Oculto por ahora",
                activo = activo,
                tag = "toggle_gender_${genero.lowercase()}",
                onToggle = { onToggleGenero(genero, it) }
            )
        }

        item(key = "section_pliegues_header") {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Pliegues de corbatines",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Activa si ofreces corbatín de 1 pliegue, 2 pliegues o ambos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES, key = { "pli_$it" }) { pliegue ->
            val activo = pliegue in opciones.plieguesActivos
            OptionToggleCard(
                titulo = "Corbatín de $pliegue",
                subtitulo = if (activo) "Visible al pedir corbatines" else "Oculto por ahora",
                activo = activo,
                tag = "toggle_pleat_${pliegue.replace(" ", "_")}",
                onToggle = { onTogglePliegue(pliegue, it) }
            )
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
