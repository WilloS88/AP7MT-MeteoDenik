package cz.utb.meteodenik.data

import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import kotlin.random.Random

/**
 * Simulace pomalé knihovny třetí strany, kterou nemůžeme přepsat.
 *
 * `Thread.sleep` zůstává, blokuje ale jen vlákno z IO poolu. Funkce si
 * vlákno přepíná sama, takže je main-safe a volat ji jde odkudkoli.
 */
class HistorieZdroj @Inject constructor(
    @Named("io") private val ioDispatcher: CoroutineDispatcher
) {

    suspend fun tydenniHistorie(nazevMesta: String): List<Double> = withContext(ioDispatcher) {
        Log.d(TAG, "tydenniHistorie($nazevMesta) zacatek: ${Thread.currentThread().name}")
        Thread.sleep(2000)
        if (Random.nextInt(4) == 0) error("Historie není k dispozici")
        val hodnoty = List(7) { Random.nextDouble(-5.0, 28.0) }
        Log.d(TAG, "tydenniHistorie($nazevMesta) konec: ${Thread.currentThread().name}")
        hodnoty
    }

    private companion object {
        const val TAG = "Historie"
    }
}
