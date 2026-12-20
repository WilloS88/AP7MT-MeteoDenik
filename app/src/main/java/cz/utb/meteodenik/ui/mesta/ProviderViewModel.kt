package cz.utb.meteodenik.ui.mesta

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.utb.meteodenik.sdileni.MestaProviderKlient
import cz.utb.meteodenik.sdileni.MestoZProvideru
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProviderUiState(
    val nacitaSe: Boolean = false,
    val mesta: List<MestoZProvideru>? = null,
    val chyba: String? = null
)

/** Cvičení 10.2: tři dotazy na MestaProvider. Context ani ContentResolver sem nejdou. */
@HiltViewModel
class ProviderViewModel @Inject constructor(
    private val klient: MestaProviderKlient
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProviderUiState())
    val uiState: StateFlow<ProviderUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { klient.zalogujTypy() }
    }

    fun nactiVsechna() = nacti { klient.vsechna() }

    fun nactiMesto(id: Long = 2) = nacti { klient.mesto(id) }

    fun nactiNeznamouCestu() = nacti { klient.neznamaCesta() }

    private fun nacti(dotaz: suspend () -> List<MestoZProvideru>) {
        viewModelScope.launch {
            _uiState.update { it.copy(nacitaSe = true) }
            try {
                val mesta = dotaz()
                _uiState.update { ProviderUiState(mesta = mesta) }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(nacitaSe = false) }
                throw e
            } catch (e: IllegalArgumentException) {
                // Provider tak hlásí neznámé URI; text výjimky ukážeme, jak je.
                Log.d(TAG, "dotaz selhal: ${e.message}")
                _uiState.update { ProviderUiState(chyba = e.message) }
            }
        }
    }

    private companion object {
        const val TAG = "MestaProvider"
    }
}
