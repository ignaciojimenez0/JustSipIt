package com.justsipit

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.justsipit.datos.Ajustes
import com.justsipit.datos.IdiomaApp
import java.util.Locale

/**
 * Idioma elegido en Ajustes. Los textos están en res/values (español) y res/values-en (inglés);
 * aquí solo se decide cuál usar.
 */
object Idioma {
    /** null = el del móvil. */
    private fun forzado(): Locale? = when (Ajustes.valores.value.idioma) {
        IdiomaApp.ES -> Locale.forLanguageTag("es-ES")
        IdiomaApp.EN -> Locale.forLanguageTag("en")
        IdiomaApp.SISTEMA -> null
    }

    /**
     * Devuelve un contexto que habla el idioma elegido. Para la pantalla (MainActivity),
     * el widget y las notificaciones, que se crean fuera de la pantalla.
     */
    fun envolver(base: Context): Context {
        val locale = forzado() ?: Resources.getSystem().configuration.locales[0]
        Locale.setDefault(locale) // también para fechas y selectores del sistema
        if (forzado() == null) return base
        val conf = Configuration(base.resources.configuration)
        conf.setLocale(locale)
        conf.setLayoutDirection(locale)
        return base.createConfigurationContext(conf)
    }

    /** Idioma con el que habla [context] (para formatear fechas). */
    fun de(context: Context): Locale = context.resources.configuration.locales[0]
}
