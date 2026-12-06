package cz.utb.meteodenik.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cz.utb.meteodenik.data.DuvodSelhani
import cz.utb.meteodenik.data.MeteoRepository
import cz.utb.meteodenik.model.Mesto
import cz.utb.meteodenik.model.MeteoZaznam
import cz.utb.meteodenik.navigace.Detail
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailUiState(
    val mesto: Mesto? = null,
    val mestoNacteno: Boolean = false,
    val pocasi: MeteoZaznam? = null,
    val nacitaSe: Boolean = false,
    val chyba: DuvodSelhani? = null
) {
    /** Obnova selhala, ale zobrazujeme poslední měření uložené v databázi. */
    val zobrazujeStaraData: Boolean get() = chyba != null && pocasi != null
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: MeteoRepository
) : ViewModel() {

    private val argumenty: Detail = savedStateHandle.toRoute()

    private data class StavAkci(
        val nacitaSe: Boolean = false,
        val chyba: DuvodSelhani? = null
    )

    private val stavAkci = MutableStateFlow(StavAkci())

    val uiState: StateFlow<DetailUiState> = combine(
        repository.sledujMesto(argumenty.mestoId),
        stavAkci
    ) { radek, akce ->
        DetailUiState(
            mesto = radek?.mesto,
            mestoNacteno = true,
            pocasi = radek?.pocasi,
            nacitaSe = akce.nacitaSe,
            chyba = akce.chyba
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DetailUiState()
    )

    init {
        obnov()
    }

    fun obnov() {
        if (stavAkci.value.nacitaSe) return
        viewModelScope.launch {
            stavAkci.update { it.copy(nacitaSe = true, chyba = null) }
            val chyba = repository.obnovPocasiMesta(argumenty.mestoId)
            stavAkci.update { it.copy(nacitaSe = false, chyba = chyba) }
        }
    }
}
