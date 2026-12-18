package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StatusPendingRed
import com.example.ui.theme.StatusPendingRedContainer
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningAmberContainer
import com.example.util.ItemListaCompras
import com.example.util.compartirReciboTexto
import com.example.util.copiarReciboAlPortapapeles
import com.example.util.formatearNumero
import com.example.util.generarTextoListaCompras

@Composable
fun ShoppingListDialog(
    nombreTaller: String,
    items: List<ItemListaCompras>,
    onCerrar: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val textoCompartir = remember(nombreTaller, items) {
        generarTextoListaCompras(nombreTaller, items)
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        icon = {
            Icon(
                imageVector = Icons.Rounded.ShoppingCart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Lista de compras sugerida",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (items.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = StatusReadyGreen
                        )
                        Text(
                            text = "No tienes faltantes ni materiales por debajo del stock mínimo.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    Text(
                        text = "Calculada según tu stock mínimo y lo que requieren tus pedidos pendientes:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    for (item in items) {
                        val esCritico = item.esCriticoPorPedidos
                        Surface(
                            color = if (esCritico) StatusPendingRedContainer else StatusWarningAmberContainer,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(
                                1.dp,
                                if (esCritico) StatusPendingRed.copy(alpha = 0.4f) else StatusWarningAmber.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.material.nombre,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (esCritico) {
                                        Text(
                                            text = "Urgente",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = StatusPendingRed
                                        )
                                    }
                                }
                                Text(
                                    text = "Stock: ${formatearNumero(item.stockActual)} ${item.material.unidad} • Mín: ${formatearNumero(item.stockMinimo)} ${item.material.unidad}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.requeridoPendientes > 0.0) {
                                    Text(
                                        text = "Necesario para pendientes: ${formatearNumero(item.requeridoPendientes)} ${item.material.unidad}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (esCritico) StatusPendingRed else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (item.sugeridoComprar > 0.0) {
                                    Text(
                                        text = "Sugerido comprar: ${formatearNumero(item.sugeridoComprar)} ${item.material.unidad}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (esCritico) StatusPendingRed else StatusWarningAmber
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                copiarReciboAlPortapapeles(context, textoCompartir)
                                onFeedback("Lista de compras copiada al portapapeles.")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("copy_shopping_list_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copiar")
                        }
                        OutlinedButton(
                            onClick = {
                                compartirReciboTexto(context, textoCompartir)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("share_shopping_list_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Compartir")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onCerrar,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cerrar")
            }
        }
    )
}
