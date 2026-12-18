package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.defaultMetodosCobroConfig
import com.example.ui.PedidosSubVista
import com.example.ui.WebStoreUiState
import com.example.ui.components.PedidoPendienteCard
import com.example.ui.components.PhoneCountryCodeField
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusPendingRedContainer
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusReadyGreenContainer
import com.example.util.CountryCallingCodes
import com.example.util.ProductoMiniatura
import com.example.util.formatearNumero

@Composable
fun PedidosScreen(
    subVista: PedidosSubVista,
    onCambiarSubVista: (PedidosSubVista) -> Unit,
    nombreTaller: String,
    productos: List<ProductoEntity>,
    pedidosPendientes: List<PedidoEntity>,
    todosLosItems: List<PedidoItemEntity>,
    moneda: String,
    metodosCobro: MetodosCobroConfig = defaultMetodosCobroConfig(),
    tieneUbicacionTaller: Boolean = false,
    direccionTaller: String = "",
    esModoInvitado: Boolean,
    webStoreState: WebStoreUiState,
    onCrearPedido: (String, String, List<Pair<ProductoEntity, Int>>) -> Unit,
    onCambiarEstado: (PedidoEntity, Boolean, Boolean) -> Unit,
    onMarcarPagoNoRecibido: (PedidoEntity) -> Unit,
    onActualizarAbono: (PedidoEntity, Double) -> Unit,
    onVerDetalle: (PedidoEntity) -> Unit,
    onEditarPedido: (PedidoEntity) -> Unit,
    onAbrirNotas: (PedidoEntity) -> Unit,
    onEnviarWhatsApp: (PedidoEntity) -> Unit,
    onToggleCatalogoWeb: (Boolean) -> Unit,
    onPublicarCatalogoAhora: () -> Unit,
    onBuscarPedidosWebAhora: () -> Unit,
    onActualizarDominioWeb: (String) -> Unit,
    onAcortarEnlaceWeb: () -> Unit,
    onUsarEnlaceCompleto: () -> Unit,
    onIniciarSesionGoogle: () -> Unit,
    onAbrirConfigCobros: () -> Unit = {},
    notificacionesActivas: Boolean = true,
    onActivarNotificaciones: () -> Unit = {},
    onMensajeInfo: (String) -> Unit,
    onErrorLocal: (String) -> Unit
) {
    when (subVista) {
        PedidosSubVista.MENU -> {
            PedidosMenuPrincipal(
                cantidadPendientes = pedidosPendientes.size,
                esModoInvitado = esModoInvitado,
                catalogoWebActivo = webStoreState.catalogoActivo,
                onIrACrearPedido = { onCambiarSubVista(PedidosSubVista.CREAR) },
                onIrAPedidosPendientes = { onCambiarSubVista(PedidosSubVista.PENDIENTES) },
                onIrAPedidoWeb = { onCambiarSubVista(PedidosSubVista.PEDIDO_WEB) }
            )
        }

        PedidosSubVista.CREAR -> {
            BackHandler { onCambiarSubVista(PedidosSubVista.MENU) }
            CrearPedidoContent(
                productos = productos,
                moneda = moneda,
                onCrearPedido = onCrearPedido,
                onVolverAMenu = { onCambiarSubVista(PedidosSubVista.MENU) }
            )
        }

        PedidosSubVista.PENDIENTES -> {
            BackHandler { onCambiarSubVista(PedidosSubVista.MENU) }
            PedidosPendientesContent(
                pedidosPendientes = pedidosPendientes,
                todosLosItems = todosLosItems,
                moneda = moneda,
                onCambiarEstado = onCambiarEstado,
                onMarcarPagoNoRecibido = onMarcarPagoNoRecibido,
                onActualizarAbono = onActualizarAbono,
                onVerDetalle = onVerDetalle,
                onEditarPedido = onEditarPedido,
                onAbrirNotas = onAbrirNotas,
                onEnviarWhatsApp = onEnviarWhatsApp,
                onVolverAMenu = { onCambiarSubVista(PedidosSubVista.MENU) },
                onIrACrearPedido = { onCambiarSubVista(PedidosSubVista.CREAR) }
            )
        }

        PedidosSubVista.PEDIDO_WEB -> {
            PedidoWebScreen(
                esModoInvitado = esModoInvitado,
                nombreTaller = nombreTaller,
                productos = productos,
                moneda = moneda,
                metodosCobro = metodosCobro,
                tieneUbicacionTaller = tieneUbicacionTaller,
                direccionTaller = direccionTaller,
                webStoreState = webStoreState,
                onToggleCatalogoWeb = onToggleCatalogoWeb,
                onPublicarCatalogoAhora = onPublicarCatalogoAhora,
                onBuscarPedidosWebAhora = onBuscarPedidosWebAhora,
                onActualizarDominioWeb = onActualizarDominioWeb,
                onAcortarEnlaceWeb = onAcortarEnlaceWeb,
                onUsarEnlaceCompleto = onUsarEnlaceCompleto,
                onIniciarSesionGoogle = onIniciarSesionGoogle,
                onAbrirConfigCobros = onAbrirConfigCobros,
                notificacionesActivas = notificacionesActivas,
                onActivarNotificaciones = onActivarNotificaciones,
                onMensajeInfo = onMensajeInfo,
                onErrorLocal = onErrorLocal,
                onVolverAMenu = { onCambiarSubVista(PedidosSubVista.MENU) }
            )
        }
    }
}

