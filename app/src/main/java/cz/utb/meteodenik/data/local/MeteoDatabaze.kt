package cz.utb.meteodenik.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [MestoEntity::class, ZaznamEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [
        // Verze 2 jen přidává tabulku zaznamy; uložená města zůstanou.
        AutoMigration(from = 1, to = 2)
    ]
)
@TypeConverters(Prevodniky::class)
abstract class MeteoDatabaze : RoomDatabase() {
    abstract fun mestoDao(): MestoDao
    abstract fun zaznamDao(): ZaznamDao
}
