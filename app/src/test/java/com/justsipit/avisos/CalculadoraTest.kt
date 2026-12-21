package com.justsipit.avisos

import com.justsipit.datos.Actividad
import com.justsipit.datos.Calculadora
import com.justsipit.datos.Clima
import com.justsipit.datos.Sexo
import com.justsipit.datos.Situacion
import com.justsipit.datos.UnidadApp
import com.justsipit.datos.Unidades
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculadoraTest {
    private fun hombre(edad: Int = 30, kg: Double = 70.0, a: Actividad = Actividad.MEDIA, c: Clima = Clima.TEMPLADO) =
        Calculadora.calcular(Sexo.HOMBRE, edad, kg, a, c)

    private fun mujer(edad: Int = 30, kg: Double = 60.0, s: Situacion = Situacion.NINGUNA) =
        Calculadora.calcular(Sexo.MUJER, edad, kg, Actividad.MEDIA, Clima.TEMPLADO, s)

    @Test fun ecuacionPublicada() {
        // Sumado a mano, término a término.
        assertEquals(3618.34, Calculadora.aguaGastada(Sexo.HOMBRE, 30, 70.0, Actividad.MEDIA, Clima.TEMPLADO), 0.01)
        assertEquals(3100.04, Calculadora.aguaGastada(Sexo.MUJER, 30, 60.0, Actividad.MEDIA, Clima.TEMPLADO), 0.01)
    }

    @Test fun parecidoALaEfsa() {
        assertEquals(2000, Calculadora.objetivo(hombre(), UnidadApp.ML))
        assertEquals(68, Calculadora.objetivo(hombre(), UnidadApp.OZ))
        assertEquals(1700, Calculadora.objetivo(mujer(), UnidadApp.ML))
    }

    @Test fun masPesoActividadOCalorSubenElResultado() {
        assertTrue(hombre(kg = 90.0) > hombre())
        assertTrue(hombre(a = Actividad.ALTA) > hombre())
        assertTrue(hombre(c = Clima.CALUROSO) > hombre())
    }

    @Test fun embarazoYLactancia() {
        assertEquals(240.0, mujer(s = Situacion.EMBARAZO) - mujer(), 0.01)
        assertEquals(560.0, mujer(s = Situacion.LACTANCIA) - mujer(), 0.01)
    }

    @Test fun mayoresNoBajanDelMinimo() {
        assertEquals(2000.0, hombre(edad = 85), 0.01)
        assertEquals(1600.0, mujer(edad = 85), 0.01)
    }

    @Test fun siempreEsUnObjetivoValido() {
        for (s in Sexo.entries) for (x in Situacion.entries) for (a in Actividad.entries) for (c in Clima.entries)
            for (edad in Calculadora.EDADES) for (kg in Calculadora.PESOS_KG step 5) {
                val ml = Calculadora.calcular(s, edad, kg.toDouble(), a, c, x)
                assertTrue(ml in 1500.0..3500.0)
                UnidadApp.entries.forEach { u -> assertTrue(Calculadora.objetivo(ml, u) in Unidades.rangoObjetivo(u)) }
            }
    }
}
