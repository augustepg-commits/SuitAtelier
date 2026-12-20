package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.notifications.WebOrderNotificationHelper
import com.example.notifications.WebOrdersSyncScheduler
import com.example.auth.signOutGoogle
import com.example.data.remote.CloudBackupRepository
import com.example.data.remote.WebStoreRepository
import com.example.data.repository.TallerRepository
import com.example.ui.PedidosSubVista
import com.example.ui.TallerDestination
import com.example.ui.TallerViewModel
import com.example.ui.components.DialogoAvisoEstadoWhatsApp
import com.example.ui.components.DialogoDetallePedido
import com.example.ui.components.DialogoEditarMaterial
import com.example.ui.components.DialogoEditarPedido
import com.example.ui.components.DialogoEditarProductoReceta
import com.example.ui.components.DialogoNotasPedido
import com.example.ui.components.DialogoReciboWhatsApp
import com.example.ui.components.OpcionesCatalogoDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ConfiguracionScreen
import com.example.ui.screens.EstadisticasScreen
import com.example.ui.screens.InventarioScreen
import com.example.ui.screens.PedidosScreen
import com.example.ui.screens.ProductosScreen
import com.example.ui.screens.RespaldoScreen
import com.example.ui.screens.VentasConcretadasScreen
import com.example.ui.theme.GiuliaTaupeBrand
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.SuiteAtelierTheme
import com.example.util.WorkshopLocationHelper
import com.example.util.formatearFecha
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var openPedidosTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WebOrderNotificationHelper.ensureNotificationChannel(applicationContext)
        if (intent?.getBooleanExtra(WebOrderNotificationHelper.EXTRA_OPEN_PEDIDOS_PENDIENTES, false) == true) {
            openPedidosTrigger++
        }
        enableEdgeToEdge()
        setContent {
            SuiteAtelierTheme {
                AppTallerRoot(openPedidosTrigger = openPedidosTrigger)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(WebOrderNotificationHelper.EXTRA_OPEN_PEDIDOS_PENDIENTES, false)) {
            openPedidosTrigger++
        }
    }

    override fun onStop() {
        super.onStop()
        val repo = TallerRepository(applicationContext)
        if (repo.esCatalogoWebActivo()) {
            WebOrdersSyncScheduler.scheduleQuickCheck(applicationContext, 60_000L)
        }
    }
}

