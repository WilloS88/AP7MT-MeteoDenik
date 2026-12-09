package cz.utb.meteodenik.ui.mesta

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.meteodenik.data.HistorieZdroj
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Samostatný ViewModel, aby se neměnil konstruktor [MestaViewModel].
 */
@HiltViewModel
class HistorieViewModel @Inject constructor(
    private val zdroj: HistorieZdroj
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistorieUiState())
    val uiState: StateFlow<HistorieUiState> = _uiState.asStateFlow()

    fun nactiHistorii(nazevMesta: String = "Zlín") {
        viewModelScope.launch {
            _uiState.update { it.copy(nacitaSe = true, chyba = null) }
            Log.d(TAG, "nactiHistorii pred volanim zdroje: ${Thread.currentThread().name}")
            try {
                val hodnoty = zdroj.tydenniHistorie(nazevMesta)
                Log.d(TAG, "nactiHistorii po navratu: ${Thread.currentThread().name}")
                _uiState.update { it.copy(nacitaSe = false, hodnoty = hodnoty) }
            } catch (e: CancellationException) {
                // Zrušení musí jít dál, jinak by se strukturovaná souběžnost rozbila.
                Log.d(TAG, "nactiHistorii zrusena: ${e.message}")
                _uiState.update { it.copy(nacitaSe = false) }
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "nactiHistorii chyba: ${e.message}")
                _uiState.update {
                    it.copy(nacitaSe = false, hodnoty = emptyList(), chyba = e.message)
                }
            }
        }
    }

    private companion object {
        const val TAG = "Historie"
    }
}
