# Cvičení 9.1 – důkaz main-safe načtení

Emulátor Pixel 8, API 36, 11 měst v seznamu. `HistorieZdroj.tydenniHistorie()` dál volá
`Thread.sleep(2000)`, ale uvnitř `withContext(ioDispatcher)`, kde `ioDispatcher` je
`Dispatchers.IO` injektovaný přes Hilt jako `@Named("io")`.

## Scroll během načítání

Po klepnutí na **Načti historii** tlačítko zešedne a vedle se točí indikátor. Během
dvou sekund načítání jde seznamem měst normálně scrollovat, UI nezamrzne. Po 2 s se
místo indikátoru objeví sedm hodnot, v jednom případě ze čtyř text
`Chyba: Historie není k dispozici`, a tlačítko je zase aktivní.

## Logcat – jména vláken (`adb logcat -s Historie:D`)

Úspěch:

```
15:42:04.866 D/Historie: nactiHistorii pred volanim zdroje: main
15:42:04.868 D/Historie: tydenniHistorie(Zlín) zacatek: DefaultDispatcher-worker-2
15:42:06.868 D/Historie: tydenniHistorie(Zlín) konec: DefaultDispatcher-worker-2
15:42:06.869 D/Historie: nactiHistorii po navratu: main
```

Chyba:

```
15:35:49.377 D/Historie: nactiHistorii pred volanim zdroje: main
15:35:49.378 D/Historie: tydenniHistorie(Zlín) zacatek: DefaultDispatcher-worker-2
15:35:51.380 D/Historie: nactiHistorii chyba: Historie není k dispozici
```

ViewModel běží na `main`, blokující spánek na vlákně z IO poolu, výsledek se do stavu
zapisuje zase na `main`.

## Zrušení (Don't keep activities)

Vývojářské možnosti → *Don't keep activities* zapnuto, klepnutí na **Načti historii**
a hned Domů. Aktivita i `HistorieViewModel` zaniknou, `viewModelScope` se zruší:

```
15:41:21.112 D/Historie: nactiHistorii pred volanim zdroje: main
15:41:21.114 D/Historie: tydenniHistorie(Zlín) zacatek: DefaultDispatcher-worker-2
15:41:23.116 D/Historie: tydenniHistorie(Zlín) konec: DefaultDispatcher-worker-2
15:41:23.117 D/Historie: nactiHistorii zrusena: Job was cancelled
```

`Thread.sleep` zrušení nevnímá, takže blok na workeru doběhne. `withContext` ale při
návratu zjistí, že korutina je zrušená, a vyhodí `CancellationException`. Ta se chytá
jako první a posílá dál (`throw e`), obecný `catch (e: Exception)` ji nespolkne.
Po návratu do aplikace je tlačítko aktivní a indikátor nevisí.
