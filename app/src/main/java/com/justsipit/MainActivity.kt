package com.justsipit

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.justsipit.datos.Ajustes
import com.justsipit.ui.AppJustSipIt
import com.justsipit.ui.TemaJustSipIt
import com.justsipit.ui.esOscuro

class MainActivity : ComponentActivity() {
    /** La pantalla se crea ya en el idioma elegido en Ajustes. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Idioma.envolver(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val idiomaAlCrear = Ajustes.valores.value.idioma
        setContent {
            val ajustes by Ajustes.valores.collectAsState()
            val oscuro = esOscuro(ajustes.tema)

            // Al cambiar el idioma se vuelve a crear la pantalla para cargar los textos nuevos.
            LaunchedEffect(ajustes.idioma) {
                if (ajustes.idioma != idiomaAlCrear) recreate()
            }

            // Iconos de la barra de estado/navegación claros u oscuros según el tema de la APP
            // (no el del sistema), para que no queden negros sobre negro.
            DisposableEffect(oscuro) {
                val estilo = if (oscuro) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = estilo, navigationBarStyle = estilo)
                onDispose { }
            }

            TemaJustSipIt(oscuro) { AppJustSipIt() }
        }
    }
}
