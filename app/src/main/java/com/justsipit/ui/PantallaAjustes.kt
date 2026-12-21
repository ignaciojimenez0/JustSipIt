package com.justsipit.ui

import android.app.TimePickerDialog
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.justsipit.avisos.Recordatorios
import com.justsipit.datos.Ajustes
import androidx.compose.ui.res.stringResource
import com.justsipit.R
import com.justsipit.datos.IdiomaApp
import com.justsipit.datos.TemaApp
import com.justsipit.datos.UnidadApp
import com.justsipit.datos.FormatoApp
import com.justsipit.datos.Unidades
import com.justsipit.datos.ValoresAjustes
import java.time.LocalTime

@Composable
fun PantallaAjustes(
    ajustes: ValoresAjustes,
    permisoAvisos: Boolean,
    pedirPermiso: () -> Unit,
    mensaje: (String, (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    // Guarda y, si cambia algo de los avisos, los vuelve a programar.
    fun guardar(cambio: (ValoresAjustes) -> ValoresAjustes) {
        val antes = Ajustes.valores.value
        val nuevos = cambio(antes)
        Ajustes.cambiar(nuevos)
        if (antes.avisosActivos != nuevos.avisosActivos || antes.intervaloMin != nuevos.intervaloMin) {
            Recordatorios.programar(context, nuevos, reiniciar = true)
        }
        // El nombre del canal de avisos (visible en los ajustes del móvil) también cambia de idioma.
        if (antes.idioma != nuevos.idioma) Recordatorios.crearCanal(context.applicationContext)
    }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.apariencia), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.tema), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TemaApp.entries.forEach { t ->
                FilterChip(
                    selected = ajustes.tema == t,
                    onClick = { guardar { it.copy(tema = t) } },
                    label = {
                        Text(
                            stringResource(
                                when (t) {
                                    TemaApp.OSCURO -> R.string.tema_oscuro
                                    TemaApp.CLARO -> R.string.tema_claro
                                    TemaApp.SISTEMA -> R.string.sistema
                                },
                            ),
                        )
                    },
                )
            }
        }
        Text(stringResource(R.string.idioma), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IdiomaApp.entries.forEach { i ->
                FilterChip(
                    selected = ajustes.idioma == i,
                    onClick = { guardar { it.copy(idioma = i) } },
                    label = {
                        Text(
                            stringResource(
                                when (i) {
                                    IdiomaApp.SISTEMA -> R.string.sistema
                                    IdiomaApp.ES -> R.string.idioma_es
                                    IdiomaApp.EN -> R.string.idioma_en
                                },
                            ),
                        )
                    },
                )
            }
        }
        Text(stringResource(R.string.unidades), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UnidadApp.entries.forEach { u ->
                FilterChip(
                    selected = ajustes.unidad == u,
                    // Cada unidad guarda su objetivo y sus botones: cambiar solo elige cuáles se usan.
                    onClick = { guardar { it.copy(unidad = u) } },
                    label = { Text(stringResource(if (u == UnidadApp.ML) R.string.unidad_ml else R.string.unidad_oz)) },
                )
            }
        }
        Text(
            stringResource(R.string.unidades_ayuda),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(stringResource(R.string.fecha_y_hora), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FormatoApp.entries.forEach { f ->
                FilterChip(
                    selected = ajustes.formato == f,
                    onClick = { guardar { it.copy(formato = f) } },
                    label = {
                        Text(
                            stringResource(
                                when (f) {
                                    FormatoApp.SISTEMA -> R.string.sistema
                                    FormatoApp.EUROPEO -> R.string.formato_europeo
                                    FormatoApp.AMERICANO -> R.string.formato_americano
                                },
                            ),
                        )
                    },
                )
            }
        }
        Text(
            stringResource(
                if (ajustes.formato == FormatoApp.SISTEMA) R.string.formato_ayuda_sistema
                else if (ajustes.formato == FormatoApp.EUROPEO) R.string.formato_ayuda_europeo
                else R.string.formato_ayuda_americano,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        Text(stringResource(R.string.objetivo), style = MaterialTheme.typography.titleMedium)
        // Objetivo y botones se escriben y se guardan en la unidad elegida (cada unidad tiene los suyos).
        val sufijo = Unidades.sufijo(ajustes.unidad)
        var calculadora by rememberSaveable { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoNumero(
                valor = ajustes.perfil.objetivo,
                etiqueta = stringResource(R.string.objetivo_diario),
                sufijo = sufijo,
                rango = Unidades.rangoObjetivo(ajustes.unidad),
                ayuda = stringResource(R.string.ayuda_objetivo),
                modifier = Modifier.weight(1f),
                onCambio = { n -> guardar { it.conPerfil(it.perfil.copy(objetivo = n)) } },
            )
            OutlinedButton(onClick = { calculadora = true }, modifier = Modifier.padding(top = 12.dp)) {
                Text(stringResource(R.string.calc_abrir))
            }
        }
        if (calculadora) {
            DialogoCalculadora(
                unidad = ajustes.unidad,
                onCancelar = { calculadora = false },
                onUsar = { nuevo ->
                    calculadora = false
                    val antes = ajustes.perfil.objetivo
                    val unidad = ajustes.unidad
                    guardar { it.conPerfil(it.perfil.copy(objetivo = nuevo)) }
                    // Deshacer devuelve el objetivo a esa misma unidad, aunque entretanto se haya cambiado.
                    mensaje(context.getString(R.string.calc_guardado, "$nuevo ${Unidades.sufijo(unidad)}")) {
                        guardar {
                            if (unidad == UnidadApp.ML) it.copy(perfilMl = it.perfilMl.copy(objetivo = antes))
                            else it.copy(perfilOz = it.perfilOz.copy(objetivo = antes))
                        }
                    }
                },
            )
        }

        Text(stringResource(R.string.botones_rapidos), style = MaterialTheme.typography.labelLarge)
        // Cuántos botones (1–4). Las 4 cantidades se guardan siempre: quitar uno no lo borra.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.numero_botones), Modifier.weight(1f))
            (1..Unidades.MAX_BOTONES).forEach { n ->
                FilterChip(
                    selected = ajustes.perfil.cuantos == n,
                    onClick = { guardar { it.conPerfil(it.perfil.copy(cuantos = n)) } },
                    label = { Text("$n") },
                )
            }
        }
        // Las casillas, como se ven los botones: en una fila, o en 2×2 si son 4.
        val cuantos = ajustes.perfil.cuantos
        (0 until cuantos).chunked(if (cuantos == 4) 2 else 3).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { i ->
                    CampoNumero(
                        valor = ajustes.perfil.botones[i],
                        etiqueta = stringResource(R.string.boton_n, i + 1),
                        sufijo = sufijo,
                        rango = Unidades.rangoCantidad(ajustes.unidad),
                        ayuda = null,
                        modifier = Modifier.weight(1f),
                        onCambio = { n ->
                            guardar { it.conPerfil(it.perfil.copy(botones = it.perfil.botones.toMutableList().also { b -> b[i] = n })) }
                        },
                    )
                }
            }
        }
        Text(
            stringResource(R.string.ayuda_botones),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val porDefecto = Unidades.perfilPorDefecto(ajustes.unidad)
        TextButton(
            enabled = ajustes.perfil != porDefecto,
            onClick = {
                val antes = ajustes.perfil
                val unidad = ajustes.unidad
                guardar { it.conPerfil(porDefecto) }
                // Deshacer devuelve los valores a esa misma unidad, aunque entretanto se haya cambiado.
                mensaje(context.getString(R.string.valores_restablecidos)) {
                    guardar { if (unidad == UnidadApp.ML) it.copy(perfilMl = antes) else it.copy(perfilOz = antes) }
                }
            },
        ) {
            Text(
                stringResource(
                    R.string.restablecer_valores,
                    Unidades.formato(Unidades.aMl(porDefecto.objetivo.toDouble(), ajustes.unidad), ajustes.unidad),
                    porDefecto.botones.take(porDefecto.cuantos).joinToString(" / "),
                ),
            )
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        Text(stringResource(R.string.recordatorios), style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.avisarme), Modifier.weight(1f))
            Switch(
                checked = ajustes.avisosActivos,
                onCheckedChange = { activo ->
                    guardar { it.copy(avisosActivos = activo) }
                    if (activo && !permisoAvisos) pedirPermiso()
                },
            )
        }

        if (ajustes.avisosActivos && !permisoAvisos) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.notificaciones_bloqueadas),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }) { Text(stringResource(R.string.abrir_ajustes_notificaciones)) }
                }
            }
        }

        CampoNumero(
            valor = ajustes.intervaloMin,
            etiqueta = stringResource(R.string.avisar_cada),
            sufijo = "min",
            rango = Ajustes.INTERVALO_MINIMO..1440,
            ayuda = stringResource(R.string.ayuda_intervalo, Ajustes.INTERVALO_MINIMO),
            enabled = ajustes.avisosActivos,
            onCambio = { n -> guardar { it.copy(intervaloMin = n) } },
        )
        FilaHora(stringResource(R.string.me_levanto), ajustes.horaLevantarse, ajustes.avisosActivos) { h ->
            guardar { it.copy(horaLevantarse = h) }
        }
        FilaHora(stringResource(R.string.me_acuesto), ajustes.horaAcostarse, ajustes.avisosActivos) { h ->
            guardar { it.copy(horaAcostarse = h) }
        }
        Text(
            stringResource(R.string.solo_en_horario),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = { Recordatorios.mostrar(context) }, enabled = permisoAvisos) {
            Text(stringResource(R.string.probar_notificacion))
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        SeccionCopias(mensaje)
    }
}

