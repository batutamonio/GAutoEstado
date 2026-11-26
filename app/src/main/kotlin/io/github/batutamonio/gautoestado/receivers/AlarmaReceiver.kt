package io.github.batutamonio.gautoestado.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.batutamonio.gautoestado.extensions.config
import io.github.batutamonio.gautoestado.helpers.EXTRA_INSTANTE
import io.github.batutamonio.gautoestado.helpers.EXTRA_MODO
import io.github.batutamonio.gautoestado.helpers.Planificador
import io.github.batutamonio.gautoestado.helpers.Repositorio
import io.github.batutamonio.gautoestado.models.MODO_NORMAL
import org.fossify.commons.helpers.ensureBackgroundThread
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Salta al empezar un tramo: pone su modo y programa el siguiente. */
class AlarmaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendiente = goAsync()
        val app = context.applicationContext
        ensureBackgroundThread {
            try {
                val datos = Repositorio.cargarSync(app)
                val instante = intent.getLongExtra(EXTRA_INSTANTE, 0L)
                // Se calcula el siguiente a partir de la hora prevista, por si la alarma llega con algo de retraso
                val base = if (instante > 0L) {
                    LocalDateTime.ofInstant(Instant.ofEpochMilli(instante), ZoneId.systemDefault())
                } else {
                    LocalDateTime.now()
                }
                if (app.config.programacionActiva) {
                    val modo = intent.getIntExtra(EXTRA_MODO, MODO_NORMAL)
                    Planificador.aplicarModo(app, modo)
                    Planificador.avisar(app, datos, modo, base)
                }
                Planificador.programar(app, datos, maxOf(base, LocalDateTime.now()))
            } finally {
                pendiente.finish()
            }
        }
    }
}
