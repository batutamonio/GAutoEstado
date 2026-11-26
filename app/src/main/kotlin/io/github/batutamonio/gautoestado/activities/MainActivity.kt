package io.github.batutamonio.gautoestado.activities

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.viewpager.widget.ViewPager
import io.github.batutamonio.gautoestado.BuildConfig
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.adapters.ViewPagerAdapter
import io.github.batutamonio.gautoestado.databases.AppDatabase
import io.github.batutamonio.gautoestado.databinding.ActivityMainBinding
import io.github.batutamonio.gautoestado.dialogs.ExcepcionDialog
import io.github.batutamonio.gautoestado.dialogs.ImportarFestivosDialog
import io.github.batutamonio.gautoestado.dialogs.NombreDialog
import io.github.batutamonio.gautoestado.extensions.config
import io.github.batutamonio.gautoestado.helpers.COMUNIDADES
import io.github.batutamonio.gautoestado.helpers.EXTRA_TIPO_ID
import io.github.batutamonio.gautoestado.helpers.Planificador
import io.github.batutamonio.gautoestado.helpers.Repositorio
import io.github.batutamonio.gautoestado.helpers.TAB_EXCEPCIONES
import io.github.batutamonio.gautoestado.helpers.TAB_SEMANA
import io.github.batutamonio.gautoestado.helpers.TAB_TIPOS
import io.github.batutamonio.gautoestado.models.Datos
import io.github.batutamonio.gautoestado.models.Excepcion
import io.github.batutamonio.gautoestado.models.Tipo
import org.fossify.commons.databinding.BottomTablayoutItemBinding
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.appLaunched
import org.fossify.commons.extensions.getBottomNavigationBackgroundColor
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.onTabSelectionChanged
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateBottomTabItemColors
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.models.FAQItem
import org.fossify.commons.models.RadioItem
import java.time.LocalDate
import java.time.LocalDateTime

class MainActivity : SimpleActivity() {
    override var isSearchBarEnabled = true

    private val binding by viewBinding(ActivityMainBinding::inflate)
    var datos = Datos()
        private set

