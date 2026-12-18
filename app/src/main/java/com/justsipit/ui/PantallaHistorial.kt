package com.justsipit.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.justsipit.R
import androidx.compose.ui.platform.LocalContext
import com.justsipit.datos.Registro
import com.justsipit.datos.Unidades
import java.time.LocalDate

@Composable
fun PantallaHistorial(
    hoy: LocalDate,
    registros: List<Registro>,
    objetivoMl: Int,
    borrar: (Registro) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dias = remember(registros) {
        registros.groupBy { it.fecha }.toList().sortedByDescending { it.first }
    }
    if (dias.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.historial_vacio), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val context = LocalContext.current
    // Día desplegado (solo uno a la vez), guardado como texto "2026-12-15".
    var abierto by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "grafico") {
            GraficoHistorial(hoy, registros, objetivoMl, Modifier.padding(bottom = 16.dp))
        }
        dias.forEach { (fecha, lista) ->
            item(key = fecha.toString()) {
                val esteAbierto = abierto == fecha.toString()
                TarjetaDia(
                    titulo = nombreDia(context, fecha, hoy),
                    lista = lista,
                    objetivoMl = objetivoMl,
                    abierto = esteAbierto,
                    onClick = { abierto = if (esteAbierto) null else fecha.toString() },
                    borrar = borrar,
                )
            }
        }
    }
}

@Composable
private fun TarjetaDia(
    titulo: String,
    lista: List<Registro>,
    objetivoMl: Int,
    abierto: Boolean,
    onClick: () -> Unit,
    borrar: (Registro) -> Unit,
) {
    val total = lista.sumOf { it.ml }.coerceAtLeast(0)
    val cumplido = total >= objetivoMl

    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(titulo, style = MaterialTheme.typography.titleMedium)
                    Text("${Unidades.numero(total, LocalUnidad.current)} / ${Unidades.formato(objetivoMl, LocalUnidad.current)}", style = MaterialTheme.typography.bodyMedium)
                }
                if (cumplido) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.objetivo_cumplido_corto),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
                Icon(
                    if (abierto) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(if (abierto) R.string.ocultar_registros else R.string.ver_registros),
                )
            }
            LinearProgressIndicator(
                progress = { if (objetivoMl > 0) (total.toFloat() / objetivoMl).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            if (abierto) {
                lista.sortedBy { it.id }.forEach { r ->
                    FilaRegistro(r, onBorrar = { borrar(r) })
                }
            }
        }
    }
}
