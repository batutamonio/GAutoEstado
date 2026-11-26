package io.github.batutamonio.gautoestado.extensions

import android.content.Context
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.helpers.Config
import io.github.batutamonio.gautoestado.helpers.Planificador
import io.github.batutamonio.gautoestado.models.Tramo

val Context.config: Config get() = Config.newInstance(applicationContext)

/** «9:05», con la hora sin cero delante y los minutos con dos cifras. */
fun formatoHora(minuto: Int) = "${minuto / 60}:${(minuto % 60).toString().padStart(2, '0')}"

/** «9:00 silencio · 14:00 normal», o el aviso de que no hay tramos. */
fun Context.resumenTramos(tramos: List<Tramo>): String {
    if (tramos.isEmpty()) return getString(R.string.sin_tramos_resumen)
    return tramos.joinToString(" · ") {
        "${formatoHora(it.minuto)} ${Planificador.nombreModo(this, it.modo).lowercase()}"
    }
}

/** Días de la semana agrupados: «L–V», «S, D», «L, X, V». */
fun Context.diasAbreviados(dias: List<Int>): String {
    if (dias.isEmpty()) return ""
    val letras = resources.getStringArray(R.array.letras_semana)
    val grupos = ArrayList<String>()
    var inicio = dias[0]
    var anterior = dias[0]
    for (dia in dias.drop(1) + listOf(99)) {
        if (dia == anterior + 1) {
            anterior = dia
            continue
        }
        grupos.add(
            when {
                inicio == anterior -> letras[inicio]
                anterior == inicio + 1 -> "${letras[inicio]}, ${letras[anterior]}"
                else -> "${letras[inicio]}–${letras[anterior]}"
            }
        )
        inicio = dia
        anterior = dia
    }
    return grupos.joinToString(", ")
}

/** «24/12/2026» o «24/12 – 26/12/2026». */
fun Context.textoRango(desde: String, hasta: String): String {
    fun corta(f: String) = f.substring(8, 10) + "/" + f.substring(5, 7)
    fun larga(f: String) = corta(f) + "/" + f.substring(0, 4)
    return when {
        desde == hasta -> larga(desde)
        desde.substring(0, 4) == hasta.substring(0, 4) -> "${corta(desde)} – ${larga(hasta)}"
        else -> "${larga(desde)} – ${larga(hasta)}"
    }
}
