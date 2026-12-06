package cz.utb.meteodenik.ui.mesta

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import cz.utb.meteodenik.R
import cz.utb.meteodenik.data.DuvodSelhani

/** Pruh s důvodem, proč obnova selhala, a tlačítkem pro nový pokus. */
@Composable
fun ChybaObnovy(
    chyba: DuvodSelhani,
    zobrazujeStaraData: Boolean,
    onZkusitZnovu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(chyba.textProUzivatele()))
            if (zobrazujeStaraData) {
                Text(
                    text = stringResource(R.string.obnova_stara_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Button(onClick = onZkusitZnovu) {
            Text(stringResource(R.string.akce_zkusit_znovu))
        }
    }
}
