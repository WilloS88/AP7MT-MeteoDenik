package cz.utb.meteodenik.sdileni

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named

/** Město tak, jak ho vrátí [MestaProvider]: jen sloupce, o které si klient řekl. */
data class MestoZProvideru(val id: Long, val nazev: String, val teplota: Double?)

/**
 * Cvičení 10.2: druhá strana rozhraní, čtení přes ContentResolver. Klient nezná Room ani
 * MestaProvider, jen [MestaKontrakt]. Context si bere sám od Hiltu, takže ViewModel
 * ContentResolver ani Context nedostává.
 */
class MestaProviderKlient @Inject constructor(
    @ApplicationContext context: Context,
    @Named("io") private val ioDispatcher: CoroutineDispatcher
) {
    private val resolver: ContentResolver = context.contentResolver

    suspend fun vsechna(): List<MestoZProvideru> = dotaz(MestaKontrakt.URI_MESTA)

    suspend fun mesto(id: Long): List<MestoZProvideru> =
        dotaz(ContentUris.withAppendedId(MestaKontrakt.URI_MESTA, id))

    /** Cesta, kterou UriMatcher nezná; provider vyhodí IllegalArgumentException. */
    suspend fun neznamaCesta(): List<MestoZProvideru> =
        dotaz(Uri.parse("content://${MestaKontrakt.AUTHORITY}/pocasi"))

    /** MIME typy obou tvarů URI do Logcatu (filtr tag:MestaProvider). */
    suspend fun zalogujTypy() = withContext(ioDispatcher) {
        Log.d(TAG, "getType(${MestaKontrakt.URI_MESTA}) = ${resolver.getType(MestaKontrakt.URI_MESTA)}")
        val tri = ContentUris.withAppendedId(MestaKontrakt.URI_MESTA, 3)
        Log.d(TAG, "getType($tri) = ${resolver.getType(tri)}")
    }

    // Dotaz je blokující (provider čte z databáze), proto běží na IO vlákně.
    private suspend fun dotaz(uri: Uri): List<MestoZProvideru> = withContext(ioDispatcher) {
        // Projekce bez šířky a délky: provider musí vrátit jen tyto tři sloupce.
        resolver.query(uri, PROJEKCE, null, null, null)?.use { kurzor ->
            val iId = kurzor.getColumnIndexOrThrow(MestaKontrakt.SLOUPEC_ID)
            val iNazev = kurzor.getColumnIndexOrThrow(MestaKontrakt.SLOUPEC_NAZEV)
            val iTeplota = kurzor.getColumnIndexOrThrow(MestaKontrakt.SLOUPEC_TEPLOTA)
            Log.d(TAG, "query($uri): sloupce ${kurzor.columnNames.toList()}, řádků ${kurzor.count}")
            buildList {
                while (kurzor.moveToNext()) {
                    add(
                        MestoZProvideru(
                            id = kurzor.getLong(iId),
                            nazev = kurzor.getString(iNazev),
                            teplota = if (kurzor.isNull(iTeplota)) null else kurzor.getDouble(iTeplota)
                        )
                    )
                }
            }
        } ?: emptyList()
    }

    private companion object {
        const val TAG = "MestaProvider"
        val PROJEKCE = arrayOf(
            MestaKontrakt.SLOUPEC_ID,
            MestaKontrakt.SLOUPEC_NAZEV,
            MestaKontrakt.SLOUPEC_TEPLOTA
        )
    }
}
