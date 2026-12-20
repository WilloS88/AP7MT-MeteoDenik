package cz.utb.meteodenik.data

import cz.utb.meteodenik.data.local.MestoDao
import cz.utb.meteodenik.data.local.MestoEntity
import cz.utb.meteodenik.data.local.ZaznamDao
import cz.utb.meteodenik.data.local.toDomain
import cz.utb.meteodenik.data.local.toEntity
import cz.utb.meteodenik.data.remote.GeoApi
import cz.utb.meteodenik.data.remote.MeteoApi
import cz.utb.meteodenik.data.remote.toDomain
import cz.utb.meteodenik.data.remote.toDomainNeboNull
import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MestoSPocasim
import cz.utb.meteodenik.model.NalezeneMesto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class MeteoRepositoryImpl @Inject constructor(
    private val meteoApi: MeteoApi,
    private val geoApi: GeoApi,
    private val mestoDao: MestoDao,
    private val zaznamDao: ZaznamDao
) : MeteoRepository {

    override fun sledujMesta(): Flow<List<MestoSPocasim>> =
        mestoDao.sledujSMerenimi().map { radky -> radky.map { it.toDomain() } }

    override fun sledujMesto(id: Int): Flow<MestoSPocasim?> =
        mestoDao.sledujPodleIdSMerenimi(id).map { it?.toDomain() }

    override suspend fun obnovPocasiVsech(): DuvodSelhani? {
        var prvniChyba: DuvodSelhani? = null
        for (mesto in mestoDao.vsechna()) {
            val chyba = obnovPocasi(mesto)
            if (prvniChyba == null) prvniChyba = chyba
        }
        return prvniChyba
    }

    override suspend fun obnovPocasiMesta(id: Int): DuvodSelhani? =
        mestoDao.podleId(id)?.let { obnovPocasi(it) }

    override suspend fun pridejMesto(nalezene: NalezeneMesto): Int? {
        val noveId = mestoDao.vloz(
            MestoEntity(nazev = nalezene.nazev, sirka = nalezene.sirka, delka = nalezene.delka)
        )
        return if (noveId == -1L) null else noveId.toInt()
    }

    override suspend fun smazMesto(mesto: Mesto) {
        mestoDao.smaz(mesto.toEntity())
    }

    override suspend fun najdiMesta(dotaz: String): VysledekSite<List<NalezeneMesto>> =
        bezpecneVolani {
            geoApi.najdiMesta(nazev = dotaz).results.mapNotNull { it.toDomainNeboNull() }
        }

    /** Stáhne aktuální počasí a jen při úspěchu ho zapíše do databáze. */
    private suspend fun obnovPocasi(mesto: MestoEntity): DuvodSelhani? {
        val vysledek = bezpecneVolani {
            meteoApi.aktualniPocasi(sirka = mesto.sirka, delka = mesto.delka).toDomain()
        }
        return when (vysledek) {
            is VysledekSite.Uspech -> {
                zaznamDao.vloz(vysledek.data.toEntity(mestoId = mesto.id))
                null
            }
            is VysledekSite.Selhani -> vysledek.duvod
        }
    }
}