/** Campo numérico que guarda en cuanto el valor es válido. */
@Composable
private fun CampoNumero(
    valor: Int,
    etiqueta: String,
    sufijo: String,
    rango: IntRange,
    /** Texto de ayuda bajo el campo; con null, solo aparece el aviso de error. */
    ayuda: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onCambio: (Int) -> Unit,
) {
    var texto by rememberSaveable(valor) { mutableStateOf(valor.toString()) }
    val n = texto.toIntOrNull()
    val error = n == null || n !in rango

    OutlinedTextField(
        value = texto,
        onValueChange = { nuevo ->
            texto = nuevo.filter(Char::isDigit).take(5)
            texto.toIntOrNull()?.takeIf { it in rango }?.let(onCambio)
        },
        label = { Text(etiqueta) },
        suffix = { Text(sufijo) },
        isError = error,
        supportingText = when {
            error -> ({ Text(stringResource(R.string.entre_rango, rango.first, rango.last)) })
            ayuda != null -> ({ Text(ayuda) })
            else -> null
        },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun FilaHora(texto: String, hora: LocalTime, enabled: Boolean, onCambio: (LocalTime) -> Unit) {
    val context = LocalContext.current
    val oscuro = temaOscuroActivo()
    val formato = LocalFormato.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            texto,
            Modifier.weight(1f),
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
        OutlinedButton(
            enabled = enabled,
            onClick = {
                TimePickerDialog(context, estiloDialogo(oscuro), { _, h, m -> onCambio(LocalTime.of(h, m)) }, hora.hour, hora.minute, !Formatos.usa12h(context, formato)).show()
            },
        ) { Text(hora.format(Formatos.hora(context, formato))) }
    }
}