    /** Se ha pedido activar la programación y se ha ido a conceder permisos. */
    private var activacionPendiente = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        appLaunched(BuildConfig.APPLICATION_ID)
        configurarMenu()
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.mainTabsHolder))
        configurarPestanas()
        binding.viewPager.adapter = ViewPagerAdapter(this)
        binding.viewPager.offscreenPageLimit = 2
        binding.viewPager.addOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
            override fun onPageSelected(position: Int) {
                binding.mainTabsHolder.getTabAt(position)?.select()
                adaptador()?.todos()?.forEach { it.finishActMode() }
            }
        })
        binding.viewPager.currentItem = config.ultimaPestana
        binding.cabeceraHolder.setOnClickListener { alternarProgramacion() }
    }

    override fun onResume() {
        super.onResume()
        binding.mainMenu.updateColors()
        updateTextColors(binding.mainHolder)
        colorearPestanas()
        val texto = getProperTextColor()
        val primario = getProperPrimaryColor()
        adaptador()?.todos()?.forEach { it.setupColors(texto, primario) }

        if (activacionPendiente) {
            activacionPendiente = false
            if (Planificador.tienePermisos(this)) {
                config.programacionActiva = true
            } else {
                toast(R.string.falta_permiso)
            }
        }
        // Si se ha quitado un permiso desde Android, la programación se apaga
        if (config.programacionActiva && !Planificador.tienePermisos(this)) {
            config.programacionActiva = false
            toast(R.string.programacion_desactivada_permiso)
        }
        recargar(aplicarAhora = false)
    }

    override fun onPause() {
        super.onPause()
        config.ultimaPestana = binding.viewPager.currentItem
    }

    override fun onBackPressedCompat(): Boolean {
        return if (binding.mainMenu.isSearchOpen) {
            binding.mainMenu.closeSearch()
            true
        } else {
            false
        }
    }

    // ---------- Datos ----------

    private fun adaptador() = binding.viewPager.adapter as? ViewPagerAdapter

    private fun pintar(nuevos: Datos) {
        datos = nuevos
        adaptador()?.todos()?.forEach { it.mostrar(datos) }
        pintarCabecera()
        val consulta = binding.mainMenu.getCurrentQuery()
        if (consulta.isNotEmpty()) {
            adaptador()?.en(TAB_EXCEPCIONES)?.buscar(consulta)
        }
    }

    /** Recarga los datos; si [aplicarAhora], pone también el modo del tramo en curso. */
    fun recargar(aplicarAhora: Boolean) {
        Repositorio.cambiar(this, { }) { nuevos ->
            pintar(nuevos)
            if (aplicarAhora) {
                org.fossify.commons.helpers.ensureBackgroundThread {
                    Planificador.aplicarActualYProgramar(applicationContext, nuevos)
                }
            }
        }
    }

    private fun pintarCabecera() {
        binding.cabeceraInterruptor.isChecked = config.programacionActiva
        binding.cabeceraAhora.text = when {
            !config.programacionActiva -> getString(R.string.programacion_en_pausa)
            else -> {
                val ahora = LocalDateTime.now()
                val actual = Planificador.tramoActual(this, datos, ahora)
                if (actual == null) {
                    getString(R.string.sin_tramos_programados)
                } else {
                    val tipoHoy = datos.tipo(Planificador.tipoDelDia(this, datos, LocalDate.now()))?.nombre ?: ""
                    val siguiente = Planificador.siguienteTramo(this, datos, ahora)
                    val hasta = if (siguiente != null) {
                        " " + getString(R.string.hasta_texto, Planificador.textoHasta(this, siguiente, ahora.toLocalDate()))
                    } else {
                        ""
                    }
                    getString(R.string.ahora_linea, Planificador.nombreModo(this, actual.tramo.modo), hasta, tipoHoy)
                }
            }
        }
    }

    // ---------- Interruptor general y permisos ----------

    private fun alternarProgramacion() {
        if (config.programacionActiva) {
            config.programacionActiva = false
            recargar(aplicarAhora = false)
            return
        }
        if (Planificador.tienePermisos(this)) {
            config.programacionActiva = true
            recargar(aplicarAhora = true)
            return
        }
        val faltan = listOfNotNull(
            if (!Planificador.tieneNoMolestar(this)) getString(R.string.permiso_no_molestar_frase) else null,
            if (!Planificador.tieneAlarmasExactas(this)) getString(R.string.permiso_alarmas_frase) else null
        ).joinToString(getString(R.string.y_separador))
        ConfirmationDialog(
            this,
            message = getString(R.string.faltan_permisos_texto, faltan),
            positive = R.string.ir_a_ajustes,
            negative = org.fossify.commons.R.string.cancel
        ) {
            activacionPendiente = true
            abrirAjustePermiso()
        }
        pintarCabecera()
    }

    /** Abre el ajuste de Android del primer permiso que falte. */
    fun abrirAjustePermiso() {
        val intent = if (!Planificador.tieneNoMolestar(this)) {
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        } else {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:$packageName"))
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            toast(R.string.no_se_pudo_abrir_ajuste)
        }
    }

    // ---------- Menú y pestañas ----------

    private fun configurarMenu() {
        binding.mainMenu.requireToolbar().inflateMenu(R.menu.menu_main)
        binding.mainMenu.toggleHideOnScroll(false)
        binding.mainMenu.setupMenu()
        binding.mainMenu.updateHintText(getString(R.string.buscar_excepciones))
        binding.mainMenu.onSearchTextChangedListener = { texto ->
            if (texto.isNotEmpty() && binding.viewPager.currentItem != TAB_EXCEPCIONES) {
                binding.viewPager.currentItem = TAB_EXCEPCIONES
            }
            adaptador()?.en(TAB_EXCEPCIONES)?.buscar(texto)
        }
        binding.mainMenu.onSearchClosedListener = {
            adaptador()?.en(TAB_EXCEPCIONES)?.buscar("")
        }
        binding.mainMenu.requireToolbar().setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.categorias -> startActivity(Intent(this, CategoriasActivity::class.java))
                R.id.ajustes -> startActivity(Intent(this, AjustesActivity::class.java))
                R.id.acerca_de -> abrirAcercaDe()
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
    }

    private fun configurarPestanas() {
        val pestanas = listOf(
            R.drawable.ic_semana_vector to R.string.semana,
            R.drawable.ic_tipos_vector to R.string.tipos,
            R.drawable.ic_calendario_vector to R.string.excepciones
        )
        binding.mainTabsHolder.removeAllTabs()
        pestanas.forEach { (icono, texto) ->
            binding.mainTabsHolder.newTab().setCustomView(org.fossify.commons.R.layout.bottom_tablayout_item).apply {
                val item = BottomTablayoutItemBinding.bind(customView!!)
                item.tabItemIcon.setImageDrawable(resources.getColoredDrawableWithColor(icono, getProperTextColor()))
                item.tabItemLabel.setText(texto)
                binding.mainTabsHolder.addTab(this)
            }
        }
        binding.mainTabsHolder.onTabSelectionChanged(
            tabUnselectedAction = { updateBottomTabItemColors(it.customView, false) },
            tabSelectedAction = {
                binding.viewPager.currentItem = it.position
                updateBottomTabItemColors(it.customView, true)
            }
        )
    }

    private fun colorearPestanas() {
        for (i in 0 until binding.mainTabsHolder.tabCount) {
            updateBottomTabItemColors(binding.mainTabsHolder.getTabAt(i)?.customView, i == binding.viewPager.currentItem)
        }
        binding.mainTabsHolder.setBackgroundColor(getBottomNavigationBackgroundColor())
    }

    private fun abrirAcercaDe() {
        val faq = arrayListOf(
            FAQItem(R.string.faq_1_titulo, R.string.faq_1_texto),
            FAQItem(R.string.faq_2_titulo, R.string.faq_2_texto)
        )
        startAboutActivity(R.string.app_name, 0L, BuildConfig.VERSION_NAME, faq, true)
    }

    // ---------- Acciones de las pestañas ----------

    fun elegirTipoDeDia(dia: Int) {
        val opciones = ArrayList(datos.tipos.mapIndexed { i, t -> RadioItem(i, t.nombre, t.id) })
        val marcado = datos.tipos.indexOfFirst { it.id == config.tipoDeDia(dia) }
        RadioGroupDialog(this, opciones, marcado, R.string.tipo_de_dia) {
            config.setTipoDeDia(dia, it as Long)
            recargar(aplicarAhora = false)
        }
    }

    fun crearTipo() {
        NombreDialog(this, R.string.nuevo_tipo, "", { nombre -> errorNombreTipo(this, datos, nombre, 0L) }) { nombre ->
            var nuevoId = 0L
            Repositorio.cambiar(this, { dao -> nuevoId = dao.insertarTipo(Tipo(nombre = nombre)) }) {
                pintar(it)
                abrirTipo(nuevoId)
            }
        }
    }

    fun abrirTipo(id: Long) {
        Intent(this, TipoActivity::class.java).apply {
            putExtra(EXTRA_TIPO_ID, id)
            startActivity(this)
        }
    }

    fun crearExcepcion() {
        elegirRango(null, null) { desde, hasta ->
            val tipo = if (datos.tipo(AppDatabase.TIPO_DIA_LIBRE) != null) AppDatabase.TIPO_DIA_LIBRE else datos.tipos.first().id
            val categoria = if (datos.categoria(AppDatabase.CATEGORIA_VACACIONES) != null) {
                AppDatabase.CATEGORIA_VACACIONES
            } else {
                datos.categorias.firstOrNull { !it.sistema }?.id ?: datos.categorias.first().id
            }
            val borrador = Excepcion(0, "", desde, hasta, tipo, categoria, System.currentTimeMillis())
            ExcepcionDialog(this, datos, borrador, {}) { e ->
                Repositorio.cambiar(this, { dao -> dao.insertarExcepciones(listOf(e)) }) { pintar(it) }
            }
        }
    }

    fun editarExcepcion(e: Excepcion) {
        ExcepcionDialog(this, datos, e, { borrarExcepciones(listOf(it.id)) }) { editada ->
            Repositorio.cambiar(this, { dao -> dao.actualizarExcepcion(editada) }) { pintar(it) }
        }
    }

    fun borrarExcepciones(ids: List<Long>) {
        val mensaje = resources.getQuantityString(R.plurals.borrar_excepciones, ids.size, ids.size)
        ConfirmationDialog(this, mensaje) {
            Repositorio.cambiar(this, { dao -> dao.borrarExcepciones(ids) }) { pintar(it) }
        }
    }

    fun importarFestivos() {
        if (config.comunidad.isEmpty()) {
            elegirComunidad(this) { importarFestivos() }
            return
        }
        ImportarFestivosDialog(this, datos) { festivos, tipoId ->
            val ahora = System.currentTimeMillis()
            val nuevas = festivos.mapIndexed { i, f ->
                Excepcion(0, f.nombre, f.fecha, f.fecha, tipoId, AppDatabase.CATEGORIA_OFICIAL, ahora + i)
            }
            Repositorio.cambiar(this, { dao -> dao.insertarExcepciones(nuevas) }) {
                pintar(it)
                toast(resources.getQuantityString(R.plurals.festivos_importados, nuevas.size, nuevas.size))
            }
        }
    }

    companion object {
        /** Texto de error si el nombre de tipo no vale (vacío o repetido), o null. */
        fun errorNombreTipo(activity: SimpleActivity, datos: Datos, nombre: String, idPropio: Long): String? = when {
            nombre.isEmpty() -> activity.getString(org.fossify.commons.R.string.empty_name)
            datos.tipos.any { it.id != idPropio && it.nombre.equals(nombre, true) } -> activity.getString(R.string.tipo_repetido)
            else -> null
        }

        /** Elige la comunidad autónoma para los festivos y la guarda. */
        fun elegirComunidad(activity: SimpleActivity, despues: () -> Unit = {}) {
            val opciones = ArrayList(COMUNIDADES.mapIndexed { i, c -> RadioItem(i, c.second, c.first) })
            val marcada = COMUNIDADES.indexOfFirst { it.first == activity.config.comunidad }
            RadioGroupDialog(activity, opciones, marcada, R.string.comunidad_autonoma) {
                activity.config.comunidad = it as String
                despues()
            }
        }
    }
}
