package com.justsipit.datos

import android.content.Context
import android.net.Uri
import com.justsipit.R
import com.justsipit.avisos.Recordatorios
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Copia de seguridad: un JSON con registros y ajustes, para pasar los datos a otro móvil.
 *
 * {
 *   "app": "JustSipIt", "formato": 1, "exportado": "2026-12-15T14:30:00",
 *   "registros": [ {"id": 1765800000000, "fecha": "2026-12-15", "ml": 300}, ... ],
 *   "ajustes": {"objetivoMl": 2500, "avisosActivos": true, "intervaloMin": 30,
 *               "horaLevantarse": "08:00", "horaAcostarse": "00:00"}
 * }
 * También se puede importar el `registros.json` interno de la app (solo registros).
 */
object Copias {
    private const val FORMATO = 1

    /** Lo leído de un archivo, aún sin aplicar. Lo que no venga en el archivo es null. */
    class Contenido(val registros: List<Registro>?, val ajustes: ValoresAjustes?, val exportado: LocalDateTime?)

    fun nombreArchivo() = "JustSipIt-${LocalDate.now()}.json"

    suspend fun exportar(context: Context, destino: Uri) = withContext(Dispatchers.IO) {
        val json = JSONObject()
            .put("app", "JustSipIt")
            .put("formato", FORMATO)
            .put("exportado", LocalDateTime.now().withNano(0).toString())
            .put("registros", Registros.aJson(Registros.todos.value))
            .put("ajustes", Ajustes.aJson(Ajustes.valores.value))
        val salida = context.contentResolver.openOutputStream(destino, "wt") ?: error(context.getString(R.string.error_abrir))
        salida.use { it.write(json.toString(2).toByteArray()) }
    }

    /** Lee y comprueba el archivo SIN cambiar nada. Si no vale, lanza una excepción con el motivo (en el idioma de [context]). */
    suspend fun leer(context: Context, origen: Uri): Contenido = withContext(Dispatchers.IO) {
        val texto = context.contentResolver.openInputStream(origen)?.use { String(it.readBytes()) }
            ?: throw IllegalArgumentException(context.getString(R.string.error_abrir))
        val o = try {
            JSONObject(texto)
        } catch (_: Exception) {
            throw IllegalArgumentException(context.getString(R.string.error_no_es_copia))
        }
        val formato = o.optInt("formato", o.optInt("version", 1))
        if (formato > FORMATO) {
            throw IllegalArgumentException(context.getString(R.string.error_version))
        }
        val registros = o.optJSONArray("registros")?.let {
            try {
                Registros.deJson(it)
            } catch (_: Exception) {
                throw IllegalArgumentException(context.getString(R.string.error_registros))
            }
        }
        val ajustes = o.optJSONObject("ajustes")?.let {
            try {
                Ajustes.deJson(it)
            } catch (_: Exception) {
                throw IllegalArgumentException(context.getString(R.string.error_ajustes))
            }
        }
        if (registros == null && ajustes == null) {
            throw IllegalArgumentException(context.getString(R.string.error_vacio))
        }
        val exportado = o.optString("exportado").takeIf { it.isNotEmpty() }
            ?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
        Contenido(registros, ajustes, exportado)
    }

    class Resultado(val registrosAnadidos: Int, val deshacer: () -> Unit)

    /**
     * Aplica lo leído. [sustituir] = true borra los registros actuales y pone los del archivo;
     * false añade solo los que no estén ya. Devuelve cómo deshacerlo.
     */
    fun importar(
        context: Context,
        c: Contenido,
        conRegistros: Boolean,
        conAjustes: Boolean,
        sustituir: Boolean,
    ): Resultado {
        val registrosAntes = Registros.todos.value
        val ajustesAntes = Ajustes.valores.value

        var anadidos = 0
        if (conRegistros && c.registros != null) {
            if (sustituir) {
                Registros.reemplazar(c.registros)
                anadidos = c.registros.size
            } else {
                anadidos = Registros.fusionar(c.registros)
            }
        }
        val ajustesCambiados = conAjustes && c.ajustes != null
        if (ajustesCambiados) {
            Ajustes.cambiar(c.ajustes!!)
            Recordatorios.programar(context, c.ajustes, reiniciar = true)
        }

        return Resultado(anadidos) {
            if (conRegistros && c.registros != null) Registros.reemplazar(registrosAntes)
            if (ajustesCambiados) {
                Ajustes.cambiar(ajustesAntes)
                Recordatorios.programar(context, ajustesAntes, reiniciar = true)
            }
        }
    }
}
