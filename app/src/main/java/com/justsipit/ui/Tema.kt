package com.justsipit.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.justsipit.R
import com.justsipit.datos.TemaApp

// Claro: blanco con azul agua.
private val Claro = lightColorScheme(
    primary = Color(0xFF0277BD),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE5FF),
    onPrimaryContainer = Color(0xFF001D32),
    secondary = Color(0xFF0277BD),
    secondaryContainer = Color(0xFFD3E4F5),
    onSecondaryContainer = Color(0xFF0C1D2A),
)

// Oscuro: negro y grises muy oscuros (sin el tinte morado de Material), con azul claro de acento.
private val Oscuro = darkColorScheme(
    primary = Color(0xFF94CCFF),
    onPrimary = Color(0xFF003352),
    primaryContainer = Color(0xFF004B74),
    onPrimaryContainer = Color(0xFFCDE5FF),
    secondary = Color(0xFF94CCFF),
    onSecondary = Color(0xFF003352),
    secondaryContainer = Color(0xFF1C3347),
    onSecondaryContainer = Color(0xFFCDE5FF),
    tertiary = Color(0xFF94CCFF),
    background = Color(0xFF0B0C0E),
    onBackground = Color(0xFFE4E6EA),
    surface = Color(0xFF0B0C0E),
    onSurface = Color(0xFFE4E6EA),
    surfaceVariant = Color(0xFF2A2D31),
    onSurfaceVariant = Color(0xFFB4B9C0),
    surfaceTint = Color(0xFF94CCFF),
    surfaceBright = Color(0xFF2E3135),
    surfaceDim = Color(0xFF0B0C0E),
    surfaceContainerLowest = Color(0xFF060708),
    surfaceContainerLow = Color(0xFF131417),
    surfaceContainer = Color(0xFF17191C),
    surfaceContainerHigh = Color(0xFF1F2124),
    surfaceContainerHighest = Color(0xFF292B2F),
    outline = Color(0xFF8A9099),
    outlineVariant = Color(0xFF33363B),
    inverseSurface = Color(0xFFE4E6EA),
    inverseOnSurface = Color(0xFF1A1C1E),
    inversePrimary = Color(0xFF0277BD),
)

/** ¿Va en oscuro según el ajuste del usuario? */
@Composable
fun esOscuro(tema: TemaApp): Boolean = when (tema) {
    TemaApp.OSCURO -> true
    TemaApp.CLARO -> false
    TemaApp.SISTEMA -> isSystemInDarkTheme()
}

/** Dentro del tema: ¿está en oscuro ahora mismo? */
@Composable
@ReadOnlyComposable
fun temaOscuroActivo(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Estilo para los diálogos de fecha y hora del sistema (con el azul de la app). */
fun estiloDialogo(oscuro: Boolean): Int = if (oscuro) R.style.Dialogo_Oscuro else R.style.Dialogo_Claro

@Composable
fun TemaJustSipIt(oscuro: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (oscuro) Oscuro else Claro, content = content)
}