@Composable
private fun PedidosMenuPrincipal(
    cantidadPendientes: Int,
    esModoInvitado: Boolean,
    catalogoWebActivo: Boolean,
    onIrACrearPedido: () -> Unit,
    onIrAPedidosPendientes: () -> Unit,
    onIrAPedidoWeb: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ElevatedCard(
            onClick = onIrACrearPedido,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 152.dp)
                .testTag("orders_menu_create_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AddShoppingCart,
                            contentDescription = "Crear pedido",
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Crear pedido",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Nuevo pedido de cliente",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        ElevatedCard(
            onClick = onIrAPedidosPendientes,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 152.dp)
                .testTag("orders_menu_pending_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(16.dp)
            ) {
                Surface(
                    color = if (cantidadPendientes > 0) {
                        StatusPendingRedContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "$cantidadPendientes",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (cantidadPendientes > 0) {
                            StatusPendingRed
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PendingActions,
                                contentDescription = "Pedidos pendientes",
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Pedidos pendientes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (cantidadPendientes == 0) {
                            "Sin pendientes"
                        } else {
                            "$cantidadPendientes por atender"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    val (etiquetaEstado, colorFondoEstado, colorTextoEstado, subtituloWeb) = when {
        esModoInvitado -> QuadWebCardState(
            etiqueta = stringResource(R.string.web_orders_status_requires_account),
            fondo = MaterialTheme.colorScheme.surfaceContainerHigh,
            texto = MaterialTheme.colorScheme.onSurfaceVariant,
            subtitulo = stringResource(R.string.web_orders_card_subtitle_guest)
        )
        catalogoWebActivo -> QuadWebCardState(
            etiqueta = stringResource(R.string.web_orders_status_active),
            fondo = StatusReadyGreenContainer,
            texto = StatusReadyGreen,
            subtitulo = stringResource(R.string.web_orders_card_subtitle_active)
        )
        else -> QuadWebCardState(
            etiqueta = stringResource(R.string.web_orders_status_inactive),
            fondo = MaterialTheme.colorScheme.secondaryContainer,
            texto = MaterialTheme.colorScheme.onSecondaryContainer,
            subtitulo = stringResource(R.string.web_orders_card_subtitle_inactive)
        )
    }

    ElevatedCard(
        onClick = onIrAPedidoWeb,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .testTag("orders_menu_web_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = stringResource(R.string.web_orders_title),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.web_orders_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = colorFondoEstado,
                        shape = CircleShape
                    ) {
                        Text(
                            text = etiquetaEstado,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorTextoEstado,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = subtituloWeb,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class QuadWebCardState(
    val etiqueta: String,
    val fondo: androidx.compose.ui.graphics.Color,
    val texto: androidx.compose.ui.graphics.Color,
    val subtitulo: String
)

@Composable
private fun CrearPedidoContent(
    productos: List<ProductoEntity>,
    moneda: String,
    onCrearPedido: (String, String, List<Pair<ProductoEntity, Int>>) -> Unit,
    onVolverAMenu: () -> Unit
) {
    var clienteNombre by remember { mutableStateOf("") }
    var paisTelefono by remember { mutableStateOf(CountryCallingCodes.defaultCountry) }
    var clienteTelefono by remember { mutableStateOf("") }
    val cantidadesCarrito = remember(productos.size) { mutableStateMapOf<Int, Int>() }
    var avisoPedido by remember { mutableStateOf<String?>(null) }

    val totalEstimado = productos.sumOf { prod ->
        (cantidadesCarrito[prod.id] ?: 0) * prod.precioVenta
    }
    val totalPiezas = cantidadesCarrito.values.sum()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onVolverAMenu,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("orders_back_to_menu_btn")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("Volver al menú")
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
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Registrar nuevo pedido",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            OutlinedTextField(
                value = clienteNombre,
                onValueChange = { clienteNombre = it },
                label = { Text("Nombre del cliente") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_client_name_input")
            )

            PhoneCountryCodeField(
                selectedCountry = paisTelefono,
                onSelectCountry = { paisTelefono = it },
                phoneNumber = clienteTelefono,
                onPhoneNumberChange = { clienteTelefono = it }
            )

            Text(
                text = "Añadir productos al pedido",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (productos.isEmpty()) {
                Text(
                    text = "Aún no tienes productos registrados. Crea uno primero en el apartado Productos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                for (prod in productos) {
                    val cantActual = cantidadesCarrito[prod.id] ?: 0
                    Surface(
                        color = if (cantActual > 0) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (cantActual > 0) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductoMiniatura(
                                imagenPath = prod.imagenPath,
                                contentDescription = prod.nombre,
                                size = 46.dp
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${prod.nombre} (${prod.genero})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$moneda${formatearNumero(prod.precioVenta)} c/u",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompactQuantityButton(
                                    icon = Icons.Rounded.Remove,
                                    contentDescription = "Quitar ${prod.nombre}",
                                    onClick = {
                                        if (cantActual > 0) cantidadesCarrito[prod.id] = cantActual - 1
                                    },
                                    modifier = Modifier.testTag("decrement_product_${prod.id}")
                                )
                                Text(
                                    text = "$cantActual",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(min = 20.dp)
                                )
                                CompactQuantityButton(
                                    icon = Icons.Rounded.Add,
                                    contentDescription = "Agregar ${prod.nombre}",
                                    onClick = { cantidadesCarrito[prod.id] = cantActual + 1 },
                                    modifier = Modifier.testTag("increment_product_${prod.id}")
                                )
                            }
                        }
                    }
                }
            }

            if (avisoPedido != null) {
                Text(
                    text = avisoPedido ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusPendingRed
                )
            }

            Button(
                onClick = {
                    val seleccion = productos.mapNotNull { p ->
                        val c = cantidadesCarrito[p.id] ?: 0
                        if (c > 0) p to c else null
                    }
                    if (seleccion.isEmpty()) {
                        avisoPedido = "Añade al menos 1 producto con el botón '+'."
                    } else {
                        avisoPedido = null
                        val telefonoFinal = CountryCallingCodes.formatearTelefonoConCodigo(
                            codigoPais = paisTelefono.code,
                            telefonoInput = clienteTelefono
                        )
                        onCrearPedido(clienteNombre, telefonoFinal, seleccion)
                        clienteNombre = ""
                        clienteTelefono = ""
                        paisTelefono = CountryCallingCodes.defaultCountry
                        cantidadesCarrito.clear()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_order_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (totalPiezas > 0) {
                        "Guardar Pedido ($totalPiezas) • $moneda${formatearNumero(totalEstimado)}"
                    } else {
                        "Guardar Pedido"
                    }
                )
            }
        }
    }
}

@Composable
private fun PedidosPendientesContent(
    pedidosPendientes: List<PedidoEntity>,
    todosLosItems: List<PedidoItemEntity>,
    moneda: String,
    onCambiarEstado: (PedidoEntity, Boolean, Boolean) -> Unit,
    onMarcarPagoNoRecibido: (PedidoEntity) -> Unit,
    onActualizarAbono: (PedidoEntity, Double) -> Unit,
    onVerDetalle: (PedidoEntity) -> Unit,
    onEditarPedido: (PedidoEntity) -> Unit,
    onAbrirNotas: (PedidoEntity) -> Unit,
    onEnviarWhatsApp: (PedidoEntity) -> Unit,
    onVolverAMenu: () -> Unit,
    onIrACrearPedido: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onVolverAMenu,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("orders_back_to_menu_btn")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("Volver al menú")
        }

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Text(
                text = "${pedidosPendientes.size} pendiente(s)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }

    if (pedidosPendientes.isEmpty()) {
        OutlinedCard(
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                    imageVector = Icons.Rounded.PendingActions,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Sin pedidos pendientes",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "No hay pedidos pendientes por preparar ni cobrar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = onIrACrearPedido,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Crear pedido")
                }
            }
        }
    } else {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                for (pedido in pedidosPendientes) {
                    val itemsPedido = todosLosItems.filter { it.pedidoId == pedido.id }
                    val resumenCantidad = itemsPedido.sumOf { it.cantidad }

                    PedidoPendienteCard(
                        pedido = pedido,
                        itemsPedido = itemsPedido,
                        resumenCantidad = resumenCantidad,
                        moneda = moneda,
                        onCambiarEstado = onCambiarEstado,
                        onMarcarPagoNoRecibido = onMarcarPagoNoRecibido,
                        onActualizarAbono = onActualizarAbono,
                        onVerDetalle = onVerDetalle,
                        onEditarPedido = onEditarPedido,
                        onAbrirNotas = onAbrirNotas,
                        onEnviarWhatsApp = onEnviarWhatsApp
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactQuantityButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(width = 36.dp, height = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(30.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
