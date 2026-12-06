package cz.utb.meteodenik.ui.mesta

import cz.utb.meteodenik.data.DuvodSelhani
import cz.utb.meteodenik.model.MestoSPocasim

sealed interface ZpravaPridani {
    data object Nenalezeno : ZpravaPridani
    data object Duplikat : ZpravaPridani
    data class ChybaSite(val duvod: DuvodSelhani) : ZpravaPridani
}

data class MestaUiState(
    val mesta: List<MestoSPocasim> = emptyList(),
    val mestaNactena: Boolean = false,
    val vybraneMestoId: Int? = null,
    val nacitaSe: Boolean = false,
    val chyba: DuvodSelhani? = null,
    val nazevNovehoMesta: String = "",
    val pridavaSe: Boolean = false,
    val zpravaPridani: ZpravaPridani? = null
) {
    /** Obnova selhala, ale v databázi jsou starší data, která se dál zobrazují. */
    val zobrazujeStaraData: Boolean
        get() = chyba != null && mesta.any { it.pocasi != null }
}
