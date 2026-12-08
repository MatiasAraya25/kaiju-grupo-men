package com.example.kaijugrupomen.repository

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.kaijugrupomen.model.Movimiento
import com.example.kaijugrupomen.model.Producto

@Database(
    entities = [Producto::class, Movimiento::class],
    version = 2,
    exportSchema = false
)
abstract class KaijuDatabase : RoomDatabase() {
    abstract fun productoDao(): ProductoDao
    abstract fun movimientoDao(): MovimientoDao

    companion object {

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS index_movimientos_codigoProducto_fecha
                    ON movimientos (codigoProducto, fecha)
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instancia: KaijuDatabase? = null

        fun obtenerInstancia(contexto: Context): KaijuDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    contexto.applicationContext,
                    KaijuDatabase::class.java,
                    "kaiju.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instancia = it }
            }
    }
}
