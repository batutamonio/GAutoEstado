package io.github.batutamonio.gautoestado.databases

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.batutamonio.gautoestado.R
import io.github.batutamonio.gautoestado.models.Categoria
import io.github.batutamonio.gautoestado.models.Excepcion
import io.github.batutamonio.gautoestado.models.Tipo
import io.github.batutamonio.gautoestado.models.Tramo

@Dao
interface DatosDao {
    @Query("SELECT * FROM tipos ORDER BY id")
    fun tipos(): List<Tipo>

    @Query("SELECT * FROM tramos ORDER BY minuto")
    fun tramos(): List<Tramo>

    @Query("SELECT * FROM categorias ORDER BY id")
    fun categorias(): List<Categoria>

    @Query("SELECT * FROM excepciones ORDER BY desde")
    fun excepciones(): List<Excepcion>

    @Insert
    fun insertarTipo(tipo: Tipo): Long

    @Update
    fun actualizarTipo(tipo: Tipo)

    @Query("DELETE FROM tipos WHERE id = :id")
    fun borrarTipo(id: Long)

    @Insert
    fun insertarTramo(tramo: Tramo): Long

    @Insert
    fun insertarTramos(tramos: List<Tramo>)

    @Update
    fun actualizarTramo(tramo: Tramo)

    @Query("DELETE FROM tramos WHERE id IN (:ids)")
    fun borrarTramos(ids: List<Long>)

    @Query("DELETE FROM tramos WHERE tipoId = :tipoId")
    fun borrarTramosDeTipo(tipoId: Long)

    @Insert
    fun insertarCategoria(categoria: Categoria): Long

    @Update
    fun actualizarCategoria(categoria: Categoria)

    @Delete
    fun borrarCategoria(categoria: Categoria)

    @Insert
    fun insertarExcepciones(excepciones: List<Excepcion>)

    @Update
    fun actualizarExcepcion(excepcion: Excepcion)

    @Query("DELETE FROM excepciones WHERE id IN (:ids)")
    fun borrarExcepciones(ids: List<Long>)
}

/**
 * Base de datos de la app. Versión 1.
 * Cada cambio en las tablas debe subir [version] y añadir su Migration en [MIGRACIONES].
 * Nunca usar fallbackToDestructiveMigration: borraría los datos del usuario.
 */
@Database(entities = [Tipo::class, Tramo::class, Categoria::class, Excepcion::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): DatosDao

    companion object {
        // Tipos y categorías que se crean al instalar la app
        const val TIPO_LABORABLE = 1L
        const val TIPO_DIA_LIBRE = 2L
        const val CATEGORIA_OFICIAL = 1L
        const val CATEGORIA_VACACIONES = 2L

        private val MIGRACIONES = arrayOf<androidx.room.migration.Migration>()

        @Volatile
        private var instancia: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "gautoestado.db")
                    .addMigrations(*MIGRACIONES)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            crearDatosIniciales(context, db)
                        }
                    })
                    .build()
                    .also { instancia = it }
            }
        }

        private fun crearDatosIniciales(context: Context, db: SupportSQLiteDatabase) {
            fun texto(id: Int) = context.getString(id).replace("'", "''")
            db.execSQL("INSERT INTO tipos (id, nombre) VALUES ($TIPO_LABORABLE, '${texto(R.string.tipo_laborable)}')")
            db.execSQL("INSERT INTO tipos (id, nombre) VALUES ($TIPO_DIA_LIBRE, '${texto(R.string.tipo_dia_libre)}')")
            db.execSQL(
                "INSERT INTO categorias (id, nombre, color, sistema) VALUES " +
                    "($CATEGORIA_OFICIAL, '${texto(R.string.categoria_oficial)}', ${COLORES_CATEGORIA[0]}, 1), " +
                    "($CATEGORIA_VACACIONES, '${texto(R.string.categoria_vacaciones)}', ${COLORES_CATEGORIA[5]}, 0), " +
                    "(3, '${texto(R.string.categoria_empresa)}', ${COLORES_CATEGORIA[2]}, 0), " +
                    "(4, '${texto(R.string.categoria_otra)}', ${COLORES_CATEGORIA[9]}, 0)"
            )
        }
    }
}

/**
 * Paleta cerrada de colores de categoría. Todos tienen un contraste de al menos 4,5:1
 * sobre el fondo oscuro #161616 de la librería.
 */
val COLORES_CATEGORIA = intArrayOf(
    0xFFE5534B.toInt(), // rojo
    0xFFF0883E.toInt(), // naranja
    0xFFD99A1E.toInt(), // ámbar
    0xFF57AB5A.toInt(), // verde
    0xFF39C5CF.toInt(), // turquesa
    0xFF4C8DF6.toInt(), // azul
    0xFFA371F7.toInt(), // violeta
    0xFFDB61A2.toInt(), // rosa
    0xFFC9A27E.toInt(), // arena
    0xFF9E9E9E.toInt()  // gris
)
