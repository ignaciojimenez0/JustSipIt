package com.justsipit.datos

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Un registro de agua.
 * - [id]: momento en que se apuntó (milisegundos). Es único y da la hora.
 * - [fecha]: día al que cuenta. Hoy siempre es el día actual; más adelante se podrá elegir otro.
 * - [ml]: positivo = bebido; negativo = corrección ("Restar").
 */
data class Registro(val id: Long, val fecha: LocalDate, val ml: Int) {
    val hora: LocalTime
        get() = Instant.ofEpochMilli(id).atZone(ZoneId.systemDefault()).toLocalTime()
}

/**
 * Todos los registros, guardados en `registros.json` dentro de la app.
 * Se guarda cada registro suelto (no solo el total del día) para poder borrar
 * uno concreto, ver la hora, cambiar la fecha y exportar más adelante.
 */
object Registros {
    private const val TAG = "Registros"
    private const val VERSION_FORMATO = 1

    private lateinit var archivo: AtomicFile
    private val candado = Any()

    private val _todos = MutableStateFlow<List<Registro>>(emptyList())
    val todos: StateFlow<List<Registro>> = _todos.asStateFlow()

    /** Se llama tras cada cambio (la app lo usa para refrescar el widget). */
    var alCambiar: () -> Unit = {}

    fun iniciar(context: Context) {
        val f = File(context.filesDir, "registros.json")
        archivo = AtomicFile(f)
        _todos.value = leer(f)
    }

    /** Apunta [ml] (negativo para restar) en el día [fecha]. Devuelve el registro creado. */
    fun sumar(ml: Int, fecha: LocalDate = LocalDate.now()): Registro = synchronized(candado) {
        val ultimo = _todos.value.maxOfOrNull { it.id } ?: 0L
        val nuevo = Registro(maxOf(System.currentTimeMillis(), ultimo + 1), fecha, ml)
        guardar(_todos.value + nuevo)
        nuevo
    }

    fun borrar(id: Long) = synchronized(candado) {
        guardar(_todos.value.filterNot { it.id == id })
    }

    /** Vuelve a poner un registro borrado (botón "Deshacer"). */
    fun restaurar(registro: Registro) = synchronized(candado) {
        if (_todos.value.none { it.id == registro.id }) {
            guardar((_todos.value + registro).sortedBy { it.id })
        }
    }

    /** Sustituye todos los registros (importar en modo "sustituir", o deshacer una importación). */
    fun reemplazar(lista: List<Registro>) = synchronized(candado) {
        guardar(lista.distinctBy { it.id }.sortedBy { it.id })
    }

    /** Añade los que no estén ya (mismo id = mismo registro). Devuelve cuántos se añadieron. */
    fun fusionar(lista: List<Registro>): Int = synchronized(candado) {
        val ids = _todos.value.mapTo(HashSet()) { it.id }
        val nuevos = lista.distinctBy { it.id }.filter { it.id !in ids }
        if (nuevos.isNotEmpty()) guardar((_todos.value + nuevos).sortedBy { it.id })
        nuevos.size
    }

    fun totalDe(fecha: LocalDate): Int =
        _todos.value.filter { it.fecha == fecha }.sumOf { it.ml }.coerceAtLeast(0)

    // --- Formato JSON (el mismo para el archivo interno y para exportar) ---

    fun aJson(lista: List<Registro>): JSONArray = JSONArray().apply {
        lista.forEach { put(JSONObject().put("id", it.id).put("fecha", it.fecha.toString()).put("ml", it.ml)) }
    }

    /** Lanza una excepción si algún registro está mal. */
    fun deJson(lista: JSONArray): List<Registro> = List(lista.length()) { i ->
        val o = lista.getJSONObject(i)
        val r = Registro(o.getLong("id"), LocalDate.parse(o.getString("fecha")), o.getInt("ml"))
        require(r.id > 0 && r.ml in -20_000..20_000) { "Registro no válido: $o" }
        r
    }

    // --- Archivo ---------------------------------------------------------

    private fun guardar(lista: List<Registro>) {
        val json = JSONObject()
            .put("version", VERSION_FORMATO)
            .put("registros", aJson(lista))
        val salida = archivo.startWrite()
        try {
            salida.write(json.toString(2).toByteArray())
            archivo.finishWrite(salida)
        } catch (e: Exception) {
            archivo.failWrite(salida)
            throw e
        }
        _todos.value = lista
        alCambiar()
    }

    private fun leer(f: File): List<Registro> {
        if (!f.exists()) return emptyList()
        return try {
            deJson(JSONObject(String(archivo.readFully())).getJSONArray("registros"))
        } catch (e: Exception) {
            // Archivo dañado: se aparta (no se borra) para no perder datos, y se empieza de cero.
            val copia = File(f.parentFile, "registros-danado-${System.currentTimeMillis()}.json")
            f.renameTo(copia)
            Log.e(TAG, "registros.json no se pudo leer; apartado como ${copia.name}", e)
            emptyList()
        }
    }
}
