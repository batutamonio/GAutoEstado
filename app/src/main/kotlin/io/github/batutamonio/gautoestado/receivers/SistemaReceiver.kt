package io.github.batutamonio.gautoestado.receivers

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.batutamonio.gautoestado.helpers.Planificador
import io.github.batutamonio.gautoestado.helpers.Repositorio
import org.fossify.commons.helpers.ensureBackgroundThread

/**
 * Al encender el móvil o cambiar la hora o la zona horaria: aplica el modo del tramo en curso.
 * Al actualizar la app o cambiar el permiso de alarmas exactas: solo reprograma.
 */
class SistemaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendiente = goAsync()
        val app = context.applicationContext
        ensureBackgroundThread {
            try {
                val datos = Repositorio.cargarSync(app)
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> Planificador.aplicarActualYProgramar(app, datos)
                    Intent.ACTION_MY_PACKAGE_REPLACED,
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> Planificador.programar(app, datos)
                }
            } finally {
                pendiente.finish()
            }
        }
    }
}
