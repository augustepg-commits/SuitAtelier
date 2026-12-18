package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.backup.TallerBackupPayload
import com.example.ui.CloudBackupUiState
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusPendingRedContainer
import com.example.ui.theme.StatusReadyGreen
import com.example.util.formatearFecha

@Composable
fun RespaldoScreen(
    cantidadMateriales: Int,
    cantidadProductos: Int,
    cantidadPedidosPendientes: Int,
    cantidadVentasConcretadas: Int,
    ocupado: Boolean,
    cloudState: CloudBackupUiState,
    respaldoPendienteConfirmar: TallerBackupPayload?,
    esRespaldoPendienteDeNube: Boolean,
    sugerirNombreArchivo: () -> String,
    onToggleRespaldoAutomatico: (Boolean) -> Unit,
    onRespaldarEnNubeAhora: () -> Unit,
    onSolicitarRestaurarDesdeNube: () -> Unit,
    onIniciarSesionGoogle: () -> Unit,
    onCerrarSesion: () -> Unit,
    onExportarAUri: (Uri) -> Unit,
    onCompartirArchivo: ((Uri, String) -> Unit) -> Unit,
    onCargarDesdeUri: (Uri) -> Unit,
    onConfirmarRestaurar: () -> Unit,
    onCancelarConfirmacion: () -> Unit,
    onErrorLocal: (String) -> Unit,
    onVolverAPedidos: () -> Unit
) {
    BackHandler(onBack = onVolverAPedidos)

    val context = LocalContext.current

    val crearDocumentoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportarAUri(uri)
        }
    }

    val abrirDocumentoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onCargarDesdeUri(uri)
        }
    }

    val accionesOcupadas = ocupado || cloudState.sincronizandoNube

    // Tarjeta Cuenta de Google y respaldo automático en la nube (o modo invitado)
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_backup_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (cloudState.esModoInvitado) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Modo invitado",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }

                Text(
                    text = "Estás usando la aplicación sin cuenta de Google. Todos tus datos se guardan solo en este teléfono. Inicia sesión con Google cuando quieras activar el respaldo automático en la nube.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    enabled = !ocupado,
                    onClick = onIniciarSesionGoogle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("guest_sign_in_google_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Login,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Iniciar sesión con Google")
                }
            } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when {
                        cloudState.sincronizandoNube -> Icons.Rounded.CloudSync
                        cloudState.errorNube != null -> Icons.Rounded.CloudOff
                        cloudState.existeRespaldoEnNube -> Icons.Rounded.CloudDone
                        else -> Icons.Rounded.AccountCircle
                    },
                    contentDescription = null,
                    tint = when {
                        cloudState.errorNube != null -> StatusPendingRed
                        cloudState.existeRespaldoEnNube -> StatusReadyGreen
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Respaldo automático en Google",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cuenta vinculada",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = cloudState.userEmail?.takeIf { it.isNotBlank() } ?: "Sesión de Google activa",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val textoEstadoNube = when {
                cloudState.sincronizandoNube -> "Sincronizando con tu cuenta de Google…"
                cloudState.ultimoRespaldoNubeMillis != null -> {
                    val fotosTexto = cloudState.conteoNubeImagenes?.let { ", $it fotos" }.orEmpty()
                    "Último respaldo: ${formatearFecha(cloudState.ultimoRespaldoNubeMillis)} " +
                        "(${cloudState.conteoNubeMateriales} mat., ${cloudState.conteoNubeProductos} prod., ${cloudState.conteoNubePedidos} ped.$fotosTexto)"
                }
                else -> "Aún no hay un respaldo guardado en tu cuenta de Google."
            }
            Text(
                text = textoEstadoNube,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (cloudState.errorNube != null) {
                Surface(
                    color = StatusPendingRedContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = cloudState.errorNube,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusPendingRed,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Guardar cambios automáticamente",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Sube tus datos, cuentas e imágenes al hacer cambios.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = cloudState.respaldoAutomaticoActivo,
                    onCheckedChange = onToggleRespaldoAutomatico,
                    modifier = Modifier.testTag("auto_backup_switch")
                )
            }

            if (cloudState.sincronizandoNube) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Button(
                enabled = !accionesOcupadas,
                onClick = onRespaldarEnNubeAhora,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("cloud_backup_now_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Respaldar ahora en la nube")
            }

            OutlinedButton(
                enabled = !accionesOcupadas,
                onClick = onSolicitarRestaurarDesdeNube,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("cloud_restore_now_button")
            ) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Restaurar desde la nube")
            }

            Text(
                text = "Las fotos de productos y materiales ahora también se respaldan automáticamente en tu cuenta de Google.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            TextButton(
                enabled = !accionesOcupadas,
                onClick = onCerrarSesion,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("backup_sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión de Google")
            }
            }
        }
    }

    // Tarjeta resumen de datos actuales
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
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Datos en este teléfono",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Text(
                text = "Tu respaldo incluye inventario, productos con sus recetas, imágenes, pedidos pendientes, ventas concretadas y ajustes del taller.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResumenDatoChip("Materiales", cantidadMateriales, Modifier.weight(1f))
                ResumenDatoChip("Productos", cantidadProductos, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResumenDatoChip("Pendientes", cantidadPedidosPendientes, Modifier.weight(1f))
                ResumenDatoChip("Ventas", cantidadVentasConcretadas, Modifier.weight(1f))
            }

            if (ocupado) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }

    // Tarjeta Exportar respaldo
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
                Icon(
                    imageVector = Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Exportar respaldo",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Text(
                text = "Genera un archivo .json con tus datos e imágenes y elige guardarlo en tu teléfono o directamente en Google Drive para pasar tu taller a otro celular.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                enabled = !accionesOcupadas,
                onClick = {
                    try {
                        crearDocumentoLauncher.launch(sugerirNombreArchivo())
                    } catch (_: ActivityNotFoundException) {
                        onErrorLocal("No se encontró un selector de archivos en el dispositivo.")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("export_backup_file_button")
            ) {
                Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Guardar archivo (.json) en Drive o teléfono")
            }

            OutlinedButton(
                enabled = !accionesOcupadas,
                onClick = {
                    onCompartirArchivo { uri, nombreArchivo ->
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Respaldo $nombreArchivo")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        try {
                            context.startActivity(
                                Intent.createChooser(intent, "Enviar o subir respaldo a Google Drive")
                            )
                        } catch (_: ActivityNotFoundException) {
                            onErrorLocal("No hay aplicaciones disponibles para compartir el archivo.")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("share_backup_file_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Compartir / Subir copia a Google Drive")
            }
        }
    }

    // Tarjeta Cargar / Restaurar respaldo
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
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Cargar respaldo",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Text(
                text = "Si cambiaste de celular o quieres recuperar una copia anterior, selecciona tu archivo .json desde Google Drive o desde tus archivos locales.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedButton(
                enabled = !accionesOcupadas,
                onClick = {
                    try {
                        abrirDocumentoLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    } catch (_: ActivityNotFoundException) {
                        onErrorLocal("No se encontró un selector de archivos en el dispositivo.")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("import_backup_file_button")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cargar archivo de respaldo (.json)")
            }
        }
    }

    if (respaldoPendienteConfirmar != null) {
        AlertDialog(
            onDismissRequest = onCancelarConfirmacion,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Backup,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Confirmar restauración",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (esRespaldoPendienteDeNube) {
                            "Respaldo en tu cuenta de Google encontrado para:"
                        } else {
                            "Archivo válido encontrado para:"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = respaldoPendienteConfirmar.config.nombreTaller,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (esRespaldoPendienteDeNube) {
                            "Guardado: ${formatearFecha(respaldoPendienteConfirmar.fechaExportacionMillis)}"
                        } else {
                            "Exportado: ${formatearFecha(respaldoPendienteConfirmar.fechaExportacionMillis)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("• Materiales: ${respaldoPendienteConfirmar.materiales.size}")
                    Text("• Productos y recetas: ${respaldoPendienteConfirmar.productos.size}")
                    Text("• Pedidos totales: ${respaldoPendienteConfirmar.pedidos.size}")
                    Text("• Imágenes guardadas: ${respaldoPendienteConfirmar.totalImagenesRespaldadas}")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Al restaurar, se reemplazarán los datos actuales de este dispositivo por los del respaldo seleccionado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusPendingRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmarRestaurar,
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                ) {
                    Text("Restaurar datos")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onCancelarConfirmacion,
                    modifier = Modifier.testTag("cancel_restore_backup_button")
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ResumenDatoChip(
    etiqueta: String,
    cantidad: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$cantidad",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
