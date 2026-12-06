package cz.utb.meteodenik.model

/** Město a jeho poslední uložené měření (null, dokud se žádné nepodařilo stáhnout). */
data class MestoSPocasim(
    val mesto: Mesto,
    val pocasi: MeteoZaznam? = null
)
