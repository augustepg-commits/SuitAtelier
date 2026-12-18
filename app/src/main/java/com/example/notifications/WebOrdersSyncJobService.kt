package com.example.notifications

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.example.R
import com.example.data.local.WebOrderLineInput
import com.example.data.remote.WebStoreRepository
import com.example.data.repository.TallerRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

object WebOrdersSyncScheduler {
    private const val JOB_ID = 4107
    private const val PERIODIC_INTERVAL_MS = 15L * 60L * 1000L

    fun syncSchedule(context: Context, enabled: Boolean) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        if (!enabled) {
            scheduler.cancel(JOB_ID)
            return
        }
        if (scheduler.getPendingJob(JOB_ID) != null) return

        val component = ComponentName(context, WebOrdersSyncJobService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(PERIODIC_INTERVAL_MS)
            .setPersisted(true)
            .build()
        runCatching { scheduler.schedule(jobInfo) }
    }
}

class WebOrdersSyncJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val appContext = applicationContext
        runCatching {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
        }
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
        val repository = TallerRepository(appContext)
        if (uid.isNullOrBlank() || !repository.esCatalogoWebActivo()) {
            jobFinished(params, false)
            return false
        }

        activeJob?.cancel()
        activeJob = serviceScope.launch {
            var needsReschedule = false
            try {
                val databaseId = runCatching { appContext.getString(R.string.firestore_database_id) }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                val firestore = if (databaseId != null) {
                    FirebaseFirestore.getInstance(databaseId)
                } else {
                    FirebaseFirestore.getInstance()
                }
                val webStoreRepo = WebStoreRepository(firestore)
                val fetchResult = webStoreRepo.fetchPendingWebOrders(uid)
                val orders = fetchResult.getOrElse {
                    needsReschedule = true
                    return@launch
                }
                if (orders.isEmpty()) return@launch

                val moneda = repository.config.value.simboloMoneda
                WebOrderImportLock.mutex.withLock {
                    val yaImportados = repository.obtenerPedidosWebImportadosIds().toMutableSet()
                    for (order in orders) {
                        if (order.id in yaImportados) {
                            webStoreRepo.markWebOrderImported(uid, order.id)
                            continue
                        }
                        val lineas = order.items.map { item ->
                            WebOrderLineInput(
                                productoId = item.productoId,
                                nombreProducto = item.nombreProducto,
                                cantidad = item.cantidad,
                                precioUnitario = item.precioUnitario
                            )
                        }
                        val creado = repository.crearPedidoDesdeWeb(
                            clienteNombre = order.clienteNombre,
                            clienteTelefono = order.clienteTelefono,
                            notasCliente = order.notas,
                            itemsWeb = lineas,
                            metodoEntrega = order.metodoEntrega,
                            modalidadPago = order.modalidadPago,
                            metodoPago = order.metodoPago,
                            cuentaPagoDestino = order.cuentaPagoDestino,
                            montoPagadoUsd = order.montoPagadoUsd,
                            montoPagadoBs = order.montoPagadoBs,
                            tasaEuroBcvUsada = order.tasaEuroBcvUsada,
                            referenciaPago = order.referenciaPago,
                            deliveryCostoUsd = order.deliveryCostoUsd,
                            deliveryDistanciaKm = order.deliveryDistanciaKm,
                            deliveryDireccion = order.deliveryDireccion,
                            envioEmpresa = order.envioEmpresa,
                            envioNombre = order.envioNombre,
                            envioApellido = order.envioApellido,
                            envioCedula = order.envioCedula,
                            envioTelefono = order.envioTelefono,
                            envioOficina = order.envioOficina
                        )
                        creado.onSuccess { pedido ->
                            repository.marcarPedidoWebImportadoLocal(order.id)
                            yaImportados += order.id
                            WebOrderNotificationHelper.notificarNuevoPedidoWeb(
                                context = appContext,
                                pedido = pedido,
                                order = order,
                                moneda = moneda
                            )
                            webStoreRepo.markWebOrderImported(uid, order.id)
                        }
                    }
                }
            } finally {
                jobFinished(params, needsReschedule)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
