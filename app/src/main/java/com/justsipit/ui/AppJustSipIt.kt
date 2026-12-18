package com.justsipit.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.compose.ui.res.stringResource
import com.justsipit.R
import com.justsipit.avisos.Recordatorios
import com.justsipit.datos.Ajustes
import com.justsipit.datos.Registro
import com.justsipit.datos.Registros
import com.justsipit.datos.Unidades
import androidx.compose.runtime.CompositionLocalProvider
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class Pestana(val titulo: Int, val icono: ImageVector) {
    HOY(R.string.pestana_hoy, Icons.Filled.Home),
    HISTORIAL(R.string.pestana_historial, Icons.Filled.DateRange),
    AJUSTES(R.string.pestana_ajustes, Icons.Filled.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppJustSipIt() {
    val context = LocalContext.current
    val registros by Registros.todos.collectAsState()
    val ajustes by Ajustes.valores.collectAsState()
    var pestana by rememberSaveable { mutableStateOf(Pestana.HOY) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // "Hoy" se revisa cada 30 s: si la app sigue abierta a medianoche, pasa sola al día nuevo.
    val hoy by produceState(LocalDate.now()) {
        while (true) {
            delay(30_000)
            value = LocalDate.now()
        }
    }

    // Día en el que se apunta. null = hoy (y sigue a "hoy" si cambia el día con la app abierta).
    // Al salir de la app vuelve a null: al entrar otra vez siempre marca hoy.
    var diaElegido by remember { mutableStateOf<LocalDate?>(null) }
    val dia = diaElegido ?: hoy
    LifecycleStartEffect(Unit) {
        onStopOrDispose { diaElegido = null }
    }

    // Permiso de notificaciones: se pide al abrir la app la primera vez y se revisa al volver a ella.
    var permisoAvisos by remember { mutableStateOf(Recordatorios.tienePermiso(context)) }
    val lanzadorPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permisoAvisos = it
    }
    val pedirPermiso = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            lanzadorPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(Unit) {
        if (ajustes.avisosActivos && !permisoAvisos) pedirPermiso()
    }
    LifecycleResumeEffect(Unit) {
        permisoAvisos = Recordatorios.tienePermiso(context)
        onPauseOrDispose { }
    }

    // Cada cambio muestra un aviso abajo con "Deshacer", por si fue un toque sin querer.
    fun avisoConDeshacer(mensaje: String, largo: Boolean = false, deshacer: (() -> Unit)?) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(
                mensaje,
                actionLabel = if (deshacer != null) context.getString(R.string.deshacer) else null,
                withDismissAction = deshacer == null,
                duration = if (deshacer != null && !largo) SnackbarDuration.Short else SnackbarDuration.Long,
            )
            if (r == SnackbarResult.ActionPerformed) deshacer?.invoke()
        }
    }
    val apuntar: (Int) -> Unit = { ml ->
        val nuevo = Registros.sumar(ml, dia)
        val cuando = if (dia == hoy) "" else " (${nombreCorto(context, dia, hoy)})"
        val cantidad = Unidades.formato(abs(ml), ajustes.unidad)
        val texto = context.getString(if (ml >= 0) R.string.sumados else R.string.restados, cantidad)
        avisoConDeshacer(texto + cuando) { Registros.borrar(nuevo.id) }
    }
    val borrar: (Registro) -> Unit = { r ->
        Registros.borrar(r.id)
        avisoConDeshacer(context.getString(R.string.registro_borrado, textoMl(r.ml, ajustes.unidad))) { Registros.restaurar(r) }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(if (pestana == Pestana.HOY) stringResource(R.string.app_name) else stringResource(pestana.titulo)) })
        },
        bottomBar = {
            NavigationBar {
                Pestana.entries.forEach { p ->
                    NavigationBarItem(
                        selected = p == pestana,
                        onClick = { pestana = p },
                        icon = { Icon(p.icono, contentDescription = null) },
                        label = { Text(stringResource(p.titulo)) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val mod = Modifier
            .fillMaxSize()
            .padding(padding)
            .consumeWindowInsets(padding)
            .imePadding()
        // Todas las pantallas leen de aquí la unidad (mL u oz) con LocalUnidad.current.
        CompositionLocalProvider(LocalUnidad provides ajustes.unidad, LocalFormato provides ajustes.formato) {
            when (pestana) {
                Pestana.HOY -> PantallaHoy(dia, hoy, { diaElegido = it }, registros, ajustes.objetivoMl, ajustes.botonesMl, apuntar, borrar, mod)
                Pestana.HISTORIAL -> PantallaHistorial(hoy, registros, ajustes.objetivoMl, borrar, mod)
                Pestana.AJUSTES -> PantallaAjustes(ajustes, permisoAvisos, pedirPermiso, { m, d -> avisoConDeshacer(m, largo = true, deshacer = d) }, mod)
            }
        }
    }
}
