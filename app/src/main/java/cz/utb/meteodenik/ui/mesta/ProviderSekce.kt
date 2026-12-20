package cz.utb.meteodenik.ui.mesta

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.utb.meteodenik.R
import cz.utb.meteodenik.sdileni.MestoZProvideru

/** Cvičení 10.2: tři tlačítka a pod nimi výsledek dotazu na MestaProvider. */
@Composable
fun ProviderSekce(
    modifier: Modifier = Modifier,
    viewModel: ProviderViewModel = hiltViewModel()
) {
    val stav by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TlacitkoDotazu(R.string.provider_vsechna, !stav.nacitaSe, viewModel::nactiVsechna)
            TlacitkoDotazu(R.string.provider_mesto_2, !stav.nacitaSe) { viewModel.nactiMesto() }
            TlacitkoDotazu(R.string.provider_neznama, !stav.nacitaSe, viewModel::nactiNeznamouCestu)
        }
        val mesta = stav.mesta
        when {
            stav.chyba != null -> Text(
                text = stav.chyba!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
            mesta == null -> Unit
            mesta.isEmpty() -> Text(
                text = stringResource(R.string.provider_prazdno),
                style = MaterialTheme.typography.bodySmall
            )
            else -> Text(
                text = mesta.map { radek(it) }.joinToString("\n"),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun RowScope.TlacitkoDotazu(
    @StringRes text: Int,
    povoleno: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = povoleno,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        modifier = Modifier.weight(1f)
    ) {
        Text(stringResource(text), textAlign = TextAlign.Center)
    }
}

@Composable
private fun radek(mesto: MestoZProvideru): String =
    if (mesto.teplota != null) {
        stringResource(R.string.provider_radek, mesto.id, mesto.nazev, mesto.teplota)
    } else {
        stringResource(R.string.provider_radek_bez_mereni, mesto.id, mesto.nazev)
    }
