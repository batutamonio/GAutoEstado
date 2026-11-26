package io.github.batutamonio.gautoestado.dialogs

import androidx.appcompat.app.AlertDialog
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.activities.SimpleActivity
import io.github.batutamonio.gautoestado.databinding.DialogTramoBinding
import io.github.batutamonio.gautoestado.extensions.formatoHora
import io.github.batutamonio.gautoestado.models.MODO_NORMAL
import io.github.batutamonio.gautoestado.models.MODO_SILENCIO
import io.github.batutamonio.gautoestado.models.MODO_VIBRACION
import io.github.batutamonio.gautoestado.models.Tramo
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.toast

/**
 * Crea o edita un tramo: hora de inicio y modo. No deja guardar dos tramos a la misma hora
 * en el mismo tipo. Si se edita, ofrece Borrar.
 */
class TramoDialog(
    activity: SimpleActivity,
    tramo: Tramo?,
    otros: List<Tramo>,
    borrar: (Tramo) -> Unit,
    guardar: (minuto: Int, modo: Int) -> Unit
) {
    private var minuto = tramo?.minuto ?: 8 * 60

    init {
        val binding = DialogTramoBinding.inflate(activity.layoutInflater)
        fun pintarHora() {
            binding.tramoHora.text = formatoHora(minuto)
        }
        pintarHora()
        binding.tramoHoraHolder.setOnClickListener {
            activity.elegirHora(minuto) {
                minuto = it
                pintarHora()
            }
        }
        binding.tramoModos.check(
            when (tramo?.modo) {
                MODO_SILENCIO -> R.id.tramo_modo_silencio
                MODO_VIBRACION -> R.id.tramo_modo_vibracion
                else -> R.id.tramo_modo_normal
            }
        )

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                if (tramo != null) {
                    setNeutralButton(org.fossify.commons.R.string.delete, null)
                }
                activity.setupDialogStuff(binding.root, this, if (tramo == null) R.string.nuevo_tramo else R.string.editar_tramo) { dialogo ->
                    dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        if (otros.any { it.minuto == minuto && it.id != tramo?.id }) {
                            activity.toast(activity.getString(R.string.tramo_repetido, formatoHora(minuto)))
                            return@setOnClickListener
                        }
                        val modo = when (binding.tramoModos.checkedRadioButtonId) {
                            R.id.tramo_modo_silencio -> MODO_SILENCIO
                            R.id.tramo_modo_vibracion -> MODO_VIBRACION
                            else -> MODO_NORMAL
                        }
                        dialogo.dismiss()
                        guardar(minuto, modo)
                    }
                    dialogo.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener {
                        dialogo.dismiss()
                        borrar(tramo!!)
                    }
                }
            }
    }
}
