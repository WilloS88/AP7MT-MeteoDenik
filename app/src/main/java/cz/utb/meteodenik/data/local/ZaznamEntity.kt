package cz.utb.meteodenik.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import cz.utb.meteodenik.model.MeteoZaznam
import cz.utb.meteodenik.model.StavPocasi
import java.time.LocalDateTime

/** Jedno měření počasí pro město. Stejné měření (město + čas) se uloží jen jednou. */
@Entity(
    tableName = "zaznamy",
    foreignKeys = [
        ForeignKey(
            entity = MestoEntity::class,
            parentColumns = ["id"],
            childColumns = ["mesto_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["mesto_id", "zmereno_v"], unique = true)]
)
data class ZaznamEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "mesto_id")
    val mestoId: Int,
    @ColumnInfo(name = "zmereno_v")
    val zmerenoV: LocalDateTime,
    @ColumnInfo(name = "teplota_c")
    val teplotaC: Double,
    @ColumnInfo(name = "vlhkost_procent")
    val vlhkostProcent: Int,
    @ColumnInfo(name = "rychlost_vetru_kmh")
    val rychlostVetruKmH: Double,
    val stav: StavPocasi
)

internal fun ZaznamEntity.toDomain(): MeteoZaznam = MeteoZaznam(
    cas = zmerenoV,
    teplotaC = teplotaC,
    vlhkostProcent = vlhkostProcent,
    rychlostVetruKmH = rychlostVetruKmH,
    stav = stav
)

internal fun MeteoZaznam.toEntity(mestoId: Int): ZaznamEntity = ZaznamEntity(
    mestoId = mestoId,
    zmerenoV = cas,
    teplotaC = teplotaC,
    vlhkostProcent = vlhkostProcent,
    rychlostVetruKmH = rychlostVetruKmH,
    stav = stav
)
