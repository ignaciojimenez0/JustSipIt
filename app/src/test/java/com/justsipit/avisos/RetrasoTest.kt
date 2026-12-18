package com.justsipit.avisos

import com.justsipit.datos.ValoresAjustes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

class RetrasoTest {
    private val de8a23 = ValoresAjustes(horaLevantarse = LocalTime.of(8, 0), horaAcostarse = LocalTime.of(23, 0))
    private val de8a1 = ValoresAjustes(horaLevantarse = LocalTime.of(8, 0), horaAcostarse = LocalTime.of(1, 0))

    @Test fun ejemploDelUsuario() {
        // 8:00–23:00, a las 15:30 (mitad) deberías llevar 1250; con 1000 vas 250 por detrás.
        val deberias = Recordatorios.deberiasLlevar(LocalTime.of(15, 30), de8a23)
        assertEquals(1250, deberias)
        assertEquals(250, Recordatorios.retrasoMl(1000, deberias))
    }

    @Test fun alDiaOPorDelante() {
        assertEquals(0, Recordatorios.retrasoMl(1300, 1250))
        assertEquals(0, Recordatorios.retrasoMl(1250, 1250))
        assertEquals(0, Recordatorios.retrasoMl(1000, null)) // fuera de horario
    }

    @Test fun retrasoMinimoSeIgnora() {
        // 4 mL de retraso redondea a 0: no se menciona.
        assertEquals(0, Recordatorios.retrasoMl(1246, 1250))
        assertEquals(10, Recordatorios.retrasoMl(1240, 1250))
    }

    @Test fun bordesDelHorario() {
        assertEquals(0, Recordatorios.deberiasLlevar(LocalTime.of(8, 0), de8a23))
        assertNull(Recordatorios.deberiasLlevar(LocalTime.of(7, 59), de8a23))
        assertNull(Recordatorios.deberiasLlevar(LocalTime.of(23, 0), de8a23))
    }

    @Test fun horarioQueCruzaMedianoche() {
        // 8:00–1:00 son 17 h. A las 22:00 han pasado 14 h → 2500·14/17 = 2058.
        assertEquals(2058, Recordatorios.deberiasLlevar(LocalTime.of(22, 0), de8a1))
        // 0:30 ya cuenta para el día siguiente: no se calcula.
        assertNull(Recordatorios.deberiasLlevar(LocalTime.of(0, 30), de8a1))
    }
}
