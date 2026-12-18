package com.justsipit.datos

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Conversión y formato de cantidades. Todo se guarda en mL; esto solo decide cómo se ve y se escribe.
 * Onzas = onzas líquidas de EE. UU. (US fl oz), las de las botellas y apps de allí.
 */
object Unidades {
    const val ML_POR_OZ = 29.5735

    /**
     * Objetivo y botones por defecto, en la propia unidad. Se usan 3 botones; el 4.º solo aparece si se pide.
     * - mL: 2500 mL y 100 / 300 / 750 mL (4.º: 1000 mL).
     * - oz: 64 oz (≈ 1,9 L, la regla "8×8": 8 vasos de 8 oz, lo más recomendado en EE. UU.)
     *   y 4 / 8 / 16 oz: el vaso estándar de allí (8 oz, una "cup"), su mitad y su doble (4.º: 24 oz).
     */
    fun perfilPorDefecto(u: UnidadApp): PerfilUnidad = when (u) {
        UnidadApp.ML -> PerfilUnidad(2500, listOf(100, 300, 750, 1000), 3)
        UnidadApp.OZ -> PerfilUnidad(64, listOf(4, 8, 16, 24), 3)
    }

    /** Completa hasta [MAX_BOTONES] cantidades (las versiones anteriores guardaban solo 3). */
    fun completar(botones: List<Int>, u: UnidadApp): List<Int> =
        botones.take(MAX_BOTONES) + perfilPorDefecto(u).botones.drop(botones.size.coerceAtMost(MAX_BOTONES))

    /** 4 cantidades dentro de [rangoCantidad], de 1 a 4 botones en uso y un objetivo dentro de [rangoObjetivo]. */
    fun esValido(p: PerfilUnidad, u: UnidadApp): Boolean =
        p.objetivo in rangoObjetivo(u) && p.botones.size == MAX_BOTONES &&
            p.botones.all { it in rangoCantidad(u) } && p.cuantos in 1..MAX_BOTONES

    const val MAX_BOTONES = 4

    /** Tazas de EE. UU. (1 taza = 8 oz) con un decimal, solo el número: "5,3" / "5.3". Se enseña junto al total en onzas. */
    fun tazas(ml: Int, locale: Locale = Locale.getDefault()): String {
        val t = ml / ML_POR_OZ / 8
        return if (abs(t - t.roundToInt()) < 0.05) t.roundToInt().toString() else String.format(locale, "%.1f", t)
    }

    /** Para elegir singular o plural ("1 taza" / "5,3 tazas"): solo es singular si sale exactamente 1. */
    fun tazasParaPlural(ml: Int): Int = if (tazas(ml, Locale.US) == "1") 1 else 2

    /** Límites de "Otra cantidad" y del objetivo, en la unidad (equivalen a 1–5000 mL y 100–20000 mL). */
    fun rangoCantidad(u: UnidadApp): IntRange = if (u == UnidadApp.ML) 1..5000 else 1..169
    fun rangoObjetivo(u: UnidadApp): IntRange = if (u == UnidadApp.ML) 100..20_000 else 4..676

    fun aUnidad(ml: Int, u: UnidadApp): Double = if (u == UnidadApp.ML) ml.toDouble() else ml / ML_POR_OZ
    fun aMl(cantidad: Double, u: UnidadApp): Int =
        if (u == UnidadApp.ML) cantidad.roundToInt() else (cantidad * ML_POR_OZ).roundToInt()

    fun sufijo(u: UnidadApp): String = if (u == UnidadApp.ML) "mL" else "oz"

    /**
     * Solo el número: "1250" en mL; en onzas, entero si sale casi exacto ("8") y si no con un decimal
     * ("42.3" o "42,3" según el idioma).
     */
    fun numero(ml: Int, u: UnidadApp, locale: Locale = Locale.getDefault()): String {
        if (u == UnidadApp.ML) return ml.toString()
        val oz = ml / ML_POR_OZ
        return if (abs(oz - oz.roundToInt()) < 0.05) oz.roundToInt().toString() else String.format(locale, "%.1f", oz)
    }

    /** Número con unidad: "1250 mL" / "42.3 oz". */
    fun formato(ml: Int, u: UnidadApp, locale: Locale = Locale.getDefault()): String =
        "${numero(ml, u, locale)} ${sufijo(u)}"

    /** Valor entero para un campo de texto (el objetivo). */
    fun entero(ml: Int, u: UnidadApp): Int = aUnidad(ml, u).roundToInt()
}
