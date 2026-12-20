package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.BinanceConfig
import com.example.data.repository.CuentaNacionalConfig
import com.example.data.repository.MetodosCobroConfig
import com.example.data.repository.PagoMovilConfig
import com.example.data.repository.defaultMetodosCobroConfig
import com.example.ui.components.MetodosCobroSection
import com.example.ui.theme.GiuliaTaupeBrand
import com.example.ui.theme.StatusReadyGreen
import com.example.ui.theme.StatusReadyGreenContainer
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningAmberContainer
import com.example.util.WorkshopLocationHelper

@Composable
fun ConfiguracionScreen(
    nombreActual: String,
    monedaActual: String,
    telefonoActual: String = "",
    latitudTaller: Double? = null,
    longitudTaller: Double? = null,
    direccionTaller: String = "",
    tieneUbicacionTaller: Boolean = false,
    obteniendoUbicacionTaller: Boolean = false,
    metodosCobro: MetodosCobroConfig = defaultMetodosCobroConfig(),
    consultandoTasaBcv: Boolean = false,
    onGuardarConfig: (String, String, String) -> Unit,
    onSolicitarGpsTaller: () -> Unit = {},
    onGuardarUbicacionTaller: (String, String) -> Unit = { _, _ -> },
    onConsultarTasaEuroBcv: () -> Unit = {},
    onGuardarTasaManual: (Double) -> Unit = {},
    onGuardarCuentaNacional: (CuentaNacionalConfig) -> Unit = {},
    onEliminarCuentaNacional: (String) -> Unit = {},
    onGuardarPagoMovil: (PagoMovilConfig) -> Unit = {},
    onEliminarPagoMovil: (String) -> Unit = {},
    onGuardarBinance: (BinanceConfig) -> Unit = {},
    onVolverAPedidos: () -> Unit
) {
    BackHandler(onBack = onVolverAPedidos)

    var nombreInput by remember(nombreActual) { mutableStateOf(nombreActual) }
    var monedaInput by remember(monedaActual) { mutableStateOf(monedaActual) }
    var telefonoInput by remember(telefonoActual) { mutableStateOf(telefonoActual) }
    var direccionTallerInput by remember(direccionTaller) { mutableStateOf(direccionTaller) }
    var coordsInput by remember(latitudTaller, longitudTaller) {
        mutableStateOf(WorkshopLocationHelper.formatearCoordenadas(latitudTaller, longitudTaller))
    }

    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(GiuliaTaupeBrand)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_giulia_banner),
                contentDescription = "Logo Giulia Modistería",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.56f)
                            ),
                            startY = 200f
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = nombreInput.trim().ifEmpty { "Giulia Modistería" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "Moneda activa: ${monedaInput.trim().ifEmpty { "$" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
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
            Text(
                text = "Ajustes del taller",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = nombreInput,
                onValueChange = { nombreInput = it },
                label = { Text("Nombre del taller") },
                leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("config_workshop_name_input")
            )

            OutlinedTextField(
                value = monedaInput,
                onValueChange = { monedaInput = it },
                label = { Text("Símbolo de moneda (ej. $, €)") },
                leadingIcon = { Icon(Icons.Rounded.AttachMoney, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("config_currency_input")
            )

            OutlinedTextField(
                value = telefonoInput,
                onValueChange = { telefonoInput = it },
                label = { Text("WhatsApp del taller (para la web)") },
                placeholder = { Text("Ej. +58 414 1234567") },
                supportingText = {
                    Text("Los clientes podrán enviarte el resumen de su pedido directo a este WhatsApp desde el catálogo web.")
                },
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("config_workshop_phone_input")
            )

            Button(
                onClick = { onGuardarConfig(nombreInput, monedaInput, telefonoInput) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_config_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Guardar configuración")
            }
        }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Ubicación del taller (Delivery)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    color = if (tieneUbicacionTaller) StatusReadyGreenContainer else StatusWarningAmberContainer,
                    shape = CircleShape,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (tieneUbicacionTaller) {
                            StatusReadyGreen.copy(alpha = 0.35f)
                        } else {
                            StatusWarningAmber.copy(alpha = 0.45f)
                        }
                    )
                ) {
                    Text(
                        text = if (tieneUbicacionTaller) "Configurada" else "Sin configurar",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (tieneUbicacionTaller) StatusReadyGreen else StatusWarningAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Se usa como punto de origen en OpenStreetMap para calcular la tarifa del Delivery cuando un cliente haga un pedido web.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FilledTonalButton(
                onClick = onSolicitarGpsTaller,
                enabled = !obteniendoUbicacionTaller,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("config_workshop_gps_button")
            ) {
                if (obteniendoUbicacionTaller) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (obteniendoUbicacionTaller) {
                        "Obteniendo ubicación GPS…"
                    } else {
                        "Usar mi ubicación actual (GPS)"
                    }
                )
            }

            OutlinedTextField(
                value = direccionTallerInput,
                onValueChange = { direccionTallerInput = it },
                label = { Text("Dirección de referencia del taller") },
                leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("config_workshop_address_input")
            )

            OutlinedTextField(
                value = coordsInput,
                onValueChange = { coordsInput = it },
                label = { Text("Coordenadas o enlace de OpenStreetMap (opcional)") },
                placeholder = { Text("Ej. 10.480594, -66.903600") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("config_workshop_coords_input")
            )

            Text(
                text = "También puedes abrir OpenStreetMap, copiar las coordenadas o el enlace con ubicación y pegarlo arriba.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { onGuardarUbicacionTaller(direccionTallerInput, coordsInput) },
                enabled = !obteniendoUbicacionTaller,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_workshop_location_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Guardar ubicación del taller")
            }
        }
    }

    MetodosCobroSection(
        metodosCobro = metodosCobro,
        consultandoTasaBcv = consultandoTasaBcv,
        onConsultarTasaEuroBcv = onConsultarTasaEuroBcv,
        onGuardarTasaManual = onGuardarTasaManual,
        onGuardarCuentaNacional = onGuardarCuentaNacional,
        onEliminarCuentaNacional = onEliminarCuentaNacional,
        onGuardarPagoMovil = onGuardarPagoMovil,
        onEliminarPagoMovil = onEliminarPagoMovil,
        onGuardarBinance = onGuardarBinance
    )
}
