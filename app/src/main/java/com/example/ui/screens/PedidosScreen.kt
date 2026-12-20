package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.local.ManualOrderLineInput
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.repository.CategoriaProducto
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.OpcionesCatalogoConfig
import com.example.data.repository.defaultMetodosCobroConfig
import com.example.data.repository.defaultOpcionesCatalogoConfig
import com.example.data.repository.detectarCategoriaProducto
import com.example.ui.PedidosSubVista
import com.example.ui.WebStoreUiState
import com.example.ui.components.ColorSwatchChip
import com.example.ui.components.PedidoPendienteCard
import com.example.ui.components.PhoneCountryCodeField
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusPendingRedContainer
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusReadyGreenContainer
import com.example.util.CountryCallingCodes
import com.example.util.EstadoFechaEntrega
import com.example.util.EtapaProduccion
import com.example.util.ProductoMiniatura
import com.example.util.evaluarUrgenciaEntrega
import com.example.util.formatearFechaCorta
import com.example.util.formatearNumero
import com.example.util.normalizarFechaDatePickerUtcALocal
import com.example.util.parsearDecimal

private enum class FiltroPendientes(val label: String) {
    TODOS("Todos"),
    URGENTES("Urgentes"),
    SIN_PAGO("Sin pago"),
    ABONADO("Abonado"),
    PAGADO("Pagado"),
    LISTOS("Listos")
}

