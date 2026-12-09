package cz.utb.meteodenik.ui.mesta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkManager
import cz.utb.meteodenik.R
import cz.utb.meteodenik.prace.Planovac

/**
 * Tlačítka pro naplánování historie a stav unikátní úlohy z WorkManageru.
 * Context se bere z LocalContext tady v UI, do ViewModelu se nepředává.
 */
@Composable
fun StavUlohySekce(
    nazevMesta: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val workManager = remember(context) { WorkManager.getInstance(context) }
    val infa by workManager
        .getWorkInfosForUniqueWorkFlow(Planovac.JMENO_HISTORIE)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val stavText = infa.firstOrNull()?.state?.name
        ?: stringResource(R.string.uloha_nenaplanovano)

    Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { nazevMesta?.let { Planovac.naplanujHistorii(context, it) } },
                enabled = nazevMesta != null
            ) { Text(stringResource(R.string.uloha_naplanovat)) }
            OutlinedButton(
                onClick = { nazevMesta?.let { Planovac.historieHned(context, it) } },
                enabled = nazevMesta != null
            ) { Text(stringResource(R.string.uloha_hned)) }
            OutlinedButton(onClick = { Planovac.zrusHistorii(context) }) {
                Text(stringResource(R.string.uloha_zrusit))
            }
        }
        Text(
            text = stringResource(R.string.uloha_stav, stavText),
            style = MaterialTheme.typography.bodySmall
        )
    }
}
