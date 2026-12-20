package cz.utb.meteodenik.sdileni

import android.content.ContentResolver
import android.net.Uri
import android.provider.BaseColumns

/**
 * Cvičení 10.2: veřejná „smlouva“ [MestaProvider]u. Klient zná jen tyto konstanty,
 * nic z Roomu ani z tříd provideru.
 */
object MestaKontrakt {

    const val AUTHORITY = "cz.utb.meteodenik.provider"
    const val CESTA_MESTA = "mesta"

    /** content://cz.utb.meteodenik.provider/mesta – seznam; s /<id> na konci jedno město. */
    val URI_MESTA: Uri = Uri.parse("content://$AUTHORITY/$CESTA_MESTA")

    // Jména sloupců. _id podle konvence Androidu (adaptéry a CursorLoader ho očekávají).
    const val SLOUPEC_ID = BaseColumns._ID
    const val SLOUPEC_NAZEV = "nazev"
    const val SLOUPEC_SIRKA = "sirka"
    const val SLOUPEC_DELKA = "delka"
    const val SLOUPEC_TEPLOTA = "teplota"

    val VSECHNY_SLOUPCE = arrayOf(
        SLOUPEC_ID, SLOUPEC_NAZEV, SLOUPEC_SIRKA, SLOUPEC_DELKA, SLOUPEC_TEPLOTA
    )

    private const val PODTYP = "vnd.cz.utb.meteodenik.mesto"

    /** vnd.android.cursor.dir/vnd.cz.utb.meteodenik.mesto */
    const val MIME_SEZNAM = "${ContentResolver.CURSOR_DIR_BASE_TYPE}/$PODTYP"

    /** vnd.android.cursor.item/vnd.cz.utb.meteodenik.mesto */
    const val MIME_POLOZKA = "${ContentResolver.CURSOR_ITEM_BASE_TYPE}/$PODTYP"
}
