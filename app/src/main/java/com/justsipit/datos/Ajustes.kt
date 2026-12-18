package com.justsipit.datos

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalTime
import kotlin.math.roundToInt

/** Aspecto de la app y del widget. */
enum class TemaApp { OSCURO, CLARO, SISTEMA }

/** Idioma de la app, el widget y las notificaciones. SISTEMA = el del móvil. */
enum class IdiomaApp { SISTEMA, ES, EN }

/** Unidad en la que se MUESTRAN y escriben las cantidades. Los registros se guardan siempre en mL. */
enum class UnidadApp { ML, OZ }

/** Horas y calendario. EUROPEO = 24 h y semana en lunes; AMERICANO = 12 h (AM/PM) y semana en domingo. */
enum class FormatoApp { SISTEMA, EUROPEO, AMERICANO }

/**
 * Objetivo diario y botones rápidos de UNA unidad, guardados en esa misma unidad (mL u oz).
 * Cada unidad tiene el suyo: cambiar de unidad solo elige cuál se usa, así que ir y volver
 * no cambia ningún valor. Siempre hay 4 cantidades guardadas y se usan las [cuantos] primeras
 * (de 1 a 4): si se baja a 2 y se vuelve a 4, las otras dos siguen ahí.
 */
data class PerfilUnidad(val objetivo: Int, val botones: List<Int>, val cuantos: Int = 3)

/** Configuración del usuario. */
data class ValoresAjustes(
    val perfilMl: PerfilUnidad = Unidades.perfilPorDefecto(UnidadApp.ML),
    val perfilOz: PerfilUnidad = Unidades.perfilPorDefecto(UnidadApp.OZ),
    val avisosActivos: Boolean = true,
    val intervaloMin: Int = 30,
    /** Los avisos solo llegan entre estas dos horas (puede cruzar la medianoche). */
    val horaLevantarse: LocalTime = LocalTime.of(8, 0),
    val horaAcostarse: LocalTime = LocalTime.of(0, 0),
    val tema: TemaApp = TemaApp.OSCURO,
    val idioma: IdiomaApp = IdiomaApp.SISTEMA,
    val unidad: UnidadApp = UnidadApp.ML,
    val formato: FormatoApp = FormatoApp.SISTEMA,
) {
    fun perfilDe(u: UnidadApp): PerfilUnidad = if (u == UnidadApp.ML) perfilMl else perfilOz

    /** Objetivo y botones de la unidad elegida. */
    val perfil: PerfilUnidad get() = perfilDe(unidad)

    /** Copia con [p] como perfil de la unidad elegida (la otra no se toca). */
    fun conPerfil(p: PerfilUnidad): ValoresAjustes = if (unidad == UnidadApp.ML) copy(perfilMl = p) else copy(perfilOz = p)

    /** Objetivo de la unidad elegida, pasado a mL (para comparar con los registros). */
    val objetivoMl: Int get() = Unidades.aMl(perfil.objetivo.toDouble(), unidad)

    /** Los botones en uso de la unidad elegida, en mL (lo que suma cada uno). */
    val botonesMl: List<Int> get() = perfil.botones.take(perfil.cuantos).map { Unidades.aMl(it.toDouble(), unidad) }
}

object Ajustes {
    /** Android no deja repetir tareas en segundo plano más a menudo que cada 15 minutos. */
    const val INTERVALO_MINIMO = 15

    private lateinit var prefs: SharedPreferences
    private val _valores = MutableStateFlow(ValoresAjustes())
    val valores: StateFlow<ValoresAjustes> = _valores.asStateFlow()

    /** Se llama tras cada cambio (la app lo usa para refrescar el widget). */
    var alCambiar: () -> Unit = {}

