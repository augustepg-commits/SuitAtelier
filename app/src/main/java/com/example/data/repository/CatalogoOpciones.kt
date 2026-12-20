package com.example.data.repository

import com.example.data.local.ProductoEntity
import java.text.Normalizer
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

enum class CategoriaProducto(val key: String, val label: String) {
    CORBATINES("corbatines", "Corbatines"),
    TIRANTES("tirantes", "Tirantes"),
    CORBATAS("corbatas", "Corbatas")
}

enum class AcabadoColor(val key: String, val label: String) {
    SATINADO("satinado", "Satinado"),
    MATE("mate", "Mate"),
    BRILLANTE("brillante", "Brillante")
}

data class CatalogColorOption(
    val id: String,
    val nombre: String,
    val acabado: AcabadoColor,
    val hex: String,
    val esPersonalizado: Boolean = false
)

data class OpcionesProductoConfig(
    val colores: Set<String>? = null,
    val generos: Set<String>? = null,
    val pliegues: Set<String>? = null,
    val preciosPorGenero: Map<String, Double> = emptyMap()
) {
    val estaVacia: Boolean
        get() = colores == null && generos == null && pliegues == null && preciosPorGenero.isEmpty()
}

object CatalogoOpcionesCatalog {
    val GENEROS_DISPONIBLES: List<String> = listOf("Caballero", "Dama", "Niño", "Niña")
    const val GENERO_VARIOS: String = "Varios"
    val PLIEGUES_DISPONIBLES: List<String> = listOf("1 pliegue", "2 pliegues")

    val PALETA_COLORES: List<CatalogColorOption> = listOf(
        // Satinado
        CatalogColorOption("sat_negro", "Negro", AcabadoColor.SATINADO, "#000000"),
        CatalogColorOption("sat_blanco", "Blanco", AcabadoColor.SATINADO, "#FFFFFF"),
        CatalogColorOption("sat_rojo", "Rojo", AcabadoColor.SATINADO, "#CC0009"),
        CatalogColorOption("sat_rojo_carmin", "Rojo carmín", AcabadoColor.SATINADO, "#AD0313"),
        CatalogColorOption("sat_azul_marino", "Azul marino", AcabadoColor.SATINADO, "#262A5B"),
        CatalogColorOption("sat_beige_dorado", "Beige dorado", AcabadoColor.SATINADO, "#CBA57D"),
        CatalogColorOption("sat_azul_rey", "Azul rey", AcabadoColor.SATINADO, "#0E3CE0"),
        CatalogColorOption("sat_terracota", "Terracota", AcabadoColor.SATINADO, "#BC5818"),
        CatalogColorOption("sat_fucsia", "Fucsia", AcabadoColor.SATINADO, "#F735A8"),
        CatalogColorOption("sat_gris_plata", "Gris plata", AcabadoColor.SATINADO, "#B3B0AC"),
        CatalogColorOption("sat_naranja", "Naranja", AcabadoColor.SATINADO, "#FF6600"),
        CatalogColorOption("sat_verde_esmeralda", "Verde esmeralda", AcabadoColor.SATINADO, "#2D6628"),
        CatalogColorOption("sat_vinotinto", "Vinotinto", AcabadoColor.SATINADO, "#8C072D"),
        // Mate
        CatalogColorOption("mate_negro", "Negro mate", AcabadoColor.MATE, "#0A0A0A"),
        CatalogColorOption("mate_beige", "Beige mate", AcabadoColor.MATE, "#C9A47E"),
        CatalogColorOption("mate_rojo_frambuesa", "Rojo frambuesa", AcabadoColor.MATE, "#C80F2E"),
        CatalogColorOption("mate_vinotinto", "Vinotinto mate", AcabadoColor.MATE, "#852341"),
        CatalogColorOption("mate_verde_bosque", "Verde bosque", AcabadoColor.MATE, "#35563B"),
        CatalogColorOption("mate_azul_marino", "Azul marino mate", AcabadoColor.MATE, "#252D5E"),
        // Brillante
        CatalogColorOption("bri_verde_salvia", "Verde salvia", AcabadoColor.BRILLANTE, "#5D7B70"),
        CatalogColorOption("bri_lila", "Lila", AcabadoColor.BRILLANTE, "#AE8CB4"),
        CatalogColorOption("bri_rosa_malva", "Rosa malva", AcabadoColor.BRILLANTE, "#C27694"),
        CatalogColorOption("bri_azul_petroleo", "Azul petróleo", AcabadoColor.BRILLANTE, "#2F6379"),
        CatalogColorOption("bri_vino", "Vino brillante", AcabadoColor.BRILLANTE, "#951B3B"),
        CatalogColorOption("bri_marron_chocolate", "Marrón chocolate", AcabadoColor.BRILLANTE, "#4F382F"),
        CatalogColorOption("bri_verde_lima", "Verde lima", AcabadoColor.BRILLANTE, "#2FA800"),
        CatalogColorOption("bri_azul_cobalto", "Azul cobalto", AcabadoColor.BRILLANTE, "#2940B5"),
        CatalogColorOption("bri_azul_ceruleo", "Azul cerúleo", AcabadoColor.BRILLANTE, "#007FC2")
    )