@Composable
private fun AppTallerRoot(openPedidosTrigger: Int = 0) {
    val context = LocalContext.current
    val auth = remember(context) {
        val firebaseReady = FirebaseApp.getApps(context).isNotEmpty() ||
            runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)
        if (firebaseReady) Firebase.auth else null
    }
    var currentUser by remember(auth) { mutableStateOf(auth?.currentUser) }
    DisposableEffect(auth) {
        val firebaseAuth = auth ?: return@DisposableEffect onDispose {}
        currentUser = firebaseAuth.currentUser
        val listener = FirebaseAuth.AuthStateListener { updatedAuth ->
            currentUser = updatedAuth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val rootScope = rememberCoroutineScope()
    val localRepoForPrefs = remember(context) { TallerRepository(context.applicationContext) }
    var modoInvitado by remember { mutableStateOf(localRepoForPrefs.esModoInvitado()) }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null && modoInvitado) {
            localRepoForPrefs.guardarModoInvitado(false)
            modoInvitado = false
        }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                val uid = user.uid
                val email = user.email
                val viewModel: TallerViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val firestore = FirebaseFirestore.getInstance(databaseId)
                            TallerViewModel(
                                appContext = app.applicationContext,
                                repository = TallerRepository(app),
                                cloudBackupRepository = CloudBackupRepository(firestore),
                                webStoreRepository = WebStoreRepository(firestore),
                                currentUserId = uid,
                                userEmail = email,
                                defaultWebBaseUrl = "https://augustepg-commits.github.io/SuitAtelier"
                            )
                        }
                    }
                )
                AppTallerCorbatinesYTirantes(
                    viewModel = viewModel,
                    openPedidosTrigger = openPedidosTrigger,
                    onIniciarSesionGoogle = {},
                    onCerrarSesion = {
                        localRepoForPrefs.guardarModoInvitado(false)
                        modoInvitado = false
                        signOutGoogle(
                            credentialManager = credentialManager,
                            scope = rootScope,
                            onBeforeSignOut = { viewModel.prepararCierreSesion() }
                        )
                    }
                )
            }
        }
        modoInvitado -> {
            key("guest_local") {
                val viewModel: TallerViewModel = viewModel(
                    key = "guest_local",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            TallerViewModel(
                                appContext = app.applicationContext,
                                repository = TallerRepository(app),
                                cloudBackupRepository = null,
                                webStoreRepository = null,
                                currentUserId = null,
                                userEmail = null,
                                defaultWebBaseUrl = ""
                            )
                        }
                    }
                )
                AppTallerCorbatinesYTirantes(
                    viewModel = viewModel,
                    openPedidosTrigger = openPedidosTrigger,
                    onIniciarSesionGoogle = {
                        localRepoForPrefs.guardarModoInvitado(false)
                        modoInvitado = false
                    },
                    onCerrarSesion = {}
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = auth?.currentUser
                    localRepoForPrefs.guardarModoInvitado(false)
                    modoInvitado = false
                },
                onContinueAsGuest = {
                    localRepoForPrefs.guardarModoInvitado(true)
                    modoInvitado = true
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTallerCorbatinesYTirantes(
    viewModel: TallerViewModel,
    openPedidosTrigger: Int = 0,
    onIniciarSesionGoogle: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificacionesActivas by remember {
        mutableStateOf(WebOrderNotificationHelper.hasNotificationPermission(context))
    }
    var permisoAutoSolicitado by rememberSaveable { mutableStateOf(false) }
    var solicitudesManuales by rememberSaveable { mutableIntStateOf(0) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificacionesActivas = WebOrderNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            viewModel.reportarMensajeInfo("Notificaciones de pedidos web activadas.")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val fineGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted || WorkshopLocationHelper.tienePermisoUbicacion(context)) {
            viewModel.capturarUbicacionActualTaller()
        } else {
            viewModel.reportarErrorMensaje(
                "Activa el permiso de ubicación o pega las coordenadas / enlace de OpenStreetMap manualmente."
            )
        }
    }

    val solicitarUbicacionGpsTaller: () -> Unit = {
        if (WorkshopLocationHelper.tienePermisoUbicacion(context)) {
            viewModel.capturarUbicacionActualTaller()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificacionesActivas = WebOrderNotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(openPedidosTrigger) {
        if (openPedidosTrigger > 0) {
            viewModel.abrirPedidosPendientesDesdeNotificacion()
        }
    }

    LaunchedEffect(uiState.cloudState.esModoInvitado) {
        if (!uiState.cloudState.esModoInvitado &&
            !permisoAutoSolicitado &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WebOrderNotificationHelper.hasNotificationPermission(context)
        ) {
            permisoAutoSolicitado = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val activarNotificaciones: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && solicitudesManuales == 0) {
            solicitudesManuales++
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var mostrarOpcionesCatalogo by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarEvent?.id) {
        val event = uiState.snackbarEvent ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = event.message,
            actionLabel = event.actionLabel,
            duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && event.undoDeletePending != null) {
            val (pedido, items) = event.undoDeletePending
            viewModel.deshacerEliminarPedido(pedido, items)
        }
        viewModel.consumirSnackbar(event.id)
    }

    val navegarDesdeDrawer: (TallerDestination) -> Unit = { destino ->
        viewModel.seleccionarVista(destino)
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .background(GiuliaTaupeBrand)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_giulia_banner),
                        contentDescription = "Logo Giulia Modistería",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(bottom = 36.dp, top = 8.dp)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.58f)
                                    ),
                                    startY = 180f
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = uiState.nombreTaller,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                uiState.cloudState.esModoInvitado -> stringResource(R.string.guest_drawer_subtitle)
                                !uiState.cloudState.userEmail.isNullOrBlank() -> uiState.cloudState.userEmail.orEmpty()
                                else -> "Menú del taller"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.height(12.dp))

                NavigationDrawerItem(
                    label = { Text("Pedidos") },
                    icon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
                    selected = uiState.vistaActual == TallerDestination.PEDIDOS,
                    onClick = { navegarDesdeDrawer(TallerDestination.PEDIDOS) },
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("drawer_orders_item")
                )
                NavigationDrawerItem(
                    label = { Text("Inventario") },
                    icon = { Icon(Icons.Rounded.Inventory2, contentDescription = null) },
                    selected = uiState.vistaActual == TallerDestination.INVENTARIO,
                    onClick = { navegarDesdeDrawer(TallerDestination.INVENTARIO) },
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("drawer_inventory_item")
                )
                NavigationDrawerItem(
                    label = { Text("Productos") },
                    icon = { Icon(Icons.Rounded.Checkroom, contentDescription = null) },
                    selected = uiState.vistaActual == TallerDestination.PRODUCTOS,
                    onClick = { navegarDesdeDrawer(TallerDestination.PRODUCTOS) },
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("drawer_products_item")
                )
                NavigationDrawerItem(
                    label = { Text("Colores y opciones") },
                    icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                    selected = false,
                    onClick = {
                        mostrarOpcionesCatalogo = true
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("drawer_catalog_options_item")
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp, horizontal = 16.dp))

                NavigationDrawerItem(
                    label = { Text("Estadísticas") },
                    icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
                    selected = uiState.vistaActual == TallerDestination.ESTADISTICAS,
                    onClick = { navegarDesdeDrawer(TallerDestination.ESTADISTICAS) },
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("drawer_stats_item")
                )
                NavigationDrawerItem(
                    label = { Text("Ventas concretadas") },
                    icon = { Icon(Icons.Rounded.PointOfSale, contentDescription = null) },
                    selected = uiState.vistaActual == TallerDestination.VENTAS_CONCRETADAS,
                    onClick = { navegarDesdeDrawer(TallerDestination.VENTAS_CONCRETADAS) },
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("drawer_completed_sales_item")
                )
                NavigationDrawerItem(
                    label = { Text("Respaldo y datos") },
                    icon = { Icon(Icons.Rounded.Backup, contentDescription = null) },
                    selected = uiState.vistaActual == TallerDestination.RESPALDO,
                    onClick = { navegarDesdeDrawer(TallerDestination.RESPALDO) },
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("drawer_backup_item")
                )
                NavigationDrawerItem(
                    label = { Text("Configuración") },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    selected = uiState.vistaActual == TallerDestination.CONFIGURACION,
                    onClick = { navegarDesdeDrawer(TallerDestination.CONFIGURACION) },
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("drawer_settings_item")
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp, horizontal = 16.dp))

                if (uiState.cloudState.esModoInvitado) {
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.auth_sign_in_google)) },
                        icon = { Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onIniciarSesionGoogle()
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("drawer_sign_in_item")
                    )
                } else {
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.sign_out_label)) },
                        icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onCerrarSesion()
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("drawer_sign_out_item")
                    )
                }
                Spacer(Modifier.height(16.dp))
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val usarNavigationRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (usarNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        NavigationRailItem(
                            selected = uiState.vistaActual == TallerDestination.INVENTARIO,
                            onClick = { viewModel.seleccionarVista(TallerDestination.INVENTARIO) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.vistaActual == TallerDestination.INVENTARIO) {
                                        Icons.Rounded.Inventory2
                                    } else {
                                        Icons.Outlined.Inventory2
                                    },
                                    contentDescription = "Inventario"
                                )
                            },
                            label = { Text("Inventario") },
                            modifier = Modifier.testTag("rail_inventory_item")
                        )
                        NavigationRailItem(
                            selected = uiState.vistaActual == TallerDestination.PEDIDOS,
                            onClick = { viewModel.seleccionarVista(TallerDestination.PEDIDOS) },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = Color.Transparent,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            icon = {
                                PedidosCirculoIcono(
                                    seleccionado = uiState.vistaActual == TallerDestination.PEDIDOS,
                                    cantidadPendientes = uiState.pedidosPendientes.size
                                )
                            },
                            label = { Text("Pedidos") },
                            modifier = Modifier.testTag("rail_orders_item")
                        )
                        NavigationRailItem(
                            selected = uiState.vistaActual == TallerDestination.PRODUCTOS,
                            onClick = { viewModel.seleccionarVista(TallerDestination.PRODUCTOS) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.vistaActual == TallerDestination.PRODUCTOS) {
                                        Icons.Rounded.Checkroom
                                    } else {
                                        Icons.Outlined.Checkroom
                                    },
                                    contentDescription = "Productos"
                                )
                            },
                            label = { Text("Productos") },
                            modifier = Modifier.testTag("rail_products_item")
                        )
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            val isError = uiState.snackbarEvent?.isError == true
                            Snackbar(
                                snackbarData = data,
                                containerColor = if (isError) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.inverseSurface
                                },
                                contentColor = if (isError) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.inverseOnSurface
                                },
                                actionColor = if (isError) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.inversePrimary
                                }
                            )
                        }
                    },
                    floatingActionButton = {
                        if (uiState.vistaActual == TallerDestination.PEDIDOS &&
                            uiState.pedidosSubVista == PedidosSubVista.PENDIENTES
                        ) {
                            ExtendedFloatingActionButton(
                                onClick = { viewModel.seleccionarSubVistaPedidos(PedidosSubVista.CREAR) },
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                text = { Text("Nuevo pedido") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_new_order_button")
                            )
                        }
                    },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            title = {
                                val tituloBarra = when (uiState.vistaActual) {
                                    TallerDestination.PEDIDOS -> when (uiState.pedidosSubVista) {
                                        PedidosSubVista.MENU -> "Pedidos"
                                        PedidosSubVista.CREAR -> "Crear pedido"
                                        PedidosSubVista.PENDIENTES -> "Pedidos pendientes"
                                        PedidosSubVista.PEDIDO_WEB -> "Pedido web"
                                    }
                                    else -> uiState.vistaActual.titulo
                                }
                                Text(
                                    text = tituloBarra,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                        }
                                    },
                                    modifier = Modifier.testTag("drawer_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = "Abrir menú del taller"
                                    )
                                }
                            },
                            actions = {
                                if (uiState.vistaActual == TallerDestination.PEDIDOS &&
                                    uiState.pedidosSubVista == PedidosSubVista.PENDIENTES
                                ) {
                                    IconButton(
                                        onClick = {
                                            viewModel.seleccionarSubVistaPedidos(PedidosSubVista.PEDIDO_WEB)
                                        },
                                        modifier = Modifier.testTag("topbar_web_order_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Storefront,
                                            contentDescription = "Pedido web"
                                        )
                                    }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!usarNavigationRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                NavigationBarItem(
                                    selected = uiState.vistaActual == TallerDestination.INVENTARIO,
                                    onClick = { viewModel.seleccionarVista(TallerDestination.INVENTARIO) },
                                    label = { Text("Inventario") },
                                    icon = {
                                        Icon(
                                            imageVector = if (uiState.vistaActual == TallerDestination.INVENTARIO) {
                                                Icons.Rounded.Inventory2
                                            } else {
                                                Icons.Outlined.Inventory2
                                            },
                                            contentDescription = "Inventario"
                                        )
                                    },
                                    modifier = Modifier.testTag("bottom_nav_inventory")
                                )
                                NavigationBarItem(
                                    selected = uiState.vistaActual == TallerDestination.PEDIDOS,
                                    onClick = { viewModel.seleccionarVista(TallerDestination.PEDIDOS) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = Color.Transparent,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    label = { Text("Pedidos") },
                                    icon = {
                                        PedidosCirculoIcono(
                                            seleccionado = uiState.vistaActual == TallerDestination.PEDIDOS,
                                            cantidadPendientes = uiState.pedidosPendientes.size
                                        )
                                    },
                                    modifier = Modifier.testTag("bottom_nav_orders")
                                )
                                NavigationBarItem(
                                    selected = uiState.vistaActual == TallerDestination.PRODUCTOS,
                                    onClick = { viewModel.seleccionarVista(TallerDestination.PRODUCTOS) },
                                    label = { Text("Productos") },
                                    icon = {
                                        Icon(
                                            imageVector = if (uiState.vistaActual == TallerDestination.PRODUCTOS) {
                                                Icons.Rounded.Checkroom
                                            } else {
                                                Icons.Outlined.Checkroom
                                            },
                                            contentDescription = "Productos"
                                        )
                                    },
                                    modifier = Modifier.testTag("bottom_nav_products")
                                )
                            }
                        }
                    }
                ) { paddingInterno ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingInterno)
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize()
                                .align(Alignment.TopCenter)
                        ) {
                            when (uiState.vistaActual) {
                                TallerDestination.INVENTARIO -> InventarioScreen(
                                    materiales = uiState.materiales,
                                    pedidosPendientes = uiState.pedidosPendientes,
                                    todosLosItems = uiState.todosLosItems,
                                    recetas = uiState.recetas,
                                    nombreTaller = uiState.nombreTaller,
                                    moneda = uiState.simboloMoneda,
                                    onAgregarMaterial = viewModel::agregarMaterial,
                                    onAbrirEditar = viewModel::abrirEditarMaterial,
                                    onFeedback = viewModel::reportarMensajeInfo
                                )

                                TallerDestination.PEDIDOS -> PedidosScreen(
                                    subVista = uiState.pedidosSubVista,
                                    onCambiarSubVista = viewModel::seleccionarSubVistaPedidos,
                                    nombreTaller = uiState.nombreTaller,
                                    productos = uiState.productos,
                                    pedidosPendientes = uiState.pedidosPendientes,
                                    ventasConcretadas = uiState.ventasConcretadas,
                                    todosLosItems = uiState.todosLosItems,
                                    itemsPorPedido = uiState.itemsPorPedido,
                                    moneda = uiState.simboloMoneda,
                                    metodosCobro = uiState.metodosCobro,
                                    opcionesCatalogo = uiState.opcionesCatalogo,
                                    tieneUbicacionTaller = uiState.tieneUbicacionTaller,
                                    direccionTaller = uiState.direccionTaller,
                                    esModoInvitado = uiState.cloudState.esModoInvitado,
                                    webStoreState = uiState.webStoreState,
                                    onCrearPedidoManual = viewModel::crearPedidoManual,
                                    onCambiarEstado = viewModel::cambiarEstadoPedido,
                                    onCambiarEtapa = viewModel::cambiarEtapaProduccion,
                                    onActualizarFechaEntrega = viewModel::actualizarFechaEntregaPedido,
                                    onMarcarPagoNoRecibido = viewModel::marcarPagoNoRecibido,
                                    onActualizarAbono = viewModel::actualizarAbonoPedido,
                                    onVerDetalle = viewModel::abrirDetallePedido,
                                    onEditarPedido = viewModel::abrirEditarPedido,
                                    onEliminarPedido = viewModel::eliminarPedidoPendiente,
                                    onAbrirNotas = viewModel::abrirNotasPedido,
                                    onEnviarWhatsApp = viewModel::abrirWhatsAppPedido,
                                    onToggleCatalogoWeb = viewModel::toggleCatalogoWeb,
                                    onPublicarCatalogoAhora = viewModel::publicarCatalogoWebAhora,
                                    onBuscarPedidosWebAhora = viewModel::buscarPedidosWebAhora,
                                    onActualizarDominioWeb = viewModel::actualizarDominioWebBase,
                                    onAcortarEnlaceWeb = viewModel::acortarEnlaceWeb,
                                    onUsarEnlaceCompleto = viewModel::usarEnlaceWebCompleto,
                                    onIniciarSesionGoogle = onIniciarSesionGoogle,
                                    onAbrirConfigCobros = {
                                        viewModel.seleccionarVista(TallerDestination.CONFIGURACION)
                                    },
                                    onAbrirOpcionesCatalogo = { mostrarOpcionesCatalogo = true },
                                    notificacionesActivas = notificacionesActivas,
                                    onActivarNotificaciones = activarNotificaciones,
                                    onMensajeInfo = viewModel::reportarMensajeInfo,
                                    onErrorLocal = viewModel::reportarErrorMensaje
                                )

                                TallerDestination.PRODUCTOS -> ProductosScreen(
                                    materiales = uiState.materiales,
                                    productos = uiState.productos,
                                    recetas = uiState.recetas,
                                    moneda = uiState.simboloMoneda,
                                    opcionesCatalogo = uiState.opcionesCatalogo,
                                    onCrearProducto = viewModel::crearProducto,
                                    onAbrirEditarProducto = viewModel::abrirEditarProducto,
                                    onAbrirOpcionesCatalogo = { mostrarOpcionesCatalogo = true }
                                )

                                TallerDestination.ESTADISTICAS -> EstadisticasScreen(
                                    ventasConcretadas = uiState.ventasConcretadas,
                                    todosLosItems = uiState.todosLosItems,
                                    moneda = uiState.simboloMoneda,
                                    nombreTaller = uiState.nombreTaller,
                                    gastos = uiState.gastos,
                                    onAgregarGasto = viewModel::agregarGasto,
                                    onEliminarGasto = viewModel::eliminarGasto,
                                    onVolverAPedidos = { viewModel.seleccionarVista(TallerDestination.PEDIDOS) },
                                    onFeedback = viewModel::reportarMensajeInfo
                                )

                                TallerDestination.VENTAS_CONCRETADAS -> VentasConcretadasScreen(
                                    ventasConcretadas = uiState.ventasConcretadas,
                                    moneda = uiState.simboloMoneda,
                                    nombreTaller = uiState.nombreTaller,
                                    gastos = uiState.gastos,
                                    onVerDetalle = viewModel::abrirDetallePedido,
                                    onEditarVenta = viewModel::abrirEditarPedido,
                                    onEliminarVenta = viewModel::eliminarPedidoPendiente,
                                    onVolverAPedidos = { viewModel.seleccionarVista(TallerDestination.PEDIDOS) },
                                    onFeedback = viewModel::reportarMensajeInfo
                                )

                                TallerDestination.CONFIGURACION -> Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    ConfiguracionScreen(
                                        nombreActual = uiState.nombreTaller,
                                        monedaActual = uiState.simboloMoneda,
                                        telefonoActual = uiState.telefonoTaller,
                                        latitudTaller = uiState.latitudTaller,
                                        longitudTaller = uiState.longitudTaller,
                                        direccionTaller = uiState.direccionTaller,
                                        tieneUbicacionTaller = uiState.tieneUbicacionTaller,
                                        obteniendoUbicacionTaller = uiState.obteniendoUbicacionTaller,
                                        metodosCobro = uiState.metodosCobro,
                                        consultandoTasaBcv = uiState.consultandoTasaBcv,
                                        onGuardarConfig = viewModel::guardarConfiguracion,
                                        onSolicitarGpsTaller = solicitarUbicacionGpsTaller,
                                        onGuardarUbicacionTaller = viewModel::guardarUbicacionTallerManual,
                                        onConsultarTasaEuroBcv = { viewModel.consultarTasaEuroBcv(silencioso = false) },
                                        onGuardarTasaManual = viewModel::guardarTasaEuroBcvManual,
                                        onGuardarCuentaNacional = viewModel::guardarCuentaNacional,
                                        onEliminarCuentaNacional = viewModel::eliminarCuentaNacional,
                                        onGuardarPagoMovil = viewModel::guardarPagoMovil,
                                        onEliminarPagoMovil = viewModel::eliminarPagoMovil,
                                        onGuardarBinance = viewModel::guardarBinance,
                                        onVolverAPedidos = { viewModel.seleccionarVista(TallerDestination.PEDIDOS) }
                                    )
                                }

                                TallerDestination.RESPALDO -> Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    RespaldoScreen(
                                        cantidadMateriales = uiState.materiales.size,
                                        cantidadProductos = uiState.productos.size,
                                        cantidadPedidosPendientes = uiState.pedidosPendientes.size,
                                        cantidadVentasConcretadas = uiState.ventasConcretadas.size,
                                        ocupado = uiState.ocupadoRespaldo,
                                        cloudState = uiState.cloudState,
                                        respaldoPendienteConfirmar = uiState.respaldoPendienteConfirmar,
                                        esRespaldoPendienteDeNube = uiState.esRespaldoPendienteDeNube,
                                        sugerirNombreArchivo = viewModel::sugerirNombreArchivoRespaldo,
                                        onToggleRespaldoAutomatico = viewModel::toggleRespaldoAutomatico,
                                        onRespaldarEnNubeAhora = viewModel::respaldarEnNubeAhora,
                                        onSolicitarRestaurarDesdeNube = viewModel::solicitarRestaurarDesdeNube,
                                        onIniciarSesionGoogle = onIniciarSesionGoogle,
                                        onCerrarSesion = onCerrarSesion,
                                        onExportarAUri = viewModel::exportarRespaldoAUri,
                                        onCompartirArchivo = viewModel::prepararCompartirRespaldo,
                                        onCargarDesdeUri = viewModel::cargarRespaldoDesdeUri,
                                        onConfirmarRestaurar = viewModel::confirmarRestaurarRespaldo,
                                        onCancelarConfirmacion = viewModel::cancelarConfirmacionRespaldo,
                                        onErrorLocal = viewModel::reportarErrorMensaje,
                                        onVolverAPedidos = { viewModel.seleccionarVista(TallerDestination.PEDIDOS) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pedidoParaVer = uiState.pedidoDetalle
    if (pedidoParaVer != null) {
        val itemsDeEste = uiState.itemsPorPedido[pedidoParaVer.id].orEmpty()
        DialogoDetallePedido(
            pedido = pedidoParaVer,
            items = itemsDeEste,
            moneda = uiState.simboloMoneda,
            onCerrar = viewModel::cerrarDetallePedido,
            onEnviarWhatsApp = { viewModel.abrirWhatsAppPedido(pedidoParaVer) },
            onConfirmarPago = if (!pedidoParaVer.pagoRecibido && !pedidoParaVer.concretado) {
                {
                    viewModel.cambiarEstadoPedido(pedidoParaVer, pedidoParaVer.pedidoListo, true)
                    viewModel.cerrarDetallePedido()
                }
            } else {
                null
            }
        )
    }

    val pedidoWhatsApp = uiState.pedidoWhatsAppTarget
    if (pedidoWhatsApp != null) {
        val itemsWhatsApp = uiState.itemsPorPedido[pedidoWhatsApp.id].orEmpty()
        DialogoReciboWhatsApp(
            nombreTaller = uiState.nombreTaller,
            pedido = pedidoWhatsApp,
            items = itemsWhatsApp,
            moneda = uiState.simboloMoneda,
            onCerrar = viewModel::cerrarWhatsAppPedido,
            onFeedback = viewModel::reportarMensajeInfo
        )
    }

    val avisoWhatsApp = uiState.avisoWhatsAppPendiente
    if (avisoWhatsApp != null) {
        DialogoAvisoEstadoWhatsApp(
            aviso = avisoWhatsApp,
            onCerrar = viewModel::cerrarAvisoWhatsApp,
            onFeedback = viewModel::reportarMensajeInfo
        )
    }

    val pedidoNotasTarget = uiState.pedidoNotasTarget
    if (pedidoNotasTarget != null) {
        DialogoNotasPedido(
            pedido = pedidoNotasTarget,
            onCerrar = viewModel::cerrarNotasPedido,
            onGuardar = { notas ->
                viewModel.guardarNotasPedido(pedidoNotasTarget, notas)
            }
        )
    }

    val pedidoEditTarget = uiState.pedidoAEditar
    if (pedidoEditTarget != null) {
        val itemsActuales = uiState.itemsPorPedido[pedidoEditTarget.id].orEmpty()
        DialogoEditarPedido(
            pedido = pedidoEditTarget,
            productos = uiState.productos,
            itemsActuales = itemsActuales,
            onCerrar = viewModel::cerrarEditarPedido,
            onGuardar = { nuevoCliente, nuevoTel, nuevasLineas ->
                viewModel.guardarPedidoEditadoConLineas(pedidoEditTarget, nuevoCliente, nuevoTel, nuevasLineas)
            },
            onEliminar = {
                viewModel.eliminarPedidoPendiente(pedidoEditTarget)
            },
            onDevolverAPendientes = if (pedidoEditTarget.concretado) {
                { viewModel.devolverVentaAPendientes(pedidoEditTarget) }
            } else {
                null
            }
        )
    }

    val editMaterialTarget = uiState.materialAEditar
    if (editMaterialTarget != null) {
        DialogoEditarMaterial(
            material = editMaterialTarget,
            onCerrar = viewModel::cerrarEditarMaterial,
            onGuardarCambios = { nuevoNombre, nuevaUnidad, nuevoCosto, nuevaCantidad, nuevaImagenUri, quitarImagen, stockMinimo ->
                viewModel.guardarMaterialEditado(
                    original = editMaterialTarget,
                    nuevoNombre = nuevoNombre,
                    nuevaUnidad = nuevaUnidad,
                    nuevoCosto = nuevoCosto,
                    nuevaCantidad = nuevaCantidad,
                    nuevaImagenUri = nuevaImagenUri,
                    quitarImagen = quitarImagen,
                    nuevoStockMinimo = stockMinimo
                )
            },
            onEliminar = {
                viewModel.eliminarMaterial(editMaterialTarget)
            }
        )
    }

    if (mostrarOpcionesCatalogo) {
        OpcionesCatalogoDialog(
            opciones = uiState.opcionesCatalogo,
            productos = uiState.productos,
            recetas = uiState.recetas,
            moneda = uiState.simboloMoneda,
            onToggleColorProducto = viewModel::toggleColorProducto,
            onSetTodosColoresProducto = viewModel::setTodosColoresProducto,
            onToggleGeneroProducto = viewModel::toggleGeneroProducto,
            onTogglePliegueProducto = viewModel::togglePliegueProducto,
            onActualizarPrecioBaseProducto = viewModel::actualizarPrecioProducto,
            onGuardarPrecioProductoGenero = viewModel::guardarPrecioProductoGenero,
            onRestablecerOpcionesProducto = viewModel::restablecerOpcionesProducto,
            onAgregarColorPersonalizado = viewModel::agregarColorPersonalizado,
            onEliminarColorPersonalizado = viewModel::eliminarColorPersonalizado,
            onCerrar = { mostrarOpcionesCatalogo = false }
        )
    }

    val editProductoTarget = uiState.productoAEditar
    if (editProductoTarget != null) {
        DialogoEditarProductoReceta(
            producto = editProductoTarget,
            materiales = uiState.materiales,
            recetaInicial = uiState.recetaInicialEdicion,
            onCerrar = viewModel::cerrarEditarProducto,
            onGuardarCambios = { nuevoNombre, nuevoGenero, nuevoPrecio, nuevaImagenUri, quitarImagen, itemsReceta ->
                viewModel.guardarProductoEditado(
                    original = editProductoTarget,
                    nuevoNombre = nuevoNombre,
                    nuevoGenero = nuevoGenero,
                    nuevoPrecio = nuevoPrecio,
                    nuevaImagenUri = nuevaImagenUri,
                    quitarImagen = quitarImagen,
                    itemsReceta = itemsReceta
                )
            },
            onEliminar = {
                viewModel.eliminarProductoConReceta(editProductoTarget)
            }
        )
    }

    val respaldoInicialNube = uiState.cloudState.respaldoNubeInicialDisponible
    if (respaldoInicialNube != null) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Respaldo encontrado en Google",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Encontramos un respaldo guardado en tu cuenta para:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = respaldoInicialNube.config.nombreTaller,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Última actualización: ${formatearFecha(respaldoInicialNube.fechaExportacionMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("• Materiales: ${respaldoInicialNube.materiales.size}")
                    Text("• Productos y recetas: ${respaldoInicialNube.productos.size}")
                    Text("• Pedidos totales: ${respaldoInicialNube.pedidos.size}")
                    Text("• Imágenes guardadas: ${respaldoInicialNube.totalImagenesRespaldadas}")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "¿Deseas restaurar ese respaldo en este teléfono o conservar los datos actuales?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmarRestaurarNubeInicial,
                    modifier = Modifier.testTag("confirm_initial_cloud_restore_button")
                ) {
                    Text("Restaurar respaldo")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::mantenerDatosLocalesYSubir,
                    modifier = Modifier.testTag("keep_local_data_button")
                ) {
                    Text("Mantener este teléfono")
                }
            }
        )
    }
}

@Composable
private fun PedidosCirculoIcono(
    seleccionado: Boolean,
    cantidadPendientes: Int
) {
    BadgedBox(
        badge = {
            if (cantidadPendientes > 0) {
                Badge(
                    containerColor = StatusPendingRed,
                    contentColor = Color.White
                ) {
                    Text("$cantidadPendientes")
                }
            }
        }
    ) {
        Surface(
            shape = CircleShape,
            color = if (seleccionado) MaterialTheme.colorScheme.primary else GiuliaTaupeBrand,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            border = BorderStroke(
                width = if (seleccionado) 2.dp else 1.5.dp,
                color = if (seleccionado) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            shadowElevation = if (seleccionado) 4.dp else 2.dp,
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (seleccionado) {
                        Icons.Rounded.ReceiptLong
                    } else {
                        Icons.Outlined.ReceiptLong
                    },
                    contentDescription = "Pedidos",
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

