package com.justsipit.avisos

import com.justsipit.datos.PerfilUnidad
import com.justsipit.datos.UnidadApp
import com.justsipit.datos.Unidades
import com.justsipit.datos.ValoresAjustes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class UnidadesTest {
    private val en = Locale.US
    private val es = Locale.forLanguageTag("es-ES")

    @Test fun porDefecto() {
        val v = ValoresAjustes()
        assertEquals(2500, v.objetivoMl)
        assertEquals(listOf(100, 300, 750), v.botonesMl)
        val oz = v.copy(unidad = UnidadApp.OZ)
        assertEquals("64 oz", Unidades.formato(oz.objetivoMl, UnidadApp.OZ, en))
        assertEquals(listOf(118, 237, 473), oz.botonesMl)
        assertEquals(listOf("4", "8", "16"), oz.botonesMl.map { Unidades.numero(it, UnidadApp.OZ, en) })
    }

    @Test fun cadaUnidadGuardaSusValores() {
        // Usuario de mL con sus valores; prueba onzas, cambia algo allí y vuelve.
        val mios = PerfilUnidad(3000, listOf(200, 330, 500, 1500), 4)
        var v = ValoresAjustes().conPerfil(mios)
        v = v.copy(unidad = UnidadApp.OZ)
        assertEquals(PerfilUnidad(64, listOf(4, 8, 16, 24), 3), v.perfil) // la 1.ª vez, los de onzas por defecto
        v = v.conPerfil(v.perfil.copy(botones = listOf(4, 12, 20, 24), cuantos = 2))
        v = v.copy(unidad = UnidadApp.ML)
        assertEquals(mios, v.perfil) // los de mL, intactos
        v = v.copy(unidad = UnidadApp.OZ)
        assertEquals(PerfilUnidad(64, listOf(4, 12, 20, 24), 2), v.perfil) // y los de onzas, también
    }

    @Test fun numeroDeBotones() {
        var v = ValoresAjustes()
        v = v.conPerfil(v.perfil.copy(cuantos = 1))
        assertEquals(listOf(100), v.botonesMl)
        v = v.conPerfil(v.perfil.copy(cuantos = 4)) // al volver a subir, las cantidades siguen ahí
        assertEquals(listOf(100, 300, 750, 1000), v.botonesMl)
    }

    @Test fun ajustesAntiguosConTresBotones() {
        assertEquals(listOf(200, 330, 500, 1000), Unidades.completar(listOf(200, 330, 500), UnidadApp.ML))
        assertEquals(listOf(4, 8, 16, 24), Unidades.completar(emptyList(), UnidadApp.OZ))
    }

    @Test fun validacion() {
        assertTrue(Unidades.esValido(Unidades.perfilPorDefecto(UnidadApp.ML), UnidadApp.ML))
        assertTrue(Unidades.esValido(Unidades.perfilPorDefecto(UnidadApp.OZ), UnidadApp.OZ))
        assertFalse(Unidades.esValido(PerfilUnidad(2500, listOf(100, 0, 750, 1000)), UnidadApp.ML))
        assertFalse(Unidades.esValido(PerfilUnidad(2500, listOf(100, 300, 750)), UnidadApp.ML))
        assertFalse(Unidades.esValido(PerfilUnidad(2500, listOf(100, 300, 750, 1000), 5), UnidadApp.ML))
        assertFalse(Unidades.esValido(PerfilUnidad(2500, listOf(4, 8, 16, 24)), UnidadApp.OZ))
    }

    @Test fun tazas() {
        assertEquals("1", Unidades.tazas(237, en))
        assertEquals(1, Unidades.tazasParaPlural(237))
        assertEquals("5.3", Unidades.tazas(1250, en))
        assertEquals("5,3", Unidades.tazas(1250, es))
        assertEquals(2, Unidades.tazasParaPlural(1250))
        assertEquals("8", Unidades.tazas(1893, en)) // 64 oz = 8 tazas
    }

    @Test fun onzasConUnDecimal() {
        assertEquals("1250 mL", Unidades.formato(1250, UnidadApp.ML, en))
        assertEquals("84.5 oz", Unidades.formato(2500, UnidadApp.OZ, en))
        assertEquals("84,5 oz", Unidades.formato(2500, UnidadApp.OZ, es))
        assertEquals("64 oz", Unidades.formato(1893, UnidadApp.OZ, en))
    }
}
