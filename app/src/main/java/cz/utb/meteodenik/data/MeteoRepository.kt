package cz.utb.meteodenik.data

import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MestoSPocasim
import cz.utb.meteodenik.model.NalezeneMesto
import kotlinx.coroutines.flow.Flow

/**
 * Offline-first: čte se jen z databáze, síť do ní jen zapisuje.
 * Funkce obnov… nevracejí data, jen důvod selhání (null = povedlo se).
 */
interface MeteoRepository {

    /** Města s posledním uloženým měřením; po každém zápisu do databáze přijde nový seznam. */
    fun sledujMesta(): Flow<List<MestoSPocasim>>

    /** Jedno město s posledním měřením; null, když město v databázi není. */
    fun sledujMesto(id: Int): Flow<MestoSPocasim?>

    suspend fun obnovPocasiVsech(): DuvodSelhani?

    suspend fun obnovPocasiMesta(id: Int): DuvodSelhani?

    /** Vrací id nového města, nebo null, když město se stejným názvem už v databázi je. */
    suspend fun pridejMesto(nalezene: NalezeneMesto): Int?

    suspend fun smazMesto(mesto: Mesto)

    suspend fun najdiMesta(dotaz: String): VysledekSite<List<NalezeneMesto>>
}
