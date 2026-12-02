package cz.utb.meteodenik.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cz.utb.meteodenik.model.Mesto

@Entity(
    tableName = "mesta",
    indices = [Index(value = ["nazev"], unique = true)]
)
data class MestoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nazev: String,
    @ColumnInfo(name = "zem_sirka")
    val sirka: Double,
    @ColumnInfo(name = "zem_delka")
    val delka: Double
)

internal fun MestoEntity.toDomain(): Mesto = Mesto(
    id = id,
    nazev = nazev,
    sirka = sirka,
    delka = delka
)

internal fun Mesto.toEntity(): MestoEntity = MestoEntity(
    id = id,
    nazev = nazev,
    sirka = sirka,
    delka = delka
)
