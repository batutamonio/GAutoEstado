package io.github.batutamonio.gautoestado.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// Modos de sonido que puede poner un tramo
const val MODO_NORMAL = 0
const val MODO_VIBRACION = 1
const val MODO_SILENCIO = 2

/** Tipo de día (Laborable, Día libre...): agrupa los tramos de un horario. */
@Entity(tableName = "tipos")
data class Tipo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String
)

/** Tramo de un tipo de día: a partir de [minuto] (0-1439) se aplica [modo]. */
@Entity(tableName = "tramos", indices = [Index("tipoId")])
data class Tramo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipoId: Long,
    val minuto: Int,
    val modo: Int
) {
    val hora get() = minuto / 60
    val minutos get() = minuto % 60
}

/** Categoría de excepción, con su color (Oficial, Vacaciones...). */
@Entity(tableName = "categorias")
data class Categoria(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val color: Int,
    val sistema: Boolean = false
)

/** Excepción: entre [desde] y [hasta] (yyyy-MM-dd, ambos incluidos) se usa el tipo [tipoId]. */
@Entity(tableName = "excepciones", indices = [Index("tipoId"), Index("categoriaId")])
data class Excepcion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val desde: String,
    val hasta: String,
    val tipoId: Long,
    val categoriaId: Long,
    val creada: Long
)

/** Copia en memoria de todos los datos, para pintar listas sin tocar la base de datos. */
data class Datos(
    val tipos: List<Tipo> = emptyList(),
    val tramos: List<Tramo> = emptyList(),
    val categorias: List<Categoria> = emptyList(),
    val excepciones: List<Excepcion> = emptyList()
) {
    fun tipo(id: Long) = tipos.firstOrNull { it.id == id }
    fun categoria(id: Long) = categorias.firstOrNull { it.id == id }
    fun tramosDe(tipoId: Long) = tramos.filter { it.tipoId == tipoId }.sortedBy { it.minuto }
}

/** Festivo descargado de la web, pendiente de importar. */
data class Festivo(val fecha: String, val nombre: String, var marcado: Boolean? = null)
