package cz.utb.meteodenik.data.local

import androidx.room.Embedded
import androidx.room.Relation
import cz.utb.meteodenik.model.MestoSPocasim

/** Výsledek dotazu (ne tabulka): město a všechna jeho uložená měření. */
data class MestoSMerenimi(
    @Embedded
    val mesto: MestoEntity,
    @Relation(parentColumn = "id", entityColumn = "mesto_id")
    val mereni: List<ZaznamEntity>
)

internal fun MestoSMerenimi.toDomain(): MestoSPocasim = MestoSPocasim(
    mesto = mesto.toDomain(),
    pocasi = mereni.maxByOrNull { it.zmerenoV }?.toDomain()
)
