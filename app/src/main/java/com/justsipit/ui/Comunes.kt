package com.justsipit.ui

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import com.justsipit.Idioma
import com.justsipit.R
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.justsipit.datos.Registro
import com.justsipit.datos.UnidadApp
import com.justsipit.datos.Unidades
import java.time.LocalDate
import kotlin.math.abs
import java.time.format.DateTimeFormatter

/** Unidad en la que se muestran las cantidades; la pone AppJustSipIt según los ajustes. */
val LocalUnidad = compositionLocalOf { UnidadApp.ML }

/** Fecha con el patrón de [patron] (en strings.xml) en el idioma de [context]. */
private fun formatear(context: Context, fecha: LocalDate, patron: Int): String =
    fecha.format(DateTimeFormatter.ofPattern(context.getString(patron), Idioma.de(context)))

/** "Hoy", "Ayer" o "Domingo 13 de diciembre 2026" / "Today", "Yesterday" o "Sunday, December 13, 2026". */
fun nombreDia(context: Context, fecha: LocalDate, hoy: LocalDate): String = when (fecha) {
    hoy -> context.getString(R.string.hoy)
    hoy.minusDays(1) -> context.getString(R.string.ayer)
    else -> formatear(context, fecha, R.string.formato_dia).replaceFirstChar { it.uppercase() }
}

/** "hoy", "ayer" o "12 dic" / "today", "yesterday" o "Dec 12", para meter dentro de una frase. */
fun nombreCorto(context: Context, fecha: LocalDate, hoy: LocalDate): String = when (fecha) {
    hoy -> context.getString(R.string.hoy_frase)
    hoy.minusDays(1) -> context.getString(R.string.ayer_frase)
    else -> formatear(context, fecha, R.string.formato_corto).trimEnd('.')
}

/** Plural ("1 registro" / "3 registros") para usar fuera de la composición (en acciones y avisos). */
fun Context.plural(id: Int, n: Int): String = resources.getQuantityString(id, n, n)

/** "+300 mL" / "−100 mL" (o en onzas). */
fun textoMl(ml: Int, u: UnidadApp) = (if (ml >= 0) "+" else "−") + Unidades.formato(abs(ml), u)

@Composable
fun CirculoProgreso(totalMl: Int, objetivoMl: Int, modifier: Modifier = Modifier) {
    val progreso = if (objetivoMl > 0) totalMl.toFloat() / objetivoMl else 0f
    val animado by animateFloatAsState(progreso.coerceIn(0f, 1f), label = "progreso")
    val colorPista = MaterialTheme.colorScheme.surfaceVariant
    val colorRelleno = MaterialTheme.colorScheme.primary
    val unidad = LocalUnidad.current

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val grosor = 22.dp.toPx()
            val esquina = Offset(grosor / 2, grosor / 2)
            val tam = Size(size.width - grosor, size.height - grosor)
            drawArc(colorPista, -90f, 360f, useCenter = false, topLeft = esquina, size = tam, style = Stroke(grosor))
            if (animado > 0f) {
                drawArc(
                    colorRelleno, -90f, 360f * animado, useCenter = false, topLeft = esquina, size = tam,
                    style = Stroke(grosor, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row {
                Text(
                    Unidades.numero(totalMl, unidad),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.alignByBaseline(),
                )
                // En onzas, al lado del total, su equivalente en tazas (1 taza = 8 oz).
                if (unidad == UnidadApp.OZ) {
                    Text(
                        pluralStringResource(R.plurals.n_tazas, Unidades.tazasParaPlural(totalMl), Unidades.tazas(totalMl)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.alignByBaseline().padding(start = 6.dp),
                    )
                }
            }
            Text(
                stringResource(R.string.de_objetivo, Unidades.formato(objetivoMl, unidad)),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                if (totalMl >= objetivoMl) stringResource(R.string.objetivo_cumplido) else stringResource(R.string.porcentaje, (progreso * 100).toInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun FilaRegistro(registro: Registro, onBorrar: () -> Unit, modifier: Modifier = Modifier) {
    ListItem(
        modifier = modifier,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = {
            Text(
                textoMl(registro.ml, LocalUnidad.current),
                color = if (registro.ml < 0) MaterialTheme.colorScheme.error else Color.Unspecified,
            )
        },
        supportingContent = { Text(registro.hora.format(Formatos.hora(LocalContext.current, LocalFormato.current))) },
        trailingContent = {
            IconButton(onClick = onBorrar) { Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.borrar)) }
        },
    )
}
