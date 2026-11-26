package io.github.batutamonio.gautoestado.helpers

import android.app.Activity
import android.content.Context
import io.github.batutamonio.gautoestado.databases.AppDatabase
import io.github.batutamonio.gautoestado.databases.DatosDao
import io.github.batutamonio.gautoestado.models.Datos
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.helpers.ensureBackgroundThread

/**
 * Acceso a los datos. Room no permite consultas en el hilo principal, así que todo
 * se lee y escribe en un hilo aparte y las pantallas pintan la copia en memoria [datos].
 */
object Repositorio {
    @Volatile
    var datos = Datos()
        private set

    /** Lee todo de la base de datos. Llamar solo fuera del hilo principal. */
    fun cargarSync(context: Context): Datos {
        val dao = AppDatabase.get(context).dao()
        datos = Datos(dao.tipos(), dao.tramos(), dao.categorias(), dao.excepciones())
        return datos
    }

    fun cargar(activity: Activity, callback: (Datos) -> Unit) {
        ensureBackgroundThread {
            val d = cargarSync(activity)
            activity.runOnUiThread { callback(d) }
        }
    }

    /** Ejecuta un cambio, recarga los datos, reprograma la siguiente alarma y avisa en el hilo principal. */
    fun cambiar(activity: Activity, operacion: (DatosDao) -> Unit, callback: (Datos) -> Unit = {}) {
        val context = activity.applicationContext
        ensureBackgroundThread {
            try {
                AppDatabase.get(context).runInTransaction {
                    operacion(AppDatabase.get(context).dao())
                }
            } catch (e: Exception) {
                activity.runOnUiThread { activity.showErrorToast(e) }
            }
            val d = cargarSync(context)
            Planificador.programar(context, d)
            activity.runOnUiThread { callback(d) }
        }
    }
}
