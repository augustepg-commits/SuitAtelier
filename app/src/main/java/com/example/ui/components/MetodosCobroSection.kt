package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.BANCOS_VENEZUELA_SUGERIDOS
import com.example.data.repository.BinanceConfig
import com.example.data.repository.CuentaNacionalConfig
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.PagoMovilConfig
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusPendingRedContainer
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusReadyGreenContainer
import com.example.util.formatearNumero
import com.example.util.parsearDecimal
import java.util.UUID

@Composable
fun MetodosCobroSection(
    metodosCobro: MetodosCobroConfig,
    consultandoTasaBcv: Boolean,
    onConsultarTasaEuroBcv: () -> Unit,
    onGuardarTasaManual: (Double) -> Unit,
    onGuardarCuentaNacional: (CuentaNacionalConfig) -> Unit,
    onEliminarCuentaNacional: (String) -> Unit,
    onGuardarPagoMovil: (PagoMovilConfig) -> Unit,
    onEliminarPagoMovil: (String) -> Unit,
    onGuardarBinance: (BinanceConfig) -> Unit
) {
    var mostrarCuentasNacionales by remember { mutableStateOf(false) }
    var mostrarPagoMovil by remember { mutableStateOf(false) }
    var mostrarBinance by remember { mutableStateOf(false) }
    var mostrarTasaManualDialog by remember { mutableStateOf(false) }

    val activasCuentas = metodosCobro.cuentasNacionalesActivas.size
    val activosPagoMovil = metodosCobro.pagosMovilesActivos.size
    val tasaEfectiva = metodosCobro.tasaEuroBcvEfectiva

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Métodos de cobros",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Las cuentas activas aparecen al cliente cuando elija pagar en la web.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Tarjeta de tasa Euro BCV
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CurrencyExchange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Tasa Euro BCV (para Bs.)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (tasaEfectiva > 0.0) {
                                        val origen = if (metodosCobro.tasaEuroBcvManual > 0.0) "Manual" else "BCV en línea"
                                        "Bs. ${formatearNumero(tasaEfectiva)} / $ ($origen)"
                                    } else {
                                        "Sin tasa cargada aún (toca actualizar)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (metodosCobro.tasaEuroBcvActualizada.isNotBlank() && metodosCobro.tasaEuroBcvManual <= 0.0) {
                                    Text(
                                        text = "Act.: ${metodosCobro.tasaEuroBcvActualizada}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onConsultarTasaEuroBcv,
                            enabled = !consultandoTasaBcv,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("refresh_euro_bcv_btn")
                        ) {
                            if (consultandoTasaBcv) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (consultandoTasaBcv) "Consultando…" else "Actualizar BCV",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        TextButton(
                            onClick = { mostrarTasaManualDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("manual_euro_bcv_btn")
                        ) {
                            Text(
                                text = if (metodosCobro.tasaEuroBcvManual > 0.0) "Editar manual" else "Fijar manual",
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            MetodoCobroHubCard(
                icon = Icons.Rounded.AccountBalance,
                titulo = "Cuentas nacionales",
                subtitulo = if (activasCuentas == 1) {
                    "Tienes 1 cuenta activa"
                } else {
                    "Tienes $activasCuentas cuentas activas"
                },
                activo = activasCuentas > 0,
                testTag = "hub_cuentas_nacionales_card",
                onClick = { mostrarCuentasNacionales = true }
            )

            MetodoCobroHubCard(
                icon = Icons.Rounded.PhoneAndroid,
                titulo = "Pago móvil",
                subtitulo = if (activosPagoMovil == 1) {
                    "Tienes 1 cuenta activa"
                } else {
                    "Tienes $activosPagoMovil cuentas activas"
                },
                activo = activosPagoMovil > 0,
                testTag = "hub_pago_movil_card",
                onClick = { mostrarPagoMovil = true }
            )

            MetodoCobroHubCard(
                icon = Icons.Rounded.AccountBalanceWallet,
                titulo = "Binance",
                subtitulo = if (metodosCobro.binanceActivoYValido) {
                    "Activo • Pay ID ${metodosCobro.binance.payId.ifBlank { metodosCobro.binance.email }}"
                } else {
                    "Editar cuenta"
                },
                activo = metodosCobro.binanceActivoYValido,
                testTag = "hub_binance_card",
                onClick = { mostrarBinance = true }
            )
        }
    }

    if (mostrarCuentasNacionales) {
        DialogoListaCuentasNacionales(
            cuentas = metodosCobro.cuentasNacionales,
            onGuardarCuenta = onGuardarCuentaNacional,
            onEliminarCuenta = onEliminarCuentaNacional,
            onCerrar = { mostrarCuentasNacionales = false }
        )
    }

    if (mostrarPagoMovil) {
        DialogoListaPagosMoviles(
            cuentas = metodosCobro.pagosMoviles,
            onGuardarCuenta = onGuardarPagoMovil,
            onEliminarCuenta = onEliminarPagoMovil,
            onCerrar = { mostrarPagoMovil = false }
        )
    }

    if (mostrarBinance) {
        DialogoEditarBinance(
            inicial = metodosCobro.binance,
            onGuardar = {
                onGuardarBinance(it)
                mostrarBinance = false
            },
            onCerrar = { mostrarBinance = false }
        )
    }

    if (mostrarTasaManualDialog) {
        DialogoTasaBcvManual(
            tasaManualActual = metodosCobro.tasaEuroBcvManual,
            onGuardar = {
                onGuardarTasaManual(it)
                mostrarTasaManualDialog = false
            },
            onCerrar = { mostrarTasaManualDialog = false }
        )
    }
}

@Composable
private fun MetodoCobroHubCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    titulo: String,
    subtitulo: String,
    activo: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (activo) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (activo) StatusReadyGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Abrir $titulo",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EstatusBadge(activo: Boolean) {
    Surface(
        color = if (activo) StatusReadyGreenContainer else StatusPendingRedContainer,
        shape = CircleShape
    ) {
        Text(
            text = if (activo) "Activo" else "Desactivada",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (activo) StatusReadyGreen else StatusPendingRed,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun DialogoListaCuentasNacionales(
    cuentas: List<CuentaNacionalConfig>,
    onGuardarCuenta: (CuentaNacionalConfig) -> Unit,
    onEliminarCuenta: (String) -> Unit,
    onCerrar: () -> Unit
) {
    var cuentaEditando by remember { mutableStateOf<CuentaNacionalConfig?>(null) }
    var creandoNueva by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = "Cuentas nacionales",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (cuentas.isEmpty()) {
                    Text(
                        text = "No tienes cuentas nacionales registradas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    for (cuenta in cuentas) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = cuenta.banco,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    EstatusBadge(activo = cuenta.activo)
                                }
                                Text(
                                    text = "${cuenta.titular} • ${cuenta.ciRif}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = cuenta.numeroCuenta,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { cuentaEditando = cuenta }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Editar cuenta ${cuenta.banco}",
                                            tint = StatusReadyGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onEliminarCuenta(cuenta.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar cuenta ${cuenta.banco}",
                                            tint = StatusPendingRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (cuentas.size < 20) {
                    OutlinedButton(
                        onClick = { creandoNueva = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_national_account_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Agregar cuenta nacional")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onCerrar) {
                Text("Listo")
            }
        }
    )

    val objetivo = if (creandoNueva) {
        CuentaNacionalConfig(
            id = UUID.randomUUID().toString(),
            banco = "Banesco",
            titular = "",
            ciRif = "",
            numeroCuenta = "",
            activo = true
        )
    } else {
        cuentaEditando
    }
    if (objetivo != null) {
        DialogoEditarCuentaNacional(
            inicial = objetivo,
            esNueva = creandoNueva,
            onGuardar = {
                onGuardarCuenta(it)
                creandoNueva = false
                cuentaEditando = null
            },
            onCerrar = {
                creandoNueva = false
                cuentaEditando = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoEditarCuentaNacional(
    inicial: CuentaNacionalConfig,
    esNueva: Boolean,
    onGuardar: (CuentaNacionalConfig) -> Unit,
    onCerrar: () -> Unit
) {
    var banco by remember(inicial.id) { mutableStateOf(inicial.banco) }
    var titular by remember(inicial.id) { mutableStateOf(inicial.titular) }
    var ciRif by remember(inicial.id) { mutableStateOf(inicial.ciRif) }
    var numeroCuenta by remember(inicial.id) { mutableStateOf(inicial.numeroCuenta) }
    var activo by remember(inicial.id) { mutableStateOf(inicial.activo) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = if (esNueva) "Agregar cuenta nacional" else "Editar cuenta nacional",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (b in BANCOS_VENEZUELA_SUGERIDOS.take(6)) {
                        FilterChip(
                            selected = banco.equals(b, ignoreCase = true),
                            onClick = { banco = b },
                            label = { Text(b) }
                        )
                    }
                }
                OutlinedTextField(
                    value = banco,
                    onValueChange = { banco = it },
                    label = { Text("Banco *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = titular,
                    onValueChange = { titular = it },
                    label = { Text("Titular o Razón Social *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ciRif,
                    onValueChange = { ciRif = it },
                    label = { Text("CI / RIF *") },
                    placeholder = { Text("Ej. V26803613") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = numeroCuenta,
                    onValueChange = { numeroCuenta = it.filter { ch -> ch.isDigit() || ch == '-' } },
                    label = { Text("Número de cuenta *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Estatus", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (activo) "Activo (visible en tienda web)" else "Desactivada",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = activo, onCheckedChange = { activo = it })
                }
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = StatusPendingRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (banco.isBlank() || titular.isBlank() || ciRif.isBlank() || numeroCuenta.isBlank()) {
                        error = "Completa banco, titular, CI/RIF y número de cuenta."
                    } else {
                        onGuardar(
                            inicial.copy(
                                banco = banco.trim().take(80),
                                titular = titular.trim().take(120),
                                ciRif = ciRif.trim().uppercase().take(40),
                                numeroCuenta = numeroCuenta.trim().take(40),
                                activo = activo
                            )
                        )
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    )
}

@Composable
private fun DialogoListaPagosMoviles(
    cuentas: List<PagoMovilConfig>,
    onGuardarCuenta: (PagoMovilConfig) -> Unit,
    onEliminarCuenta: (String) -> Unit,
    onCerrar: () -> Unit
) {
    var cuentaEditando by remember { mutableStateOf<PagoMovilConfig?>(null) }
    var creandoNueva by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = "Pago móvil",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (cuentas.isEmpty()) {
                    Text(
                        text = "No tienes cuentas de Pago móvil registradas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    for (cuenta in cuentas) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = cuenta.banco,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    EstatusBadge(activo = cuenta.activo)
                                }
                                Text(
                                    text = "${cuenta.titular} • ${cuenta.ciRif}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Tel: ${cuenta.telefono}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { cuentaEditando = cuenta }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Editar pago móvil ${cuenta.banco}",
                                            tint = StatusReadyGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onEliminarCuenta(cuenta.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar pago móvil ${cuenta.banco}",
                                            tint = StatusPendingRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (cuentas.size < 20) {
                    OutlinedButton(
                        onClick = { creandoNueva = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_pago_movil_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Agregar pago móvil")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onCerrar) {
                Text("Listo")
            }
        }
    )

    val objetivo = if (creandoNueva) {
        PagoMovilConfig(
            id = UUID.randomUUID().toString(),
            banco = "Banesco",
            titular = "",
            ciRif = "",
            telefono = "",
            activo = true
        )
    } else {
        cuentaEditando
    }
    if (objetivo != null) {
        DialogoEditarPagoMovil(
            inicial = objetivo,
            esNueva = creandoNueva,
            onGuardar = {
                onGuardarCuenta(it)
                creandoNueva = false
                cuentaEditando = null
            },
            onCerrar = {
                creandoNueva = false
                cuentaEditando = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoEditarPagoMovil(
    inicial: PagoMovilConfig,
    esNueva: Boolean,
    onGuardar: (PagoMovilConfig) -> Unit,
    onCerrar: () -> Unit
) {
    var banco by remember(inicial.id) { mutableStateOf(inicial.banco) }
    var titular by remember(inicial.id) { mutableStateOf(inicial.titular) }
    var ciRif by remember(inicial.id) { mutableStateOf(inicial.ciRif) }
    var telefono by remember(inicial.id) { mutableStateOf(inicial.telefono) }
    var activo by remember(inicial.id) { mutableStateOf(inicial.activo) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = if (esNueva) "Agregar Pago móvil" else "Editar Pago móvil",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (b in BANCOS_VENEZUELA_SUGERIDOS.take(6)) {
                        FilterChip(
                            selected = banco.equals(b, ignoreCase = true),
                            onClick = { banco = b },
                            label = { Text(b) }
                        )
                    }
                }
                OutlinedTextField(
                    value = banco,
                    onValueChange = { banco = it },
                    label = { Text("Banco *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = titular,
                    onValueChange = { titular = it },
                    label = { Text("Titular o Razón Social *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ciRif,
                    onValueChange = { ciRif = it },
                    label = { Text("CI / RIF *") },
                    placeholder = { Text("Ej. V26803613") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = telefono,
                    onValueChange = { telefono = it },
                    label = { Text("Número de teléfono *") },
                    placeholder = { Text("Ej. 04124431998") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Estatus", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (activo) "Activo (visible en tienda web)" else "Desactivada",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = activo, onCheckedChange = { activo = it })
                }
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = StatusPendingRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (banco.isBlank() || titular.isBlank() || ciRif.isBlank() || telefono.isBlank()) {
                        error = "Completa banco, titular, CI/RIF y teléfono."
                    } else {
                        onGuardar(
                            inicial.copy(
                                banco = banco.trim().take(80),
                                titular = titular.trim().take(120),
                                ciRif = ciRif.trim().uppercase().take(40),
                                telefono = telefono.trim().take(30),
                                activo = activo
                            )
                        )
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    )
}

@Composable
private fun DialogoEditarBinance(
    inicial: BinanceConfig,
    onGuardar: (BinanceConfig) -> Unit,
    onCerrar: () -> Unit
) {
    var email by remember(inicial) { mutableStateOf(inicial.email) }
    var telefono by remember(inicial) { mutableStateOf(inicial.telefono) }
    var payId by remember(inicial) { mutableStateOf(inicial.payId) }
    var activo by remember(inicial) { mutableStateOf(inicial.activo) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                text = "Editar Binance",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = telefono,
                    onValueChange = { telefono = it },
                    label = { Text("Teléfono") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = payId,
                    onValueChange = { payId = it },
                    label = { Text("Pay ID") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Estatus", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (activo) "Activo" else "Desactivada",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (activo) StatusReadyGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = activo, onCheckedChange = { activo = it })
                }
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = StatusPendingRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (activo && email.isBlank() && payId.isBlank() && telefono.isBlank()) {
                        error = "Ingresa al menos el Email o Pay ID para activar Binance."
                    } else {
                        onGuardar(
                            BinanceConfig(
                                email = email.trim().take(120),
                                telefono = telefono.trim().take(40),
                                payId = payId.trim().take(80),
                                activo = activo
                            )
                        )
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun DialogoTasaBcvManual(
    tasaManualActual: Double,
    onGuardar: (Double) -> Unit,
    onCerrar: () -> Unit
) {
    var texto by remember(tasaManualActual) {
        mutableStateOf(if (tasaManualActual > 0.0) formatearNumero(tasaManualActual) else "")
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Tasa Euro BCV manual", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Úsala solo si deseas fijar una tasa fija en Bs. Si la dejas vacía o en 0, se usará automáticamente la tasa del BCV en línea.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    label = { Text("Tasa Bs. por 1 USD (ej. 1005.04)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = StatusPendingRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limpia = texto.trim()
                    if (limpia.isEmpty()) {
                        onGuardar(0.0)
                    } else {
                        val valor = parsearDecimal(limpia)
                        if (valor == null || valor < 0.0) {
                            error = "Escribe un monto válido en Bs."
                        } else {
                            onGuardar(valor)
                        }
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            Row {
                if (tasaManualActual > 0.0) {
                    TextButton(onClick = { onGuardar(0.0) }) {
                        Text("Usar BCV auto")
                    }
                }
                TextButton(onClick = onCerrar) {
                    Text("Cancelar")
                }
            }
        }
    )
}