    val TODOS_COLORES_IDS: Set<String> = PALETA_COLORES.mapTo(LinkedHashSet()) { it.id }

    val DEFAULT_COLORES_TIRANTES: Set<String> = setOf(
        "sat_negro",
        "sat_blanco",
        "sat_rojo",
        "sat_azul_marino",
        "mate_beige",
        "sat_azul_rey",
        "sat_fucsia",
        "sat_naranja",
        "sat_gris_plata",
        "sat_terracota",
        "mate_verde_bosque",
        "mate_vinotinto",
        "bri_verde_salvia",
        "bri_lila",
        "bri_rosa_malva",
        "bri_azul_petroleo",
        "bri_vino",
        "bri_marron_chocolate",
        "bri_verde_lima",
        "bri_azul_cobalto",
        "bri_azul_ceruleo"
    )

    const val MAX_COLORES_PERSONALIZADOS: Int = 100
    const val MAX_NOMBRE_COLOR_LENGTH: Int = 40
    private val HEX_COLOR_REGEX = Regex("^[0-9A-Fa-f]{6}$")
    private val COLOR_ID_REGEX = Regex("^[a-z0-9_]{3,64}$")

    fun normalizarHexColor(raw: String): String? {
        val clean = raw.trim().removePrefix("#")
        if (!HEX_COLOR_REGEX.matches(clean)) return null
        return "#${clean.uppercase(Locale.ROOT)}"
    }

    fun esIdColorValido(id: String): Boolean = COLOR_ID_REGEX.matches(id)

    fun generarIdColorPersonalizado(nombre: String, existentes: Set<String>): String {
        val baseSlug = normalizarTextoColor(nombre)
            .replace("[^a-z0-9]+".toRegex(), "_")
            .trim('_')
            .take(24)
            .ifBlank { "color" }
        val baseId = "custom_$baseSlug"
        if (baseId !in existentes && esIdColorValido(baseId)) return baseId
        var idx = 2
        while (idx < 10_000) {
            val candidato = "${baseId}_$idx"
            if (candidato !in existentes && esIdColorValido(candidato)) return candidato
            idx++
        }
        return "custom_${System.currentTimeMillis()}"
    }

    fun coloresPorAcabado(
        acabado: AcabadoColor,
        coloresExtra: List<CatalogColorOption> = emptyList()
    ): List<CatalogColorOption> = (PALETA_COLORES + coloresExtra).filter { it.acabado == acabado }
}

