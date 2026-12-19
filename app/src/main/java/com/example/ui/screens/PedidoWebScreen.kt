package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProductoEntity
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.defaultMetodosCobroConfig
import com.example.ui.WebStoreUiState
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusPendingRedContainer
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusReadyGreenContainer
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningAmberContainer
import com.example.util.ProductoMiniatura
import com.example.util.formatearFecha
import com.example.util.formatearNumero

@Composable
fun PedidoWebScreen(
    esModoInvitado: Boolean,
    nombreTaller: String,
    productos: List<ProductoEntity>,
    moneda: String,
    metodosCobro: MetodosCobroConfig = defaultMetodosCobroConfig(),
    tieneUbicacionTaller: Boolean = false,
    direccionTaller: String = "",
    webStoreState: WebStoreUiState,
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
    onErrorLocal: (String) -> Unit,
    onVolverAMenu: () -> Unit
) {
    BackHandler(onBack = onVolverAMenu)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onVolverAMenu,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("web_orders_back_to_menu_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.web_orders_back_to_menu))
            }
        }

        if (esModoInvitado) {
            PedidoWebInvitadoCard(onIniciarSesionGoogle = onIniciarSesionGoogle)
        } else {
            PedidoWebControlCard(
                webStoreState = webStoreState,
                metodosCobro = metodosCobro,
                tieneUbicacionTaller = tieneUbicacionTaller,
                direccionTaller = direccionTaller,
                onToggleCatalogoWeb = onToggleCatalogoWeb,
                onPublicarCatalogoAhora = onPublicarCatalogoAhora,
                onBuscarPedidosWebAhora = onBuscarPedidosWebAhora,
                onActualizarDominioWeb = onActualizarDominioWeb,
                onAcortarEnlaceWeb = onAcortarEnlaceWeb,
                onUsarEnlaceCompleto = onUsarEnlaceCompleto,
                onAbrirConfigCobros = onAbrirConfigCobros,
                notificacionesActivas = notificacionesActivas,
                onActivarNotificaciones = onActivarNotificaciones,
                onMensajeInfo = onMensajeInfo,
                onErrorLocal = onErrorLocal
            )

            OutlinedButton(
                onClick = onAbrirOpcionesCatalogo,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("web_orders_open_catalog_options_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Colores, público y pliegues disponibles")
            }

            PedidoWebVistaPreviaCard(
                productos = productos,
                moneda = moneda
            )
        }
    }
}

@Composable
private fun PedidoWebInvitadoCard(
    onIniciarSesionGoogle: () -> Unit
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.web_orders_guest_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.web_orders_guest_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.web_orders_guest_privacy),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onIniciarSesionGoogle,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("web_orders_guest_sign_in_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Login,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.auth_sign_in_google))
            }
        }
    }
}

