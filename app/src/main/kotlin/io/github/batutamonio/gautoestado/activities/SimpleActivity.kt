package io.github.batutamonio.gautoestado.activities

import android.content.Intent
import android.text.format.DateFormat
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.helpers.REPOSITORY_NAME
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.activities.CustomizationActivity
import org.fossify.commons.helpers.APP_ICON_IDS
import org.fossify.commons.helpers.APP_LAUNCHER_NAME
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

open class SimpleActivity : BaseSimpleActivity() {
    // Un solo icono: no usar el cambio de color del icono en Personalizar colores
    override fun getAppIconIDs() = arrayListOf(R.mipmap.ic_launcher)

    override fun getAppLauncherName() = getString(R.string.app_launcher_name)

    override fun getRepositoryName() = REPOSITORY_NAME

    /**
     * Abre Personalizar colores directamente, igual que startCustomizationActivity()
     * pero sin el aviso de «versión falsa», que no aplica a esta app.
     */
    fun abrirPersonalizarColores() {
        Intent(applicationContext, CustomizationActivity::class.java).apply {
            putExtra(APP_ICON_IDS, getAppIconIDs())
            putExtra(APP_LAUNCHER_NAME, getAppLauncherName())
            startActivity(this)
        }
    }

    /**
     * Calendario de rango de Android (Material): se toca el día de inicio y el de fin,
     * o dos veces el mismo día. Devuelve las fechas en formato yyyy-MM-dd.
     */
    fun elegirRango(desde: String?, hasta: String?, callback: (desde: String, hasta: String) -> Unit) {
        fun aMilis(f: String) = LocalDate.parse(f).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        fun aFecha(m: Long) = Instant.ofEpochMilli(m).atZone(ZoneOffset.UTC).toLocalDate().toString()

        val builder = MaterialDatePicker.Builder.dateRangePicker().setTitleText(R.string.selecciona_fechas)
        if (desde != null && hasta != null) {
            builder.setSelection(androidx.core.util.Pair(aMilis(desde), aMilis(hasta)))
        }
        val picker = builder.build()
        picker.addOnPositiveButtonClickListener { seleccion ->
            val inicio = seleccion.first ?: return@addOnPositiveButtonClickListener
            val fin = seleccion.second ?: inicio
            callback(aFecha(inicio), aFecha(fin))
        }
        picker.show(supportFragmentManager, "rango")
    }

    /** Selector de hora de Android (Material), en formato de 24 h si el móvil lo usa. */
    fun elegirHora(minuto: Int, callback: (minuto: Int) -> Unit) {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(if (DateFormat.is24HourFormat(this)) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H)
            .setHour(minuto / 60)
            .setMinute(minuto % 60)
            .setTitleText(R.string.hora_de_inicio)
            .build()
        picker.addOnPositiveButtonClickListener {
            callback(picker.hour * 60 + picker.minute)
        }
        picker.show(supportFragmentManager, "hora")
    }
}
