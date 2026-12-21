package com.justsipit.datos

import kotlin.math.roundToInt

enum class Sexo { HOMBRE, MUJER }
enum class Situacion { NINGUNA, EMBARAZO, LACTANCIA }

/** [pal] = gasto total de energía / gasto en reposo. */
enum class Actividad(val pal: Double) { BAJA(1.5), MEDIA(1.75), ALTA(2.0) }

/** Temperatura exterior aproximada, en °C. */
enum class Clima(val grados: Double) { FRESCO(10.0), TEMPLADO(20.0), CALUROSO(30.0) }

/**
 * Estima cuánto conviene beber al día (agua y otras bebidas, sin contar el agua de la comida).
 * Es una aproximación para adultos sanos, NO un cálculo médico. No guarda ni envía nada.
 *
 * 1. Agua que gasta el cuerpo al día: ecuación 1 de Yamada et al., "Variation in human water turnover
 *    associated with environmental and lifestyle factors", Science 378 (2022), doi 10.1126/science.abm8668.
 *    Se supone humedad del 50 %, nivel del mar, país de desarrollo alto y que no es deportista de élite.
 * 2. Según ese artículo, comida y bebida aportan cerca del 85 % (el resto lo produce o absorbe el cuerpo) y
 *    la comida pone entre el 20 y el 50 % de esa parte. Se usa el punto medio (35 %): da valores
 *    muy parecidos a los de la EFSA en bebidas (2,0 L hombres y 1,6 L mujeres).
 * 3. Embarazo y lactancia: +300 y +700 mL de agua total (EFSA, 2010), de los que el 80 % son bebidas.
 * 4. Desde los 65 años, como mínimo lo que recomienda la ESPEN (2,0 L hombres y 1,6 L mujeres).
 *    El suelo y el techo generales son límites de prudencia de la app, no de los estudios.
 */
object Calculadora {
    val EDADES = 18..100
    val PESOS_KG = 35..200
    val PESOS_LB = 77..441
    const val KG_POR_LB = 0.45359237

    private const val PARTE_INGERIDA = 0.85
    private const val PARTE_BEBIDA = 0.65
    private const val MINIMO = 1500.0
    private const val MAXIMO = 3500.0

    /** Agua que gasta el cuerpo al día, en mL. */
    fun aguaGastada(sexo: Sexo, edad: Int, pesoKg: Double, actividad: Actividad, clima: Clima): Double {
        val t = clima.grados
        return 1076 * actividad.pal + 14.34 * pesoKg + (if (sexo == Sexo.HOMBRE) 374.9 else 0.0) + 5.823 * 50 -
            0.3529 * edad * edad + 24.78 * edad + 1.865 * t * t - 19.66 * t - 713.1
    }

    /** mL de bebida al día, sin redondear. */
    fun calcular(
        sexo: Sexo,
        edad: Int,
        pesoKg: Double,
        actividad: Actividad,
        clima: Clima,
        situacion: Situacion = Situacion.NINGUNA,
    ): Double {
        val base = aguaGastada(sexo, edad, pesoKg, actividad, clima) * PARTE_INGERIDA * PARTE_BEBIDA
        val minimo = if (edad < 65) MINIMO else if (sexo == Sexo.HOMBRE) 2000.0 else 1600.0
        val extra = when {
            sexo == Sexo.HOMBRE -> 0.0
            situacion == Situacion.EMBARAZO -> 300 * 0.8
            situacion == Situacion.LACTANCIA -> 700 * 0.8
            else -> 0.0
        }
        return (base.coerceAtLeast(minimo) + extra).coerceAtMost(MAXIMO)
    }

    /** Objetivo en la unidad elegida: de 50 en 50 mL, o en onzas enteras. */
    fun objetivo(ml: Double, u: UnidadApp): Int =
        if (u == UnidadApp.ML) (ml / 50).roundToInt() * 50 else (ml / Unidades.ML_POR_OZ).roundToInt()
}