@Composable
private fun PedidoWebControlCard(
    webStoreState: WebStoreUiState,
    metodosCobro: MetodosCobroConfig,
    tieneUbicacionTaller: Boolean,
    direccionTaller: String,
    onToggleCatalogoWeb: (Boolean) -> Unit,
    onPublicarCatalogoAhora: () -> Unit,
    onBuscarPedidosWebAhora: () -> Unit,
    onActualizarDominioWeb: (String) -> Unit,
    onAcortarEnlaceWeb: () -> Unit,
    onUsarEnlaceCompleto: () -> Unit,
    onAbrirConfigCobros: () -> Unit,
    notificacionesActivas: Boolean,
    onActivarNotificaciones: () -> Unit,
    onMensajeInfo: (String) -> Unit,
    onErrorLocal: (String) -> Unit
) {
    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.web_orders_copied_feedback)
    val shareSubject = stringResource(R.string.web_orders_share_subject)
    val enlaceParaCompartir = webStoreState.urlParaCompartir
    val shareText = stringResource(R.string.web_orders_share_message, enlaceParaCompartir)
    val tieneEnlaceCorto = webStoreState.urlCorta.isNotBlank()
    var editandoDominio by rememberSaveable { mutableStateOf(false) }
    var borradorDominio by remember(webStoreState.dominioBase, editandoDominio) {
        mutableStateOf(webStoreState.dominioBase)
    }

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.web_orders_header_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                Surface(
                    color = if (webStoreState.catalogoActivo) {
                        StatusReadyGreenContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = CircleShape
                ) {
                    Text(
                        text = stringResource(
                            if (webStoreState.catalogoActivo) {
                                R.string.web_orders_status_active
                            } else {
                                R.string.web_orders_status_inactive
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (webStoreState.catalogoActivo) {
                            StatusReadyGreen
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.web_orders_toggle_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(
                                if (webStoreState.catalogoActivo) {
                                    R.string.web_orders_toggle_subtitle_on
                                } else {
                                    R.string.web_orders_toggle_subtitle_off
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = webStoreState.catalogoActivo,
                        onCheckedChange = onToggleCatalogoWeb,
                        enabled = !webStoreState.sincronizando,
                        modifier = Modifier.testTag("web_store_toggle_switch")
                    )
                }
            }

            if (webStoreState.ultimaPublicacionMillis != null) {
                Text(
                    text = "Última publicación: ${formatearFecha(webStoreState.ultimaPublicacionMillis)} • ${webStoreState.productosPublicadosCount} producto(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (webStoreState.catalogoActivo) {
                Text(
                    text = "Sincronización automática activa: cualquier cambio en productos, colores o precios se publica solo en la web.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusReadyGreen
                )
            }

            Surface(
                color = if (notificacionesActivas) StatusReadyGreenContainer else StatusWarningAmberContainer,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (notificacionesActivas) {
                        StatusReadyGreen.copy(alpha = 0.35f)
                    } else {
                        StatusWarningAmber.copy(alpha = 0.45f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web_orders_notifications_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = if (notificacionesActivas) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            contentDescription = null,
                            tint = if (notificacionesActivas) StatusReadyGreen else StatusWarningAmber,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (notificacionesActivas) {
                                    R.string.web_orders_notifications_active
                                } else {
                                    R.string.web_orders_notifications_inactive
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (notificacionesActivas) StatusReadyGreen else StatusWarningAmber
                        )
                    }
                    if (!notificacionesActivas) {
                        Button(
                            onClick = onActivarNotificaciones,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("enable_web_notifications_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.web_orders_notifications_enable_btn))
                        }
                    }
                }
            }

            if (webStoreState.catalogoActivo) {
                OutlinedButton(
                    onClick = {
                        val settingsIntent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        runCatching {
                            context.startActivity(settingsIntent)
                        }.onFailure {
                            onErrorLocal("No se pudieron abrir los ajustes de la aplicación.")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_app_battery_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Batería sin restricciones (avisos)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!webStoreState.errorWeb.isNullOrBlank()) {
                Surface(
                    color = StatusPendingRedContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = StatusPendingRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = webStoreState.errorWeb,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusPendingRed
                        )
                    }
                }
            }

            if (webStoreState.urlTienda.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.web_orders_link_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { editandoDominio = !editandoDominio },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("edit_web_store_domain_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(
                                    if (editandoDominio) {
                                        R.string.web_orders_cancel
                                    } else {
                                        R.string.web_orders_edit_domain
                                    }
                                )
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (tieneEnlaceCorto) {
                                Surface(
                                    color = StatusReadyGreenContainer,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = stringResource(R.string.web_orders_short_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusReadyGreen,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = enlaceParaCompartir,
                                style = if (tieneEnlaceCorto) {
                                    MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                } else {
                                    MaterialTheme.typography.bodySmall
                                },
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (tieneEnlaceCorto) {
                                Text(
                                    text = "Original: ${webStoreState.urlTienda}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (!tieneEnlaceCorto) {
                        FilledTonalButton(
                            onClick = onAcortarEnlaceWeb,
                            enabled = !webStoreState.acortandoEnlace,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("shorten_web_store_link_button")
                        ) {
                            if (webStoreState.acortandoEnlace) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (webStoreState.acortandoEnlace) {
                                        R.string.web_orders_shortening
                                    } else {
                                        R.string.web_orders_shorten_link
                                    }
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        TextButton(
                            onClick = onUsarEnlaceCompleto,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("restore_full_web_store_link_button")
                        ) {
                            Text(stringResource(R.string.web_orders_use_full_link))
                        }
                    }
                }
            }

            if (editandoDominio) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = borradorDominio,
                        onValueChange = { borradorDominio = it },
                        label = { Text(stringResource(R.string.web_orders_domain_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("web_store_domain_input")
                    )
                    Button(
                        onClick = {
                            onActualizarDominioWeb(borradorDominio)
                            editandoDominio = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_web_store_domain_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.web_orders_save_domain))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("Enlace tienda web", enlaceParaCompartir)
                            )
                            onMensajeInfo(copiedMessage)
                        } else {
                            onErrorLocal("No se pudo acceder al portapapeles.")
                        }
                    },
                    enabled = enlaceParaCompartir.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("copy_web_store_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.web_orders_copy_link),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, "Compartir enlace"))
                        }.onFailure {
                            onErrorLocal("No se encontró una aplicación para compartir el enlace.")
                        }
                    },
                    enabled = enlaceParaCompartir.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("share_web_store_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.web_orders_share_link),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPublicarCatalogoAhora,
                    enabled = !webStoreState.sincronizando,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sync_web_catalog_button")
                ) {
                    if (webStoreState.sincronizando) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (webStoreState.sincronizando) {
                                R.string.web_orders_syncing
                            } else {
                                R.string.web_orders_sync_catalog
                            }
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onBuscarPedidosWebAhora,
                    enabled = !webStoreState.revisandoPedidos,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("refresh_web_orders_button")
                ) {
                    if (webStoreState.revisandoPedidos) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (webStoreState.revisandoPedidos) {
                                R.string.web_orders_checking
                            } else {
                                R.string.web_orders_check_orders
                            }
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val resumenCobros = buildList {
                val cn = metodosCobro.cuentasNacionalesActivas.size
                val pm = metodosCobro.pagosMovilesActivos.size
                if (pm > 0) add("$pm Pago móvil")
                if (cn > 0) add("$cn Banco")
                if (metodosCobro.binanceActivoYValido) add("Binance")
            }.joinToString(" • ").ifEmpty { "Sin métodos activos" }
            val textoTasa = if (metodosCobro.tasaEuroBcvEfectiva > 0.0) {
                " • Euro BCV: ${formatearNumero(metodosCobro.tasaEuroBcvEfectiva)} Bs."
            } else {
                ""
            }

            OutlinedButton(
                onClick = onAbrirConfigCobros,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("web_orders_payment_methods_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Métodos de cobro y tasa BCV",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$resumenCobros$textoTasa",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedButton(
                onClick = onAbrirConfigCobros,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("web_orders_workshop_location_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = if (tieneUbicacionTaller) StatusReadyGreen else StatusWarningAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ubicación del taller (Delivery)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (tieneUbicacionTaller) {
                            direccionTaller.ifBlank { "Coordenadas listas para Delivery" }
                        } else {
                            "Sin configurar — Toca para fijar en Configuración"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (tieneUbicacionTaller) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            StatusWarningAmber
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            HorizontalDivider()

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.web_orders_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.web_orders_hosting_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun PedidoWebVistaPreviaCard(
    productos: List<ProductoEntity>,
    moneda: String
) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.web_orders_preview_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = stringResource(R.string.web_orders_preview_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (productos.isEmpty()) {
                Text(
                    text = stringResource(R.string.web_orders_preview_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val ordenados = remember(productos) {
                    productos.sortedBy { it.nombre.lowercase() }
                }
                for (prod in ordenados) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductoMiniatura(
                                imagenPath = prod.imagenPath,
                                contentDescription = prod.nombre,
                                size = 48.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prod.nombre,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (prod.genero.isNotBlank()) {
                                    Text(
                                        text = prod.genero,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "$moneda${formatearNumero(prod.precioVenta)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
