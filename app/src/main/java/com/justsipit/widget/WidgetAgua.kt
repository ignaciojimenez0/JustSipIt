package com.justsipit.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.RemoteViews
import com.justsipit.Idioma
import com.justsipit.MainActivity
import com.justsipit.R
import com.justsipit.datos.Ajustes
import com.justsipit.datos.Registros
import com.justsipit.datos.UnidadApp
import com.justsipit.datos.Unidades
import android.util.TypedValue
import android.view.View
import com.justsipit.datos.TemaApp
import java.time.LocalDate
import java.time.ZoneId

/**
 * Widget 3×2. Arriba: lo bebido hoy (toca para abrir la app).
 * Abajo: de 1 a 4 botones (los de Ajustes) con DOBLE TOQUE para evitar sumas sin querer.
 *
 * Android no detecta dobles toques en widgets, así que se hace a mano:
 * 1er toque → el botón se "arma" (cambia de color, muestra "¿+300?").
 * 2º toque en menos de [VENTANA_MS] → suma y muestra "✓" un momento.
 * Si no llega el 2º toque, el botón vuelve solo a la normalidad.
 */
class WidgetAgua : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        actualizarTodos(context)
    }

    override fun onDisabled(context: Context) {
        // Se quitó el último widget: ya no hace falta la alarma de medianoche.
        context.getSystemService(AlarmManager::class.java).cancel(intentMedianoche(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACCION_TOQUE -> toque(context, intent.getIntExtra(EXTRA_BOTON, -1))
            ACCION_MEDIANOCHE -> actualizarTodos(context)
            // Móvil recién encendido: datos reales y, de paso, la alarma de medianoche (se pierde al apagar).
            Intent.ACTION_BOOT_COMPLETED -> actualizarTodos(context)
            else -> super.onReceive(context, intent)
        }
    }

    /** [boton] = posición, de 0 a 3. Lo que suma se mira en Ajustes en ese momento. */
    private fun toque(context: Context, boton: Int) {
        val ml = Ajustes.valores.value.botonesMl.getOrNull(boton) ?: return
        val ahora = SystemClock.elapsedRealtime()

        if (armado == boton && ahora - armadoEn <= VENTANA_MS) {
            // Segundo toque a tiempo: se suma.
            armado = null
            Registros.sumar(ml, LocalDate.now()) // esto ya refresca el widget
            confirmado = boton
            actualizarTodos(context)
            dentroDe(DURACION_CONFIRMACION_MS) {
                if (confirmado == boton) {
                    confirmado = null
                    actualizarTodos(context)
                }
            }
        } else {
            // Primer toque (o el anterior caducó, o era otro botón): se arma este.
            armado = boton
            armadoEn = ahora
            confirmado = null
            actualizarTodos(context)
            val marca = ahora
            dentroDe(VENTANA_MS + 100) {
                if (armado == boton && armadoEn == marca) {
                    armado = null
                    actualizarTodos(context)
                }
            }
        }
    }

    /**
     * Ejecuta [accion] tras [ms] milisegundos SIN bloquear el receptor.
     * (Antes se usaba goAsync(): Android entrega los toques de uno en uno, así que el 2º toque
     * esperaba en cola hasta que acababa la espera y llegaba siempre tarde.)
     */
    private fun dentroDe(ms: Long, accion: () -> Unit) {
        principal.postDelayed(accion, ms)
    }

    companion object {
        private const val VENTANA_MS = 1000L
        private const val DURACION_CONFIRMACION_MS = 900L
        private const val ACCION_TOQUE = "com.justsipit.widget.TOQUE"
        private const val ACCION_MEDIANOCHE = "com.justsipit.widget.MEDIANOCHE"
        private const val EXTRA_BOTON = "boton"

        private val principal = Handler(Looper.getMainLooper())

        private val TODAS_LAS_VISTAS = listOf(R.id.boton_a1, R.id.boton_a2, R.id.boton_a3, R.id.boton_b1, R.id.boton_b2)

        // Estado del doble toque, por posición del botón (solo en memoria: dura menos de un segundo).
        private var armado: Int? = null
        private var armadoEn = 0L
        private var confirmado: Int? = null

        /** Redibuja todos los widgets puestos. Lo llama la app cada vez que cambian los datos. */
        fun actualizarTodos(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WidgetAgua::class.java))
            if (ids.isEmpty()) return
            manager.updateAppWidget(ids, vista(context))
            programarMedianoche(context)
        }

        /** Diseño y colores según el tema elegido en Ajustes. */
        private class Variante(val layout: Int, val boton: Int, val armado: Int, val texto: Int, val textoArmado: Int)

        private fun variante(): Variante = when (Ajustes.valores.value.tema) {
            TemaApp.OSCURO -> Variante(
                R.layout.widget_agua_oscuro, R.drawable.widget_boton_oscuro, R.drawable.widget_boton_armado_oscuro,
                R.color.widget_boton_texto_oscuro, R.color.widget_armado_texto_oscuro,
            )
            TemaApp.CLARO -> Variante(
                R.layout.widget_agua_claro, R.drawable.widget_boton_claro, R.drawable.widget_boton_armado_claro,
                R.color.widget_boton_texto_claro, R.color.widget_armado_texto_claro,
            )
            TemaApp.SISTEMA -> Variante(
                R.layout.widget_agua, R.drawable.widget_boton, R.drawable.widget_boton_armado,
                R.color.widget_boton_texto, R.color.widget_armado_texto,
            )
        }

        private fun vista(context: Context): RemoteViews {
            val v = variante()
            val textos = Idioma.envolver(context)
            val total = Registros.totalDe(LocalDate.now())
            val objetivo = Ajustes.valores.value.objetivoMl
            val unidad = Ajustes.valores.value.unidad
            val idioma = Idioma.de(textos)
            val porcentaje = if (objetivo > 0) (total * 100 / objetivo) else 0

            return RemoteViews(context.packageName, v.layout).apply {
                setTextViewText(R.id.total, Unidades.formato(total, unidad, idioma))
                // En onzas, al lado del total, su equivalente en tazas (1 taza = 8 oz).
                if (unidad == UnidadApp.OZ) {
                    setTextViewText(
                        R.id.tazas,
                        textos.resources.getQuantityString(R.plurals.n_tazas, Unidades.tazasParaPlural(total), Unidades.tazas(total, idioma)),
                    )
                    setViewVisibility(R.id.tazas, View.VISIBLE)
                } else {
                    setViewVisibility(R.id.tazas, View.GONE)
                }
                setTextViewText(
                    R.id.objetivo,
                    if (total >= objetivo) textos.getString(R.string.widget_cumplido, Unidades.formato(objetivo, unidad, idioma))
                    else textos.getString(R.string.widget_progreso, Unidades.formato(objetivo, unidad, idioma), porcentaje),
                )
                setProgressBar(R.id.progreso, 100, porcentaje.coerceIn(0, 100), false)

                // Tocar el total abre la app.
                setOnClickPendingIntent(
                    R.id.zona_total,
                    PendingIntent.getActivity(
                        context, 0,
                        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )

                // De 1 a 4 botones, con las cantidades elegidas en Ajustes para la unidad actual.
                // 1, 2 o 3 → en una fila que ocupa toda la mitad de abajo; 4 → cuadrícula 2×2.
                val botones = Ajustes.valores.value.botonesMl
                val vistas = when (botones.size) {
                    1 -> listOf(R.id.boton_a1)
                    2 -> listOf(R.id.boton_a1, R.id.boton_a2)
                    3 -> listOf(R.id.boton_a1, R.id.boton_a2, R.id.boton_a3)
                    else -> listOf(R.id.boton_a1, R.id.boton_a2, R.id.boton_b1, R.id.boton_b2)
                }
                TODAS_LAS_VISTAS.forEach { setViewVisibility(it, if (it in vistas) View.VISIBLE else View.GONE) }
                setViewVisibility(R.id.fila_b, if (botones.size >= 4) View.VISIBLE else View.GONE)
                vistas.forEachIndexed { i, id ->
                    val ml = botones[i]
                    // En la cuadrícula 2×2 los botones son más bajos: letra algo menor.
                    setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, if (botones.size >= 4) 14f else 16f)
                    val numero = Unidades.numero(ml, unidad, idioma)
                    val estaArmado = armado == i && SystemClock.elapsedRealtime() - armadoEn <= VENTANA_MS + 300
                    val texto = when {
                        confirmado == i -> "✓"
                        estaArmado -> textos.getString(R.string.widget_armado, numero)
                        else -> "+$numero"
                    }
                    setTextViewText(id, texto)
                    val resaltado = estaArmado || confirmado == i
                    setInt(id, "setBackgroundResource", if (resaltado) v.armado else v.boton)
                    setTextColor(id, context.getColor(if (resaltado) v.textoArmado else v.texto))
                    setContentDescription(id, textos.getString(R.string.widget_sumar_descripcion, Unidades.formato(ml, unidad, idioma)))
                    setOnClickPendingIntent(
                        id,
                        PendingIntent.getBroadcast(
                            context, 100 + i,
                            Intent(context, WidgetAgua::class.java).setAction(ACCION_TOQUE).putExtra(EXTRA_BOTON, i),
                            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                        ),
                    )
                }
            }
        }

        private fun intentMedianoche(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context, 1,
            Intent(context, WidgetAgua::class.java).setAction(ACCION_MEDIANOCHE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        /**
         * Pone el widget a 0 al empezar el día. Alarma no exacta y sin despertar el móvil:
         * si está en reposo a medianoche, se actualiza en cuanto se enciende la pantalla.
         */
        private fun programarMedianoche(context: Context) {
            val manana = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            context.getSystemService(AlarmManager::class.java)
                .set(AlarmManager.RTC, manana + 1000, intentMedianoche(context))
        }
    }
}
