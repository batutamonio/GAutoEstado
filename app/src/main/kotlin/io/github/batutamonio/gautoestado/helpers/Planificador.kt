package io.github.batutamonio.gautoestado.helpers

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import androidx.core.app.NotificationCompat
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.activities.SplashActivity
import io.github.batutamonio.gautoestado.extensions.config
import io.github.batutamonio.gautoestado.models.Datos
import io.github.batutamonio.gautoestado.models.Excepcion
import io.github.batutamonio.gautoestado.models.MODO_NORMAL
import io.github.batutamonio.gautoestado.models.MODO_SILENCIO
import io.github.batutamonio.gautoestado.models.MODO_VIBRACION
import io.github.batutamonio.gautoestado.models.Tramo
import io.github.batutamonio.gautoestado.receivers.AlarmaReceiver
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** Tramo situado en una fecha concreta. */
data class Momento(val tramo: Tramo, val fecha: LocalDate)

/**
 * Calcula qué modo toca en cada momento y programa la alarma del siguiente cambio.
 * Reglas acordadas:
 * - Una excepción manda sobre el día de la semana; si coinciden varias, manda la de rango
 *   más corto y, a igual duración, la creada más tarde.
 * - Antes del primer tramo de un día, o en un día sin tramos, sigue el último tramo anterior.
 * - Un cambio manual se respeta hasta el siguiente tramo: solo se actúa al empezar cada tramo.
 */
object Planificador {
    // Límite de búsqueda hacia atrás y hacia delante, para no recorrer fechas sin fin
    private const val DIAS_BUSQUEDA = 400L

    fun duracion(e: Excepcion) = ChronoUnit.DAYS.between(LocalDate.parse(e.desde), LocalDate.parse(e.hasta)) + 1

    fun excepcionDe(datos: Datos, fecha: LocalDate): Excepcion? {
        val iso = fecha.toString()
        return datos.excepciones
            .filter { it.desde <= iso && iso <= it.hasta }
            .minWithOrNull(compareBy<Excepcion> { duracion(it) }.thenByDescending { it.creada })
    }

    fun tipoDelDia(context: Context, datos: Datos, fecha: LocalDate): Long {
        return excepcionDe(datos, fecha)?.tipoId ?: context.config.tipoDeDia(fecha.dayOfWeek.value - 1)
    }

    fun tramoActual(context: Context, datos: Datos, ahora: LocalDateTime): Momento? {
        val minutoAhora = ahora.hour * 60 + ahora.minute
        for (atras in 0..DIAS_BUSQUEDA) {
            val fecha = ahora.toLocalDate().minusDays(atras)
            val tramos = datos.tramosDe(tipoDelDia(context, datos, fecha))
                .filter { atras > 0 || it.minuto <= minutoAhora }
            if (tramos.isNotEmpty()) {
                return Momento(tramos.last(), fecha)
            }
        }
        return null
    }

    fun siguienteTramo(context: Context, datos: Datos, ahora: LocalDateTime): Momento? {
        val minutoAhora = ahora.hour * 60 + ahora.minute
        for (adelante in 0..DIAS_BUSQUEDA) {
            val fecha = ahora.toLocalDate().plusDays(adelante)
            val tramos = datos.tramosDe(tipoDelDia(context, datos, fecha))
                .filter { adelante > 0 || it.minuto > minutoAhora }
            if (tramos.isNotEmpty()) {
                return Momento(tramos.first(), fecha)
            }
        }
        return null
    }

    /**
     * Instante real de un tramo. Si la hora no existe ese día (cambio de hora de marzo),
     * se usa el final del salto: un tramo a las 2:30 se aplica a las 3:00.
     * Si la hora se repite (octubre), se usa la primera vez.
     */
    fun instante(momento: Momento, zona: ZoneId = ZoneId.systemDefault()): ZonedDateTime {
        val local = momento.fecha.atTime(momento.tramo.hora, momento.tramo.minutos)
        val transicion = zona.rules.getTransition(local)
        return if (transicion != null && transicion.isGap) {
            transicion.dateTimeAfter.atZone(zona)
        } else {
            local.atZone(zona)
        }
    }

    // ---------- Permisos ----------