data class OpcionesCatalogoConfig(
    val coloresCorbatines: Set<String> = CatalogoOpcionesCatalog.TODOS_COLORES_IDS,
    val coloresTirantes: Set<String> = CatalogoOpcionesCatalog.DEFAULT_COLORES_TIRANTES,
    val coloresCorbatas: Set<String> = CatalogoOpcionesCatalog.TODOS_COLORES_IDS,
    val generosActivos: Set<String> = CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.toSet(),
    val plieguesActivos: Set<String> = CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.toSet(),
    val preciosPorCategoriaGenero: Map<String, Double> = emptyMap(),
    val opcionesPorProducto: Map<Int, OpcionesProductoConfig> = emptyMap(),
    val coloresPersonalizados: List<CatalogColorOption> = emptyList()
) {
    fun todosLosColores(): List<CatalogColorOption> =
        if (coloresPersonalizados.isEmpty()) {
            CatalogoOpcionesCatalog.PALETA_COLORES
        } else {
            CatalogoOpcionesCatalog.PALETA_COLORES + coloresPersonalizados
        }

    fun todosLosColoresIds(): Set<String> =
        if (coloresPersonalizados.isEmpty()) {
            CatalogoOpcionesCatalog.TODOS_COLORES_IDS
        } else {
            todosLosColores().mapTo(LinkedHashSet()) { it.id }
        }

    fun coloresPorAcabado(acabado: AcabadoColor): List<CatalogColorOption> =
        CatalogoOpcionesCatalog.coloresPorAcabado(acabado, coloresPersonalizados)

    fun colorPorId(id: String): CatalogColorOption? =
        todosLosColores().firstOrNull { it.id == id }

    fun esColorPersonalizado(id: String): Boolean =
        coloresPersonalizados.any { it.id == id }

    fun clavePrecio(categoria: CategoriaProducto, genero: String): String =
        "${categoria.key}_${normalizarClaveGenero(genero)}"

    fun obtenerPrecioOverride(categoria: CategoriaProducto, genero: String): Double? {
        val raw = preciosPorCategoriaGenero[clavePrecio(categoria, genero)] ?: return null
        return raw.takeIf { it.isFinite() && it > 0.0 }
    }

    fun resolverPrecioProducto(
        categoria: CategoriaProducto?,
        generoSeleccionado: String,
        precioBase: Double
    ): Double {
        if (categoria == null || generoSeleccionado.isBlank()) return precioBase
        return obtenerPrecioOverride(categoria, generoSeleccionado) ?: precioBase
    }

    fun overridePara(productoId: Int): OpcionesProductoConfig? =
        opcionesPorProducto[productoId]?.takeUnless { it.estaVacia }

    fun tieneOpcionesPersonalizadas(productoId: Int): Boolean = overridePara(productoId) != null

    fun idsColoresDefaultParaProducto(producto: ProductoEntity): Set<String> {
        val cat = detectarCategoriaProducto(producto.nombre)
        return if (cat != null) idsActivosPara(cat) else todosLosColoresIds()
    }

    fun idsColoresActivosParaProducto(producto: ProductoEntity): Set<String> {
        val validos = todosLosColoresIds()
        val override = overridePara(producto.id)
        val raw = override?.colores ?: idsColoresDefaultParaProducto(producto)
        return raw.intersect(validos)
    }

    fun coloresActivosParaProducto(producto: ProductoEntity): List<CatalogColorOption> {
        val activos = idsColoresActivosParaProducto(producto)
        return todosLosColores().filter { it.id in activos }
    }

    fun idsGenerosActivosParaProducto(producto: ProductoEntity): Set<String> {
        val override = overridePara(producto.id)
        return override?.generos ?: generosActivos
    }

    fun generosHabilitadosParaProducto(producto: ProductoEntity): List<String> {
        val activos = idsGenerosActivosParaProducto(producto)
        return CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.filter { it in activos }
    }

    fun idsPlieguesActivosParaProducto(producto: ProductoEntity): Set<String> {
        val override = overridePara(producto.id)
        return override?.pliegues ?: plieguesActivos
    }

    fun plieguesHabilitadosParaProducto(producto: ProductoEntity): List<String> {
        val activos = idsPlieguesActivosParaProducto(producto)
        return CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.filter { it in activos }
    }

    fun obtenerPrecioOverrideProducto(producto: ProductoEntity, genero: String): Double? {
        if (genero.isBlank()) return null
        val keyGen = normalizarClaveGenero(genero)
        val precioDirecto = overridePara(producto.id)
            ?.preciosPorGenero
            ?.get(keyGen)
            ?.takeIf { it.isFinite() && it > 0.0 }
        if (precioDirecto != null) return precioDirecto
        val cat = detectarCategoriaProducto(producto.nombre) ?: return null
        return obtenerPrecioOverride(cat, genero)
    }

    fun obtenerPrecioDirectoProducto(productoId: Int, genero: String): Double? {
        if (genero.isBlank()) return null
        return overridePara(productoId)
            ?.preciosPorGenero
            ?.get(normalizarClaveGenero(genero))
            ?.takeIf { it.isFinite() && it > 0.0 }
    }

    fun resolverPrecioProductoEspecifico(
        producto: ProductoEntity,
        generoSeleccionado: String
    ): Double {
        val genEfectivo = generoSeleccionado.ifBlank {
            if (esGeneroVarios(producto.genero)) "" else producto.genero
        }
        if (genEfectivo.isBlank()) return producto.precioVenta
        return obtenerPrecioOverrideProducto(producto, genEfectivo) ?: producto.precioVenta
    }

    private fun actualizarOverrideProducto(
        productoId: Int,
        transform: (OpcionesProductoConfig) -> OpcionesProductoConfig
    ): OpcionesCatalogoConfig {
        val actual = opcionesPorProducto[productoId] ?: OpcionesProductoConfig()
        val modificado = transform(actual)
        val nuevoMapa = opcionesPorProducto.toMutableMap()
        if (modificado.estaVacia) {
            nuevoMapa.remove(productoId)
        } else {
            nuevoMapa[productoId] = modificado
        }
        return copy(opcionesPorProducto = nuevoMapa)
    }

    fun conColorProductoToggled(
        producto: ProductoEntity,
        colorId: String,
        activo: Boolean
    ): OpcionesCatalogoConfig {
        val validos = todosLosColoresIds()
        return actualizarOverrideProducto(producto.id) { current ->
            val base = (current.colores ?: idsColoresDefaultParaProducto(producto)).toMutableSet()
            if (activo) base.add(colorId) else base.remove(colorId)
            val limpio = base.intersect(validos)
            current.copy(colores = limpio)
        }
    }

    fun conTodosColoresProducto(
        producto: ProductoEntity,
        activo: Boolean
    ): OpcionesCatalogoConfig {
        val nuevoSet = if (activo) todosLosColoresIds() else emptySet()
        return actualizarOverrideProducto(producto.id) { current ->
            current.copy(colores = nuevoSet)
        }
    }

    fun conColorPersonalizadoAgregado(
        nombre: String,
        acabado: AcabadoColor,
        hex: String,
        productoActivar: ProductoEntity? = null,
        activarEnTodasCategorias: Boolean = false
    ): Result<Pair<OpcionesCatalogoConfig, CatalogColorOption>> {
        val nombreLimpio = nombre.trim().replace("\\s+".toRegex(), " ")
        if (nombreLimpio.isEmpty()) {
            return Result.failure(IllegalArgumentException("Escribe un nombre para el color."))
        }
        if (nombreLimpio.length > CatalogoOpcionesCatalog.MAX_NOMBRE_COLOR_LENGTH) {
            return Result.failure(
                IllegalArgumentException(
                    "El nombre debe tener máximo ${CatalogoOpcionesCatalog.MAX_NOMBRE_COLOR_LENGTH} caracteres."
                )
            )
        }
        val hexNorm = CatalogoOpcionesCatalog.normalizarHexColor(hex)
            ?: return Result.failure(IllegalArgumentException("Ingresa un código hexadecimal válido (ej. #1A4D8F)."))
        if (coloresPersonalizados.size >= CatalogoOpcionesCatalog.MAX_COLORES_PERSONALIZADOS) {
            return Result.failure(
                IllegalArgumentException(
                    "Alcanzaste el límite de ${CatalogoOpcionesCatalog.MAX_COLORES_PERSONALIZADOS} colores personalizados."
                )
            )
        }
        val nombreNorm = normalizarTextoColor(nombreLimpio)
        val duplicado = todosLosColores().firstOrNull { normalizarTextoColor(it.nombre) == nombreNorm }
        if (duplicado != null) {
            return Result.failure(
                IllegalArgumentException("Ya existe un color llamado \"${duplicado.nombre}\".")
            )
        }

        val nuevoId = CatalogoOpcionesCatalog.generarIdColorPersonalizado(nombreLimpio, todosLosColoresIds())
        val nuevoColor = CatalogColorOption(
            id = nuevoId,
            nombre = nombreLimpio,
            acabado = acabado,
            hex = hexNorm,
            esPersonalizado = true
        )
        var actualizado = copy(
            coloresPersonalizados = coloresPersonalizados + nuevoColor,
            coloresCorbatines = if (activarEnTodasCategorias) coloresCorbatines + nuevoId else coloresCorbatines,
            coloresTirantes = if (activarEnTodasCategorias) coloresTirantes + nuevoId else coloresTirantes,
            coloresCorbatas = if (activarEnTodasCategorias) coloresCorbatas + nuevoId else coloresCorbatas
        )
        if (productoActivar != null) {
            val tieneOverrideColores = actualizado.overridePara(productoActivar.id)?.colores != null
            if (!activarEnTodasCategorias || tieneOverrideColores) {
                actualizado = actualizado.conColorProductoToggled(productoActivar, nuevoId, true)
            }
        }
        return Result.success(actualizado to nuevoColor)
    }

    fun conColorPersonalizadoEliminado(colorId: String): OpcionesCatalogoConfig {
        if (coloresPersonalizados.none { it.id == colorId }) return this
        val nuevosPersonalizados = coloresPersonalizados.filterNot { it.id == colorId }
        val nuevosProductos = opcionesPorProducto.mapValues { (_, cfg) ->
            val cols = cfg.colores
            if (cols != null && colorId in cols) cfg.copy(colores = cols - colorId) else cfg
        }
        return copy(
            coloresCorbatines = coloresCorbatines - colorId,
            coloresTirantes = coloresTirantes - colorId,
            coloresCorbatas = coloresCorbatas - colorId,
            opcionesPorProducto = nuevosProductos,
            coloresPersonalizados = nuevosPersonalizados
        )
    }

    fun conGeneroProductoToggled(
        producto: ProductoEntity,
        genero: String,
        activo: Boolean
    ): OpcionesCatalogoConfig {
        return actualizarOverrideProducto(producto.id) { current ->
            val base = (current.generos ?: generosActivos).toMutableSet()
            if (activo) base.add(genero) else base.remove(genero)
            val limpio = base.intersect(CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.toSet())
            current.copy(generos = limpio)
        }
    }

    fun conPliegueProductoToggled(
        producto: ProductoEntity,
        pliegue: String,
        activo: Boolean
    ): OpcionesCatalogoConfig {
        return actualizarOverrideProducto(producto.id) { current ->
            val base = (current.pliegues ?: plieguesActivos).toMutableSet()
            if (activo) base.add(pliegue) else base.remove(pliegue)
            val limpio = base.intersect(CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.toSet())
            current.copy(pliegues = limpio)
        }
    }

    fun conPrecioProductoGenero(
        productoId: Int,
        genero: String,
        precio: Double?
    ): OpcionesCatalogoConfig {
        val key = normalizarClaveGenero(genero)
        return actualizarOverrideProducto(productoId) { current ->
            val nuevoPrecios = current.preciosPorGenero.toMutableMap()
            if (precio != null && precio.isFinite() && precio > 0.0) {
                nuevoPrecios[key] = precio
            } else {
                nuevoPrecios.remove(key)
            }
            current.copy(preciosPorGenero = nuevoPrecios)
        }
    }

    fun limpiarOpcionesProducto(productoId: Int): OpcionesCatalogoConfig {
        if (!opcionesPorProducto.containsKey(productoId)) return this
        return copy(opcionesPorProducto = opcionesPorProducto - productoId)
    }

    fun conPrecioCategoriaGenero(
        categoria: CategoriaProducto,
        genero: String,
        precio: Double?
    ): OpcionesCatalogoConfig {
        val key = clavePrecio(categoria, genero)
        val limpio = preciosPorCategoriaGenero.toMutableMap()
        if (precio != null && precio.isFinite() && precio > 0.0) {
            limpio[key] = precio
        } else {
            limpio.remove(key)
        }
        return copy(preciosPorCategoriaGenero = limpio)
    }

    fun idsActivosPara(categoria: CategoriaProducto): Set<String> = when (categoria) {
        CategoriaProducto.CORBATINES -> coloresCorbatines
        CategoriaProducto.TIRANTES -> coloresTirantes
        CategoriaProducto.CORBATAS -> coloresCorbatas
    }

    fun coloresActivosPara(categoria: CategoriaProducto): List<CatalogColorOption> {
        val activos = idsActivosPara(categoria)
        return todosLosColores().filter { it.id in activos }
    }

    fun generosHabilitados(): List<String> =
        CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.filter { it in generosActivos }

    fun plieguesHabilitados(): List<String> =
        CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.filter { it in plieguesActivos }

    fun conColorToggled(categoria: CategoriaProducto, colorId: String, activo: Boolean): OpcionesCatalogoConfig {
        val actual = idsActivosPara(categoria).toMutableSet()
        if (activo) actual.add(colorId) else actual.remove(colorId)
        val limpio = actual.intersect(todosLosColoresIds())
        return when (categoria) {
            CategoriaProducto.CORBATINES -> copy(coloresCorbatines = limpio)
            CategoriaProducto.TIRANTES -> copy(coloresTirantes = limpio)
            CategoriaProducto.CORBATAS -> copy(coloresCorbatas = limpio)
        }
    }

    fun conTodosColores(categoria: CategoriaProducto, activo: Boolean): OpcionesCatalogoConfig {
        val nuevoSet = if (activo) todosLosColoresIds() else emptySet()
        return when (categoria) {
            CategoriaProducto.CORBATINES -> copy(coloresCorbatines = nuevoSet)
            CategoriaProducto.TIRANTES -> copy(coloresTirantes = nuevoSet)
            CategoriaProducto.CORBATAS -> copy(coloresCorbatas = nuevoSet)
        }
    }

    fun conGeneroToggled(genero: String, activo: Boolean): OpcionesCatalogoConfig {
        val actual = generosActivos.toMutableSet()
        if (activo) actual.add(genero) else actual.remove(genero)
        return copy(generosActivos = actual.intersect(CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.toSet()))
    }

    fun conPliegueToggled(pliegue: String, activo: Boolean): OpcionesCatalogoConfig {
        val actual = plieguesActivos.toMutableSet()
        if (activo) actual.add(pliegue) else actual.remove(pliegue)
        return copy(plieguesActivos = actual.intersect(CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.toSet()))
    }
}

