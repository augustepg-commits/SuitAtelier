package com.example.ui

import com.example.data.backup.TallerBackupPayload
import com.example.data.local.MaterialEntity
import com.example.data.local.PedidoEntity
import com.example.data.local.PedidoItemEntity
import com.example.data.local.ProductoEntity
import com.example.data.local.RecetaItemEntity
import com.example.data.remote.CloudBackupRepository
import com.example.data.remote.mensajeAmigableFirestore
import com.example.data.repository.TallerConfig
import com.example.data.repository.TallerRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CloudBackupUiState(
    val esModoInvitado: Boolean = false,
    val userEmail: String? = null,
    val respaldoAutomaticoActivo: Boolean = true,
    val sincronizandoNube: Boolean = false,
    val ultimoRespaldoNubeMillis: Long? = null,
    val errorNube: String? = null,
    val respaldoNubeInicialDisponible: TallerBackupPayload? = null,
    val existeRespaldoEnNube: Boolean = false,
    val conteoNubeMateriales: Int = 0,
    val conteoNubeProductos: Int = 0,
    val conteoNubePedidos: Int = 0,
    val conteoNubeImagenes: Int? = null
)

class CloudBackupCoordinator(
    private val scope: CoroutineScope,
    private val repository: TallerRepository,
    private val cloudRepository: CloudBackupRepository,
    private val currentUserId: String,
    private val userEmail: String?,
    private val fingerprintFlow: Flow<Int>,
    private val onStatusMessage: (String, Boolean) -> Unit,
    private val onCloudPayloadForRestore: (TallerBackupPayload) -> Unit
) {
    private val _state = MutableStateFlow(
        CloudBackupUiState(
            userEmail = userEmail,
            respaldoAutomaticoActivo = repository.esRespaldoAutomaticoActivo()
        )
    )
    val state: StateFlow<CloudBackupUiState> = _state.asStateFlow()

    private val syncMutex = Mutex()
    private var metaObserverJob: Job? = null
    private var autoBackupJob: Job? = null
    private var activeUploadJob: Job? = null
    private var initJob: Job? = null
    private var ultimoFingerprintSubido: Int? = null
    private var isStopping = false

    fun iniciar() {
        isStopping = false
        iniciarObservadorMeta()
        initJob?.cancel()
        initJob = scope.launch {
            repository.inicializarSiVacio()
            val linkedUid = repository.obtenerUltimoUidVinculado()
            val metaRes = cloudRepository.obtenerMetaRespaldo(currentUserId)
            val meta = metaRes.getOrNull()

            if (linkedUid != currentUserId && meta != null) {
                _state.update { it.copy(sincronizandoNube = true, errorNube = null) }
                val payloadRes = cloudRepository.descargarRespaldoCompleto(currentUserId)
                payloadRes.onSuccess { payload ->
                    if (payload != null) {
                        _state.update {
                            it.copy(
                                sincronizandoNube = false,
                                respaldoNubeInicialDisponible = payload,
                                errorNube = null
                            )
                        }
                    } else {
                        _state.update { it.copy(sincronizandoNube = false) }
                        repository.guardarUltimoUidVinculado(currentUserId)
                        iniciarAutoRespaldo(subirInmediatoSiActivo = true)
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(
                            sincronizandoNube = false,
                            errorNube = mensajeAmigableFirestore(
                                err,
                                "Encontramos un respaldo en tu cuenta, pero no se pudo descargar ahora."
                            )
                        )
                    }
                }
            } else if (linkedUid != currentUserId && metaRes.isFailure) {
                val err = metaRes.exceptionOrNull()
                _state.update {
                    it.copy(
                        errorNube = if (err != null) {
                            mensajeAmigableFirestore(
                                err,
                                "No se pudo verificar si tienes un respaldo en la nube."
                            )
                        } else {
                            "No se pudo verificar si tienes un respaldo en la nube."
                        }
                    )
                }
            } else {
                if (linkedUid != currentUserId) {
                    repository.guardarUltimoUidVinculado(currentUserId)
                }
                iniciarAutoRespaldo(
                    subirInmediatoSiActivo = meta == null || meta.imagenesCount == null
                )
            }
        }
    }

    fun detener() {
        isStopping = true
        initJob?.cancel()
        autoBackupJob?.cancel()
        activeUploadJob?.cancel()
        metaObserverJob?.cancel()
        initJob = null
        autoBackupJob = null
        activeUploadJob = null
        metaObserverJob = null
    }

    fun toggleRespaldoAutomatico(activo: Boolean) {
        repository.guardarRespaldoAutomaticoActivo(activo)
        _state.update { it.copy(respaldoAutomaticoActivo = activo) }
        if (activo &&
            repository.obtenerUltimoUidVinculado() == currentUserId &&
            _state.value.respaldoNubeInicialDisponible == null
        ) {
            if (autoBackupJob?.isActive != true) {
                iniciarAutoRespaldo(subirInmediatoSiActivo = true)
            } else {
                scope.launch {
                    val payload = repository.construirRespaldoActual()
                    val fp = fingerprintDePayload(payload)
                    if (fp != ultimoFingerprintSubido) {
                        ejecutarSubida(esManual = false, fingerprintObjetivo = fp)
                    }
                }
            }
        }
        onStatusMessage(
            if (activo) "Respaldo automático en Google activado." else "Respaldo automático pausado.",
            false
        )
    }

    fun respaldarAhora() {
        activeUploadJob = scope.launch {
            ejecutarSubida(esManual = true, fingerprintObjetivo = null)
        }
    }

    fun solicitarRestaurarDesdeNube() {
        scope.launch {
            _state.update { it.copy(sincronizandoNube = true, errorNube = null) }
            val res = cloudRepository.descargarRespaldoCompleto(currentUserId)
            res.onSuccess { payload ->
                _state.update { it.copy(sincronizandoNube = false, errorNube = null) }
                if (payload == null) {
                    onStatusMessage("Todavía no tienes un respaldo guardado en tu cuenta de Google.", false)
                } else {
                    onCloudPayloadForRestore(payload)
                }
            }.onFailure { err ->
                val msg = mensajeAmigableFirestore(err, "No se pudo descargar el respaldo de la nube.")
                _state.update { it.copy(sincronizandoNube = false, errorNube = msg) }
                onStatusMessage(msg, true)
            }
        }
    }

    fun confirmarRestaurarNubeInicial() {
        val payload = _state.value.respaldoNubeInicialDisponible ?: return
        scope.launch {
            _state.update {
                it.copy(
                    sincronizandoNube = true,
                    respaldoNubeInicialDisponible = null,
                    errorNube = null
                )
            }
            val res = repository.restaurarRespaldo(payload)
            res.onSuccess {
                marcarRestauracionDesdeNube(payload)
                _state.update { it.copy(sincronizandoNube = false, errorNube = null) }
                onStatusMessage(
                    "¡Respaldo restaurado desde tu cuenta de Google! (${payload.materiales.size} materiales, ${payload.productos.size} productos, ${payload.pedidos.size} pedidos, ${payload.totalImagenesRespaldadas} imágenes).",
                    false
                )
            }.onFailure { err ->
                val msg = err.message ?: "No se pudo restaurar el respaldo de la nube."
                _state.update { it.copy(sincronizandoNube = false, errorNube = msg) }
                onStatusMessage(msg, true)
            }
        }
    }

    fun mantenerDatosLocalesYSubir() {
        _state.update { it.copy(respaldoNubeInicialDisponible = null, errorNube = null) }
        repository.guardarUltimoUidVinculado(currentUserId)
        iniciarAutoRespaldo(subirInmediatoSiActivo = true)
        onStatusMessage("Se conservaron los datos de este teléfono.", false)
    }

    fun marcarRestauracionDesdeNube(payload: TallerBackupPayload) {
        ultimoFingerprintSubido = fingerprintDePayload(payload)
        repository.guardarUltimoUidVinculado(currentUserId)
        if (autoBackupJob?.isActive != true) {
            iniciarAutoRespaldo(subirInmediatoSiActivo = false)
        }
    }

    private fun iniciarObservadorMeta() {
        metaObserverJob?.cancel()
        metaObserverJob = scope.launch {
            cloudRepository.observeBackupMeta(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (!isStopping && Firebase.auth.currentUser?.uid == currentUserId) {
                        val root = firestoreError ?: error
                        _state.update {
                            it.copy(
                                errorNube = mensajeAmigableFirestore(
                                    root,
                                    "No se pudo actualizar el estado del respaldo en la nube."
                                )
                            )
                        }
                    }
                }
                .collect { meta ->
                    _state.update { current ->
                        if (meta != null) {
                            current.copy(
                                existeRespaldoEnNube = true,
                                ultimoRespaldoNubeMillis = meta.updatedAt?.toDate()?.time
                                    ?: current.ultimoRespaldoNubeMillis,
                                conteoNubeMateriales = meta.materialesCount.toInt(),
                                conteoNubeProductos = meta.productosCount.toInt(),
                                conteoNubePedidos = meta.pedidosCount.toInt(),
                                conteoNubeImagenes = meta.imagenesCount?.toInt(),
                                errorNube = null
                            )
                        } else {
                            current.copy(
                                existeRespaldoEnNube = false,
                                ultimoRespaldoNubeMillis = null,
                                conteoNubeMateriales = 0,
                                conteoNubeProductos = 0,
                                conteoNubePedidos = 0,
                                conteoNubeImagenes = null
                            )
                        }
                    }
                }
        }
    }

    private fun iniciarAutoRespaldo(subirInmediatoSiActivo: Boolean) {
        autoBackupJob?.cancel()
        autoBackupJob = scope.launch {
            var primeraEmision = true
            fingerprintFlow
                .distinctUntilChanged()
                .collectLatest { fp ->
                    if (isStopping) return@collectLatest
                    if (primeraEmision) {
                        primeraEmision = false
                        if (!subirInmediatoSiActivo) {
                            if (ultimoFingerprintSubido == null) {
                                ultimoFingerprintSubido = fp
                            }
                            return@collectLatest
                        }
                    }
                    if (!_state.value.respaldoAutomaticoActivo) return@collectLatest
                    if (fp == ultimoFingerprintSubido) return@collectLatest
                    if (_state.value.respaldoNubeInicialDisponible != null) return@collectLatest

                    delay(AUTO_BACKUP_DEBOUNCE_MS)
                    if (!isStopping && _state.value.respaldoAutomaticoActivo && fp != ultimoFingerprintSubido) {
                        activeUploadJob = scope.launch {
                            ejecutarSubida(esManual = false, fingerprintObjetivo = fp)
                        }
                    }
                }
        }
    }

    private suspend fun ejecutarSubida(esManual: Boolean, fingerprintObjetivo: Int?) {
        syncMutex.withLock {
            if (isStopping || Firebase.auth.currentUser?.uid != currentUserId) return
            val payload = repository.construirRespaldoActual()
            val fpActual = fingerprintObjetivo ?: fingerprintDePayload(payload)
            if (!esManual && fpActual == ultimoFingerprintSubido) return

            _state.update { it.copy(sincronizandoNube = true, errorNube = null) }
            val res = cloudRepository.subirRespaldoCompleto(currentUserId, payload, userEmail)
            res.onSuccess {
                ultimoFingerprintSubido = fpActual
                repository.guardarUltimoUidVinculado(currentUserId)
                _state.update {
                    it.copy(
                        sincronizandoNube = false,
                        ultimoRespaldoNubeMillis = System.currentTimeMillis(),
                        existeRespaldoEnNube = true,
                        conteoNubeMateriales = payload.materiales.size,
                        conteoNubeProductos = payload.productos.size,
                        conteoNubePedidos = payload.pedidos.size,
                        conteoNubeImagenes = payload.totalImagenesRespaldadas,
                        respaldoNubeInicialDisponible = null,
                        errorNube = null
                    )
                }
                if (autoBackupJob?.isActive != true) {
                    iniciarAutoRespaldo(subirInmediatoSiActivo = false)
                }
                if (esManual) {
                    onStatusMessage(
                        "Respaldo guardado en tu cuenta de Google (${payload.totalImagenesRespaldadas} imágenes incluidas).",
                        false
                    )
                }
            }.onFailure { err ->
                val msg = mensajeAmigableFirestore(err, "No se pudo guardar el respaldo en la nube.")
                _state.update { it.copy(sincronizandoNube = false, errorNube = msg) }
                if (esManual) {
                    onStatusMessage(msg, true)
                }
            }
        }
    }

    companion object {
        private const val AUTO_BACKUP_DEBOUNCE_MS = 2500L

        fun fingerprintDeDatos(
            config: TallerConfig,
            materiales: List<MaterialEntity>,
            productos: List<ProductoEntity>,
            recetas: List<RecetaItemEntity>,
            pedidos: List<PedidoEntity>,
            items: List<PedidoItemEntity>,
            metodosCobro: com.example.data.repository.MetodosCobroConfig? = null,
            gastos: List<com.example.data.local.GastoEntity> = emptyList(),
            opcionesCatalogo: com.example.data.repository.OpcionesCatalogoConfig? = null
        ): Int {
            var hash = config.hashCode()
            hash = 31 * hash + materiales.sortedBy { it.id }.hashCode()
            hash = 31 * hash + productos.sortedBy { it.id }.hashCode()
            hash = 31 * hash + recetas.sortedBy { it.id }.hashCode()
            hash = 31 * hash + pedidos.sortedBy { it.id }.hashCode()
            hash = 31 * hash + items.sortedBy { it.id }.hashCode()
            hash = 31 * hash + (metodosCobro?.hashCode() ?: 0)
            hash = 31 * hash + gastos.sortedBy { it.id }.hashCode()
            hash = 31 * hash + (opcionesCatalogo?.hashCode() ?: 0)
            return hash
        }

        fun fingerprintDePayload(payload: TallerBackupPayload): Int = fingerprintDeDatos(
            config = payload.config,
            materiales = payload.materiales,
            productos = payload.productos,
            recetas = payload.recetas,
            pedidos = payload.pedidos,
            items = payload.pedidoItems,
            metodosCobro = payload.metodosCobro,
            gastos = payload.gastos,
            opcionesCatalogo = payload.opcionesCatalogo
        )
    }
}
