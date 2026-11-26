package io.github.batutamonio.gautoestado.dialogs

import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.activities.SimpleActivity
import io.github.batutamonio.gautoestado.databases.COLORES_CATEGORIA
import io.github.batutamonio.gautoestado.databinding.DialogCategoriaBinding
import io.github.batutamonio.gautoestado.models.Categoria
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.value

/**
 * Crea o edita una categoría: nombre y color de la paleta. Al crear, propone el primer color
 * que no usa ninguna otra categoría. Las de sistema no se pueden borrar.
 */
class CategoriaDialog(
    private val activity: SimpleActivity,
    inicial: Categoria,
    private val todas: List<Categoria>,
    borrar: (Categoria) -> Unit,
    guardar: (Categoria) -> Unit
) {
    private val binding = DialogCategoriaBinding.inflate(activity.layoutInflater)
    private var color = inicial.color
    private val muestras = ArrayList<ImageView>()

    init {
        binding.categoriaNombre.setText(inicial.nombre)
        crearPaleta()

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                if (inicial.id != 0L && !inicial.sistema) {
                    setNeutralButton(org.fossify.commons.R.string.delete, null)
                }
                val titulo = if (inicial.id == 0L) R.string.nueva_categoria else R.string.editar_categoria
                activity.setupDialogStuff(binding.root, this, titulo) { dialogo ->
                    dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val nombre = binding.categoriaNombre.value
                        when {
                            nombre.isEmpty() -> activity.toast(org.fossify.commons.R.string.empty_name)
                            todas.any { it.id != inicial.id && it.nombre.equals(nombre, true) } -> activity.toast(R.string.categoria_repetida)
                            else -> {
                                dialogo.dismiss()
                                guardar(inicial.copy(nombre = nombre, color = color))
                            }
                        }
                    }
                    dialogo.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener {
                        dialogo.dismiss()
                        borrar(inicial)
                    }
                }
            }
    }

    private fun crearPaleta() {
        val tamano = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.normal_icon_size)
        val margen = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.small_margin)
        var fila: LinearLayout? = null
        COLORES_CATEGORIA.forEachIndexed { i, c ->
            if (i % 5 == 0) {
                fila = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
                binding.categoriaPaleta.addView(fila)
            }
            val muestra = ImageView(activity).apply {
                layoutParams = LinearLayout.LayoutParams(tamano, tamano).apply { setMargins(margen, margen, margen, margen) }
                background = activity.getDrawable(R.drawable.circulo)
                background.applyColorFilter(c)
                setPadding(margen * 2, margen * 2, margen * 2, margen * 2)
                contentDescription = activity.getString(R.string.color_numero, i + 1)
                setOnClickListener {
                    color = c
                    marcar()
                }
            }
            muestras.add(muestra)
            fila!!.addView(muestra, muestra.layoutParams as ViewGroup.LayoutParams)
        }
        marcar()
    }

    private fun marcar() {
        muestras.forEachIndexed { i, muestra ->
            val c = COLORES_CATEGORIA[i]
            if (c == color) {
                muestra.setImageResource(org.fossify.commons.R.drawable.ic_check_vector)
                muestra.applyColorFilter(c.getContrastColor())
            } else {
                muestra.setImageDrawable(null)
            }
        }
    }
}
