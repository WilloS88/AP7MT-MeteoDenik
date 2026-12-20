package cz.utb.meteodenik.data.local

import androidx.room.ColumnInfo

/** Výsledek dotazu pro MestaProvider (ne tabulka): město a teplota z posledního měření. */
data class MestoProProvider(
    val id: Long,
    val nazev: String,
    val sirka: Double,
    val delka: Double,
    @ColumnInfo(name = "teplota")
    val teplota: Double?
)
