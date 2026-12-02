package cz.utb.meteodenik.data

import cz.utb.meteodenik.data.local.MestoDao
import cz.utb.meteodenik.data.local.MestoEntity
import cz.utb.meteodenik.data.local.toDomain
import cz.utb.meteodenik.data.local.toEntity
import cz.utb.meteodenik.data.remote.GeoApi
import cz.utb.meteodenik.data.remote.MeteoApi
import cz.utb.meteodenik.data.remote.toDomain
import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MeteoZaznam
import cz.utb.meteodenik.model.NalezeneMesto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

class MeteoRepositoryImpl @Inject constructor(
    private val meteoApi: MeteoApi,
    private val geoApi: GeoApi,
    private val mestoDao: MestoDao
) : MeteoRepository {

    private data class ZaznamVCache(val zaznam: MeteoZaznam, val stazenoV: Long)

    private val cache = ConcurrentHashMap<Int, ZaznamVCache>()

    override fun sledujMesta(): Flow<List<Mesto>> =
        mestoDao.sledujVse().map { radky -> radky.map { it.toDomain() } }

    override suspend fun mestoPodleId(id: Int): Mesto? = mestoDao.podleId(id)?.toDomain()

    override suspend fun pridejMesto(nalezene: NalezeneMesto): Boolean {
        val noveId = mestoDao.vloz(
            MestoEntity(nazev = nalezene.nazev, sirka = nalezene.sirka, delka = nalezene.delka)
        )
        return noveId != -1L
    }

    override suspend fun smazMesto(mesto: Mesto) {
        mestoDao.smaz(mesto.toEntity())
        cache.remove(mesto.id)
    }

    override suspend fun aktualniPocasi(
        mesto: Mesto,
        vynutitObnovu: Boolean
    ): VysledekSite<MeteoZaznam> {
        val ulozene = cache[mesto.id]
        val jeSvezi = ulozene != null &&
            System.currentTimeMillis() - ulozene.stazenoV < PLATNOST_CACHE_MS
        if (!vynutitObnovu && ulozene != null && jeSvezi) {
            return VysledekSite.Uspech(ulozene.zaznam)
        }

        val vysledek = bezpecneVolani {
            meteoApi.aktualniPocasi(sirka = mesto.sirka, delka = mesto.delka).toDomain()
        }
        if (vysledek is VysledekSite.Uspech) {
            cache[mesto.id] = ZaznamVCache(vysledek.data, System.currentTimeMillis())
        }
        return vysledek
    }

    override suspend fun najdiMesta(dotaz: String): VysledekSite<List<NalezeneMesto>> =
        bezpecneVolani {
            geoApi.najdiMesta(nazev = dotaz).results.map { it.toDomain() }
        }

    private companion object {
        const val PLATNOST_CACHE_MS = 10 * 60 * 1000L
    }
}
