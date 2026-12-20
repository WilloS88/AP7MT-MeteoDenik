package cz.utb.meteodenik.ui.mesta

import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import cz.utb.meteodenik.R
import cz.utb.meteodenik.sdileni.CsvExport
import kotlinx.coroutines.launch
import java.io.IOException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeznamMestObrazovka(
    onMestoKliknuto: (Int) -> Unit,
    viewModel: MestaViewModel = hiltViewModel()
) {
    val stav by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val titulekVyberu = stringResource(R.string.export_vyber_aplikace)
    val chybaExportu = stringResource(R.string.export_chyba)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.mesta_titulek)) },
                actions = {
                    // Cvičení 10.1: CSV se zapíše na IO vlákně (uvnitř vytvorCsv), teprve pak
                    // se otevře share sheet. Context jde jen do volání, ViewModel ho nedrží.
                    IconButton(
                        onClick = {
                            scope.launch {
                                try {
                                    val uri = CsvExport.vytvorCsv(context, stav.mesta)
                                    context.startActivity(
                                        Intent.createChooser(CsvExport.sdilejIntent(uri), titulekVyberu)
                                    )
                                } catch (e: IOException) {
                                    Log.w("CsvExport", "Zápis CSV selhal", e)
                                    Toast.makeText(context, chybaExportu, Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        enabled = stav.mesta.isNotEmpty()
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sdilet),
                            contentDescription = stringResource(R.string.export_sdilet_popis)
                        )
                    }
                    TextButton(onClick = { viewModel.obnov() }) {
                        Text(stringResource(R.string.akce_obnovit))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { insety ->
        Column(modifier = Modifier.padding(insety)) {
            HistorieSekce()
            StavUlohySekce(nazevMesta = stav.mesta.firstOrNull()?.mesto?.nazev)
            ProviderSekce()
            SeznamMestObsah(
                stav = stav,
                onZkusitZnovu = { viewModel.obnov() },
                onNazevZmenen = viewModel::zmenNazevNovehoMesta,
                onPridat = viewModel::pridejMesto,
                onSmazat = viewModel::smazMesto,
                onMestoKliknuto = { id ->
                    viewModel.vyberMesto(id)
                    onMestoKliknuto(id)
                }
            )
        }
    }
}
