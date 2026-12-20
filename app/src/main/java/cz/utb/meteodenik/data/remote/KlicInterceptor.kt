package cz.utb.meteodenik.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Cvičení 13.2: přidá ke každému požadavku hlavičku s klíčem k API.
 *
 * Bezplatné Open-Meteo klíč nevyžaduje. Interceptor tu zastupuje placené API a ukazuje, kudy
 * klíč z BuildConfig putuje. Hlavička má vlastní jméno: standardní „X-Api-Key“ Open-Meteo
 * pozná, přesměruje požadavek na placené API a smyšlený klíč odmítne (400 „The supplied API
 * key is invalid“). Neznámou hlavičku ignoruje. Prázdný klíč (projekt naklonovaný
 * bez local.properties) se neposílá.
 */
class KlicInterceptor(private val klic: String) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val pozadavek = chain.request()
        if (klic.isBlank()) return chain.proceed(pozadavek)
        return chain.proceed(pozadavek.newBuilder().header(HLAVICKA, klic).build())
    }

    companion object {
        const val HLAVICKA = "X-MeteoDenik-Klic"
    }
}
