package cz.utb.meteodenik.data.remote

import cz.utb.meteodenik.data.remote.dto.GeoMistoDto
import cz.utb.meteodenik.data.remote.dto.PredpovedDto
import cz.utb.meteodenik.model.MeteoZaznam
import cz.utb.meteodenik.model.NalezeneMesto
import cz.utb.meteodenik.model.StavPocasi
import kotlinx.serialization.SerializationException
import java.time.LocalDateTime

// Audit, bod 10: data ze sítě se před zápisem do databáze kontrolují na rozsah.
// Meze jsou s rezervou nad světovými rekordy (−89,2 °C, 56,7 °C, vítr 408 km/h).
private val ROZSAH_TEPLOTY_C = -100.0..70.0
private val ROZSAH_VLHKOSTI = 0..100
private val ROZSAH_VETRU_KMH = 0.0..500.0
private val ROZSAH_SIRKY = -90.0..90.0
private val ROZSAH_DELKY = -180.0..180.0
private const val MAX_DELKA_NAZVU = 100

/**
 * Odpověď se dala přečíst, ale hodnoty v ní nedávají smysl. Dědí ze SerializationException,
 * takže ji bezpecneVolani převede na DuvodSelhani.NEPLATNA_ODPOVED a nic se neuloží.
 */
class NesmyslnaOdpovedException(zprava: String) : SerializationException(zprava)

private inline fun over(podminka: Boolean, popis: () -> String) {
    if (!podminka) throw NesmyslnaOdpovedException("Hodnota mimo rozsah: ${popis()}")
}

internal fun PredpovedDto.toDomain(): MeteoZaznam {
    // NaN ani nekonečno v žádném rozsahu neleží, takže `in` odmítne i je.
    over(current.teplotaC in ROZSAH_TEPLOTY_C) { "teplota ${current.teplotaC} °C" }
    over(current.vlhkostProcent in ROZSAH_VLHKOSTI) { "vlhkost ${current.vlhkostProcent} %" }
    over(current.rychlostVetruKmH in ROZSAH_VETRU_KMH) { "vítr ${current.rychlostVetruKmH} km/h" }
    return MeteoZaznam(
        cas = LocalDateTime.parse(current.time),
        teplotaC = current.teplotaC,
        vlhkostProcent = current.vlhkostProcent,
        rychlostVetruKmH = current.rychlostVetruKmH,
        stav = wmoNaStav(current.kodPocasi)
    )
}

/** Výsledek geokódování s prázdným či přehnaně dlouhým názvem nebo nesmyslnými souřadnicemi zahodíme. */
internal fun GeoMistoDto.toDomainNeboNull(): NalezeneMesto? {
    val nazev = name.trim()
    val platne = nazev.isNotEmpty() && nazev.length <= MAX_DELKA_NAZVU &&
        latitude in ROZSAH_SIRKY && longitude in ROZSAH_DELKY
    return if (platne) copy(name = nazev).toDomain() else null
}

private fun GeoMistoDto.toDomain(): NalezeneMesto = NalezeneMesto(
    nazev = name,
    kraj = admin1,
    stat = country,
    sirka = latitude,
    delka = longitude
)

private fun wmoNaStav(kod: Int): StavPocasi = when (kod) {
    0 -> StavPocasi.JASNO
    1, 2 -> StavPocasi.POLOJASNO
    3 -> StavPocasi.ZATAZENO
    45, 48 -> StavPocasi.MLHA
    51, 53, 55, 56, 57 -> StavPocasi.MRHOLENI
    61, 63, 65, 66, 67 -> StavPocasi.DEST
    71, 73, 75, 77 -> StavPocasi.SNEZENI
    80, 81, 82, 85, 86 -> StavPocasi.PREHANKY
    95, 96, 99 -> StavPocasi.BOURKA
    else -> StavPocasi.NEZNAMY
}
