package io.github.batutamonio.gautoestado.fragments

import android.content.Context
import android.util.AttributeSet
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.adapters.Fila
import io.github.batutamonio.gautoestado.adapters.FilaAdapter
import io.github.batutamonio.gautoestado.databinding.FragmentSemanaBinding
import io.github.batutamonio.gautoestado.extensions.config
import io.github.batutamonio.gautoestado.extensions.resumenTramos
import io.github.batutamonio.gautoestado.models.Datos
import org.fossify.commons.extensions.beGone
import java.time.LocalDate

/** Pestaña Semana: los 7 días con el tipo que usa cada uno. Al tocar un día se elige su tipo. */
class SemanaFragment(context: Context, attributeSet: AttributeSet) : MyViewPagerFragment(context, attributeSet) {
    private val binding by lazy { FragmentSemanaBinding.bind(this).contenido }

    override fun mostrar(datos: Datos) {
        binding.listaFab.beGone()
        binding.listaFabSecundario.beGone()
        binding.listaVacia.beGone()
        binding.listaVacia2.beGone()
        val dias = resources.getStringArray(R.array.dias_semana)
        val letras = resources.getStringArray(R.array.letras_semana)
        val hoy = LocalDate.now().dayOfWeek.value - 1
        val filas = (0..6).map { dia ->
            val tipoId = context.config.tipoDeDia(dia)
            val tipo = datos.tipo(tipoId)
            Fila(
                id = dia.toLong(),
                titulo = dias[dia],
                subtitulo = if (tipo == null) {
                    context.getString(R.string.tipo_desconocido)
                } else {
                    "${tipo.nombre} · ${context.resumenTramos(datos.tramosDe(tipoId))}"
                },
                avatarTexto = letras[dia],
                destacada = dia == hoy
            )
        }

        val adapter = binding.listaLista.adapter as? FilaAdapter
        if (adapter == null) {
            binding.listaLista.adapter = FilaAdapter(actividad, binding.listaLista, filas, false, {
                actividad.elegirTipoDeDia((it as Fila).id.toInt())
            })
        } else {
            adapter.actualizar(filas)
        }
    }

    override fun setupColors(textColor: Int, primaryColor: Int) {
        (binding.listaLista.adapter as? FilaAdapter)?.actualizarColores(textColor)
    }
}
