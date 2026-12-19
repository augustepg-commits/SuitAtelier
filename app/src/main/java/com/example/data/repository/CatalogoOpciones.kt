package com.example.data.repository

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
    val hex: String
)

object CatalogoOpcionesCatalog {
    val GENEROS_DISPONIBLES: List<String> = listOf("Caballero", "Dama", "Niño", "Niña")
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

    fun coloresPorAcabado(acabado: AcabadoColor): List<CatalogColorOption> =
        PALETA_COLORES.filter { it.acabado == acabado }
}

data class OpcionesCatalogoConfig(
    val coloresCorbatines: Set<String> = CatalogoOpcionesCatalog.TODOS_COLORES_IDS,
    val coloresTirantes: Set<String> = CatalogoOpcionesCatalog.DEFAULT_COLORES_TIRANTES,
    val coloresCorbatas: Set<String> = CatalogoOpcionesCatalog.TODOS_COLORES_IDS,
    val generosActivos: Set<String> = CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.toSet(),
    val plieguesActivos: Set<String> = CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.toSet(),
    val preciosPorCategoriaGenero: Map<String, Double> = emptyMap()
) {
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
        return CatalogoOpcionesCatalog.PALETA_COLORES.filter { it.id in activos }
    }

    fun generosHabilitados(): List<String> =
        CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.filter { it in generosActivos }

    fun plieguesHabilitados(): List<String> =
        CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.filter { it in plieguesActivos }

    fun conColorToggled(categoria: CategoriaProducto, colorId: String, activo: Boolean): OpcionesCatalogoConfig {
        val actual = idsActivosPara(categoria).toMutableSet()
        if (activo) actual.add(colorId) else actual.remove(colorId)
        val limpio = actual.intersect(CatalogoOpcionesCatalog.TODOS_COLORES_IDS)
        return when (categoria) {
            CategoriaProducto.CORBATINES -> copy(coloresCorbatines = limpio)
            CategoriaProducto.TIRANTES -> copy(coloresTirantes = limpio)
            CategoriaProducto.CORBATAS -> copy(coloresCorbatas = limpio)
        }
    }

    fun conTodosColores(categoria: CategoriaProducto, activo: Boolean): OpcionesCatalogoConfig {
        val nuevoSet = if (activo) CatalogoOpcionesCatalog.TODOS_COLORES_IDS else emptySet()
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

object OpcionesCatalogoSerializer {
    fun toJsonString(config: OpcionesCatalogoConfig): String {
        val root = JSONObject().apply {
            put("v", 1)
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
        }
        return root.toString()
    }

    fun fromJsonString(raw: String): Result<OpcionesCatalogoConfig> = runCatching {
        val root = JSONObject(raw)
        val validColors = CatalogoOpcionesCatalog.TODOS_COLORES_IDS
        val validGenders = CatalogoOpcionesCatalog.GENEROS_DISPONIBLES.toSet()
        val validPleats = CatalogoOpcionesCatalog.PLIEGUES_DISPONIBLES.toSet()

        fun readSet(key: String, fallback: Set<String>, allowed: Set<String>): Set<String> {
            if (!root.has(key) || root.isNull(key)) return fallback
            val arr = root.optJSONArray(key) ?: return fallback
            return buildSet {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i, "").trim()
                    if (value in allowed) add(value)
                }
            }
        }

        val preciosMap = buildMap<String, Double> {
            val preciosObj = root.optJSONObject("precios")
            if (preciosObj != null) {
                val keys = preciosObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next().trim()
                    val v = preciosObj.optDouble(k, Double.NaN)
                    if (k.isNotEmpty() && v.isFinite() && v > 0.0) {
                        put(k, v)
                    }
                }
            }
        }

        OpcionesCatalogoConfig(
            coloresCorbatines = readSet("corbatines", validColors, validColors),
            coloresTirantes = readSet("tirantes", CatalogoOpcionesCatalog.DEFAULT_COLORES_TIRANTES, validColors),
            coloresCorbatas = readSet("corbatas", validColors, validColors),
            generosActivos = readSet("generos", validGenders, validGenders),
            plieguesActivos = readSet("pliegues", validPleats, validPleats),
            preciosPorCategoriaGenero = preciosMap
        )
    }
}