    fun tieneNoMolestar(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    fun tieneAlarmasExactas(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    fun tienePermisos(context: Context) = tieneNoMolestar(context) && tieneAlarmasExactas(context)

    // ---------- Acciones ----------

    /**
     * Pone el modo de sonido, venga de donde venga. Devuelve false si Android no lo permite.
     *
     * Cómo se comporta Android (y por qué se hace así):
     * - Al poner silencio, Android enciende también «No molestar». Si no se apaga, al volver a
     *   vibración o normal el móvil sigue callado.
     * - Si se pide silencio estando en vibración, Android enciende «No molestar» pero se queda
     *   en vibración por dentro. Por eso el silencio se pone siempre pasando antes por normal.
     *
     * Así las seis transiciones siguen el mismo camino:
     * - Normal:    apagar «No molestar» → normal.
     * - Vibración: apagar «No molestar» → vibración.
     * - Silencio:  apagar «No molestar» → normal → silencio.
     * Al final se comprueba que ha quedado el modo pedido y, si no, se repite una vez.
     */
    fun aplicarModo(context: Context, modo: Int): Boolean {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ringer = when (modo) {
            MODO_SILENCIO -> AudioManager.RINGER_MODE_SILENT
            MODO_VIBRACION -> AudioManager.RINGER_MODE_VIBRATE
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        return try {
            repeat(2) {
                if (nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) {
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                    esperar()
                }
                if (ringer == AudioManager.RINGER_MODE_SILENT && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
                    audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
                    esperar()
                }
                audio.ringerMode = ringer
                esperar()
                if (audio.ringerMode == ringer) return true
            }
            false
        } catch (e: SecurityException) {
            false
        }
    }

    // Android aplica algunos cambios de sonido con un pequeño retraso
    private fun esperar() {
        try {
            Thread.sleep(300)
        } catch (ignorada: InterruptedException) {
        }
    }

    /** Programa la alarma del siguiente tramo después de [desde]. Si la programación está apagada, la cancela. */
    fun programar(context: Context, datos: Datos, desde: LocalDateTime = LocalDateTime.now()) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendiente = pendingIntent(context, MODO_NORMAL, 0L)
        am.cancel(pendiente)
        if (!context.config.programacionActiva) return

        val siguiente = siguienteTramo(context, datos, desde) ?: return
        val momento = instante(siguiente).toInstant().toEpochMilli()
        val intent = pendingIntent(context, siguiente.tramo.modo, momento)
        if (tieneAlarmasExactas(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, intent)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, intent)
        }
    }

    /** Aplica el modo del tramo en curso y programa el siguiente (al encender el móvil, cambiar la hora o activar). */
    fun aplicarActualYProgramar(context: Context, datos: Datos) {
        if (context.config.programacionActiva) {
            val ahora = LocalDateTime.now()
            tramoActual(context, datos, ahora)?.let {
                aplicarModo(context, it.tramo.modo)
                avisar(context, datos, it.tramo.modo, ahora)
            }
        }
        programar(context, datos)
    }

    // ---------- Notificación opcional ----------

    fun nombreModo(context: Context, modo: Int) = context.getString(
        when (modo) {
            MODO_SILENCIO -> R.string.modo_silencio
            MODO_VIBRACION -> R.string.modo_vibracion
            else -> R.string.modo_normal
        }
    )

    fun avisar(context: Context, datos: Datos, modo: Int, desde: LocalDateTime) {
        if (!context.config.avisarCambio) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !nm.areNotificationsEnabled()) return

        nm.createNotificationChannel(
            NotificationChannel(CANAL_CAMBIOS, context.getString(R.string.canal_cambios), NotificationManager.IMPORTANCE_LOW)
        )
        val siguiente = siguienteTramo(context, datos, desde)
        val texto = if (siguiente != null) {
            context.getString(R.string.notificacion_hasta, textoHasta(context, siguiente, desde.toLocalDate()))
        } else {
            ""
        }
        val abrir = PendingIntent.getActivity(
            context, 0, Intent(context, SplashActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notificacion = NotificationCompat.Builder(context, CANAL_CAMBIOS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(context.getString(R.string.notificacion_modo, nombreModo(context, modo)))
            .setContentText(texto)
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .setSilent(true)
            .build()
        try {
            nm.notify(NOTIFICACION_CAMBIO, notificacion)
        } catch (ignorada: SecurityException) {
        }
    }

    /** «las 14:00», «mañana a las 7:30» o «el lunes a las 9:00». */
    fun textoHasta(context: Context, momento: Momento, hoy: LocalDate): String {
        val hora = "${momento.tramo.hora}:${momento.tramo.minutos.toString().padStart(2, '0')}"
        val dias = ChronoUnit.DAYS.between(hoy, momento.fecha)
        return when {
            dias == 0L -> context.getString(R.string.hasta_hoy, hora)
            dias == 1L -> context.getString(R.string.hasta_manana, hora)
            dias < 7L -> context.getString(
                R.string.hasta_dia, context.resources.getStringArray(R.array.dias_semana)[momento.fecha.dayOfWeek.value - 1].lowercase(), hora
            )
            else -> context.getString(
                R.string.hasta_fecha, "${momento.fecha.dayOfMonth}/${momento.fecha.monthValue}", hora
            )
        }
    }

    private fun pendingIntent(context: Context, modo: Int, instante: Long): PendingIntent {
        val intent = Intent(context, AlarmaReceiver::class.java).apply {
            putExtra(EXTRA_MODO, modo)
            putExtra(EXTRA_INSTANTE, instante)
        }
        return PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
