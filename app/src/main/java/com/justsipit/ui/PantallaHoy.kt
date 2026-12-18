package com.justsipit.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.justsipit.R
import com.justsipit.datos.Registro
import com.justsipit.datos.Unidades
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun PantallaHoy(
    dia: LocalDate,
    hoy: LocalDate,
    elegirDia: (LocalDate?) -> Unit,
    registros: List<Registro>,
    objetivoMl: Int,
    botonesMl: List<Int>,
    apuntar: (Int) -> Unit,
    borrar: (Registro) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Todo lo de esta pantalla es del día elegido (normalmente hoy).
    val delDia = remember(registros, dia) { registros.filter { it.fecha == dia }.sortedByDescending { it.id } }
    val total = delDia.sumOf { it.ml }.coerceAtLeast(0)

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { SelectorDia(dia, hoy, elegirDia) }
        if (dia != hoy) {
            item {
                Text(
                    stringResource(R.string.apuntando_en, nombreDia(context, dia, hoy)),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item { CirculoProgreso(total, objetivoMl, Modifier.padding(top = 8.dp).size(240.dp)) }

        item {
            // Como en el widget: de 1 a 3 botones en una fila; 4, en cuadrícula 2×2.
            val unidad = LocalUnidad.current
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                botonesMl.chunked(if (botonesMl.size == 4) 2 else 3).forEach { fila ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        fila.forEach { ml ->
                            FilledTonalButton(onClick = { apuntar(ml) }, modifier = Modifier.weight(1f)) {
                                Text(textoMl(ml, unidad), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        item {
            // Al restar nunca se baja de 0.
            OtraCantidad(
                puedeRestar = total > 0,
                onSumar = { apuntar(it) },
                onRestar = { apuntar(-minOf(it, total)) },
            )
        }

        item {
            Text(
                if (dia == hoy) stringResource(R.string.registros_de_hoy)
                else stringResource(R.string.registros_de, nombreCorto(context, dia, hoy)),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
        if (delDia.isEmpty()) {
            item {
                Text(
                    stringResource(if (dia == hoy) R.string.nada_hoy else R.string.nada_ese_dia),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        items(delDia, key = { it.id }) { r ->
            FilaRegistro(r, onBorrar = { borrar(r) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** [Hoy] [Ayer] [📅 Otro día]. Elegir hoy se guarda como null (= "hoy", siga siendo el día que sea). */
@Composable
private fun SelectorDia(dia: LocalDate, hoy: LocalDate, elegirDia: (LocalDate?) -> Unit) {
    val context = LocalContext.current
    val oscuro = temaOscuroActivo()
    val ayer = hoy.minusDays(1)
    val otro = dia < ayer
    val formato = LocalFormato.current

    fun abrirCalendario() {
        DatePickerDialog(
            context,
            estiloDialogo(oscuro),
            { _, anio, mes, diaMes ->
                val f = LocalDate.of(anio, mes + 1, diaMes)
                elegirDia(if (f == hoy) null else f)
            },
            dia.year, dia.monthValue - 1, dia.dayOfMonth,
        ).apply {
            // La semana empieza en lunes o en domingo según Ajustes → Fecha y hora.
            datePicker.firstDayOfWeek = Formatos.primerDia(formato)
            // No se puede apuntar en el futuro.
            datePicker.maxDate = hoy.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
        }.show()
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = dia == hoy, onClick = { elegirDia(null) }, label = { Text(stringResource(R.string.hoy)) })
        FilterChip(selected = dia == ayer, onClick = { elegirDia(ayer) }, label = { Text(stringResource(R.string.ayer)) })
        FilterChip(
            selected = otro,
            onClick = { abrirCalendario() },
            label = { Text(if (otro) nombreCorto(context, dia, hoy) else stringResource(R.string.otro_dia)) },
            leadingIcon = { Icon(Icons.Filled.DateRange, null, Modifier.size(FilterChipDefaults.IconSize)) },
        )
    }
}

@Composable
private fun OtraCantidad(puedeRestar: Boolean, onSumar: (Int) -> Unit, onRestar: (Int) -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    val foco = LocalFocusManager.current
    // Se escribe en la unidad elegida (mL u oz) y se guarda siempre en mL.
    val unidad = LocalUnidad.current
    val ml = texto.toIntOrNull()?.takeIf { it in Unidades.rangoCantidad(unidad) }?.let { Unidades.aMl(it.toDouble(), unidad) }

    fun hecho(accion: (Int) -> Unit) {
        if (ml == null) return
        accion(ml)
        texto = ""
        foco.clearFocus()
    }

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = texto,
            onValueChange = { nuevo -> texto = nuevo.filter(Char::isDigit).take(4) },
            label = { Text(stringResource(R.string.otra_cantidad)) },
            suffix = { Text(Unidades.sufijo(unidad)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { hecho(onSumar) }),
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = { hecho(onRestar) }, enabled = ml != null && puedeRestar) { Text(stringResource(R.string.restar)) }
        Button(onClick = { hecho(onSumar) }, enabled = ml != null) { Text(stringResource(R.string.sumar)) }
    }
}