@Composable
fun PedidosScreen(
    subVista: PedidosSubVista,
    onCambiarSubVista: (PedidosSubVista) -> Unit,
    nombreTaller: String,
    productos: List<ProductoEntity>,
    pedidosPendientes: List<PedidoEntity>,
    ventasConcretadas: List<PedidoEntity> = emptyList(),
    todosLosItems: List<PedidoItemEntity>,
    itemsPorPedido: Map<Int, List<PedidoItemEntity>> = emptyMap(),
    moneda: String,
    metodosCobro: MetodosCobroConfig = defaultMetodosCobroConfig(),
    opcionesCatalogo: OpcionesCatalogoConfig = defaultOpcionesCatalogoConfig(),
    tieneUbicacionTaller: Boolean = false,
    direccionTaller: String = "",
    esModoInvitado: Boolean,
    webStoreState: WebStoreUiState,
    onCrearPedidoManual: (
        clienteNombre: String,
        clienteTelefono: String,
        items: List<ManualOrderLineInput>,
        notas: String,
        fechaEntregaMillis: Long?,
        metodoEntrega: String,
        direccionEntrega: String,
        montoAbonado: Double,
        pagoRecibido: Boolean,
        descuentoMonto: Double,
        onSuccess: () -> Unit
    ) -> Unit,
    onCambiarEstado: (PedidoEntity, Boolean, Boolean) -> Unit,
    onCambiarEtapa: (PedidoEntity, EtapaProduccion) -> Unit,
    onActualizarFechaEntrega: (PedidoEntity, Long?) -> Unit,
    onMarcarPagoNoRecibido: (PedidoEntity) -> Unit,
    onActualizarAbono: (PedidoEntity, Double) -> Unit,
    onVerDetalle: (PedidoEntity) -> Unit,
    onEditarPedido: (PedidoEntity) -> Unit,
    onEliminarPedido: (PedidoEntity) -> Unit,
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
    onAbrirOpcionesCatalogo: () -> Unit = {},
    notificacionesActivas: Boolean = true,
    onActivarNotificaciones: () -> Unit = {},
    onMensajeInfo: (String) -> Unit,
    onErrorLocal: (String) -> Unit
) {
    when (subVista) {
        PedidosSubVista.MENU -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PedidosMenuPrincipal(
                    cantidadPendientes = pedidosPendientes.size,
                    esModoInvitado = esModoInvitado,
                    catalogoWebActivo = webStoreState.catalogoActivo,
                    onIrACrearPedido = { onCambiarSubVista(PedidosSubVista.CREAR) },
                    onIrAPedidosPendientes = { onCambiarSubVista(PedidosSubVista.PENDIENTES) },
                    onIrAPedidoWeb = { onCambiarSubVista(PedidosSubVista.PEDIDO_WEB) }
                )
            }
        }

        PedidosSubVista.CREAR -> {
            BackHandler { onCambiarSubVista(PedidosSubVista.PENDIENTES) }
            val clientesRecientes = remember(pedidosPendientes, ventasConcretadas) {
                (pedidosPendientes + ventasConcretadas)
                    .filter { it.clienteNombre.isNotBlank() && it.clienteNombre != "Cliente sin nombre" }
                    .distinctBy { it.clienteNombre.trim().lowercase() }
                    .take(25)
                    .map { it.clienteNombre to it.clienteTelefono }
            }
            CrearPedidoContent(
                productos = productos,
                clientesRecientes = clientesRecientes,
                moneda = moneda,
                opcionesCatalogo = opcionesCatalogo,
                onCrearPedidoManual = onCrearPedidoManual,
                onVolverAPendientes = { onCambiarSubVista(PedidosSubVista.PENDIENTES) }
            )
        }

        PedidosSubVista.PENDIENTES -> {
            PedidosPendientesContent(
                pedidosPendientes = pedidosPendientes,
                todosLosItems = todosLosItems,
                itemsPorPedido = itemsPorPedido,
                productos = productos,
                coloresPersonalizados = opcionesCatalogo.coloresPersonalizados,
                moneda = moneda,
                onCambiarEstado = onCambiarEstado,
                onCambiarEtapa = onCambiarEtapa,
                onActualizarFechaEntrega = onActualizarFechaEntrega,
                onMarcarPagoNoRecibido = onMarcarPagoNoRecibido,
                onActualizarAbono = onActualizarAbono,
                onVerDetalle = onVerDetalle,
                onEditarPedido = onEditarPedido,
                onEliminarPedido = onEliminarPedido,
                onAbrirNotas = onAbrirNotas,
                onEnviarWhatsApp = onEnviarWhatsApp,
                onIrACrearPedido = { onCambiarSubVista(PedidosSubVista.CREAR) },
                onIrAPedidoWeb = { onCambiarSubVista(PedidosSubVista.PEDIDO_WEB) }
            )
        }

        PedidosSubVista.PEDIDO_WEB -> {
            BackHandler { onCambiarSubVista(PedidosSubVista.PENDIENTES) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                    onAbrirOpcionesCatalogo = onAbrirOpcionesCatalogo,
                    notificacionesActivas = notificacionesActivas,
                    onActivarNotificaciones = onActivarNotificaciones,
                    onMensajeInfo = onMensajeInfo,
                    onErrorLocal = onErrorLocal,
                    onVolverAMenu = { onCambiarSubVista(PedidosSubVista.PENDIENTES) }
                )
            }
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
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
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
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                    color = if (cantidadPendientes > 0) StatusPendingRedContainer else MaterialTheme.colorScheme.secondaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "$cantidadPendientes",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (cantidadPendientes > 0) StatusPendingRed else MaterialTheme.colorScheme.onSecondaryContainer,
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
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                    Surface(color = colorFondoEstado, shape = CircleShape) {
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CrearPedidoContent(
    productos: List<ProductoEntity>,
    clientesRecientes: List<Pair<String, String>>,
    moneda: String,
    opcionesCatalogo: OpcionesCatalogoConfig,
    onCrearPedidoManual: (
        clienteNombre: String,
        clienteTelefono: String,
        items: List<ManualOrderLineInput>,
        notas: String,
        fechaEntregaMillis: Long?,
        metodoEntrega: String,
        direccionEntrega: String,
        montoAbonado: Double,
        pagoRecibido: Boolean,
        descuentoMonto: Double,
        onSuccess: () -> Unit
    ) -> Unit,
    onVolverAPendientes: () -> Unit
) {
    var clienteNombre by remember { mutableStateOf("") }
    var paisTelefono by remember { mutableStateOf(CountryCallingCodes.defaultCountry) }
    var clienteTelefono by remember { mutableStateOf("") }
    var notas by remember { mutableStateOf("") }
    var fechaEntregaMillis by remember { mutableStateOf<Long?>(null) }
    var mostrarDatePicker by remember { mutableStateOf(false) }
    var metodoEntrega by remember { mutableStateOf("retiro") }
    var direccionEntrega by remember { mutableStateOf("") }
    var modalidadPago by remember { mutableStateOf("sin_pago") } // sin_pago, abono, completo
    var abonoTexto by remember { mutableStateOf("") }
    var descuentoTexto by remember { mutableStateOf("") }
    var descuentoEsPorcentaje by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }

    val cantidadesCarrito = remember(productos.size) { mutableStateMapOf<Int, Int>() }
    val variantesCarrito = remember(productos.size) { mutableStateMapOf<Int, String>() }
    val colorSeleccionadoCarrito = remember(productos.size) { mutableStateMapOf<Int, String>() }
    val generoSeleccionadoCarrito = remember(productos.size) { mutableStateMapOf<Int, String>() }
    val pliegueSeleccionadoCarrito = remember(productos.size) { mutableStateMapOf<Int, String>() }
    var avisoPedido by remember { mutableStateOf<String?>(null) }

    val sugerenciasClientes = remember(clienteNombre, clientesRecientes) {
        val q = clienteNombre.trim().lowercase()
        if (q.length < 2) emptyList()
        else clientesRecientes.filter {
            it.first.lowercase().contains(q) && !it.first.equals(clienteNombre.trim(), ignoreCase = true)
        }.take(4)
    }

    val precioEfectivo: (ProductoEntity) -> Double = { prod ->
        val genSel = generoSeleccionadoCarrito[prod.id].orEmpty()
        opcionesCatalogo.resolverPrecioProductoEspecifico(prod, genSel)
    }
    val subtotal = productos.sumOf { prod ->
        (cantidadesCarrito[prod.id] ?: 0) * precioEfectivo(prod)
    }
    val valorDescuentoInput = parsearDecimal(descuentoTexto) ?: 0.0
    val descuentoMonto = if (descuentoEsPorcentaje) {
        (subtotal * (valorDescuentoInput.coerceIn(0.0, 100.0) / 100.0))
    } else {
        valorDescuentoInput.coerceIn(0.0, subtotal)
    }
    val totalEstimado = (subtotal - descuentoMonto).coerceAtLeast(0.0)
    val totalPiezas = cantidadesCarrito.values.sum()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(
            onClick = onVolverAPendientes,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("orders_back_to_pending_btn")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("Volver a pendientes")
        }

        ElevatedCard(
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Registrar nuevo pedido", style = MaterialTheme.typography.headlineSmall)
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

                if (sugerenciasClientes.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        sugerenciasClientes.forEach { (nombreSug, telSug) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    clienteNombre = nombreSug
                                    if (clienteTelefono.isBlank() && telSug != "Sin teléfono") {
                                        val soloDigitos = telSug.filter { it.isDigit() }
                                        clienteTelefono = if (soloDigitos.startsWith("58") && soloDigitos.length > 9) {
                                            soloDigitos.removePrefix("58")
                                        } else {
                                            telSug
                                        }
                                    }
                                },
                                label = { Text(nombreSug, maxLines = 1) }
                            )
                        }
                    }
                }

                PhoneCountryCodeField(
                    selectedCountry = paisTelefono,
                    onSelectCountry = { paisTelefono = it },
                    phoneNumber = clienteTelefono,
                    onPhoneNumberChange = { clienteTelefono = it }
                )

                Text(
                    text = "Añadir productos y variantes",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (productos.isEmpty()) {
                    Text(
                        text = "Aún no tienes productos registrados. Crea uno primero en la pestaña Productos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    for (prod in productos) {
                        val cantActual = cantidadesCarrito[prod.id] ?: 0
                        val varianteActual = variantesCarrito[prod.id].orEmpty()
                        Surface(
                            color = if (cantActual > 0) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (cantActual > 0) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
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
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        val generosProdResumen = opcionesCatalogo.generosHabilitadosParaProducto(prod)
                                        val tituloProd = if (com.example.data.repository.esGeneroVarios(prod.genero) ||
                                            opcionesCatalogo.tieneOpcionesPersonalizadas(prod.id)
                                        ) {
                                            if (generosProdResumen.isNotEmpty() && generosProdResumen.size <= 2) {
                                                "${prod.nombre} (${generosProdResumen.joinToString(", ")})"
                                            } else {
                                                prod.nombre
                                            }
                                        } else {
                                            "${prod.nombre} (${prod.genero})"
                                        }
                                        Text(
                                            text = tituloProd,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val precioUnitarioMostrar = precioEfectivo(prod)
                                        val genOverrideActivo = remember(prod, generoSeleccionadoCarrito[prod.id], opcionesCatalogo) {
                                            val genSel = generoSeleccionadoCarrito[prod.id].orEmpty().ifBlank {
                                                if (com.example.data.repository.esGeneroVarios(prod.genero)) "" else prod.genero
                                            }
                                            if (genSel.isNotBlank() && opcionesCatalogo.obtenerPrecioOverrideProducto(prod, genSel) != null) {
                                                genSel
                                            } else {
                                                null
                                            }
                                        }
                                        Text(
                                            text = if (genOverrideActivo != null) {
                                                "$moneda${formatearNumero(precioUnitarioMostrar)} c/u • $genOverrideActivo"
                                            } else {
                                                "$moneda${formatearNumero(precioUnitarioMostrar)} c/u"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (genOverrideActivo != null) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            fontWeight = if (genOverrideActivo != null) FontWeight.SemiBold else FontWeight.Normal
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

                                if (cantActual > 0) {
                                    val categoriaDetectada = remember(prod.nombre) {
                                        detectarCategoriaProducto(prod.nombre)
                                    }
                                    val mostrarSeccionColores = remember(categoriaDetectada, prod.id, opcionesCatalogo) {
                                        categoriaDetectada != null || opcionesCatalogo.tieneOpcionesPersonalizadas(prod.id)
                                    }
                                    val coloresDisponibles = remember(prod, opcionesCatalogo, mostrarSeccionColores) {
                                        if (mostrarSeccionColores) {
                                            opcionesCatalogo.coloresActivosParaProducto(prod)
                                        } else {
                                            emptyList()
                                        }
                                    }
                                    val generosDisponibles = remember(prod, opcionesCatalogo) {
                                        opcionesCatalogo.generosHabilitadosParaProducto(prod)
                                    }
                                    val plieguesDisponibles = remember(prod, opcionesCatalogo) {
                                        opcionesCatalogo.plieguesHabilitadosParaProducto(prod)
                                    }

                                    val colorActual = colorSeleccionadoCarrito[prod.id].orEmpty()
                                    val generoActual = generoSeleccionadoCarrito[prod.id].orEmpty()
                                    val pliegueActual = pliegueSeleccionadoCarrito[prod.id].orEmpty()

                                    if (mostrarSeccionColores) {
                                        Text(
                                            text = if (categoriaDetectada != null) {
                                                "Colores disponibles (${categoriaDetectada.label})"
                                            } else {
                                                "Colores disponibles"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (coloresDisponibles.isEmpty()) {
                                            Text(
                                                text = "No hay colores activos para este artículo. Actívalos en Colores y opciones.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                coloresDisponibles.forEach { colorOpt ->
                                                    ColorSwatchChip(
                                                        colorOpt = colorOpt,
                                                        selected = colorActual == colorOpt.id,
                                                        onClick = {
                                                            colorSeleccionadoCarrito[prod.id] =
                                                                if (colorActual == colorOpt.id) "" else colorOpt.id
                                                        },
                                                        modifier = Modifier.testTag("order_color_${prod.id}_${colorOpt.id}")
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (generosDisponibles.isNotEmpty()) {
                                        Text(
                                            text = "Público",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            generosDisponibles.forEach { gen ->
                                                val precioGen = opcionesCatalogo.obtenerPrecioOverrideProducto(prod, gen)
                                                val etiquetaGen = if (precioGen != null) {
                                                    "$gen • $moneda${formatearNumero(precioGen)}"
                                                } else {
                                                    gen
                                                }
                                                FilterChip(
                                                    selected = generoActual == gen,
                                                    onClick = {
                                                        generoSeleccionadoCarrito[prod.id] =
                                                            if (generoActual == gen) "" else gen
                                                    },
                                                    label = { Text(etiquetaGen) },
                                                    modifier = Modifier.testTag("order_gender_${prod.id}_${gen.lowercase()}")
                                                )
                                            }
                                        }
                                    }

                                    if (categoriaDetectada == CategoriaProducto.CORBATINES && plieguesDisponibles.isNotEmpty()) {
                                        Text(
                                            text = "Pliegue",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            plieguesDisponibles.forEach { pliegue ->
                                                FilterChip(
                                                    selected = pliegueActual == pliegue,
                                                    onClick = {
                                                        pliegueSeleccionadoCarrito[prod.id] =
                                                            if (pliegueActual == pliegue) "" else pliegue
                                                    },
                                                    label = { Text(pliegue) },
                                                    modifier = Modifier.testTag("order_pleat_${prod.id}_${pliegue.replace(" ", "_")}")
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = varianteActual,
                                        onValueChange = { variantesCarrito[prod.id] = it },
                                        label = { Text("Detalles adicionales (opcional)") },
                                        placeholder = { Text("Ej. modelo doble, entrega urgente") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "Fecha de entrega",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { mostrarDatePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("order_pick_due_date_btn")
                    ) {
                        Icon(Icons.Rounded.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (fechaEntregaMillis != null) {
                                "Entrega: ${formatearFechaCorta(fechaEntregaMillis!!)}"
                            } else {
                                "Elegir fecha de entrega"
                            }
                        )
                    }
                    if (fechaEntregaMillis != null) {
                        IconButton(onClick = { fechaEntregaMillis = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Quitar fecha de entrega")
                        }
                    }
                }

                Text(
                    text = "Método de entrega",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = metodoEntrega == "retiro",
                        onClick = { metodoEntrega = "retiro" },
                        label = { Text("Retiro en persona") }
                    )
                    FilterChip(
                        selected = metodoEntrega == "delivery",
                        onClick = { metodoEntrega = "delivery" },
                        label = { Text("Delivery") }
                    )
                    FilterChip(
                        selected = metodoEntrega == "envio_nacional",
                        onClick = { metodoEntrega = "envio_nacional" },
                        label = { Text("Envío nacional") }
                    )
                }
                if (metodoEntrega != "retiro") {
                    OutlinedTextField(
                        value = direccionEntrega,
                        onValueChange = { direccionEntrega = it },
                        label = {
                            Text(
                                if (metodoEntrega == "delivery") "Dirección de entrega" else "Empresa y oficina (MRW / Tealca / Zoom)"
                            )
                        },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = "Descuento / Combo (opcional)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = descuentoTexto,
                        onValueChange = { descuentoTexto = it },
                        label = { Text(if (descuentoEsPorcentaje) "Descuento (%)" else "Descuento ($moneda)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("order_discount_input")
                    )
                    FilterChip(
                        selected = !descuentoEsPorcentaje,
                        onClick = { descuentoEsPorcentaje = false },
                        label = { Text(moneda) }
                    )
                    FilterChip(
                        selected = descuentoEsPorcentaje,
                        onClick = { descuentoEsPorcentaje = true },
                        label = { Text("%") }
                    )
                }

                Text(
                    text = "Pago inicial",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = modalidadPago == "sin_pago",
                        onClick = { modalidadPago = "sin_pago" },
                        label = { Text("Sin pago") }
                    )
                    FilterChip(
                        selected = modalidadPago == "abono",
                        onClick = { modalidadPago = "abono" },
                        label = { Text("Abono") }
                    )
                    FilterChip(
                        selected = modalidadPago == "completo",
                        onClick = { modalidadPago = "completo" },
                        label = { Text("Pago completo") }
                    )
                }
                if (modalidadPago == "abono") {
                    OutlinedTextField(
                        value = abonoTexto,
                        onValueChange = { abonoTexto = it },
                        label = { Text("Monto abonado ($moneda)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_initial_abono_input")
                    )
                }

                OutlinedTextField(
                    value = notas,
                    onValueChange = { notas = it },
                    label = { Text("Notas (color, urgencia, detalles)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_notes_create_input")
                )

                if (descuentoMonto > 0.0) {
                    Text(
                        text = "Subtotal: $moneda${formatearNumero(subtotal)}  •  Descuento: -$moneda${formatearNumero(descuentoMonto)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusReadyGreen,
                        fontWeight = FontWeight.SemiBold
                    )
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
                            if (c > 0) {
                                val categoriaProd = detectarCategoriaProducto(p.nombre)
                                val colorId = colorSeleccionadoCarrito[p.id].orEmpty()
                                val colorObj = if (colorId.isNotBlank()) {
                                    opcionesCatalogo.coloresActivosParaProducto(p).firstOrNull { it.id == colorId }
                                } else null
                                val generosPermitidos = opcionesCatalogo.idsGenerosActivosParaProducto(p)
                                val plieguesPermitidos = opcionesCatalogo.idsPlieguesActivosParaProducto(p)
                                val partes = buildList {
                                    colorObj?.let { add("${it.nombre} (${it.acabado.label})") }
                                    generoSeleccionadoCarrito[p.id]?.takeIf { it.isNotBlank() && it in generosPermitidos }?.let { add(it) }
                                    if (categoriaProd == CategoriaProducto.CORBATINES) {
                                        pliegueSeleccionadoCarrito[p.id]?.takeIf { it.isNotBlank() && it in plieguesPermitidos }?.let { add(it) }
                                    }
                                    val extra = variantesCarrito[p.id].orEmpty().trim()
                                    if (extra.isNotEmpty()) add(extra)
                                }
                                val precioFinal = precioEfectivo(p)
                                ManualOrderLineInput(
                                    producto = p,
                                    cantidad = c,
                                    variante = partes.joinToString(" • "),
                                    precioUnitarioOverride = if (precioFinal != p.precioVenta) precioFinal else null
                                )
                            } else null
                        }
                        if (seleccion.isEmpty()) {
                            avisoPedido = "Añade al menos 1 producto con el botón '+'."
                        } else {
                            val abonoNum = when (modalidadPago) {
                                "abono" -> parsearDecimal(abonoTexto) ?: 0.0
                                "completo" -> totalEstimado
                                else -> 0.0
                            }
                            if (modalidadPago == "abono" && abonoNum <= 0.0) {
                                avisoPedido = "Escribe el monto del abono mayor a 0."
                                return@Button
                            }
                            avisoPedido = null
                            guardando = true
                            val telefonoFinal = CountryCallingCodes.formatearTelefonoConCodigo(
                                codigoPais = paisTelefono.code,
                                telefonoInput = clienteTelefono
                            )
                            onCrearPedidoManual(
                                clienteNombre,
                                telefonoFinal,
                                seleccion,
                                notas,
                                fechaEntregaMillis,
                                metodoEntrega,
                                direccionEntrega,
                                abonoNum,
                                modalidadPago == "completo",
                                descuentoMonto
                            ) {
                                guardando = false
                                clienteNombre = ""
                                clienteTelefono = ""
                                paisTelefono = CountryCallingCodes.defaultCountry
                                notas = ""
                                fechaEntregaMillis = null
                                metodoEntrega = "retiro"
                                direccionEntrega = ""
                                modalidadPago = "sin_pago"
                                abonoTexto = ""
                                descuentoTexto = ""
                                cantidadesCarrito.clear()
                                variantesCarrito.clear()
                                colorSeleccionadoCarrito.clear()
                                generoSeleccionadoCarrito.clear()
                                pliegueSeleccionadoCarrito.clear()
                            }
                            guardando = false
                        }
                    },
                    enabled = !guardando,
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

    if (mostrarDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = fechaEntregaMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val utc = pickerState.selectedDateMillis
                        if (utc != null) {
                            fechaEntregaMillis = normalizarFechaDatePickerUtcALocal(utc)
                        }
                        mostrarDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun PedidosPendientesContent(
    pedidosPendientes: List<PedidoEntity>,
    todosLosItems: List<PedidoItemEntity>,
    itemsPorPedido: Map<Int, List<PedidoItemEntity>> = emptyMap(),
    productos: List<ProductoEntity> = emptyList(),
    coloresPersonalizados: List<com.example.data.repository.CatalogColorOption> = emptyList(),
    moneda: String,
    onCambiarEstado: (PedidoEntity, Boolean, Boolean) -> Unit,
    onCambiarEtapa: (PedidoEntity, EtapaProduccion) -> Unit,
    onActualizarFechaEntrega: (PedidoEntity, Long?) -> Unit,
    onMarcarPagoNoRecibido: (PedidoEntity) -> Unit,
    onActualizarAbono: (PedidoEntity, Double) -> Unit,
    onVerDetalle: (PedidoEntity) -> Unit,
    onEditarPedido: (PedidoEntity) -> Unit,
    onEliminarPedido: (PedidoEntity) -> Unit,
    onAbrirNotas: (PedidoEntity) -> Unit,
    onEnviarWhatsApp: (PedidoEntity) -> Unit,
    onIrACrearPedido: () -> Unit,
    onIrAPedidoWeb: () -> Unit
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableStateOf(FiltroPendientes.TODOS) }

    val pedidosFiltradosYOrdenados = remember(pedidosPendientes, busqueda, filtro) {
        val q = busqueda.trim().lowercase()
        pedidosPendientes
            .filter { ped ->
                val coincideTexto = q.isEmpty() ||
                    ped.clienteNombre.lowercase().contains(q) ||
                    ped.clienteTelefono.lowercase().contains(q) ||
                    ped.notas.lowercase().contains(q) ||
                    "#${ped.numeroPedido}".contains(q) ||
                    ped.numeroPedido.toString().contains(q)
                val coincideFiltro = when (filtro) {
                    FiltroPendientes.TODOS -> true
                    FiltroPendientes.URGENTES -> {
                        val u = evaluarUrgenciaEntrega(ped.fechaEntregaMillis)
                        u == EstadoFechaEntrega.VENCIDO || u == EstadoFechaEntrega.HOY || u == EstadoFechaEntrega.PROXIMO
                    }
                    FiltroPendientes.SIN_PAGO -> !ped.pagoRecibido && ped.montoAbonado <= 0.0
                    FiltroPendientes.ABONADO -> !ped.pagoRecibido && ped.montoAbonado > 0.0
                    FiltroPendientes.PAGADO -> ped.pagoRecibido
                    FiltroPendientes.LISTOS -> ped.pedidoListo
                }
                coincideTexto && coincideFiltro
            }
            .sortedWith(
                compareBy<PedidoEntity> { it.fechaEntregaMillis ?: Long.MAX_VALUE }
                    .thenByDescending { it.id }
            )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${pedidosFiltradosYOrdenados.size} de ${pedidosPendientes.size} pendiente(s)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onIrAPedidoWeb,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pending_open_web_orders_btn")
                    ) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pedido web")
                    }
                }

                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    placeholder = { Text("Buscar por cliente, #pedido o nota…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (busqueda.isNotEmpty()) {
                        {
                            IconButton(onClick = { busqueda = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pending_orders_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FiltroPendientes.entries) { f ->
                        FilterChip(
                            selected = filtro == f,
                            onClick = { filtro = f },
                            label = { Text(f.label) },
                            modifier = Modifier.testTag("pending_filter_${f.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (pedidosFiltradosYOrdenados.isEmpty()) {
            item(key = "empty_state") {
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
                            text = if (pedidosPendientes.isEmpty()) "Sin pedidos pendientes" else "Sin coincidencias",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (pedidosPendientes.isEmpty()) {
                                "Usa el botón + Nuevo pedido para registrar tu próximo encargo."
                            } else {
                                "Prueba otro filtro o limpia la búsqueda."
                            },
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
            }
        } else {
            items(
                items = pedidosFiltradosYOrdenados,
                key = { it.id }
            ) { pedido ->
                val itemsPedido = remember(itemsPorPedido, todosLosItems, pedido.id) {
                    if (itemsPorPedido.isNotEmpty()) {
                        itemsPorPedido[pedido.id].orEmpty()
                    } else {
                        todosLosItems.filter { it.pedidoId == pedido.id }
                    }
                }
                val resumenCantidad = itemsPedido.sumOf { it.cantidad }

                PedidoPendienteCard(
                    pedido = pedido,
                    itemsPedido = itemsPedido,
                    resumenCantidad = resumenCantidad,
                    moneda = moneda,
                    productos = productos,
                    coloresPersonalizados = coloresPersonalizados,
                    onCambiarEstado = onCambiarEstado,
                    onMarcarPagoNoRecibido = onMarcarPagoNoRecibido,
                    onActualizarAbono = onActualizarAbono,
                    onVerDetalle = onVerDetalle,
                    onEditarPedido = onEditarPedido,
                    onAbrirNotas = onAbrirNotas,
                    onEnviarWhatsApp = onEnviarWhatsApp,
                    onCambiarEtapa = onCambiarEtapa,
                    onActualizarFechaEntrega = onActualizarFechaEntrega,
                    onEliminarPedido = onEliminarPedido
                )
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
            .size(width = 48.dp, height = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(32.dp)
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
