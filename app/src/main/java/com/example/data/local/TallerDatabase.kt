package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MaterialEntity::class,
        ProductoEntity::class,
        RecetaItemEntity::class,
        PedidoEntity::class,
        PedidoItemEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class TallerDatabase : RoomDatabase() {
    abstract fun tallerDao(): TallerDao

    companion object {
        @Volatile
        private var INSTANCE: TallerDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE pedidos ADD COLUMN montoAbonado REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE pedidos ADD COLUMN notas TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE productos ADD COLUMN imagenPath TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE materiales ADD COLUMN imagenPath TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun obtenerInstancia(context: Context): TallerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instancia = Room.databaseBuilder(
                    context.applicationContext,
                    TallerDatabase::class.java,
                    "taller_corbatines_tirantes_v2.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instancia
                instancia
            }
        }
    }
}

suspend fun cargarDatosInicialesSiEstaVacio(dao: TallerDao) {
    if (dao.obtenerMaterialesAhora().isEmpty()) {
        val idTela = dao.insertarMaterial(
            MaterialEntity(nombre = "Tela satinada", unidad = "m", costoUnitario = 4.0, cantidadDisponible = 10.0)
        ).toInt()
        val idLiga = dao.insertarMaterial(
            MaterialEntity(nombre = "Liga elástica", unidad = "m", costoUnitario = 1.5, cantidadDisponible = 20.0)
        ).toInt()
        val idMisc = dao.insertarMaterial(
            MaterialEntity(nombre = "Broches / misceláneos", unidad = "ud", costoUnitario = 0.50, cantidadDisponible = 50.0)
        ).toInt()

        if (dao.obtenerProductosAhora().isEmpty()) {
            dao.guardarProductoConReceta(
                nombre = "Corbatín Clásico",
                genero = "Caballero",
                precioVenta = 12.0,
                itemsReceta = listOf(idTela to 0.20, idLiga to 0.40, idMisc to 1.0)
            )
            dao.guardarProductoConReceta(
                nombre = "Tirante Dama",
                genero = "Dama",
                precioVenta = 10.0,
                itemsReceta = listOf(idTela to 0.15, idLiga to 0.70, idMisc to 2.0)
            )
        }
    }
}
