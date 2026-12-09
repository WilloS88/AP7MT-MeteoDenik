package cz.utb.meteodenik.ui.mesta

data class HistorieUiState(
    val nacitaSe: Boolean = false,
    val hodnoty: List<Double> = emptyList(),
    val chyba: String? = null
)
