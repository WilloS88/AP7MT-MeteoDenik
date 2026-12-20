package cz.utb.meteodenik.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

// Teplota je z posledního měření města; ISO text času se řadí stejně jako čas.
private const val DOTAZ_PRO_PROVIDER = "SELECT m.id AS id, m.nazev AS nazev, " +
    "m.zem_sirka AS sirka, m.zem_delka AS delka, " +
    "(SELECT z.teplota_c FROM zaznamy z WHERE z.mesto_id = m.id " +
    "ORDER BY z.zmereno_v DESC LIMIT 1) AS teplota " +
    "FROM mesta m"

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

    // --- Cvičení 10.2: blokující metody pro MestaProvider ---
    // Nejsou suspend, protože API ContentProvideru je synchronní: query() musí Cursor
    // vrátit hned a provider nemá žádný CoroutineScope, ve kterém by na výsledek počkal.
    // Na hlavním vlákně je Room stejně nepustí; volající je už na vlákně na pozadí
    // (cizí aplikace přes binder, naše aplikace přes Dispatchers.IO v MestaProviderKlient).

    @Query(DOTAZ_PRO_PROVIDER + " ORDER BY m.id")
    fun vsechnaProProvider(): List<MestoProProvider>

    @Query(DOTAZ_PRO_PROVIDER + " WHERE m.id = :id")
    fun podleIdProProvider(id: Long): MestoProProvider?

    /** Vrací id nového řádku, nebo -1, když město se stejným názvem už existuje. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun vlozBlokujici(mesto: MestoEntity): Long

    /** Vrací počet smazaných řádků (0 nebo 1); měření smaže ON DELETE CASCADE. */
    @Query("DELETE FROM mesta WHERE id = :id")
    fun smazPodleIdBlokujici(id: Long): Int
}
