package io.github.batutamonio.gautoestado.dialogs

import androidx.appcompat.app.AlertDialog
import io.github.batutamonio.gautoestado.databinding.DialogNombreBinding
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.value

/**
 * Pide un nombre. [validar] devuelve el texto de error, o null si el nombre vale.
 */
class NombreDialog(
    activity: BaseSimpleActivity,
    titulo: Int,
    inicial: String,
    validar: (String) -> String?,
    callback: (String) -> Unit
) {
    init {
        val binding = DialogNombreBinding.inflate(activity.layoutInflater)
        binding.nombreTexto.setText(inicial)
        binding.nombreTexto.setSelection(inicial.length)

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                activity.setupDialogStuff(binding.root, this, titulo) { dialogo ->
                    dialogo.showKeyboard(binding.nombreTexto)
                    dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val nombre = binding.nombreTexto.value
                        val error = validar(nombre)
                        if (error != null) {
                            activity.toast(error)
                        } else {
                            dialogo.dismiss()
                            callback(nombre)
                        }
                    }
                }
            }
    }
}
