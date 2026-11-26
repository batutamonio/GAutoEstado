package io.github.batutamonio.gautoestado.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.databinding.ActivityAjustesBinding
import io.github.batutamonio.gautoestado.extensions.config
import io.github.batutamonio.gautoestado.helpers.COMUNIDADES
import io.github.batutamonio.gautoestado.helpers.Planificador
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon

class AjustesActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityAjustesBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.ajustesScroll))
        setupMaterialScrollListener(binding.ajustesScroll, binding.ajustesAppbar)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.ajustesAppbar, NavigationIcon.Arrow)
        configurar()
        updateTextColors(binding.ajustesScroll)
        arrayOf(
            binding.ajustesSeccionColores,
            binding.ajustesSeccionExcepciones,
            binding.ajustesSeccionNotificaciones,
            binding.ajustesSeccionPermisos
        ).forEach { it.setTextColor(getProperPrimaryColor()) }
    }

    private fun configurar() {
        binding.apply {
        ajustesColoresHolder.setOnClickListener { abrirPersonalizarColores() }

        ajustesComunidad.text = COMUNIDADES.firstOrNull { it.first == config.comunidad }?.second ?: getString(R.string.sin_elegir)
        ajustesComunidadHolder.setOnClickListener {
            MainActivity.elegirComunidad(this@AjustesActivity) { configurar() }
        }

        ajustesPasadas.isChecked = config.mostrarPasadas
        ajustesPasadasHolder.setOnClickListener {
            ajustesPasadas.toggle()
            config.mostrarPasadas = ajustesPasadas.isChecked
        }

        ajustesAvisar.isChecked = config.avisarCambio
        ajustesAvisarHolder.setOnClickListener {
            if (!ajustesAvisar.isChecked) {
                // Android 13 o superior pide permiso para mostrar notificaciones
                handleNotificationPermission { concedido ->
                    if (concedido) {
                        ajustesAvisar.isChecked = true
                        config.avisarCambio = true
                    } else {
                        toast(R.string.sin_permiso_notificaciones)
                    }
                }
            } else {
                ajustesAvisar.isChecked = false
                config.avisarCambio = false
            }
        }

        ajustesNoMolestarEstado.text = getString(
            if (Planificador.tieneNoMolestar(this@AjustesActivity)) R.string.concedido else R.string.sin_conceder
        )
        ajustesNoMolestarHolder.setOnClickListener {
            abrir(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }

        ajustesAlarmasEstado.text = getString(
            if (Planificador.tieneAlarmasExactas(this@AjustesActivity)) R.string.concedido else R.string.sin_conceder
        )
        ajustesAlarmasHolder.setOnClickListener {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                abrir(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
            }
        }
        }
    }

    private fun abrir(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            toast(R.string.no_se_pudo_abrir_ajuste)
        }
    }
}
