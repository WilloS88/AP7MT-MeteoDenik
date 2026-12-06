package cz.utb.meteodenik.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MestoDao {

    @Transaction
    @Query("SELECT * FROM mesta ORDER BY id")
    fun sledujSMerenimi(): Flow<List<MestoSMerenimi>>

    @Transaction
    @Query("SELECT * FROM mesta WHERE id = :id")
    fun sledujPodleIdSMerenimi(id: Int): Flow<MestoSMerenimi?>

    @Query("SELECT * FROM mesta ORDER BY id")
    suspend fun vsechna(): List<MestoEntity>

    @Query("SELECT * FROM mesta WHERE id = :id")
    suspend fun podleId(id: Int): MestoEntity?

    /** Vrací id nového řádku, nebo -1, když město se stejným názvem už existuje. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun vloz(mesto: MestoEntity): Long

    /** Smaže i měření města (cizí klíč s ON DELETE CASCADE). */
    @Delete
    suspend fun smaz(mesto: MestoEntity)
}
