package com.example.data.repository

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CuentaNacionalConfig(
    val id: String = UUID.randomUUID().toString(),
    val banco: String,
    val titular: String,
    val ciRif: String,
    val numeroCuenta: String,
    val activo: Boolean = true
)

data class PagoMovilConfig(
    val id: String = UUID.randomUUID().toString(),
    val banco: String,
    val titular: String,
    val ciRif: String,
    val telefono: String,
    val activo: Boolean = true
)

data class BinanceConfig(
    val email: String = "",
    val telefono: String = "",
    val payId: String = "",
    val activo: Boolean = false
)

data class MetodosCobroConfig(
    val cuentasNacionales: List<CuentaNacionalConfig> = emptyList(),
    val pagosMoviles: List<PagoMovilConfig> = emptyList(),
    val binance: BinanceConfig = BinanceConfig(),
    val tasaEuroBcvApi: Double = 0.0,
    val tasaEuroBcvManual: Double = 0.0,
    val tasaEuroBcvActualizada: String = ""
) {
    val tasaEuroBcvEfectiva: Double
        get() = when {
            tasaEuroBcvManual > 0.0 && tasaEuroBcvManual.isFinite() -> tasaEuroBcvManual
            tasaEuroBcvApi > 0.0 && tasaEuroBcvApi.isFinite() -> tasaEuroBcvApi
            else -> 0.0
        }

    val cuentasNacionalesActivas: List<CuentaNacionalConfig>
        get() = cuentasNacionales.filter { it.activo }

    val pagosMovilesActivos: List<PagoMovilConfig>
        get() = pagosMoviles.filter { it.activo }

    val binanceActivoYValido: Boolean
        get() = binance.activo && (
            binance.payId.isNotBlank() ||
                binance.email.isNotBlank() ||
                binance.telefono.isNotBlank()
            )
}

val BANCOS_VENEZUELA_SUGERIDOS = listOf(
    "Banesco",
    "Venezuela",
    "BBVA Provincial",
    "Mercantil",
    "BNC",
    "Bancamiga",
    "Bancaribe",
    "Banplus",
    "Banco Exterior"
)

fun defaultMetodosCobroConfig(): MetodosCobroConfig = MetodosCobroConfig(
    cuentasNacionales = listOf(
        CuentaNacionalConfig(
            id = "cn_banesco_default",
            banco = "Banesco",
            titular = "Augusto Peña",
            ciRif = "V26803613",
            numeroCuenta = "01340067970671048091",
            activo = true
        ),
        CuentaNacionalConfig(
            id = "cn_venezuela_default",
            banco = "Venezuela",
            titular = "Augusto Peña",
            ciRif = "V26803613",
            numeroCuenta = "01020869660000456816",
            activo = true
        )
    ),
    pagosMoviles = listOf(
        PagoMovilConfig(
            id = "pm_provincial_default",
            banco = "BBVA Provincial",
            titular = "Augusto Peña",
            ciRif = "V26803613",
            telefono = "04124431998",
            activo = false
        ),
        PagoMovilConfig(
            id = "pm_banesco_noel_default",
            banco = "Banesco",
            titular = "Noel Peña",
            ciRif = "V7118208",
            telefono = "04244400073",
            activo = false
        ),
        PagoMovilConfig(
            id = "pm_banesco_augusto_default",
            banco = "Banesco",
            titular = "Augusto Peña",
            ciRif = "V26803613",
            telefono = "04124431998",
            activo = true
        ),
        PagoMovilConfig(
            id = "pm_venezuela_augusto_default",
            banco = "Venezuela",
            titular = "Augusto Peña",
            ciRif = "V26803613",
            telefono = "04124431998",
            activo = true
        )
    ),
    binance = BinanceConfig(
        email = "augustepg@gmail.com",
        telefono = "04124431998",
        payId = "1117874293",
        activo = true
    )
)

object MetodosCobroSerializer {
    fun toJsonString(config: MetodosCobroConfig): String {
        val root = JSONObject().apply {
            put("cuentasNacionales", JSONArray().apply {
                config.cuentasNacionales.take(20).forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("banco", c.banco)
                        put("titular", c.titular)
                        put("ciRif", c.ciRif)
                        put("numeroCuenta", c.numeroCuenta)
                        put("activo", c.activo)
                    })
                }
            })
            put("pagosMoviles", JSONArray().apply {
                config.pagosMoviles.take(20).forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("banco", p.banco)
                        put("titular", p.titular)
                        put("ciRif", p.ciRif)
                        put("telefono", p.telefono)
                        put("activo", p.activo)
                    })
                }
            })
            put("binance", JSONObject().apply {
                put("email", config.binance.email)
                put("telefono", config.binance.telefono)
                put("payId", config.binance.payId)
                put("activo", config.binance.activo)
            })
            put("tasaEuroBcvApi", sanitizeRate(config.tasaEuroBcvApi))
            put("tasaEuroBcvManual", sanitizeRate(config.tasaEuroBcvManual))
            put("tasaEuroBcvActualizada", config.tasaEuroBcvActualizada.take(80))
        }
        return root.toString()
    }

    fun fromJsonString(raw: String): Result<MetodosCobroConfig> = runCatching {
        val root = JSONObject(raw)
        val cuentas = buildList {
            val arr = root.optJSONArray("cuentasNacionales") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val banco = o.optString("banco", "").trim().take(80)
                val numero = o.optString("numeroCuenta", "").trim().take(40)
                if (banco.isEmpty() || numero.isEmpty()) continue
                add(
                    CuentaNacionalConfig(
                        id = o.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() },
                        banco = banco,
                        titular = o.optString("titular", "").trim().take(120),
                        ciRif = o.optString("ciRif", "").trim().take(40),
                        numeroCuenta = numero,
                        activo = o.optBoolean("activo", true)
                    )
                )
            }
        }
        val pagos = buildList {
            val arr = root.optJSONArray("pagosMoviles") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val banco = o.optString("banco", "").trim().take(80)
                val tel = o.optString("telefono", "").trim().take(30)
                if (banco.isEmpty() || tel.isEmpty()) continue
                add(
                    PagoMovilConfig(
                        id = o.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() },
                        banco = banco,
                        titular = o.optString("titular", "").trim().take(120),
                        ciRif = o.optString("ciRif", "").trim().take(40),
                        telefono = tel,
                        activo = o.optBoolean("activo", true)
                    )
                )
            }
        }
        val binObj = root.optJSONObject("binance")
        val binance = BinanceConfig(
            email = binObj?.optString("email", "")?.trim()?.take(120).orEmpty(),
            telefono = binObj?.optString("telefono", "")?.trim()?.take(40).orEmpty(),
            payId = binObj?.optString("payId", "")?.trim()?.take(80).orEmpty(),
            activo = binObj?.optBoolean("activo", false) ?: false
        )
        MetodosCobroConfig(
            cuentasNacionales = cuentas,
            pagosMoviles = pagos,
            binance = binance,
            tasaEuroBcvApi = sanitizeRate(root.optDouble("tasaEuroBcvApi", 0.0)),
            tasaEuroBcvManual = sanitizeRate(root.optDouble("tasaEuroBcvManual", 0.0)),
            tasaEuroBcvActualizada = root.optString("tasaEuroBcvActualizada", "").trim().take(80)
        )
    }

    private fun sanitizeRate(value: Double): Double =
        if (value.isFinite() && value > 0.0) value.coerceAtMost(1_000_000_000.0) else 0.0
}
