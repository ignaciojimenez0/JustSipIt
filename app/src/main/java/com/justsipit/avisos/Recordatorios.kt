package com.justsipit.avisos

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.justsipit.Idioma
import com.justsipit.MainActivity
import com.justsipit.R
import com.justsipit.datos.Ajustes
import com.justsipit.datos.Registros
import com.justsipit.datos.Unidades
import com.justsipit.datos.ValoresAjustes
import com.justsipit.widget.WidgetAgua
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object Recordatorios {
    private const val CANAL = "recordatorios"
    private const val TRABAJO = "recordatorio-agua"
    private const val ID_NOTIFICACION = 1

    /** Crea el canal (o le cambia el nombre si cambió el idioma). */
    fun crearCanal(context: Context) {
        val textos = Idioma.envolver(context)
        val canal = NotificationChannel(CANAL, textos.getString(R.string.canal_nombre), NotificationManager.IMPORTANCE_DEFAULT)
        canal.description = textos.getString(R.string.canal_descripcion)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    /**
     * Programa (o cancela) el aviso periódico según los ajustes.
     * [reiniciar] = true al cambiar ajustes: el siguiente aviso llega un intervalo después de ahora.
     * false al abrir la app: si ya estaba programado, se deja como estaba.
     */
    fun programar(context: Context, v: ValoresAjustes, reiniciar: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!v.avisosActivos) {
            wm.cancelUniqueWork(TRABAJO)
            return
        }
        val minutos = v.intervaloMin.coerceAtLeast(Ajustes.INTERVALO_MINIMO).toLong()
        val peticion = PeriodicWorkRequestBuilder<AvisoWorker>(minutos, TimeUnit.MINUTES)
            .setInitialDelay(minutos, TimeUnit.MINUTES)
            .build()
        val politica = if (reiniciar) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP
        wm.enqueueUniquePeriodicWork(TRABAJO, politica, peticion)
    }

    /** ¿Está [ahora] entre la hora de levantarse y la de acostarse? (Funciona aunque cruce la medianoche.) */
    fun dentroDeHorario(ahora: LocalTime, v: ValoresAjustes): Boolean {
        val desde = v.horaLevantarse
        val hasta = v.horaAcostarse
        return when {
            desde == hasta -> true
            desde < hasta -> ahora >= desde && ahora < hasta
            else -> ahora >= desde || ahora < hasta
        }
    }

    /**
     * Lo que "deberías llevar" a la hora [ahora] bebiendo a ritmo constante entre levantarte y acostarte.
     * Ej.: de 8:00 a 23:00 y 2500 mL → a las 15:30 (mitad del horario) deberías llevar 1250 mL.
     * Devuelve null fuera del horario, y también en el rato después de medianoche de un horario que la
     * cruza: ahí los registros nuevos ya cuentan para el día siguiente y el cálculo no tendría sentido.
     */
    fun deberiasLlevar(ahora: LocalTime, v: ValoresAjustes): Int? {
        val desde = v.horaLevantarse.toSecondOfDay()
        var hasta = v.horaAcostarse.toSecondOfDay()
        if (hasta <= desde) hasta += 24 * 3600
        val t = ahora.toSecondOfDay()
        if (t < desde || t >= hasta) return null
        return (v.objetivoMl.toLong() * (t - desde) / (hasta - desde)).toInt()
    }

    /** mL que vas por detrás, redondeado a 10. 0 si vas al día, por delante o no se puede calcular. */
    fun retrasoMl(llevas: Int, deberias: Int?): Int {
        val retraso = if (deberias == null) 0 else ((deberias - llevas + 5) / 10) * 10
        return if (retraso >= 10) retraso else 0
    }

    fun tienePermiso(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun mostrar(context: Context) {
        if (!tienePermiso(context)) return

        val abrirApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val llevas = Registros.totalDe(LocalDate.now())
        val ajustes = Ajustes.valores.value
        val retraso = retrasoMl(llevas, deberiasLlevar(LocalTime.now(), ajustes))
        val textos = Idioma.envolver(context)
        val idioma = Idioma.de(textos)
        fun cantidad(ml: Int) = Unidades.formato(ml, ajustes.unidad, idioma)
        val texto = if (retraso > 0) textos.getString(R.string.notificacion_retraso, cantidad(retraso), cantidad(llevas), cantidad(ajustes.objetivoMl))
        else textos.getString(R.string.notificacion_normal, cantidad(llevas), cantidad(ajustes.objetivoMl))

        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_gota)
            .setContentTitle(textos.getString(R.string.notificacion_titulo))
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto)) // que no se corte si es largo
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(ID_NOTIFICACION, notificacion)
        } catch (_: SecurityException) {
            // Permiso retirado justo ahora: no se avisa.
        }
    }
}

/** Lo ejecuta Android cada intervalo, aunque la app esté cerrada. */
class AvisoWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        WidgetAgua.actualizarTodos(applicationContext) // de paso, el widget se mantiene al día
        val v = Ajustes.valores.value
        if (v.avisosActivos && Recordatorios.dentroDeHorario(LocalTime.now(), v)) {
            Recordatorios.mostrar(applicationContext)
        }
        return Result.success()
    }
}
