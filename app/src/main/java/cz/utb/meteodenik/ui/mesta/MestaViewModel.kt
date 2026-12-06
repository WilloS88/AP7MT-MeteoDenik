package cz.utb.meteodenik.ui.mesta

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.meteodenik.data.DuvodSelhani
import cz.utb.meteodenik.data.MeteoRepository
import cz.utb.meteodenik.data.VysledekSite
import cz.utb.meteodenik.model.Mesto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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

    /** Stav akcí, který v databázi není: obnova, výběr a formulář pro přidání. */
    private data class StavAkci(
        val vybraneMestoId: Int? = null,
        val nacitaSe: Boolean = false,
        val chyba: DuvodSelhani? = null,
        val nazevNovehoMesta: String = "",
        val pridavaSe: Boolean = false,
        val zpravaPridani: ZpravaPridani? = null
    )

    private val stavAkci = MutableStateFlow(
        StavAkci(vybraneMestoId = savedStateHandle.get<Int>(KLIC_VYBRANE_MESTO))
    )

    /** Data jdou jen z databáze; síť je do ní pouze zapisuje přes obnov(). */
    val uiState: StateFlow<MestaUiState> = combine(
        repository.sledujMesta(),
        stavAkci
    ) { mesta, akce ->
        MestaUiState(
            mesta = mesta,
            mestaNactena = true,
            vybraneMestoId = akce.vybraneMestoId,
            nacitaSe = akce.nacitaSe,
            chyba = akce.chyba,
            nazevNovehoMesta = akce.nazevNovehoMesta,
            pridavaSe = akce.pridavaSe,
            zpravaPridani = akce.zpravaPridani
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MestaUiState()
    )

    init {
        obnov()
    }

    fun vyberMesto(id: Int) {
        savedStateHandle[KLIC_VYBRANE_MESTO] = id
        stavAkci.update { it.copy(vybraneMestoId = id) }
    }

    fun obnov() {
        if (stavAkci.value.nacitaSe) return
        viewModelScope.launch {
            stavAkci.update { it.copy(nacitaSe = true, chyba = null) }
            val chyba = repository.obnovPocasiVsech()
            stavAkci.update { it.copy(nacitaSe = false, chyba = chyba) }
        }
    }

    fun zmenNazevNovehoMesta(nazev: String) {
        stavAkci.update { it.copy(nazevNovehoMesta = nazev, zpravaPridani = null) }
    }

    fun pridejMesto() {
        val dotaz = stavAkci.value.nazevNovehoMesta.trim()
        if (dotaz.isEmpty() || stavAkci.value.pridavaSe) return
        viewModelScope.launch {
            stavAkci.update { it.copy(pridavaSe = true, zpravaPridani = null) }
            var noveId: Int? = null
            val zprava = when (val vysledek = repository.najdiMesta(dotaz)) {
                is VysledekSite.Selhani -> ZpravaPridani.ChybaSite(vysledek.duvod)
                is VysledekSite.Uspech -> {
                    val nalezene = vysledek.data.firstOrNull()
                    if (nalezene == null) {
                        ZpravaPridani.Nenalezeno
                    } else {
                        noveId = repository.pridejMesto(nalezene)
                        if (noveId == null) ZpravaPridani.Duplikat else null
                    }
                }
            }
            stavAkci.update {
                it.copy(
                    pridavaSe = false,
                    zpravaPridani = zprava,
                    nazevNovehoMesta = if (zprava == null) "" else it.nazevNovehoMesta
                )
            }
            // Město je v seznamu hned; počasí se do databáze dopíše, jakmile ho stáhneme.
            noveId?.let { id ->
                val chyba = repository.obnovPocasiMesta(id)
                if (chyba != null) stavAkci.update { it.copy(chyba = chyba) }
            }
        }
    }

    fun smazMesto(mesto: Mesto) {
        viewModelScope.launch {
            repository.smazMesto(mesto)
            if (stavAkci.value.vybraneMestoId == mesto.id) {
                savedStateHandle.remove<Int>(KLIC_VYBRANE_MESTO)
                stavAkci.update { it.copy(vybraneMestoId = null) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        Log.d("Stav", "onCleared")
    }
}
