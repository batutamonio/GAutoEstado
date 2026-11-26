package io.github.batutamonio.gautoestado.helpers

import io.github.batutamonio.gautoestado.models.Festivo
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/**
 * Descarga los festivos oficiales de España de Nager.Date (servicio público y gratuito).
 * Devuelve los nacionales y los de la comunidad indicada, con el sufijo
 * «(Oficial - Nacional)» o «(Oficial - <comunidad>)» en el nombre.
 * Lanza una excepción si no hay conexión o la respuesta no es válida.
 */
object FestivosApi {
    private const val URL_BASE = "https://date.nager.at/api/v3/PublicHolidays"

    fun descargar(anio: Int, codigoComunidad: String, nombreComunidad: String): List<Festivo> {
        val conexion = URL("$URL_BASE/$anio/ES").openConnection() as HttpURLConnection
        conexion.connectTimeout = 15_000
        conexion.readTimeout = 15_000
        conexion.setRequestProperty("Accept", "application/json")
        try {
            if (conexion.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("HTTP ${conexion.responseCode}")
            }
            val json = conexion.inputStream.bufferedReader().use { it.readText() }
            return interpretar(json, codigoComunidad, nombreComunidad)
        } finally {
            conexion.disconnect()
        }
    }

    fun interpretar(json: String, codigoComunidad: String, nombreComunidad: String): List<Festivo> {
        val lista = JSONArray(json)
        val festivos = LinkedHashMap<String, Festivo>()
        for (i in 0 until lista.length()) {
            val f = lista.getJSONObject(i)
            val fecha = f.optString("date")
            val nombre = f.optString("localName").ifEmpty { f.optString("name") }
            if (fecha.length != 10 || nombre.isEmpty()) continue

            val comunidades = f.optJSONArray("counties")
            val esNacional = f.optBoolean("global", false) || comunidades == null || comunidades.length() == 0
            val esDeMiComunidad = comunidades != null &&
                (0 until comunidades.length()).any { comunidades.optString(it) == "ES-$codigoComunidad" }

            val ambito = when {
                esNacional -> "Nacional"
                esDeMiComunidad -> nombreComunidad
                else -> continue
            }
            // Si una fecha aparece dos veces, se queda la primera (normalmente la nacional)
            if (!festivos.containsKey(fecha)) {
                festivos[fecha] = Festivo(fecha, "$nombre (Oficial - $ambito)")
            }
        }
        return festivos.values.sortedBy { it.fecha }
    }
}