fun esGeneroVarios(genero: String): Boolean {
    val clean = genero.trim().lowercase()
    return clean == "varios" || clean == "unisex" || clean == "todos"
}

fun normalizarClaveGenero(genero: String): String = when (genero.trim().lowercase()) {
    "caballero" -> "caballero"
    "dama" -> "dama"
    "niño", "nino" -> "nino"
    "niña", "nina" -> "nina"
    else -> genero.trim().lowercase()
}

fun defaultOpcionesCatalogoConfig(): OpcionesCatalogoConfig = OpcionesCatalogoConfig()

fun detectarCategoriaProducto(nombre: String): CategoriaProducto? {
    val limpio = nombre.trim().lowercase()
    return when {
        limpio.contains("corbatín") ||
            limpio.contains("corbatin") ||
            limpio.contains("pajarita") ||
            limpio.contains("moño") ||
            limpio.contains("mono") -> CategoriaProducto.CORBATINES
        limpio.contains("corbata") -> CategoriaProducto.CORBATAS
        limpio.contains("tirante") -> CategoriaProducto.TIRANTES
        else -> null
    }
}

private val DIACRITICS_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()

private fun normalizarTextoColor(raw: String): String {
    if (raw.isBlank()) return ""
    val nfd = Normalizer.normalize(raw, Normalizer.Form.NFD)
    return DIACRITICS_REGEX.replace(nfd, "").lowercase(Locale.ROOT).trim()
}

