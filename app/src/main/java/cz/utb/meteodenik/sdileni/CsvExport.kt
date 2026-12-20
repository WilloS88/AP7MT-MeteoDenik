package cz.utb.meteodenik.sdileni

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import cz.utb.meteodenik.model.MestoSPocasim
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** Cvičení 10.1: export seznamu měst do CSV a sdílení přes FileProvider. */
object CsvExport {

    private const val SLOZKA = "export"
    private const val SOUBOR = "meteodenik.csv"
    private const val ODDELOVAC = ';'

    // BOM na začátku souboru: podle něj Excel pozná UTF-8 a diakritika („Zlín“) zůstane čitelná.
    private const val BOM = "﻿"

    // Řádky podle RFC 4180 končí CRLF.
    private const val KONEC_RADKU = "\r\n"

    // Soubor je pro české prostředí (oddělovač středník), proto i desetinná čárka.
    private val CESKY = Locale.forLanguageTag("cs-CZ")

    /**
     * Zapíše [mesta] do files/export/meteodenik.csv a vrátí jeho content:// adresu.
     * Zápis je blokující, a proto běží na [ioDispatcher]. Funkci jde volat i z hlavního vlákna.
     */
    suspend fun vytvorCsv(
        context: Context,
        mesta: List<MestoSPocasim>,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): Uri = withContext(ioDispatcher) {
        val slozka = File(context.filesDir, SLOZKA).apply { mkdirs() } // bez složky getUriForFile selže
        val soubor = File(slozka, SOUBOR)
        soubor.writeText(obsahCsv(mesta), Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", soubor)
    }

    /** Intent pro share sheet. Příjemce dostane jen dočasné právo soubor číst. */
    fun sdilejIntent(uri: Uri): Intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    internal fun obsahCsv(mesta: List<MestoSPocasim>): String = buildString {
        append(BOM)
        append(radek("id", "mesto", "teplota"))
        mesta.forEach { (mesto, pocasi) ->
            // U města, které ještě nemá měření, zůstane buňka teploty prázdná.
            val teplota = pocasi?.let { String.format(CESKY, "%.1f", it.teplotaC) }.orEmpty()
            append(radek(mesto.id.toString(), mesto.nazev, teplota))
        }
    }

    private fun radek(vararg hodnoty: String): String =
        hodnoty.joinToString(ODDELOVAC.toString(), postfix = KONEC_RADKU) { escapuj(it) }

    /**
     * Hodnotu se středníkem, čárkou, uvozovkou nebo zalomením řádku obalí do uvozovek
     * a uvozovky uvnitř zdvojí („Brno "střed"“ → "Brno ""střed""").
     */
    internal fun escapuj(hodnota: String): String =
        if (hodnota.any { it == ODDELOVAC || it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + hodnota.replace("\"", "\"\"") + "\""
        } else {
            hodnota
        }
}
