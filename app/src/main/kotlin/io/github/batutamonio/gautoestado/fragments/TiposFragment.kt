package io.github.batutamonio.gautoestado.fragments

import android.content.Context
import android.util.AttributeSet
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.adapters.Fila
import io.github.batutamonio.gautoestado.adapters.FilaAdapter
import io.github.batutamonio.gautoestado.databinding.FragmentTiposBinding
import io.github.batutamonio.gautoestado.extensions.config
import io.github.batutamonio.gautoestado.extensions.diasAbreviados
import io.github.batutamonio.gautoestado.extensions.resumenTramos
import io.github.batutamonio.gautoestado.models.Datos
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible

/** Pestaña Tipos: cada tipo de día con su resumen de tramos y dónde se usa. */
class TiposFragment(context: Context, attributeSet: AttributeSet) : MyViewPagerFragment(context, attributeSet) {
    private val binding by lazy { FragmentTiposBinding.bind(this).contenido }

    override fun mostrar(datos: Datos) {
        binding.listaFabSecundario.beGone()
        binding.listaVacia.beGone()
        binding.listaVacia2.beGone()
        binding.listaFab.beVisible()
        binding.listaFab.contentDescription = context.getString(R.string.nuevo_tipo)
        binding.listaFab.setOnClickListener { actividad.crearTipo() }

        val filas = datos.tipos.map { tipo ->
            val dias = context.diasAbreviados(context.config.diasConTipo(tipo.id))
            val excepciones = datos.excepciones.count { it.tipoId == tipo.id }
            val derecha = listOfNotNull(
                dias.ifEmpty { null },
                if (excepciones > 0) resources.getQuantityString(R.plurals.excepciones_corto, excepciones, excepciones) else null
            ).joinToString(" + ").ifEmpty { context.getString(R.string.sin_usar) }
            Fila(
                id = tipo.id,
                titulo = tipo.nombre,
                subtitulo = context.resumenTramos(datos.tramosDe(tipo.id)),
                derecha = derecha,
                avatarTexto = tipo.nombre.take(1).uppercase()
            )
        }

        val adapter = binding.listaLista.adapter as? FilaAdapter
        if (adapter == null) {
            binding.listaLista.adapter = FilaAdapter(actividad, binding.listaLista, filas, false, {
                actividad.abrirTipo((it as Fila).id)
            })
        } else {
            adapter.actualizar(filas)
        }
    }

    override fun setupColors(textColor: Int, primaryColor: Int) {
        (binding.listaLista.adapter as? FilaAdapter)?.actualizarColores(textColor)
    }
}
