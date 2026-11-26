package io.github.batutamonio.gautoestado.activities

import android.os.Bundle
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.adapters.Fila
import io.github.batutamonio.gautoestado.adapters.FilaAdapter
import io.github.batutamonio.gautoestado.databinding.ActivityTipoBinding
import io.github.batutamonio.gautoestado.dialogs.NombreDialog
import io.github.batutamonio.gautoestado.dialogs.TramoDialog
import io.github.batutamonio.gautoestado.extensions.config
import io.github.batutamonio.gautoestado.extensions.formatoHora
import io.github.batutamonio.gautoestado.helpers.EXTRA_TIPO_ID
import io.github.batutamonio.gautoestado.helpers.Planificador
import io.github.batutamonio.gautoestado.helpers.Repositorio
import io.github.batutamonio.gautoestado.models.Datos
import io.github.batutamonio.gautoestado.models.MODO_SILENCIO
import io.github.batutamonio.gautoestado.models.MODO_VIBRACION
import io.github.batutamonio.gautoestado.models.Tipo
import io.github.batutamonio.gautoestado.models.Tramo
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.underlineText
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon

/** Pantalla de un tipo de día: sus tramos ordenados por hora. ⋮ › Renombrar, Duplicar y Borrar. */
class TipoActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityTipoBinding::inflate)
    private var tipoId = 0L
    private var datos = Datos()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        tipoId = intent.getLongExtra(EXTRA_TIPO_ID, 0L)
        setupEdgeToEdge(padBottomSystem = listOf(binding.tipoLista), moveBottomSystem = listOf(binding.tipoFab))
        setupMaterialScrollListener(binding.tipoLista, binding.tipoAppbar)
        binding.tipoToolbar.inflateMenu(R.menu.menu_tipo)
        binding.tipoToolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.renombrar -> renombrar()
                R.id.duplicar -> duplicar()
                R.id.borrar -> borrar()
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
        binding.tipoFab.setOnClickListener { editarTramo(null) }
        binding.tipoVacio2.underlineText()
        binding.tipoVacio2.setOnClickListener { editarTramo(null) }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.tipoAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.tipoCoordinator)
        binding.tipoVacio2.setTextColor(getProperPrimaryColor())
        (binding.tipoLista.adapter as? FilaAdapter)?.actualizarColores(getProperTextColor())
        Repositorio.cargar(this) { pintar(it) }
    }

    private fun pintar(nuevos: Datos) {
        datos = nuevos
        val tipo = datos.tipo(tipoId)
        if (tipo == null) {
            finish()
            return
        }
        binding.tipoToolbar.title = tipo.nombre
        val tramos = datos.tramosDe(tipoId)
        binding.tipoVacio.beVisibleIf(tramos.isEmpty())
        binding.tipoVacio2.beVisibleIf(tramos.isEmpty())
        val filas = tramos.map {
            Fila(
                id = it.id,
                titulo = formatoHora(it.minuto),
                derecha = Planificador.nombreModo(this, it.modo),
                avatarIcono = when (it.modo) {
                    MODO_SILENCIO -> R.drawable.ic_silencio_vector
                    MODO_VIBRACION -> org.fossify.commons.R.drawable.ic_vibrate_vector
                    else -> R.drawable.ic_sonido_vector
                }
            )
        }
        val adapter = binding.tipoLista.adapter as? FilaAdapter
        if (adapter == null) {
            binding.tipoLista.adapter = FilaAdapter(this, binding.tipoLista, filas, true, { f ->
                editarTramo(datos.tramos.firstOrNull { it.id == (f as Fila).id })
            }, { ids -> borrarTramos(ids) })
        } else {
            adapter.actualizar(filas)
        }
    }

    private fun editarTramo(tramo: Tramo?) {
        TramoDialog(this, tramo, datos.tramosDe(tipoId), { borrarTramos(listOf(it.id)) }) { minuto, modo ->
            Repositorio.cambiar(this, { dao ->
                if (tramo == null) {
                    dao.insertarTramo(Tramo(tipoId = tipoId, minuto = minuto, modo = modo))
                } else {
                    dao.actualizarTramo(tramo.copy(minuto = minuto, modo = modo))
                }
            }) { pintar(it) }
        }
    }

    private fun borrarTramos(ids: List<Long>) {
        val mensaje = resources.getQuantityString(R.plurals.borrar_tramos, ids.size, ids.size)
        ConfirmationDialog(this, mensaje) {
            Repositorio.cambiar(this, { dao -> dao.borrarTramos(ids) }) { pintar(it) }
        }
    }

    private fun renombrar() {
        val tipo = datos.tipo(tipoId) ?: return
        NombreDialog(this, org.fossify.commons.R.string.rename, tipo.nombre, { MainActivity.errorNombreTipo(this, datos, it, tipoId) }) { nombre ->
            Repositorio.cambiar(this, { dao -> dao.actualizarTipo(tipo.copy(nombre = nombre)) }) { pintar(it) }
        }
    }

    private fun duplicar() {
        val tipo = datos.tipo(tipoId) ?: return
        val propuesto = getString(R.string.copia_de, tipo.nombre)
        NombreDialog(this, R.string.duplicar_tipo, propuesto, { MainActivity.errorNombreTipo(this, datos, it, 0L) }) { nombre ->
            var nuevoId = 0L
            val tramos = datos.tramosDe(tipoId)
            Repositorio.cambiar(this, { dao ->
                nuevoId = dao.insertarTipo(Tipo(nombre = nombre))
                dao.insertarTramos(tramos.map { Tramo(tipoId = nuevoId, minuto = it.minuto, modo = it.modo) })
            }) {
                tipoId = nuevoId
                pintar(it)
            }
        }
    }

    /** No se borra un tipo en uso ni el último que queda. */
    private fun borrar() {
        val tipo = datos.tipo(tipoId) ?: return
        val dias = resources.getStringArray(R.array.dias_semana)
        val enDias = config.diasConTipo(tipoId).map { dias[it].lowercase() }
        val enExcepciones = datos.excepciones.count { it.tipoId == tipoId }
        val usos = listOfNotNull(
            if (enDias.isNotEmpty()) enDias.joinToString(", ") else null,
            if (enExcepciones > 0) resources.getQuantityString(R.plurals.excepciones_largo, enExcepciones, enExcepciones) else null
        )
        when {
            datos.tipos.size <= 1 -> avisar(getString(R.string.no_borrar_unico_tipo))
            usos.isNotEmpty() -> avisar(getString(R.string.no_borrar_tipo_en_uso, tipo.nombre, usos.joinToString(getString(R.string.y_separador))))
            else -> ConfirmationDialog(this, getString(R.string.borrar_tipo_pregunta, tipo.nombre)) {
                Repositorio.cambiar(this, { dao ->
                    dao.borrarTramosDeTipo(tipoId)
                    dao.borrarTipo(tipoId)
                }) { finish() }
            }
        }
    }

    private fun avisar(texto: String) {
        ConfirmationDialog(this, texto, positive = org.fossify.commons.R.string.ok, negative = 0) {}
    }
}
