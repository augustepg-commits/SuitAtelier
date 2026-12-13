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
import androidx.compose.material.icons.rounded.Backup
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
import com.example.ui.theme.StatusPendingRed
import com.example.util.formatearFecha

@Composable
fun RespaldoScreen(
    cantidadMateriales: Int,
    cantidadProductos: Int,
    cantidadPedidosPendientes: Int,
    cantidadVentasConcretadas: Int,
    ocupado: Boolean,
    respaldoPendienteConfirmar: TallerBackupPayload?,
    sugerirNombreArchivo: () -> String,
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
                text = "Tu respaldo incluye inventario, productos con sus recetas, pedidos pendientes, ventas concretadas y ajustes del taller.",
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
                text = "Genera un archivo .json y elige guardarlo en la memoria de tu teléfono (Descargas) o directamente en Google Drive para tener una copia segura o pasar tus datos a otro celular.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                enabled = !ocupado,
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
                enabled = !ocupado,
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
                enabled = !ocupado,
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
                        text = "Archivo válido encontrado para:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = respaldoPendienteConfirmar.config.nombreTaller,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Exportado: ${formatearFecha(respaldoPendienteConfirmar.fechaExportacionMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("• Materiales: ${respaldoPendienteConfirmar.materiales.size}")
                    Text("• Productos y recetas: ${respaldoPendienteConfirmar.productos.size}")
                    Text("• Pedidos totales: ${respaldoPendienteConfirmar.pedidos.size}")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Al restaurar, se reemplazarán los datos actuales de este dispositivo por los del archivo seleccionado.",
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
