package io.github.batutamonio.gautoestado.activities

import android.os.Bundle
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.adapters.Fila
import io.github.batutamonio.gautoestado.adapters.FilaAdapter
import io.github.batutamonio.gautoestado.databases.COLORES_CATEGORIA
import io.github.batutamonio.gautoestado.databinding.ActivityCategoriasBinding
import io.github.batutamonio.gautoestado.dialogs.CategoriaDialog
import io.github.batutamonio.gautoestado.helpers.Repositorio
import io.github.batutamonio.gautoestado.models.Categoria
import io.github.batutamonio.gautoestado.models.Datos
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon

/** Categorías de excepción con su color. «Oficial» es de sistema: se edita pero no se borra. */
class CategoriasActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityCategoriasBinding::inflate)
    private var datos = Datos()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.categoriasLista), moveBottomSystem = listOf(binding.categoriasFab))
        setupMaterialScrollListener(binding.categoriasLista, binding.categoriasAppbar)
        binding.categoriasFab.setOnClickListener { editar(null) }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.categoriasAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.categoriasCoordinator)
        (binding.categoriasLista.adapter as? FilaAdapter)?.actualizarColores(getProperTextColor())
        Repositorio.cargar(this) { pintar(it) }
    }

    private fun pintar(nuevos: Datos) {
        datos = nuevos
        val filas = datos.categorias.map { c ->
            val usos = datos.excepciones.count { it.categoriaId == c.id }
            Fila(
                id = c.id,
                titulo = c.nombre,
                subtitulo = if (c.sistema) getString(R.string.categoria_sistema) else "",
                derecha = if (usos > 0) resources.getQuantityString(R.plurals.excepciones_corto, usos, usos) else getString(R.string.sin_usar),
                avatarColor = c.color
            )
        }
        val adapter = binding.categoriasLista.adapter as? FilaAdapter
        if (adapter == null) {
            binding.categoriasLista.adapter = FilaAdapter(this, binding.categoriasLista, filas, false, { f ->
                datos.categoria((f as Fila).id)?.let { editar(it) }
            })
        } else {
            adapter.actualizar(filas)
        }
    }

    private fun editar(categoria: Categoria?) {
        val inicial = categoria ?: Categoria(
            nombre = "",
            color = COLORES_CATEGORIA.firstOrNull { c -> datos.categorias.none { it.color == c } } ?: COLORES_CATEGORIA[0]
        )
        CategoriaDialog(this, inicial, datos.categorias, { borrar(it) }) { guardada ->
            Repositorio.cambiar(this, { dao ->
                if (guardada.id == 0L) dao.insertarCategoria(guardada) else dao.actualizarCategoria(guardada)
            }) { pintar(it) }
        }
    }

    private fun borrar(categoria: Categoria) {
        val usos = datos.excepciones.count { it.categoriaId == categoria.id }
        if (usos > 0) {
            val texto = getString(
                R.string.no_borrar_categoria_en_uso, categoria.nombre,
                resources.getQuantityString(R.plurals.excepciones_largo, usos, usos)
            )
            ConfirmationDialog(this, texto, positive = org.fossify.commons.R.string.ok, negative = 0) {}
            return
        }
        ConfirmationDialog(this, getString(R.string.borrar_categoria_pregunta, categoria.nombre)) {
            Repositorio.cambiar(this, { dao -> dao.borrarCategoria(categoria) }) { pintar(it) }
        }
    }
}
