package com.justsipit

import android.app.Application
import com.justsipit.avisos.Recordatorios
import com.justsipit.datos.Ajustes
import com.justsipit.datos.Registros
import com.justsipit.widget.WidgetAgua

/** Se ejecuta al arrancar la app (también cuando Android la despierta para un aviso). */
class JustSipItApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Registros.iniciar(this)
        Ajustes.iniciar(this)
        Registros.alCambiar = { WidgetAgua.actualizarTodos(this) }
        Ajustes.alCambiar = { WidgetAgua.actualizarTodos(this) }
        Recordatorios.crearCanal(this)
        Recordatorios.programar(this, Ajustes.valores.value, reiniciar = false)
    }
}
