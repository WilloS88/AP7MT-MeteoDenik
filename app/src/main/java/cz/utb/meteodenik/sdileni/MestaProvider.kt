package cz.utb.meteodenik.sdileni

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import cz.utb.meteodenik.data.local.MestoDao
import cz.utb.meteodenik.data.local.MestoEntity
import cz.utb.meteodenik.data.local.MestoProProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Cvičení 10.2: města z Roomu jako tabulka pro ContentResolver.
 *
 * content://cz.utb.meteodenik.provider/mesta      → všechna města (query, insert)
 * content://cz.utb.meteodenik.provider/mesta/<id> → jedno město (query, delete)
 *
 * V manifestu je exported="false": číst ho smí jen tato aplikace.
 */
class MestaProvider : ContentProvider() {

    /**
     * Hilt do ContentProvideru nic vstříknout neumí (nemá @AndroidEntryPoint), proto si
     * DAO vezmeme sami přes vstupní bod v SingletonComponent. Dostaneme stejnou
     * @Singleton databázi, jakou používá zbytek aplikace.
     */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface MestaProviderVstup {
        fun mestoDao(): MestoDao
    }

    /**
     * DAO se bere líně až při prvním dotazu, ne v onCreate(): systém volá
     * ContentProvider.onCreate() ještě před Application.onCreate(), kdy Hilt graf
     * aplikace ještě není připravený. onCreate() navíc běží na hlavním vlákně při startu
     * procesu, takže v něm nemá smysl otevírat databázi, kterou možná nikdo nepotřebuje.
     */
    private val dao: MestoDao by lazy {
        val aplikace = requireNotNull(context).applicationContext
        EntryPointAccessors.fromApplication(aplikace, MestaProviderVstup::class.java).mestoDao()
    }

    private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(MestaKontrakt.AUTHORITY, MestaKontrakt.CESTA_MESTA, KOD_SEZNAM)
        addURI(MestaKontrakt.AUTHORITY, "${MestaKontrakt.CESTA_MESTA}/#", KOD_POLOZKA)
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        // selection se nikdy neskládá do SQL (SQL injekce). Filtrovat jde jen přes /<id>,
        // proto ho odmítneme, místo abychom ho potichu ignorovali a vrátili víc řádků.
        // Pořadí je vždy podle id, sortOrder se nepoužívá.
        require(selection == null) { "Provider nepodporuje selection, použijte URI …/mesta/<id>" }
        val kod = uriMatcher.match(uri)
        val mesta = when (kod) {
            KOD_SEZNAM -> dao.vsechnaProProvider()
            KOD_POLOZKA -> listOfNotNull(dao.podleIdProProvider(ContentUris.parseId(uri)))
            else -> throw neznameUri(uri, kod)
        }
        val sloupce = overProjekci(projection)
        return MatrixCursor(sloupce, mesta.size).apply {
            mesta.forEach { mesto -> addRow(sloupce.map { hodnota(mesto, it) }) }
            // Kurzor se dozví o notifyChange() z insert/delete (využije bonus 10.4).
            setNotificationUri(requireNotNull(context).contentResolver, MestaKontrakt.URI_MESTA)
        }
    }

    override fun getType(uri: Uri): String = when (val kod = uriMatcher.match(uri)) {
        KOD_SEZNAM -> MestaKontrakt.MIME_SEZNAM
        KOD_POLOZKA -> MestaKontrakt.MIME_POLOZKA
        else -> throw neznameUri(uri, kod)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        val kod = uriMatcher.match(uri)
        require(kod == KOD_SEZNAM) { "Vkládat jde jen do ${MestaKontrakt.URI_MESTA}, ne do $uri" }
        requireNotNull(values) { "Chybí hodnoty nového města" }

        val nazev = values.getAsString(MestaKontrakt.SLOUPEC_NAZEV)?.trim()
        val sirka = values.getAsDouble(MestaKontrakt.SLOUPEC_SIRKA)
        val delka = values.getAsDouble(MestaKontrakt.SLOUPEC_DELKA)
        require(!nazev.isNullOrEmpty() && sirka != null && delka != null) {
            "Povinné sloupce jsou ${MestaKontrakt.SLOUPEC_NAZEV}, " +
                "${MestaKontrakt.SLOUPEC_SIRKA} a ${MestaKontrakt.SLOUPEC_DELKA}"
        }
        require(sirka in -90.0..90.0 && delka in -180.0..180.0) { "Souřadnice mimo rozsah" }

        val id = dao.vlozBlokujici(MestoEntity(nazev = nazev, sirka = sirka, delka = delka))
        if (id == -1L) return null // město se stejným názvem už existuje, nic se nevložilo

        oznamZmenu()
        return ContentUris.withAppendedId(MestaKontrakt.URI_MESTA, id)
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        val kod = uriMatcher.match(uri)
        require(kod == KOD_POLOZKA) { "Mazat jde jen jedno město (…/mesta/<id>), ne $uri" }
        require(selection == null) { "Provider nepodporuje selection" }

        val smazano = dao.smazPodleIdBlokujici(ContentUris.parseId(uri))
        if (smazano > 0) oznamZmenu()
        return smazano
    }

    /**
     * Úprava města se nepodporuje záměrně: název a souřadnice pocházejí z geokódování
     * Open-Meteo a uložená měření k nim patří. Přejmenované nebo posunuté město by mělo
     * měření z jiného místa. Klient má město smazat a přidat znovu.
     */
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = throw UnsupportedOperationException("Úprava města není podporovaná: $uri")

    private fun oznamZmenu() {
        requireNotNull(context).contentResolver.notifyChange(MestaKontrakt.URI_MESTA, null)
    }

    /** Projekce null = všechny sloupce; neznámý sloupec je chyba klienta. */
    private fun overProjekci(projection: Array<out String>?): Array<String> {
        if (projection == null) return MestaKontrakt.VSECHNY_SLOUPCE
        val nezname = projection.filterNot { it in MestaKontrakt.VSECHNY_SLOUPCE }
        require(nezname.isEmpty()) { "Neznámé sloupce: $nezname" }
        return arrayOf(*projection)
    }

    private fun hodnota(mesto: MestoProProvider, sloupec: String): Any? = when (sloupec) {
        MestaKontrakt.SLOUPEC_ID -> mesto.id
        MestaKontrakt.SLOUPEC_NAZEV -> mesto.nazev
        MestaKontrakt.SLOUPEC_SIRKA -> mesto.sirka
        MestaKontrakt.SLOUPEC_DELKA -> mesto.delka
        MestaKontrakt.SLOUPEC_TEPLOTA -> mesto.teplota
        else -> error("Sloupec $sloupec prošel kontrolou projekce")
    }

    private fun neznameUri(uri: Uri, kod: Int) = IllegalArgumentException("Neznámé URI: $uri (kód $kod)")

    private companion object {
        const val KOD_SEZNAM = 1
        const val KOD_POLOZKA = 2
    }
}
