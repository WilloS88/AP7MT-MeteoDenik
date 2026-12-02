package cz.utb.meteodenik.ui.mesta

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.meteodenik.data.DuvodSelhani
import cz.utb.meteodenik.data.MeteoRepository
import cz.utb.meteodenik.data.VysledekSite
import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MeteoZaznam
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val KLIC_VYBRANE_MESTO = "vybraneMestoId"

@HiltViewModel
class MestaViewModel @Inject constructor(
    private val repository: MeteoRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    /** Stav, který nepochází z databáze: síť, výběr a formulář pro přidání. */
    private data class Ovladani(
        val vybraneMestoId: Int? = null,
        val nacitaSe: Boolean = false,
        val chyba: DuvodSelhani? = null,
        val nazevNovehoMesta: String = "",
        val pridavaSe: Boolean = false,
        val zpravaPridani: ZpravaPridani? = null
    )

    private val pocasi = MutableStateFlow<Map<Int, MeteoZaznam>>(emptyMap())
    private val ovladani = MutableStateFlow(
        Ovladani(vybraneMestoId = savedStateHandle.get<Int>(KLIC_VYBRANE_MESTO))
    )

    val uiState: StateFlow<MestaUiState> = combine(
        repository.sledujMesta(),
        pocasi,
        ovladani
    ) { mesta, pocasiPodleId, o ->
        MestaUiState(
            mesta = mesta.map { mesto -> MestoSPocasim(mesto, pocasiPodleId[mesto.id]) },
            mestaNactena = true,
            vybraneMestoId = o.vybraneMestoId,
            nacitaSe = o.nacitaSe,
            chyba = o.chyba,
            nazevNovehoMesta = o.nazevNovehoMesta,
            pridavaSe = o.pridavaSe,
            zpravaPridani = o.zpravaPridani
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MestaUiState()
    )

    init {
        // Každá změna tabulky (i nově přidané město) přijde sem sama.
        // Počasí dotáhneme jen městům, která ho ještě nemají.
        viewModelScope.launch {
            repository.sledujMesta().collect { mesta ->
                nactiPocasi(mesta.filter { mesto -> mesto.id !in pocasi.value }, vynutit = false)
            }
        }
    }

    fun vyberMesto(id: Int) {
        savedStateHandle[KLIC_VYBRANE_MESTO] = id
        ovladani.update { it.copy(vybraneMestoId = id) }
    }

    fun obnov(vynutit: Boolean = false) {
        viewModelScope.launch {
            nactiPocasi(repository.sledujMesta().first(), vynutit)
        }
    }

    fun zmenNazevNovehoMesta(nazev: String) {
        ovladani.update { it.copy(nazevNovehoMesta = nazev, zpravaPridani = null) }
    }

    fun pridejMesto() {
        val dotaz = ovladani.value.nazevNovehoMesta.trim()
        if (dotaz.isEmpty() || ovladani.value.pridavaSe) return
        viewModelScope.launch {
            ovladani.update { it.copy(pridavaSe = true, zpravaPridani = null) }
            val zprava = when (val vysledek = repository.najdiMesta(dotaz)) {
                is VysledekSite.Selhani -> ZpravaPridani.ChybaSite(vysledek.duvod)
                is VysledekSite.Uspech -> {
                    val nalezene = vysledek.data.firstOrNull()
                    when {
                        nalezene == null -> ZpravaPridani.Nenalezeno
                        repository.pridejMesto(nalezene) -> null
                        else -> ZpravaPridani.Duplikat
                    }
                }
            }
            ovladani.update {
                it.copy(
                    pridavaSe = false,
                    zpravaPridani = zprava,
                    nazevNovehoMesta = if (zprava == null) "" else it.nazevNovehoMesta
                )
            }
        }
    }

    fun smazMesto(mesto: Mesto) {
        viewModelScope.launch {
            repository.smazMesto(mesto)
            pocasi.update { it - mesto.id }
            if (ovladani.value.vybraneMestoId == mesto.id) {
                savedStateHandle.remove<Int>(KLIC_VYBRANE_MESTO)
                ovladani.update { it.copy(vybraneMestoId = null) }
            }
        }
    }

    private suspend fun nactiPocasi(mesta: List<Mesto>, vynutit: Boolean) {
        if (mesta.isEmpty()) return
        ovladani.update { it.copy(nacitaSe = true, chyba = null) }
        try {
            var prvniChyba: DuvodSelhani? = null
            for (mesto in mesta) {
                when (val vysledek = repository.aktualniPocasi(mesto, vynutit)) {
                    is VysledekSite.Uspech -> pocasi.update { it + (mesto.id to vysledek.data) }
                    is VysledekSite.Selhani -> if (prvniChyba == null) prvniChyba = vysledek.duvod
                }
            }
            ovladani.update { it.copy(chyba = prvniChyba) }
        } finally {
            ovladani.update { it.copy(nacitaSe = false) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        Log.d("Stav", "onCleared")
    }
}