private val PALETA_ORDENADA_POR_LONGITUD: List<CatalogColorOption> by lazy {
    CatalogoOpcionesCatalog.PALETA_COLORES.sortedByDescending { it.nombre.length }
}

private fun contienePalabraCompleta(textoNorm: String, terminoNorm: String): Boolean {
    if (textoNorm.isEmpty() || terminoNorm.isEmpty()) return false
    var startIndex = 0
    while (startIndex <= textoNorm.length - terminoNorm.length) {
        val idx = textoNorm.indexOf(terminoNorm, startIndex)
        if (idx < 0) return false
        val beforeOk = idx == 0 || !textoNorm[idx - 1].isLetterOrDigit()
        val endIdx = idx + terminoNorm.length
        val afterOk = endIdx == textoNorm.length || !textoNorm[endIdx].isLetterOrDigit()
        if (beforeOk && afterOk) return true
        startIndex = idx + 1
    }
    return false
}

fun resolverColorPedido(
    nombreProducto: String,
    variante: String,
    coloresExtra: List<CatalogColorOption> = emptyList()
): CatalogColorOption? {
    val paletaOrdenada = if (coloresExtra.isEmpty()) {
        PALETA_ORDENADA_POR_LONGITUD
    } else {
        (CatalogoOpcionesCatalog.PALETA_COLORES + coloresExtra)
            .sortedByDescending { it.nombre.length }
    }

    fun buscarEnTexto(texto: String): CatalogColorOption? {
        val norm = normalizarTextoColor(texto)
        if (norm.isEmpty()) return null
        for (color in paletaOrdenada) {
            val colorNorm = normalizarTextoColor(color.nombre)
            if (contienePalabraCompleta(norm, colorNorm)) {
                return color
            }
        }
        return null
    }

    if (variante.isNotBlank()) {
        buscarEnTexto(variante)?.let { return it }
    }
    val idxClose = nombreProducto.lastIndexOf(')')
    val idxOpen = if (idxClose > 0) nombreProducto.lastIndexOf('(', idxClose - 1) else -1
    if (idxOpen >= 0 && idxClose > idxOpen) {
        val parentesis = nombreProducto.substring(idxOpen + 1, idxClose)
        buscarEnTexto(parentesis)?.let { return it }
    }
    return buscarEnTexto(nombreProducto)
}

