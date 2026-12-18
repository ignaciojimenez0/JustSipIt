package com.justsipit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.justsipit.R
import androidx.compose.ui.platform.LocalContext
import com.justsipit.Idioma
import com.justsipit.datos.Registro
import com.justsipit.datos.UnidadApp
import com.justsipit.datos.Unidades
import java.time.LocalDate
import java.time.format.TextStyle as EstiloFecha

// Color de las columnas (comprobado: contraste y saturación suficientes sobre el fondo de cada modo).
private val COLUMNA_CLARO = Color(0xFF0277BD)
private val COLUMNA_OSCURO = Color(0xFF45A3EC)

/**
 * Columnas con lo bebido cada día de los últimos 7 o 30 días, y una línea discontinua con el objetivo.
 * Toca una columna para ver el día. Los números exactos están también en la lista de días de debajo.
 */
@Composable
fun GraficoHistorial(hoy: LocalDate, registros: List<Registro>, objetivoMl: Int, modifier: Modifier = Modifier) {
    var rango by rememberSaveable { mutableIntStateOf(7) }
    val dias = remember(hoy, rango) { (rango - 1 downTo 0).map { hoy.minusDays(it.toLong()) } }
    val totales = remember(registros, dias) {
        val porDia = registros.groupBy { it.fecha }.mapValues { (_, l) -> l.sumOf { it.ml }.coerceAtLeast(0) }
        dias.map { porDia[it] ?: 0 }
    }
    var elegido by remember(rango) { mutableStateOf<Int?>(null) }

    val conDatos = totales.filter { it > 0 }
    val media = if (conDatos.isEmpty()) 0 else conDatos.sum() / conDatos.size
    val cumplidos = totales.count { it >= objetivoMl }
    val context = LocalContext.current
    val unidad = LocalUnidad.current
    val resumen = if (conDatos.isEmpty()) stringResource(R.string.sin_registros_periodo)
    else stringResource(R.string.resumen_grafico, Unidades.formato(media, unidad), cumplidos, rango)
    val descripcion = stringResource(R.string.grafico_descripcion, rango, resumen)

    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.ultimos_dias, pluralStringResource(R.plurals.n_dias, rango, rango)), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            FilterChip(selected = rango == 7, onClick = { rango = 7 }, label = { Text(pluralStringResource(R.plurals.n_dias, 7, 7)) })
            FilterChip(selected = rango == 30, onClick = { rango = 30 }, label = { Text(pluralStringResource(R.plurals.n_dias, 30, 30)) })
        }
        Text(resumen, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Columnas(
            dias = dias,
            totales = totales,
            objetivoMl = objetivoMl,
            elegido = elegido,
            alTocar = { i -> elegido = if (elegido == i) null else i },
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(top = 12.dp)
                .semantics { contentDescription = descripcion },
        )

        // Clave de la línea discontinua (va aquí y no sobre el gráfico para no tapar columnas).
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            val gris = MaterialTheme.colorScheme.onSurfaceVariant
            Canvas(Modifier.size(width = 20.dp, height = 8.dp)) {
                drawLine(
                    gris, Offset(0f, size.height / 2), Offset(size.width, size.height / 2),
                    strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                )
            }
            Text(
                stringResource(R.string.clave_objetivo, Unidades.formato(objetivoMl, unidad)),
                style = MaterialTheme.typography.labelSmall,
                color = gris,
                modifier = Modifier.padding(start = 6.dp),
            )
        }

        Text(
            elegido?.let { "${nombreDia(context, dias[it], hoy)}: ${Unidades.formato(totales[it], unidad)}" } ?: stringResource(R.string.toca_columna),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (elegido != null) FontWeight.SemiBold else FontWeight.Normal,
            color = if (elegido != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** Paso "redondo" para el eje, en la unidad mostrada: como mucho 4 marcas. */
private fun pasoEje(maximo: Float, u: UnidadApp): Int {
    val pasos = if (u == UnidadApp.ML) listOf(250, 500, 1000, 2000, 5000, 10_000, 20_000) else listOf(10, 20, 25, 50, 100, 200, 500, 1000)
    return pasos.firstOrNull { maximo / it <= 4 } ?: pasos.last()
}

@Composable
private fun Columnas(
    dias: List<LocalDate>,
    totales: List<Int>,
    objetivoMl: Int,
    elegido: Int?,
    alTocar: (Int) -> Unit,
    modifier: Modifier,
) {
    val medidor = rememberTextMeasurer()
    val idioma = Idioma.de(LocalContext.current)
    val colorColumna = if (temaOscuroActivo()) COLUMNA_OSCURO else COLUMNA_CLARO
    val colorRejilla = MaterialTheme.colorScheme.outlineVariant
    val colorTextoSec = MaterialTheme.colorScheme.onSurfaceVariant
    val colorTexto = MaterialTheme.colorScheme.onSurface
    val estiloEje = MaterialTheme.typography.labelSmall.copy(color = colorTextoSec)
    val estiloEjeHoy = estiloEje.copy(color = colorTexto, fontWeight = FontWeight.Bold)

    // El eje va en la unidad elegida (mL u oz), para que sus números sean redondos.
    val unidad = LocalUnidad.current
    fun enUnidad(ml: Int) = Unidades.aUnidad(ml, unidad).toFloat()
    val maximo = enUnidad(maxOf(totales.maxOrNull() ?: 0, objetivoMl))
    val paso = pasoEje(maximo, unidad)
    val techo = ((maximo * 1.1f / paso).toInt() + 1) * paso
    val n = dias.size

    Canvas(
        modifier.pointerInput(n) {
            detectTapGestures { pos ->
                val izquierda = 40.dp.toPx()
                val ancho = size.width - izquierda
                if (pos.x >= izquierda) alTocar(((pos.x - izquierda) / (ancho / n)).toInt().coerceIn(0, n - 1))
            }
        },
    ) {
        val izquierda = 40.dp.toPx()   // hueco para los números del eje
        val abajo = 20.dp.toPx()       // hueco para los días
        val arriba = 8.dp.toPx()
        val ancho = size.width - izquierda
        val alto = size.height - abajo - arriba
        fun y(ml: Int) = arriba + alto * (1f - enUnidad(ml) / techo)
        fun yMarca(v: Int) = arriba + alto * (1f - v.toFloat() / techo)

        // Rejilla y números del eje (finos y discretos).
        var marca = 0
        while (marca <= techo) {
            val yy = yMarca(marca)
            drawLine(colorRejilla, Offset(izquierda, yy), Offset(size.width, yy), strokeWidth = 1f)
            val t = medidor.measure("$marca", estiloEje)
            drawText(t, topLeft = Offset(izquierda - t.size.width - 6.dp.toPx(), yy - t.size.height / 2f))
            marca += paso
        }

        // Columnas: como mucho 24dp de ancho, 2dp de aire entre ellas, esquinas de 4dp solo arriba.
        val hueco = ancho / n
        val grosor = minOf(24.dp.toPx(), hueco - 2.dp.toPx())
        val radio = 4.dp.toPx()
        totales.forEachIndexed { i, ml ->
            if (ml <= 0) return@forEachIndexed
            val x = izquierda + hueco * i + (hueco - grosor) / 2f
            val tope = y(ml)
            val base = arriba + alto
            val r = minOf(radio, base - tope, grosor / 2f)
            val forma = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = x, top = tope, right = x + grosor, bottom = base,
                        topLeftCornerRadius = CornerRadius(r), topRightCornerRadius = CornerRadius(r),
                        bottomLeftCornerRadius = CornerRadius.Zero, bottomRightCornerRadius = CornerRadius.Zero,
                    ),
                )
            }
            val alfa = if (elegido == null || elegido == i) 1f else 0.4f
            drawPath(forma, colorColumna.copy(alpha = alfa))
        }

        // Línea del objetivo: discontinua y en gris (su clave está debajo del gráfico).
        val yObjetivo = y(objetivoMl)
        drawLine(
            colorTextoSec, Offset(izquierda, yObjetivo), Offset(size.width, yObjetivo),
            strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
        )

        // Días: con 7, la inicial de cada uno; con 30, el número cada 5 días (contando desde hoy).
        dias.forEachIndexed { i, d ->
            val desdeHoy = n - 1 - i
            val texto = when {
                n <= 7 -> d.dayOfWeek.getDisplayName(EstiloFecha.NARROW, idioma).uppercase(idioma)
                desdeHoy % 5 == 0 -> "${d.dayOfMonth}"
                else -> return@forEachIndexed
            }
            val t = medidor.measure(texto, if (desdeHoy == 0) estiloEjeHoy else estiloEje)
            val tx = (izquierda + hueco * i + (hueco - t.size.width) / 2f).coerceAtMost(size.width - t.size.width)
            drawText(t, topLeft = Offset(tx, size.height - abajo + 4.dp.toPx()))
        }
    }
}
