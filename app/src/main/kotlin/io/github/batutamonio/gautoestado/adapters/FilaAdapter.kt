package io.github.batutamonio.gautoestado.adapters

import android.view.Menu
import android.view.ViewGroup
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.databinding.ItemFilaBinding
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.adapters.MyRecyclerViewAdapter
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.highlightTextPart
import org.fossify.commons.extensions.setupViewBackground
import org.fossify.commons.views.MyRecyclerView

/**
 * Fila genérica de lista: miniatura redonda de 40 dp, título de 16 sp, información
 * secundaria de 12 sp y un dato a la derecha.
 */
data class Fila(
    val id: Long,
    val titulo: String,
    val subtitulo: String = "",
    val derecha: String = "",
    val avatarTexto: String = "",
    val avatarIcono: Int = 0,
    /** Color de fondo de la miniatura. 0 = color del texto muy atenuado. */
    val avatarColor: Int = 0,
    val destacada: Boolean = false,
    val atenuada: Boolean = false
)

class FilaAdapter(
    activity: BaseSimpleActivity,
    recyclerView: MyRecyclerView,
    var items: List<Fila>,
    private val seleccionable: Boolean,
    itemClick: (Any) -> Unit,
    private val borrar: (ids: List<Long>) -> Unit = {}
) : MyRecyclerViewAdapter(activity, recyclerView, itemClick) {

    var textoResaltado = ""

    init {
        setupDragListener(seleccionable)
    }

    override fun getActionMenuId() = R.menu.cab_borrar

    override fun prepareActionMode(menu: Menu) {}

    override fun actionItemPressed(id: Int) {
        when (id) {
            R.id.cab_borrar -> borrar(items.filter { selectedKeys.contains(it.id.hashCode()) }.map { it.id })
            R.id.cab_seleccionar_todo -> selectAll()
        }
    }

    override fun getSelectableItemCount() = if (seleccionable) items.size else 0

    override fun getIsItemSelectable(position: Int) = seleccionable

    override fun getItemSelectionKey(position: Int) = items.getOrNull(position)?.id?.hashCode()

    override fun getItemKeyPosition(key: Int) = items.indexOfFirst { it.id.hashCode() == key }

    override fun onActionModeCreated() {}

    override fun onActionModeDestroyed() {}

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return createViewHolder(ItemFilaBinding.inflate(layoutInflater, parent, false).root)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val fila = items.getOrNull(position) ?: return
        holder.bindView(fila, allowSingleClick = true, allowLongClick = seleccionable) { itemView, _ ->
            ItemFilaBinding.bind(itemView).apply {
                root.setupViewBackground(activity)
                filaFrame.isSelected = selectedKeys.contains(fila.id.hashCode())
                root.alpha = if (fila.atenuada) 0.45f else 1f

                filaTitulo.text = if (textoResaltado.isEmpty()) {
                    fila.titulo
                } else {
                    fila.titulo.highlightTextPart(textoResaltado, properPrimaryColor)
                }
                filaTitulo.setTextColor(if (fila.destacada) properPrimaryColor else textColor)
                filaSubtitulo.text = fila.subtitulo
                filaSubtitulo.setTextColor(textColor)
                filaSubtitulo.beVisibleIf(fila.subtitulo.isNotEmpty())
                filaDerecha.text = fila.derecha
                filaDerecha.setTextColor(textColor)

                val fondo = when {
                    fila.avatarColor != 0 -> fila.avatarColor
                    fila.destacada -> properPrimaryColor
                    else -> textColor.adjustAlpha(0.15f)
                }
                val tinta = if (fila.avatarColor != 0 || fila.destacada) fondo.getContrastColor() else textColor
                filaAvatarFondo.applyColorFilter(fondo)
                filaAvatarTexto.text = fila.avatarTexto
                filaAvatarTexto.setTextColor(tinta)
                filaAvatarTexto.beVisibleIf(fila.avatarIcono == 0)
                filaAvatarIcono.beVisibleIf(fila.avatarIcono != 0)
                if (fila.avatarIcono != 0) {
                    filaAvatarIcono.setImageResource(fila.avatarIcono)
                    filaAvatarIcono.applyColorFilter(tinta)
                }
            }
        }
        bindViewHolder(holder)
    }

    fun actualizar(nuevos: List<Fila>, resaltado: String = "") {
        items = nuevos
        textoResaltado = resaltado
        finishActMode()
        notifyDataSetChanged()
    }

    fun actualizarColores(nuevoTexto: Int) {
        updateTextColor(nuevoTexto)
        updatePrimaryColor()
    }
}
