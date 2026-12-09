package cz.utb.meteodenik.prace

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import cz.utb.meteodenik.data.HistorieZdroj
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException

/**
 * Periodicky stáhne týdenní historii jednoho města. Běží i se zavřenou aplikací,
 * WorkManager ho spouští podle podmínek z [Planovac].
 */
@HiltWorker
class HistorieWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted parametry: WorkerParameters,
    private val zdroj: HistorieZdroj
) : CoroutineWorker(context, parametry) {

    override suspend fun doWork(): Result {
        val mesto = inputData.getString(KLIC_MESTO)
            ?: return Result.failure(workDataOf(KLIC_CHYBA to "Chybí název města"))

        Log.d(TAG, "doWork($mesto), pokus ${runAttemptCount + 1}: ${Thread.currentThread().name}")
        return try {
            val hodnoty = zdroj.tydenniHistorie(mesto)
            val prumer = hodnoty.average()
            Log.i(TAG, "Aktualizováno $mesto: ${hodnoty.size} dnů, průměr %.1f °C".format(prumer))
            Result.success(workDataOf(KLIC_POCET_DNU to hodnoty.size, KLIC_PRUMER to prumer))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Pokus ${runAttemptCount + 1} selhal: ${e.message}")
            if (runAttemptCount < MAX_OPAKOVANI) Result.retry()
            else Result.failure(workDataOf(KLIC_CHYBA to e.message))
        }
    }

    companion object {
        const val TAG = "HistorieWorker"
        const val MAX_OPAKOVANI = 3
        const val KLIC_MESTO = "mesto"
        const val KLIC_POCET_DNU = "pocetDnu"
        const val KLIC_PRUMER = "prumer"
        const val KLIC_CHYBA = "chyba"
    }
}
