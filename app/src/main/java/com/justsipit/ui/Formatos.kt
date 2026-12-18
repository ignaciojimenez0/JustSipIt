package com.justsipit.ui

import android.content.Context
import android.content.res.Resources
import android.text.format.DateFormat
import androidx.compose.runtime.compositionLocalOf
import com.justsipit.Idioma
import com.justsipit.datos.FormatoApp
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Calendar

/** Formato de horas y calendario elegido en Ajustes; lo pone AppJustSipIt. */
val LocalFormato = compositionLocalOf { FormatoApp.SISTEMA }

object Formatos {
    /** ¿Horas de 1 a 12 con AM/PM? En SISTEMA, según el ajuste "24 horas" del móvil. */
    fun usa12h(context: Context, f: FormatoApp): Boolean = when (f) {
        FormatoApp.SISTEMA -> !DateFormat.is24HourFormat(context)
        FormatoApp.EUROPEO -> false
        FormatoApp.AMERICANO -> true
    }

    /** ¿La semana empieza en domingo? En SISTEMA, según la región del móvil (no el idioma de la app). */
    fun empiezaEnDomingo(f: FormatoApp): Boolean = when (f) {
        FormatoApp.SISTEMA -> WeekFields.of(Resources.getSystem().configuration.locales[0]).firstDayOfWeek == DayOfWeek.SUNDAY
        FormatoApp.EUROPEO -> false
        FormatoApp.AMERICANO -> true
    }

    /** Primer día de la semana para los calendarios de Android. */
    fun primerDia(f: FormatoApp): Int = if (empiezaEnDomingo(f)) Calendar.SUNDAY else Calendar.MONDAY

    /** "15:30" o "3:30 PM" ("3:30 p. m." en español). */
    fun hora(context: Context, f: FormatoApp): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (usa12h(context, f)) "h:mm a" else "HH:mm", Idioma.de(context))

    /** Fecha y hora en números: "18/12/2026 15:30" o "12/18/2026 3:30 PM". */
    fun fechaHora(context: Context, f: FormatoApp): DateTimeFormatter {
        val americano = f == FormatoApp.AMERICANO ||
            (f == FormatoApp.SISTEMA && Resources.getSystem().configuration.locales[0].country == "US")
        val fecha = if (americano) "MM/dd/yyyy" else "dd/MM/yyyy"
        val hora = if (usa12h(context, f)) "h:mm a" else "HH:mm"
        return DateTimeFormatter.ofPattern("$fecha $hora", Idioma.de(context))
    }
}
