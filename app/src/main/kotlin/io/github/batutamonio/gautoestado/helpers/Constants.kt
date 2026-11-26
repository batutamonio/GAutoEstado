package io.github.batutamonio.gautoestado.helpers

const val REPOSITORY_NAME = "GAutoEstado"

// Pestañas de la pantalla principal
const val TAB_SEMANA = 0
const val TAB_TIPOS = 1
const val TAB_EXCEPCIONES = 2

// Extras de los Intent
const val EXTRA_TIPO_ID = "tipo_id"
const val EXTRA_MODO = "modo"
const val EXTRA_INSTANTE = "instante"

// Notificaciones
const val CANAL_CAMBIOS = "cambios_de_modo"
const val NOTIFICACION_CAMBIO = 1

// Claves de Config
const val PROGRAMACION_ACTIVA = "programacion_activa"
const val AVISAR_CAMBIO = "avisar_cambio"
const val MOSTRAR_PASADAS = "mostrar_pasadas"
const val COMUNIDAD = "comunidad"
const val TIPO_DE_DIA = "tipo_de_dia_"
const val ULTIMA_PESTANA = "ultima_pestana"

/** Comunidades y ciudades autónomas con su código ISO 3166-2 (sin «ES-»). Madrid, la primera. */
val COMUNIDADES = listOf(
    "MD" to "Comunidad de Madrid",
    "AN" to "Andalucía",
    "AR" to "Aragón",
    "AS" to "Asturias",
    "IB" to "Illes Balears",
    "CN" to "Canarias",
    "CB" to "Cantabria",
    "CL" to "Castilla y León",
    "CM" to "Castilla-La Mancha",
    "CT" to "Cataluña",
    "VC" to "Comunitat Valenciana",
    "EX" to "Extremadura",
    "GA" to "Galicia",
    "MC" to "Región de Murcia",
    "NC" to "Navarra",
    "PV" to "País Vasco",
    "RI" to "La Rioja",
    "CE" to "Ceuta",
    "ML" to "Melilla"
)

const val URL_NAGER = "https://date.nager.at"
