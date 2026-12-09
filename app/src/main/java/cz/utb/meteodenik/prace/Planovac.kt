package cz.utb.meteodenik.prace

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/** Jediné místo, kde se plánuje práce na pozadí. Context dostává z UI, ne z ViewModelu. */
object Planovac {

    const val JMENO_HISTORIE = "historie-aktualizace"
    const val ZNACKA = "meteo"

    private val podminky = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .setRequiresBatteryNotLow(true)
        .build()

    /**
     * Unikátní periodická úloha. UPDATE znamená, že nové naplánování přepíše
     * parametry existující úlohy, místo aby vznikla druhá.
     */
    fun naplanujHistorii(context: Context, mesto: String) {
        val pozadavek = PeriodicWorkRequestBuilder<HistorieWorker>(15, TimeUnit.MINUTES)
            .setConstraints(podminky)
            .setInputData(workDataOf(HistorieWorker.KLIC_MESTO to mesto))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(ZNACKA)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            JMENO_HISTORIE,
            ExistingPeriodicWorkPolicy.UPDATE,
            pozadavek
        )
    }

    /** Jednorázové spuštění se stejnými podmínkami, na zkoušku. */
    fun historieHned(context: Context, mesto: String) {
        val pozadavek = OneTimeWorkRequestBuilder<HistorieWorker>()
            .setConstraints(podminky)
            .setInputData(workDataOf(HistorieWorker.KLIC_MESTO to mesto))
            .addTag(ZNACKA)
            .build()
        WorkManager.getInstance(context).enqueue(pozadavek)
    }

    fun zrusHistorii(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(JMENO_HISTORIE)
    }
}
