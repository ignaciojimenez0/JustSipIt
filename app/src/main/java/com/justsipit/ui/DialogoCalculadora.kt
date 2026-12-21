package com.justsipit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.justsipit.R
import com.justsipit.datos.Actividad
import com.justsipit.datos.Calculadora
import com.justsipit.datos.Clima
import com.justsipit.datos.Sexo
import com.justsipit.datos.Situacion
import com.justsipit.datos.UnidadApp
import com.justsipit.datos.Unidades
import kotlin.math.roundToInt

/**
 * Calculadora del objetivo diario. Los datos personales viven solo mientras el diálogo está abierto:
 * no se escriben en Ajustes, ni en las copias, ni en ningún archivo. Solo se guarda el objetivo, si se acepta.
 */
@Composable
fun DialogoCalculadora(unidad: UnidadApp, onCancelar: () -> Unit, onUsar: (Int) -> Unit) {
    var edadTexto by rememberSaveable { mutableStateOf("") }
    var pesoTexto by rememberSaveable { mutableStateOf("") }
    var enLibras by rememberSaveable { mutableStateOf(unidad == UnidadApp.OZ) }
    var sexo by rememberSaveable { mutableStateOf<Sexo?>(null) }
    var situacion by rememberSaveable { mutableStateOf(Situacion.NINGUNA) }
    var actividad by rememberSaveable { mutableStateOf(Actividad.MEDIA) }
    var clima by rememberSaveable { mutableStateOf(Clima.TEMPLADO) }

    val rangoPeso = if (enLibras) Calculadora.PESOS_LB else Calculadora.PESOS_KG
    val edad = edadTexto.toIntOrNull()?.takeIf { it in Calculadora.EDADES }
    val pesoKg = pesoTexto.toIntOrNull()?.takeIf { it in rangoPeso }?.let { if (enLibras) it * Calculadora.KG_POR_LB else it.toDouble() }
    val sexoElegido = sexo
    val resultado = if (edad != null && pesoKg != null && sexoElegido != null) {
        Calculadora.objetivo(Calculadora.calcular(sexoElegido, edad, pesoKg, actividad, clima, situacion), unidad)
    } else null
    val resultadoTexto = resultado?.let { "$it ${Unidades.sufijo(unidad)}" }

    fun cambiarPeso(aLibras: Boolean) {
        if (aLibras == enLibras) return
        // Lo ya escrito se convierte, para no tener que repetirlo.
        pesoTexto.toIntOrNull()?.let {
            pesoTexto = (if (aLibras) it / Calculadora.KG_POR_LB else it * Calculadora.KG_POR_LB).roundToInt().toString()
        }
        enLibras = aLibras
    }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.calc_titulo)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Nota(stringResource(R.string.calc_privacidad))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoDato(edadTexto, { edadTexto = it }, stringResource(R.string.calc_edad), null, Calculadora.EDADES, Modifier.weight(1f))
                    CampoDato(
                        pesoTexto, { pesoTexto = it }, stringResource(R.string.calc_peso),
                        if (enLibras) "lb" else "kg", rangoPeso, Modifier.weight(1f),
                    )
                }
                Opciones(stringResource(R.string.calc_unidad_peso), listOf(false to "kg", true to "lb"), enLibras) { cambiarPeso(it) }
                Opciones(
                    stringResource(R.string.calc_sexo),
                    listOf(Sexo.HOMBRE to stringResource(R.string.calc_hombre), Sexo.MUJER to stringResource(R.string.calc_mujer)),
                    sexo,
                ) {
                    sexo = it
                    if (it == Sexo.HOMBRE) situacion = Situacion.NINGUNA
                }
                if (sexo == Sexo.MUJER) {
                    Opciones(
                        stringResource(R.string.calc_situacion),
                        listOf(
                            Situacion.NINGUNA to stringResource(R.string.calc_ninguna),
                            Situacion.EMBARAZO to stringResource(R.string.calc_embarazo),
                            Situacion.LACTANCIA to stringResource(R.string.calc_lactancia),
                        ),
                        situacion,
                    ) { situacion = it }
                }
                Opciones(
                    stringResource(R.string.calc_actividad),
                    listOf(
                        Actividad.BAJA to stringResource(R.string.calc_baja),
                        Actividad.MEDIA to stringResource(R.string.calc_media),
                        Actividad.ALTA to stringResource(R.string.calc_alta),
                    ),
                    actividad,
                ) { actividad = it }
                Nota(
                    stringResource(
                        when (actividad) {
                            Actividad.BAJA -> R.string.calc_baja_ayuda
                            Actividad.MEDIA -> R.string.calc_media_ayuda
                            Actividad.ALTA -> R.string.calc_alta_ayuda
                        },
                    ),
                )
                Opciones(
                    stringResource(R.string.calc_clima),
                    listOf(
                        Clima.FRESCO to stringResource(R.string.calc_fresco),
                        Clima.TEMPLADO to stringResource(R.string.calc_templado),
                        Clima.CALUROSO to stringResource(R.string.calc_caluroso),
                    ),
                    clima,
                ) { clima = it }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        if (resultadoTexto == null) {
                            Text(stringResource(R.string.calc_faltan), style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Text(
                                stringResource(R.string.calc_resultado, resultadoTexto),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(stringResource(R.string.calc_incluye), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Nota(stringResource(R.string.calc_aviso_medico))
                Nota(stringResource(R.string.calc_fuentes))
            }
        },
        confirmButton = {
            TextButton(onClick = { resultado?.let(onUsar) }, enabled = resultado != null) {
                Text(if (resultadoTexto == null) stringResource(R.string.calc_usar) else stringResource(R.string.calc_usar_valor, resultadoTexto))
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.cancelar)) } },
    )
}

@Composable
private fun Nota(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Casilla de número. El error solo sale si hay algo escrito, para no empezar todo en rojo. */
@Composable
private fun CampoDato(
    texto: String,
    onTexto: (String) -> Unit,
    etiqueta: String,
    sufijo: String?,
    rango: IntRange,
    modifier: Modifier = Modifier,
) {
    val error = texto.isNotEmpty() && texto.toIntOrNull()?.let { it in rango } != true
    OutlinedTextField(
        value = texto,
        onValueChange = { onTexto(it.filter(Char::isDigit).take(3)) },
        label = { Text(etiqueta) },
        suffix = sufijo?.let { { Text(it) } },
        isError = error,
        supportingText = if (error) ({ Text(stringResource(R.string.entre_rango, rango.first, rango.last)) }) else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = modifier,
    )
}

/** Título y opciones de las que se elige una; si no caben en una línea, pasan a la siguiente. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Opciones(titulo: String, opciones: List<Pair<T, String>>, elegida: T?, onElegir: (T) -> Unit) {
    Column {
        Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opciones.forEach { (valor, nombre) ->
                FilterChip(selected = valor == elegida, onClick = { onElegir(valor) }, label = { Text(nombre) })
            }
        }
    }
}