object OpcionesCatalogoSerializer {
    fun toJsonString(config: OpcionesCatalogoConfig): String {
        val root = JSONObject().apply {
            put("v", 2)
            put("corbatines", JSONArray(config.coloresCorbatines.toList().sorted()))
            put("tirantes", JSONArray(config.coloresTirantes.toList().sorted()))
            put("corbatas", JSONArray(config.coloresCorbatas.toList().sorted()))
            put("generos", JSONArray(CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.filter { it in config.generosActivos }))
            put("pliegues", JSONArray(CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.filter { it in config.plieguesActivos }))
            put("precios", JSONObject().apply {
                config.preciosPorCategoriaGenero.forEach { (k, v) ->
                    if (v.isFinite() && v > 0.0) {
                        put(k, v)
                    }
                }
            })
            val productosObj = JSONObject()
            config.opcionesPorProducto.toSortedMap().forEach { (prodId, prodOpt) ->
                if (prodId > 0 && !prodOpt.estaVacia) {
                    val itemObj = JSONObject()
                    prodOpt.colores?.let { cols ->
                        itemObj.put("colores", JSONArray(cols.toList().sorted()))
                    }
                    prodOpt.generos?.let { gens ->
                        itemObj.put(
                            "generos",
                            JSONArray(CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.filter { it in gens })
                        )
                    }
                    prodOpt.pliegues?.let { plis ->
                        itemObj.put(
                            "pliegues",
                            JSONArray(CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.filter { it in plis })
                        )
                    }
                    if (prodOpt.preciosPorGenero.isNotEmpty()) {
                        val preciosObj = JSONObject()
                        prodOpt.preciosPorGenero.forEach { (k, v) ->
                            if (v.isFinite() && v > 0.0) preciosObj.put(k, v)
                        }
                        if (preciosObj.length() > 0) {
                            itemObj.put("precios", preciosObj)
                        }
                    }
                    if (itemObj.length() > 0) {
                        productosObj.put(prodId.toString(), itemObj)
                    }
                }
            }
            if (productosObj.length() > 0) {
                put("productos", productosObj)
            }
            if (config.coloresPersonalizados.isNotEmpty()) {
                val customArr = JSONArray()
                config.coloresPersonalizados.take(CatalogoOpcionesCatalog.MAX_COLORES_PERSONALIZADOS).forEach { c ->
                    val hexNorm = CatalogoOpcionesCatalog.normalizarHexColor(c.hex) ?: return@forEach
                    val nombreLimpio = c.nombre.trim().take(CatalogoOpcionesCatalog.MAX_NOMBRE_COLOR_LENGTH)
                    if (nombreLimpio.isEmpty() || !CatalogoOpcionesCatalog.esIdColorValido(c.id)) return@forEach
                    customArr.put(
                        JSONObject().apply {
                            put("id", c.id)
                            put("nombre", nombreLimpio)
                            put("acabado", c.acabado.key)
                            put("hex", hexNorm)
                        }
                    )
                }
                if (customArr.length() > 0) {
                    put("coloresPersonalizados", customArr)
                }
            }
        }
        return root.toString()
    }

