# Cvičení 9.2 – důkaz periodické úlohy

Emulátor Pixel 8, API 36. `HistorieWorker` (`CoroutineWorker` s `@HiltWorker`) dostává
`HistorieZdroj` z 9.1 konstruktorem. `Planovac.naplanujHistorii` plánuje unikátní periodickou
úlohu `historie-aktualizace`: 15 min, `ExistingPeriodicWorkPolicy.UPDATE`, síť `CONNECTED`,
baterie není slabá, značka `meteo`, exponenciální backoff od 30 s.

## Background Task Inspector

Snímek panelu Task Details: `9-2-task-details.png`. Řádek `HistorieWorker` ve stavu
Enqueued, značka `meteo`, v Execution podmínky síť a baterie.

## Stav v UI

Pod tlačítky **Naplánovat historii / Hned / Zrušit** je text „Stav úlohy: …“ z
`getWorkInfosForUniqueWorkFlow("historie-aktualizace")`. Po naplánování `ENQUEUED`,
během běhu `RUNNING`, po doběhnutí zase `ENQUEUED` (periodická úloha čeká na další okno).

## JobScheduler (`adb shell "dumpsys jobscheduler | grep -A 8 cz.utb.meteodenik"`)

```
JOB androidx.work.systemjobscheduler:u0a217/0 ... SystemJobService
  Requires: charging=false batteryNotLow=true deviceIdle=false
  Network type: NetworkRequest [ NONE id=0, [ Capabilities: INTERNET&TRUSTED&VALIDATED ... ] ]
  Backoff: policy=1 initial=+30s0ms
Required constraints: BATTERY_NOT_LOW TIMING_DELAY CONNECTIVITY FLEXIBILITY
```

## Vynucené spuštění a Logcat

`adb shell cmd jobscheduler run -f -n androidx.work.systemjobscheduler cz.utb.meteodenik 0`
spuštěné hned po prvním běhu WorkManager odložil, protože periodická úloha v aktuálním
15minutovém okně už jednou proběhla:

```
D/WM-WorkerWrapper: Delaying execution for cz.utb.meteodenik.prace.HistorieWorker because it is being executed before schedule.
```

Proto jsem úlohu zrušil a naplánoval znovu. První běh periodické úlohy (`adb logcat -s HistorieWorker Historie WM-WorkerWrapper`):

```
17:37:54.078 D/WM-WorkerWrapper: Starting work for cz.utb.meteodenik.prace.HistorieWorker
17:37:54.079 D/HistorieWorker: doWork(Zlín), pokus 1: DefaultDispatcher-worker-3
17:37:54.080 D/Historie: tydenniHistorie(Zlín) zacatek: DefaultDispatcher-worker-3
17:37:56.080 D/Historie: tydenniHistorie(Zlín) konec: DefaultDispatcher-worker-3
17:37:56.081 I/HistorieWorker: Aktualizováno Zlín: 7 dnů, průměr 12,6 °C
17:37:56.084 I/WM-WorkerWrapper: Worker result SUCCESS for Work [ id=b9eaa536-…, tags={ cz.utb.meteodenik.prace.HistorieWorker,meteo } ]
```

## Chyba a opakování (tlačítko Hned)

```
17:38:26.121 D/HistorieWorker: doWork(Zlín), pokus 1: DefaultDispatcher-worker-3
17:38:28.125 W/HistorieWorker: Pokus 1 selhal: Historie není k dispozici
17:38:28.127 I/WM-WorkerWrapper: Worker result RETRY for Work [ id=a6423a21-…, tags={ …HistorieWorker,meteo } ]
17:38:58.138 D/HistorieWorker: doWork(Zlín), pokus 2: DefaultDispatcher-worker-3
17:39:00.140 I/HistorieWorker: Aktualizováno Zlín: 7 dnů, průměr 11,4 °C
17:39:00.143 I/WM-WorkerWrapper: Worker result SUCCESS for Work [ id=a6423a21-…, tags={ …HistorieWorker,meteo } ]
```

Po prvním selhání `Result.retry()`, další pokus přesně po 30 s backoffu. Kdyby selhaly
i pokusy 2–4 (`runAttemptCount` dosáhne 3), worker vrátí `Result.failure()` s klíčem `chyba`.
