package cl.duoc.escuelacarabineros.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.duoc.escuelacarabineros.data.local.dao.DocenteDao
import cl.duoc.escuelacarabineros.data.local.dao.EvaluacionDao
import cl.duoc.escuelacarabineros.data.local.dao.RubricaDao
import cl.duoc.escuelacarabineros.data.local.entity.CriterioEntity
import cl.duoc.escuelacarabineros.data.local.entity.DocenteEntity
import cl.duoc.escuelacarabineros.data.local.entity.EvaluacionEntity
import cl.duoc.escuelacarabineros.data.local.entity.RubricaEntity

/** Base de datos local (Room / SQLite). Persiste todo en el dispositivo. */
@Database(
    entities = [
        DocenteEntity::class,
        RubricaEntity::class,
        CriterioEntity::class,
        EvaluacionEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun docenteDao(): DocenteDao
    abstract fun rubricaDao(): RubricaDao
    abstract fun evaluacionDao(): EvaluacionDao

    companion object {
        private val migracion4a5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                for (campo in listOf("claveEnvio", "correoEnvio", "rubricaEnvio", "estadoEnvio")) {
                    db.execSQL("ALTER TABLE evaluaciones ADD COLUMN $campo TEXT")
                }
            }
        }

        @Volatile
        private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rubricas_esfocar.db"
                )
                    .addMigrations(migracion4a5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build().also { instancia = it }
            }
    }
}