    fun iniciar(context: Context) {
        prefs = context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)
        val d = ValoresAjustes()
        val unidad = unidadDe(prefs.getString("unidad", null)) ?: d.unidad
        var perfilMl = perfilDePrefs(UnidadApp.ML) ?: d.perfilMl
        var perfilOz = perfilDePrefs(UnidadApp.OZ) ?: d.perfilOz
        // Versiones anteriores guardaban un único "objetivoMl": se pasa al perfil de la unidad que estaba elegida.
        if (!prefs.contains("ML.objetivo") && !prefs.contains("OZ.objetivo") && prefs.contains("objetivoMl")) {
            val antiguo = prefs.getInt("objetivoMl", 2500)
            if (unidad == UnidadApp.ML) perfilMl = perfilMl.copy(objetivo = antiguo)
            else perfilOz = perfilOz.copy(objetivo = Unidades.entero(antiguo, UnidadApp.OZ))
        }
        _valores.value = ValoresAjustes(
            perfilMl = perfilMl,
            perfilOz = perfilOz,
            avisosActivos = prefs.getBoolean("avisosActivos", d.avisosActivos),
            intervaloMin = prefs.getInt("intervaloMin", d.intervaloMin),
            horaLevantarse = LocalTime.ofSecondOfDay(prefs.getInt("horaLevantarse", d.horaLevantarse.toSecondOfDay()).toLong()),
            horaAcostarse = LocalTime.ofSecondOfDay(prefs.getInt("horaAcostarse", d.horaAcostarse.toSecondOfDay()).toLong()),
            tema = temaDe(prefs.getString("tema", null)) ?: d.tema,
            idioma = idiomaDe(prefs.getString("idioma", null)) ?: d.idioma,
            unidad = unidad,
            formato = formatoDe(prefs.getString("formato", null)) ?: d.formato,
        )
    }

    /** "ML.objetivo" = 2500, "ML.botones" = "100,300,750,1000", "ML.cuantos" = 3 (y lo mismo con OZ). Null si falta o no vale. */
    private fun perfilDePrefs(u: UnidadApp): PerfilUnidad? {
        if (!prefs.contains("${u.name}.objetivo")) return null
        val botones = prefs.getString("${u.name}.botones", null)?.split(",")?.mapNotNull { it.trim().toIntOrNull() }
        val p = PerfilUnidad(
            prefs.getInt("${u.name}.objetivo", 0),
            Unidades.completar(botones ?: emptyList(), u),
            prefs.getInt("${u.name}.cuantos", 3),
        )
        return p.takeIf { Unidades.esValido(it, u) }
    }

    // --- Formato JSON para exportar/importar ---

    fun aJson(v: ValoresAjustes): JSONObject = JSONObject()
        .put("objetivoMl", v.objetivoMl) // el objetivo actual en mL, por si alguna vez hace falta leerlo a mano
        .put(
            "perfiles",
            JSONObject().apply {
                UnidadApp.entries.forEach { u ->
                    val p = v.perfilDe(u)
                    put(u.name, JSONObject().put("objetivo", p.objetivo).put("botones", JSONArray(p.botones)).put("cuantos", p.cuantos))
                }
            },
        )
        .put("avisosActivos", v.avisosActivos)
        .put("intervaloMin", v.intervaloMin)
        .put("horaLevantarse", v.horaLevantarse.toString())
        .put("horaAcostarse", v.horaAcostarse.toString())
        .put("tema", v.tema.name)
        .put("idioma", v.idioma.name)
        .put("unidad", v.unidad.name)
        .put("formato", v.formato.name)

    /** Los que falten se quedan con su valor por defecto. Lanza una excepción si alguno no es válido. */
    fun deJson(o: JSONObject): ValoresAjustes {
        val d = ValoresAjustes()
        val unidad = unidadDe(o.optString("unidad")) ?: d.unidad
        val perfiles = o.optJSONObject("perfiles")
        fun perfil(u: UnidadApp): PerfilUnidad {
            val j = perfiles?.optJSONObject(u.name) ?: return d.perfilDe(u)
            val arr = j.optJSONArray("botones")
            val p = PerfilUnidad(
                j.optInt("objetivo", d.perfilDe(u).objetivo),
                Unidades.completar(if (arr == null) emptyList() else List(arr.length()) { arr.getInt(it) }, u),
                j.optInt("cuantos", 3),
            )
            require(Unidades.esValido(p, u)) { "Objetivo o botones no válidos" }
            return p
        }
        var perfilMl = perfil(UnidadApp.ML)
        var perfilOz = perfil(UnidadApp.OZ)
        // Copias de versiones anteriores: solo traen "objetivoMl".
        if (perfiles == null && o.has("objetivoMl")) {
            val antiguo = o.getInt("objetivoMl")
            require(antiguo in 100..20_000) { "Objetivo no válido" }
            if (unidad == UnidadApp.ML) perfilMl = perfilMl.copy(objetivo = antiguo)
            else perfilOz = perfilOz.copy(objetivo = (antiguo / Unidades.ML_POR_OZ).roundToInt())
        }
        val v = ValoresAjustes(
            perfilMl = perfilMl,
            perfilOz = perfilOz,
            avisosActivos = o.optBoolean("avisosActivos", d.avisosActivos),
            intervaloMin = o.optInt("intervaloMin", d.intervaloMin),
            horaLevantarse = o.optString("horaLevantarse").takeIf { it.isNotEmpty() }?.let(LocalTime::parse) ?: d.horaLevantarse,
            horaAcostarse = o.optString("horaAcostarse").takeIf { it.isNotEmpty() }?.let(LocalTime::parse) ?: d.horaAcostarse,
            tema = temaDe(o.optString("tema")) ?: d.tema,
            idioma = idiomaDe(o.optString("idioma")) ?: d.idioma,
            unidad = unidad,
            formato = formatoDe(o.optString("formato")) ?: d.formato,
        )
        require(v.intervaloMin in INTERVALO_MINIMO..1440) { "Intervalo no válido" }
        return v
    }

    private fun temaDe(texto: String?): TemaApp? = TemaApp.entries.firstOrNull { it.name == texto }
    private fun idiomaDe(texto: String?): IdiomaApp? = IdiomaApp.entries.firstOrNull { it.name == texto }
    private fun unidadDe(texto: String?): UnidadApp? = UnidadApp.entries.firstOrNull { it.name == texto }
    private fun formatoDe(texto: String?): FormatoApp? = FormatoApp.entries.firstOrNull { it.name == texto }

    fun cambiar(nuevos: ValoresAjustes) {
        prefs.edit {
            remove("objetivoMl") // formato antiguo, ya pasado a los perfiles
            UnidadApp.entries.forEach { u ->
                val p = nuevos.perfilDe(u)
                putInt("${u.name}.objetivo", p.objetivo)
                putString("${u.name}.botones", p.botones.joinToString(","))
                putInt("${u.name}.cuantos", p.cuantos)
            }
            putBoolean("avisosActivos", nuevos.avisosActivos)
            putInt("intervaloMin", nuevos.intervaloMin)
            putInt("horaLevantarse", nuevos.horaLevantarse.toSecondOfDay())
            putInt("horaAcostarse", nuevos.horaAcostarse.toSecondOfDay())
            putString("tema", nuevos.tema.name)
            putString("idioma", nuevos.idioma.name)
            putString("unidad", nuevos.unidad.name)
            putString("formato", nuevos.formato.name)
        }
        _valores.value = nuevos
        alCambiar()
    }
}
