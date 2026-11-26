package io.github.batutamonio.gautoestado.dialogs

import androidx.appcompat.app.AlertDialog
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.activities.MainActivity
import io.github.batutamonio.gautoestado.activities.SimpleActivity
import io.github.batutamonio.gautoestado.databases.AppDatabase
import io.github.batutamonio.gautoestado.databinding.DialogImportarBinding
import io.github.batutamonio.gautoestado.extensions.config
import io.github.batutamonio.gautoestado.helpers.COMUNIDADES
import io.github.batutamonio.gautoestado.helpers.FestivosApi
import io.github.batutamonio.gautoestado.helpers.Planificador
import io.github.batutamonio.gautoestado.helpers.URL_NAGER
import io.github.batutamonio.gautoestado.models.Datos
import io.github.batutamonio.gautoestado.models.Festivo
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.launchViewIntent
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.underlineText
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.fossify.commons.views.MyAppCompatCheckbox
import java.time.LocalDate

/**
 * Lista previa de festivos oficiales: año, tipo de día que usarán y casillas para elegir.
 * Salen desmarcados los ya pasados, los que caen en un día que ya tiene excepción y los
 * que caen en un día de la semana que ya usa el tipo elegido.
 */
class ImportarFestivosDialog(
    private val activity: SimpleActivity,
    private val datos: Datos,
    private val importar: (festivos: List<Festivo>, tipoId: Long) -> Unit
) {
    private val binding = DialogImportarBinding.inflate(activity.layoutInflater)
    private val hoy = LocalDate.now()
    private var anio = hoy.year
    private var tipoId = AppDatabase.TIPO_DIA_LIBRE
    private var festivos: List<Festivo> = emptyList()
    private var dialogo: AlertDialog? = null

    init {
        if (datos.tipo(tipoId) == null) {
            tipoId = datos.tipos.firstOrNull()?.id ?: 0L
        }
        binding.importarAnioHolder.setOnClickListener { elegirAnio() }
        binding.importarTipoHolder.setOnClickListener { elegirTipo() }
        binding.importarComunidadHolder.setOnClickListener {
            MainActivity.elegirComunidad(activity) { descargar() }
        }
        binding.importarOrigen.setOnClickListener { activity.launchViewIntent(URL_NAGER) }
        // Sin comunidad guardada se propone la primera de la lista (Madrid)
        if (COMUNIDADES.none { it.first == activity.config.comunidad }) {
            activity.config.comunidad = COMUNIDADES.first().first
        }
        binding.importarTodo.underlineText()
        binding.importarTodo.setOnClickListener { seleccionarTodo() }

        activity.getAlertDialogBuilder()
            .setPositiveButton(R.string.importar, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                activity.setupDialogStuff(binding.root, this, R.string.importar_festivos) { d ->
                    dialogo = d
                    d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val elegidos = festivos.filter { estaMarcado(it) }
                        if (elegidos.isEmpty()) {
                            activity.toast(R.string.ningun_festivo_marcado)
                        } else {
                            d.dismiss()
                            importar(elegidos, tipoId)
                        }
                    }
                    descargar()
                }
            }
    }

    private fun descargar() {
        val codigo = activity.config.comunidad
        val nombre = COMUNIDADES.firstOrNull { it.first == codigo }?.second ?: ""
        binding.importarAnio.text = anio.toString()
        binding.importarComunidad.text = nombre
        binding.importarTipo.text = datos.tipo(tipoId)?.nombre ?: ""
        festivos = emptyList()
        binding.importarLista.removeAllViews()
        binding.importarEstado.text = activity.getString(R.string.descargando_festivos, anio)
        binding.importarEstado.beVisibleIf(true)
        binding.importarTodo.beVisibleIf(false)
        dialogo?.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = false
        val anioPedido = anio
        val codigoPedido = codigo
        ensureBackgroundThread {
            val resultado = try {
                FestivosApi.descargar(anioPedido, codigo, nombre)
            } catch (e: Exception) {
                null
            }
            activity.runOnUiThread {
                // Si mientras tanto se ha cambiado el año o la comunidad, esta respuesta ya no vale
                if (anioPedido != anio || codigoPedido != activity.config.comunidad) return@runOnUiThread
                when {
                    resultado == null -> binding.importarEstado.text = activity.getString(R.string.error_descarga_festivos)
                    resultado.isEmpty() -> binding.importarEstado.text = activity.getString(R.string.sin_festivos_anio, anioPedido)
                    else -> {
                        festivos = resultado
                        binding.importarEstado.beVisibleIf(false)
                        binding.importarTodo.beVisibleIf(true)
                        dialogo?.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = true
                        pintarLista()
                    }
                }
            }
        }
    }

    private fun yaPasado(f: Festivo) = f.fecha < hoy.toString()

    /** Texto de aviso de un festivo y si debe salir marcado por defecto. */
    private fun estado(f: Festivo): Pair<String, Boolean> {
        val fecha = LocalDate.parse(f.fecha)
        return when {
            yaPasado(f) -> activity.getString(R.string.ya_ha_pasado) to false
            Planificador.excepcionDe(datos, fecha) != null -> activity.getString(R.string.ya_tienes_excepcion) to false
            activity.config.tipoDeDia(fecha.dayOfWeek.value - 1) == tipoId ->
                activity.getString(R.string.ese_dia_ya_es, datos.tipo(tipoId)?.nombre ?: "") to false
            else -> "" to true
        }
    }

    private fun estaMarcado(f: Festivo) = f.marcado ?: estado(f).second

    private fun pintarLista() {
        binding.importarLista.removeAllViews()
        val dias = activity.resources.getStringArray(R.array.dias_semana)
        val textColor = activity.getProperTextColor()
        val primario = activity.getProperPrimaryColor()
        val fondo = activity.getProperBackgroundColor()
        festivos.forEach { f ->
            val fecha = LocalDate.parse(f.fecha)
            val aviso = estado(f).first
            val linea2 = "${dias[fecha.dayOfWeek.value - 1].lowercase()} ${f.fecha.substring(8, 10)}/${f.fecha.substring(5, 7)}" +
                if (aviso.isNotEmpty()) " · $aviso" else ""
            val casilla = MyAppCompatCheckbox(activity).apply {
                text = "${f.nombre}\n$linea2"
                isChecked = estaMarcado(f)
                alpha = if (yaPasado(f)) 0.45f else 1f
                setColors(textColor, primario, fondo)
                setOnCheckedChangeListener { _, marcado -> f.marcado = marcado }
            }
            binding.importarLista.addView(casilla)
        }
    }

    /** Marca todos menos los ya pasados; si ya estaban todos marcados, los desmarca. */
    private fun seleccionarTodo() {
        val candidatos = festivos.filter { !yaPasado(it) }
        val todosMarcados = candidatos.all { estaMarcado(it) }
        candidatos.forEach { it.marcado = !todosMarcados }
        pintarLista()
    }

    private fun elegirAnio() {
        val anios = listOf(hoy.year - 1, hoy.year, hoy.year + 1)
        val opciones = ArrayList(anios.mapIndexed { i, a -> RadioItem(i, a.toString(), a) })
        RadioGroupDialog(activity, opciones, anios.indexOf(anio), R.string.anio) {
            anio = it as Int
            descargar()
        }
    }

    private fun elegirTipo() {
        val opciones = ArrayList(datos.tipos.mapIndexed { i, t -> RadioItem(i, t.nombre, t.id) })
        RadioGroupDialog(activity, opciones, datos.tipos.indexOfFirst { it.id == tipoId }, R.string.se_comportan_como) {
            tipoId = it as Long
            binding.importarTipo.text = datos.tipo(tipoId)?.nombre ?: ""
            // Los que el usuario no ha tocado recalculan su marca con el nuevo tipo
            pintarLista()
        }
    }
}
