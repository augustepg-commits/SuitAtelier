package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.util.AvisoEstadoWhatsApp
import com.example.util.TipoMensajeEstadoPedido
import com.example.util.abrirReciboEnWhatsApp
import com.example.util.compartirReciboTexto
import com.example.util.copiarReciboAlPortapapeles
import com.example.util.generarMensajeCambioEstadoPedido
import com.example.util.generarTextoReciboWhatsApp
import com.example.util.generarYCompartirReciboPdf
import com.example.util.normalizarTelefonoWhatsApp

@Composable
fun DialogoReciboWhatsApp(
    nombreTaller: String,
    pedido: PedidoEntity,
    items: List<PedidoItemEntity>,
    moneda: String,
    onCerrar: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var telefonoInput by remember(pedido.id) {
        mutableStateOf(
            if (pedido.clienteTelefono == "Sin teléfono") "" else pedido.clienteTelefono
        )
    }
    var copiadoReciente by remember(pedido.id) { mutableStateOf(false) }
    var tipoMensajeSeleccionado by remember(pedido.id) { mutableStateOf<TipoMensajeEstadoPedido?>(null) }

    val pedidoParaRecibo = remember(pedido, telefonoInput) {
        pedido.copy(clienteTelefono = telefonoInput.trim().ifEmpty { pedido.clienteTelefono })
    }
    val textoRecibo = remember(nombreTaller, pedidoParaRecibo, items, moneda, tipoMensajeSeleccionado) {
        val tipo = tipoMensajeSeleccionado
        if (tipo == null) {
            generarTextoReciboWhatsApp(
                nombreTaller = nombreTaller,
                pedido = pedidoParaRecibo,
                items = items,
                moneda = moneda
            )
        } else {
            generarMensajeCambioEstadoPedido(
                nombreTaller = nombreTaller,
                pedido = pedidoParaRecibo,
                items = items,
                moneda = moneda,
                tipo = tipo
            )
        }
    }
    val telefonoValido = normalizarTelefonoWhatsApp(telefonoInput).isNotEmpty()

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_whatsapp),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Recibo por WhatsApp",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Pedido #${pedido.numeroPedido} • ${pedido.clienteNombre}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = telefonoInput,
                    onValueChange = { telefonoInput = it },
                    label = { Text("Teléfono de WhatsApp") },
                    placeholder = { Text("Ej. +58 414 1234567") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    supportingText = {
                        Text(
                            text = if (telefonoValido) {
                                "Se abrirá el chat directo con este número."
                            } else {
                                "Agrega el código de país (ej. +58, +57, +52) o elige el contacto al abrir WhatsApp."
                            }
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("whatsapp_phone_input")
                )

                Text(
                    text = "Tipo de mensaje",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = tipoMensajeSeleccionado == null,
                            onClick = { tipoMensajeSeleccionado = null },
                            label = { Text("Recibo") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("whatsapp_tpl_recibo")
                        )
                    }
                    items(TipoMensajeEstadoPedido.entries) { tipo ->
                        FilterChip(
                            selected = tipoMensajeSeleccionado == tipo,
                            onClick = { tipoMensajeSeleccionado = tipo },
                            label = { Text(tipo.etiquetaCorta) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("whatsapp_tpl_${tipo.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = if (tipoMensajeSeleccionado == null) {
                        "Vista previa del recibo"
                    } else {
                        "Vista previa del mensaje"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = textoRecibo,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .padding(12.dp)
                            .testTag("whatsapp_receipt_preview")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            copiarReciboAlPortapapeles(context, textoRecibo)
                            copiadoReciente = true
                            onFeedback("Recibo del Pedido #${pedido.numeroPedido} copiado.")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("whatsapp_copy_receipt_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (copiadoReciente) "Copiado" else "Copiar")
                    }

                    OutlinedButton(
                        onClick = {
                            compartirReciboTexto(context, textoRecibo)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("whatsapp_share_receipt_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Compartir")
                    }
                }

                OutlinedButton(
                    onClick = {
                        generarYCompartirReciboPdf(
                            context = context,
                            nombreTaller = nombreTaller,
                            pedido = pedidoParaRecibo,
                            items = items,
                            moneda = moneda
                        ).onSuccess {
                            onFeedback("Recibo PDF del Pedido #${pedido.numeroPedido} listo.")
                        }.onFailure { err ->
                            onFeedback("No se pudo crear el PDF: ${err.message ?: "error"}")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("whatsapp_pdf_receipt_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Recibo PDF")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = abrirReciboEnWhatsApp(
                        context = context,
                        telefono = telefonoInput,
                        textoRecibo = textoRecibo
                    )
                    if (ok) {
                        onFeedback("Abriendo WhatsApp con el recibo del Pedido #${pedido.numeroPedido}.")
                        onCerrar()
                    } else {
                        copiarReciboAlPortapapeles(context, textoRecibo)
                        onFeedback("No se encontró WhatsApp instalado; el recibo se copió al portapapeles.")
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("whatsapp_send_confirm_button")
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_whatsapp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Enviar por WhatsApp", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCerrar,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
fun DialogoAvisoEstadoWhatsApp(
    aviso: AvisoEstadoWhatsApp,
    onCerrar: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val pedido = aviso.pedido
    var telefonoInput by remember(pedido.id, aviso.tipo) {
        mutableStateOf(
            if (pedido.clienteTelefono == "Sin teléfono") "" else pedido.clienteTelefono
        )
    }
    var copiadoReciente by remember(pedido.id, aviso.tipo) { mutableStateOf(false) }
    val telefonoValido = normalizarTelefonoWhatsApp(telefonoInput).isNotEmpty()

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_whatsapp),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = aviso.tipo.tituloDialogo,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Pedido #${pedido.numeroPedido} • ${pedido.clienteNombre}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "¿Quieres avisar al cliente por WhatsApp sobre este cambio?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = telefonoInput,
                    onValueChange = { telefonoInput = it },
                    label = { Text("Teléfono de WhatsApp") },
                    placeholder = { Text("Ej. +58 414 1234567") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    supportingText = {
                        Text(
                            text = if (telefonoValido) {
                                "Se abrirá el chat directo listo para enviar."
                            } else {
                                "Agrega el código de país (ej. +58) o elige el contacto en WhatsApp."
                            }
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_whatsapp_phone_input")
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = aviso.mensaje,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .padding(12.dp)
                            .testTag("status_whatsapp_message_preview")
                    )
                }

                OutlinedButton(
                    onClick = {
                        copiarReciboAlPortapapeles(context, aviso.mensaje)
                        copiadoReciente = true
                        onFeedback("Mensaje del Pedido #${pedido.numeroPedido} copiado.")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("status_whatsapp_copy_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (copiadoReciente) "Copiado" else "Copiar mensaje")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = abrirReciboEnWhatsApp(
                        context = context,
                        telefono = telefonoInput,
                        textoRecibo = aviso.mensaje
                    )
                    if (ok) {
                        onFeedback("Abriendo WhatsApp para el Pedido #${pedido.numeroPedido}.")
                        onCerrar()
                    } else {
                        copiarReciboAlPortapapeles(context, aviso.mensaje)
                        onFeedback("No se encontró WhatsApp instalado; el mensaje se copió al portapapeles.")
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("status_whatsapp_send_button")
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_whatsapp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Enviar por WhatsApp", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCerrar,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("status_whatsapp_skip_button")
            ) {
                Text("Ahora no")
            }
        }
    )
}

