package com.justsipit.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.justsipit.R
import com.justsipit.datos.Ajustes
import com.justsipit.datos.Copias
import com.justsipit.datos.Registros
import kotlinx.coroutines.launch

/** Exportar / Importar. [mensaje] muestra un aviso abajo, con "Deshacer" si se le pasa cómo. */
@Composable
fun SeccionCopias(mensaje: (String, (() -> Unit)?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Archivo ya leído y comprobado, esperando a que el usuario confirme en el diálogo.
    var leido by remember { mutableStateOf<Copias.Contenido?>(null) }

    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            try {
                Copias.exportar(context, uri)
                val n = Registros.todos.value.size
                mensaje(context.getString(R.string.copia_guardada, context.plural(R.plurals.n_registros, n)), null)
            } catch (e: Exception) {
                mensaje(context.getString(R.string.error_guardar, e.message ?: ""), null)
            }
        }
    }
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                leido = Copias.leer(context, uri)
            } catch (e: IllegalArgumentException) {
                mensaje(e.message ?: context.getString(R.string.archivo_no_valido), null)
            } catch (_: Exception) {
                mensaje(context.getString(R.string.error_leer), null)
            }
        }
    }

    Text(stringResource(R.string.copia_seguridad), style = MaterialTheme.typography.titleMedium)
    Text(
        stringResource(R.string.copia_explicacion),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { exportar.launch(Copias.nombreArchivo()) }, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.exportar))
        }
        // "*/*": algunos sitios (Descargas, Drive) no marcan bien los .json; el archivo se comprueba al leerlo.
        OutlinedButton(onClick = { importar.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.importar))
        }
    }

    leido?.let { c ->
        DialogoImportar(
            c,
            onCancelar = { leido = null },
            onImportar = { conRegistros, conAjustes, sustituir ->
                leido = null
                val r = Copias.importar(context, c, conRegistros, conAjustes, sustituir)
                val n = r.registrosAnadidos
                val registros = context.plural(R.plurals.n_registros, n)
                val partes = buildList {
                    if (conRegistros) add(
                        when {
                            sustituir -> context.getString(R.string.importados_sustituyendo, registros)
                            n == 0 -> context.getString(R.string.importados_ninguno)
                            else -> context.getString(R.string.importados_nuevos, registros)
                        },
                    )
                    if (conAjustes) add(context.getString(R.string.los_ajustes))
                }
                mensaje(context.getString(R.string.importado, partes.joinToString(context.getString(R.string.y))), r.deshacer)
            },
        )
    }
}

@Composable
private fun DialogoImportar(
    c: Copias.Contenido,
    onCancelar: () -> Unit,
    onImportar: (conRegistros: Boolean, conAjustes: Boolean, sustituir: Boolean) -> Unit,
) {
    var conRegistros by remember { mutableStateOf(c.registros != null) }
    var conAjustes by remember { mutableStateOf(c.ajustes != null) }
    var sustituir by remember { mutableStateOf(false) }
    val actuales = Registros.todos.collectAsState().value.size
    val context = LocalContext.current
    val formatoExportado = Formatos.fechaHora(context, Ajustes.valores.collectAsState().value.formato)

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.importar_copia)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                c.exportado?.let { Text(stringResource(R.string.copia_hecha, it.format(formatoExportado))) }
                Opcion(
                    texto = c.registros?.let {
                        val dias = it.map { r -> r.fecha }.distinct().size
                        stringResource(
                            R.string.registros_de_agua,
                            pluralStringResource(R.plurals.n_registros, it.size, it.size),
                            pluralStringResource(R.plurals.n_dias, dias, dias),
                        )
                    } ?: stringResource(R.string.registros_no_hay),
                    marcado = conRegistros,
                    activo = c.registros != null,
                    esRadio = false,
                ) { conRegistros = !conRegistros }
                Opcion(
                    texto = stringResource(if (c.ajustes != null) R.string.ajustes_detalle else R.string.ajustes_no_hay),
                    marcado = conAjustes,
                    activo = c.ajustes != null,
                    esRadio = false,
                ) { conAjustes = !conAjustes }

                if (conRegistros && actuales > 0) {
                    Text(
                        stringResource(R.string.y_los_actuales, actuales),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Opcion(stringResource(R.string.mantener_y_anadir), !sustituir, esRadio = true) { sustituir = false }
                    Opcion(stringResource(R.string.borrar_y_dejar), sustituir, esRadio = true) { sustituir = true }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onImportar(conRegistros, conAjustes, sustituir) }, enabled = conRegistros || conAjustes) {
                Text(stringResource(R.string.importar))
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}

/** Fila entera pulsable con casilla o botón redondo. */
@Composable
private fun Opcion(texto: String, marcado: Boolean, activo: Boolean = true, esRadio: Boolean, alPulsar: () -> Unit) {
    val modificador = if (esRadio) {
        Modifier.selectable(selected = marcado, enabled = activo, role = Role.RadioButton, onClick = alPulsar)
    } else {
        Modifier.toggleable(value = marcado, enabled = activo, role = Role.Checkbox, onValueChange = { alPulsar() })
    }
    Row(modificador.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (esRadio) RadioButton(selected = marcado, onClick = null, enabled = activo)
        else Checkbox(checked = marcado, onCheckedChange = null, enabled = activo)
        Text(
            texto,
            modifier = Modifier.padding(start = 12.dp),
            color = if (activo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
    }
}