    fun fromJsonString(raw: String): Result<OpcionesCatalogoConfig> = runCatching {
        val root = JSONObject(raw)
        val builtInColors = CatalogoOpcionesCatalog.TODOS_COLORES_IDS
        val seenIds = builtInColors.toMutableSet()
        val coloresPersonalizados = buildList {
            val arr = root.optJSONArray("coloresPersonalizados")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    if (size >= CatalogoOpcionesCatalog.MAX_COLORES_PERSONALIZADOS) break
                    val item = arr.optJSONObject(i) ?: continue
                    val id = item.optString("id", "").trim()
                    if (!CatalogoOpcionesCatalog.esIdColorValido(id) || id in seenIds) continue
                    val nombre = item.optString("nombre", "").trim()
                        .replace("\\s+".toRegex(), " ")
                        .take(CatalogoOpcionesCatalog.MAX_NOMBRE_COLOR_LENGTH)
                    if (nombre.isEmpty()) continue
                    val hexNorm = CatalogoOpcionesCatalog.normalizarHexColor(item.optString("hex", "")) ?: continue
                    val acabadoRaw = item.optString("acabado", "").trim().lowercase(Locale.ROOT)
                    val acabado = AcabadoColor.entries.firstOrNull {
                        it.key == acabadoRaw || it.label.lowercase(Locale.ROOT) == acabadoRaw
                    } ?: AcabadoColor.SATINADO
                    seenIds.add(id)
                    add(
                        CatalogColorOption(
                            id = id,
                            nombre = nombre,
                            acabado = acabado,
                            hex = hexNorm,
                            esPersonalizado = true
                        )
                    )
                }
            }
        }
        val validColors: Set<String> = seenIds
        val validGenders = CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.toSet()
        val validPleats = CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.toSet()

        fun readSetFrom(obj: JSONObject, key: String, fallback: Set<String>, allowed: Set<String>): Set<String> {
            if (!obj.has(key) || obj.isNull(key)) return fallback
            val arr = obj.optJSONArray(key) ?: return fallback
            return buildSet {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i, "").trim()
                    if (value in allowed) add(value)
                }
            }
        }

        fun readNullableSetFrom(obj: JSONObject, key: String, allowed: Set<String>): Set<String>? {
            if (!obj.has(key) || obj.isNull(key)) return null
            val arr = obj.optJSONArray(key) ?: return null
            return buildSet {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i, "").trim()
                    if (value in allowed) add(value)
                }
            }
        }

        fun readPriceMap(obj: JSONObject?): Map<String, Double> = buildMap {
            if (obj != null) {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next().trim()
                    val v = obj.optDouble(k, Double.NaN)
                    if (k.isNotEmpty() && v.isFinite() && v > 0.0) {
                        put(k, v)
                    }
                }
            }
        }

        val preciosMap = readPriceMap(root.optJSONObject("precios"))

        val productosMap = buildMap<Int, OpcionesProductoConfig> {
            val prodsObj = root.optJSONObject("productos")
            if (prodsObj != null) {
                val keys = prodsObj.keys()
                while (keys.hasNext()) {
                    val keyStr = keys.next().trim()
                    val prodId = keyStr.toIntOrNull() ?: continue
                    if (prodId <= 0) continue
                    val itemObj = prodsObj.optJSONObject(keyStr) ?: continue
                    val cols = readNullableSetFrom(itemObj, "colores", validColors)
                    val gens = readNullableSetFrom(itemObj, "generos", validGenders)
                    val plis = readNullableSetFrom(itemObj, "pliegues", validPleats)
                    val preciosProd = readPriceMap(itemObj.optJSONObject("precios"))
                    val cfg = OpcionesProductoConfig(
                        colores = cols,
                        generos = gens,
                        pliegues = plis,
                        preciosPorGenero = preciosProd
                    )
                    if (!cfg.estaVacia) {
                        put(prodId, cfg)
                    }
                }
            }
        }

        OpcionesCatalogoConfig(
            coloresCorbatines = readSetFrom(root, "corbatines", builtInColors, validColors),
            coloresTirantes = readSetFrom(root, "tirantes", CatalogoOpcionesCatalog.DEFAULT_COLORES_TIRANTES, validColors),
            coloresCorbatas = readSetFrom(root, "corbatas", builtInColors, validColors),
            generosActivos = readSetFrom(root, "generos", validGenders, validGenders),
            plieguesActivos = readSetFrom(root, "pliegues", validPleats, validPleats),
            preciosPorCategoriaGenero = preciosMap,
            opcionesPorProducto = productosMap,
            coloresPersonalizados = coloresPersonalizados
        )
    }
}
