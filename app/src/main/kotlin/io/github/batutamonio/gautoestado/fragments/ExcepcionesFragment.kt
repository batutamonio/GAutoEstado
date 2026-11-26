package io.github.batutamonio.gautoestado.fragments

import android.content.Context
import android.util.AttributeSet
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.adapters.Fila
import io.github.batutamonio.gautoestado.adapters.FilaAdapter
import io.github.batutamonio.gautoestado.databinding.FragmentExcepcionesBinding
import io.github.batutamonio.gautoestado.extensions.config
import io.github.batutamonio.gautoestado.extensions.textoRango
import io.github.batutamonio.gautoestado.helpers.Planificador
import io.github.batutamonio.gautoestado.models.Datos
import io.github.batutamonio.gautoestado.models.Excepcion
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.extensions.underlineText
import java.time.LocalDate

/** Pestaña Excepciones: vacaciones, festivos y demás fechas con su tipo y categoría. */
class ExcepcionesFragment(context: Context, attributeSet: AttributeSet) : MyViewPagerFragment(context, attributeSet) {
    private val binding by lazy { FragmentExcepcionesBinding.bind(this).contenido }
    private var datos = Datos()
    private var busqueda = ""

    override fun mostrar(datos: Datos) {
        this.datos = datos
        binding.listaFab.beVisible()
        binding.listaFab.contentDescription = context.getString(R.string.anadir_vacaciones)
        binding.listaFab.setOnClickListener { actividad.crearExcepcion() }
        binding.listaFabSecundario.beVisible()
        binding.listaFabSecundario.setOnClickListener { actividad.importarFestivos() }
        binding.listaVacia2.underlineText()
        binding.listaVacia2.setOnClickListener { actividad.crearExcepcion() }
        pintar()
    }

    private fun pintar() {
        val hoy = LocalDate.now().toString()
        val texto = busqueda.normalizeString()
        val coinciden = datos.excepciones.filter { texto.isEmpty() || it.nombre.normalizeString().contains(texto, true) }
        val proximas = coinciden.filter { it.hasta >= hoy }.sortedBy { it.desde }
        val pasadas = coinciden.filter { it.hasta < hoy }.sortedByDescending { it.desde }
        val mostrarPasadas = context.config.mostrarPasadas
        val visibles = if (mostrarPasadas) proximas + pasadas else proximas
        val ocultas = if (mostrarPasadas) 0 else pasadas.size

        val filas = visibles.map { fila(it, it.hasta < hoy) }
        binding.listaVacia.beVisibleIf(filas.isEmpty())
        binding.listaVacia2.beVisibleIf(filas.isEmpty() && texto.isEmpty())
        binding.listaVacia.text = when {
            texto.isNotEmpty() -> context.getString(R.string.sin_resultados)
            ocultas > 0 -> context.getString(R.string.sin_excepciones_proximas)
            else -> context.getString(R.string.sin_excepciones)
        }
        binding.listaPie.beVisibleIf(ocultas > 0)
        binding.listaPie.text = resources.getQuantityString(R.plurals.pasadas_ocultas, ocultas, ocultas)

        val adapter = binding.listaLista.adapter as? FilaAdapter
        if (adapter == null) {
            binding.listaLista.adapter = FilaAdapter(actividad, binding.listaLista, filas, true, { f ->
                datos.excepciones.firstOrNull { it.id == (f as Fila).id }?.let { actividad.editarExcepcion(it) }
            }, { ids ->
                actividad.borrarExcepciones(ids)
            })
        } else {
            adapter.actualizar(filas, busqueda)
        }
    }

    private fun fila(e: Excepcion, pasada: Boolean): Fila {
        val categoria = datos.categoria(e.categoriaId)
        val tipo = datos.tipo(e.tipoId)
        val rango = context.textoRango(e.desde, e.hasta)
        val dias = Planificador.duracion(e).toInt()
        val partes = listOfNotNull(
            categoria?.nombre,
            if (e.nombre.isNotEmpty()) rango else null,
            tipo?.nombre ?: context.getString(R.string.tipo_desconocido)
        )
        return Fila(
            id = e.id,
            titulo = e.nombre.ifEmpty { rango },
            subtitulo = partes.joinToString(" · "),
            derecha = resources.getQuantityString(R.plurals.dias, dias, dias),
            avatarIcono = R.drawable.ic_calendario_vector,
            avatarColor = categoria?.color ?: 0,
            atenuada = pasada
        )
    }

    override fun buscar(texto: String) {
        busqueda = texto
        pintar()
    }

    override fun finishActMode() {
        (binding.listaLista.adapter as? FilaAdapter)?.finishActMode()
    }

    override fun setupColors(textColor: Int, primaryColor: Int) {
        binding.listaVacia.setTextColor(textColor)
        binding.listaVacia2.setTextColor(primaryColor)
        binding.listaPie.setTextColor(textColor)
        (binding.listaLista.adapter as? FilaAdapter)?.actualizarColores(textColor)
    }
}
