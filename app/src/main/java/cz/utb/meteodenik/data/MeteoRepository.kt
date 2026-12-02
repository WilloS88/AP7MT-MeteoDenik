package cz.utb.meteodenik.data

import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MeteoZaznam
import cz.utb.meteodenik.model.NalezeneMesto
import kotlinx.coroutines.flow.Flow

interface MeteoRepository {

    /** Seznam měst z databáze; při každé změně tabulky přijde nový seznam sám. */
    fun sledujMesta(): Flow<List<Mesto>>

    suspend fun mestoPodleId(id: Int): Mesto?

    /** Vrací false, když město se stejným názvem už v databázi je. */
    suspend fun pridejMesto(nalezene: NalezeneMesto): Boolean

    suspend fun smazMesto(mesto: Mesto)

    suspend fun aktualniPocasi(mesto: Mesto, vynutitObnovu: Boolean = false): VysledekSite<MeteoZaznam>

    suspend fun najdiMesta(dotaz: String): VysledekSite<List<NalezeneMesto>>
}
