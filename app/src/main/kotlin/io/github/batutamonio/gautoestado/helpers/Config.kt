package io.github.batutamonio.gautoestado.helpers

import android.content.Context
import io.github.batutamonio.gautoestado.databases.AppDatabase
import org.fossify.commons.helpers.BaseConfig

class Config(context: Context) : BaseConfig(context) {
    companion object {
        fun newInstance(context: Context) = Config(context)
    }

    /** Interruptor general. Empieza apagado: al encenderlo se piden los permisos. */
    var programacionActiva: Boolean
        get() = prefs.getBoolean(PROGRAMACION_ACTIVA, false)
        set(valor) = prefs.edit().putBoolean(PROGRAMACION_ACTIVA, valor).apply()

    var avisarCambio: Boolean
        get() = prefs.getBoolean(AVISAR_CAMBIO, false)
        set(valor) = prefs.edit().putBoolean(AVISAR_CAMBIO, valor).apply()

    var mostrarPasadas: Boolean
        get() = prefs.getBoolean(MOSTRAR_PASADAS, false)
        set(valor) = prefs.edit().putBoolean(MOSTRAR_PASADAS, valor).apply()

    /** Código de la comunidad autónoma para importar festivos. Vacío si no se ha elegido. */
    var comunidad: String
        get() = prefs.getString(COMUNIDAD, "") ?: ""
        set(valor) = prefs.edit().putString(COMUNIDAD, valor).apply()

    var ultimaPestana: Int
        get() = prefs.getInt(ULTIMA_PESTANA, TAB_SEMANA)
        set(valor) = prefs.edit().putInt(ULTIMA_PESTANA, valor).apply()

    /** Tipo asignado a un día de la semana (0 = lunes ... 6 = domingo). */
    fun tipoDeDia(dia: Int): Long {
        val porDefecto = if (dia < 5) AppDatabase.TIPO_LABORABLE else AppDatabase.TIPO_DIA_LIBRE
        return prefs.getLong(TIPO_DE_DIA + dia, porDefecto)
    }

    fun setTipoDeDia(dia: Int, tipoId: Long) = prefs.edit().putLong(TIPO_DE_DIA + dia, tipoId).apply()

    fun diasConTipo(tipoId: Long) = (0..6).filter { tipoDeDia(it) == tipoId }
}
