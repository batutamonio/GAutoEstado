package io.github.batutamonio.gautoestado.dialogs

import androidx.appcompat.app.AlertDialog
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.activities.SimpleActivity
import io.github.batutamonio.gautoestado.databinding.DialogExcepcionBinding
import io.github.batutamonio.gautoestado.extensions.textoRango
import io.github.batutamonio.gautoestado.helpers.Planificador
import io.github.batutamonio.gautoestado.models.Datos
import io.github.batutamonio.gautoestado.models.Excepcion
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.value
import org.fossify.commons.models.RadioItem

/**
 * Crea o edita una excepción: nombre opcional, fechas (calendario de rango), tipo de día y categoría.
 * Las categorías de sistema (Oficial) solo se ofrecen si la excepción ya la tiene.
 */
class ExcepcionDialog(
    private val activity: SimpleActivity,
    private val datos: Datos,
    inicial: Excepcion,
    borrar: (Excepcion) -> Unit,
    guardar: (Excepcion) -> Unit
) {
    private var actual = inicial
    private val binding = DialogExcepcionBinding.inflate(activity.layoutInflater)

    init {
        binding.excepcionNombre.setText(inicial.nombre)
        pintar()

        binding.excepcionFechasHolder.setOnClickListener {
            activity.elegirRango(actual.desde, actual.hasta) { desde, hasta ->
                actual = actual.copy(desde = desde, hasta = hasta)
                pintar()
            }
        }

        binding.excepcionTipoHolder.setOnClickListener {
            val opciones = ArrayList(datos.tipos.mapIndexed { i, t -> RadioItem(i, t.nombre, t.id) })
            val marcado = datos.tipos.indexOfFirst { it.id == actual.tipoId }
            RadioGroupDialog(activity, opciones, marcado, R.string.tipo_de_dia) {
                actual = actual.copy(tipoId = it as Long)
                pintar()
            }
        }

        binding.excepcionCategoriaHolder.setOnClickListener {
            val categorias = datos.categorias.filter { !it.sistema || it.id == inicial.categoriaId }
            val opciones = ArrayList(categorias.mapIndexed { i, c -> RadioItem(i, c.nombre, c.id) })
            val marcado = categorias.indexOfFirst { it.id == actual.categoriaId }
            RadioGroupDialog(activity, opciones, marcado, R.string.categoria) {
                actual = actual.copy(categoriaId = it as Long)
                pintar()
            }
        }

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                if (inicial.id != 0L) {
                    setNeutralButton(org.fossify.commons.R.string.delete, null)
                }
                val titulo = if (inicial.id == 0L) R.string.nueva_excepcion else R.string.editar_excepcion
                activity.setupDialogStuff(binding.root, this, titulo) { dialogo ->
                    dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        dialogo.dismiss()
                        guardar(actual.copy(nombre = binding.excepcionNombre.value))
                    }
                    dialogo.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener {
                        dialogo.dismiss()
                        borrar(inicial)
                    }
                }
            }
    }

    private fun pintar() {
        val dias = Planificador.duracion(actual).toInt()
        binding.excepcionFechas.text = activity.getString(
            R.string.fechas_y_dias,
            activity.textoRango(actual.desde, actual.hasta),
            activity.resources.getQuantityString(R.plurals.dias, dias, dias)
        )
        binding.excepcionTipo.text = datos.tipo(actual.tipoId)?.nombre ?: activity.getString(R.string.tipo_desconocido)
        val categoria = datos.categoria(actual.categoriaId)
        binding.excepcionCategoria.text = categoria?.nombre ?: ""
        binding.excepcionCategoriaColor.applyColorFilter(categoria?.color ?: 0)
    }
}
