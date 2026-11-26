package io.github.batutamonio.gautoestado.activities

import android.content.Intent
import android.os.Bundle
import io.github.batutamonio.gautoestado.BuildConfig
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.databinding.ActivityAcercaDeBinding
import io.github.batutamonio.gautoestado.helpers.URL_NAGER
import org.fossify.commons.activities.FAQActivity
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.launchViewIntent
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.APP_FAQ
import org.fossify.commons.helpers.APP_ICON_IDS
import org.fossify.commons.helpers.APP_LAUNCHER_NAME
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.FAQItem

/** Pantalla «Acerca de» propia: solo soporte (FAQ y contacto) y versión. */
class AcercaDeActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityAcercaDeBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomSystem = listOf(binding.acercaScroll))
        setupMaterialScrollListener(binding.acercaScroll, binding.acercaAppbar)

        binding.acercaVersionLabel.text = getString(org.fossify.commons.R.string.version_placeholder, BuildConfig.VERSION_NAME)
        binding.acercaVersionPaquete.text = packageName
        binding.acercaFaqHolder.setOnClickListener { abrirFaq() }
        binding.acercaOrigenHolder.setOnClickListener { launchViewIntent(URL_NAGER) }
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.acercaAppbar, NavigationIcon.Arrow)
        updateTextColors(binding.acercaScroll)
        arrayOf(binding.acercaSeccionSoporte, binding.acercaSeccionOtros)
            .forEach { it.setTextColor(getProperPrimaryColor()) }
    }

    private fun abrirFaq() {
        val faq = arrayListOf(
            FAQItem(R.string.faq_1_titulo, R.string.faq_1_texto),
            FAQItem(R.string.faq_2_titulo, R.string.faq_2_texto)
        )
        Intent(applicationContext, FAQActivity::class.java).apply {
            putExtra(APP_ICON_IDS, getAppIconIDs())
            putExtra(APP_LAUNCHER_NAME, getAppLauncherName())
            putExtra(APP_FAQ, faq)
            startActivity(this)
        }
    }
}
