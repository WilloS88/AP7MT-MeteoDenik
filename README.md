# MeteoDeník

MeteoDeník je deník počasí pro Android: uživatel si uloží města, která ho zajímají, a aplikace k nim stahuje aktuální teplotu, vlhkost, vítr a stav počasí. Je pro každého, kdo chce mít počasí svých míst na jednom místě a vidět poslední známá data i bez připojení k internetu. Data poskytuje bezplatné API [Open-Meteo](https://open-meteo.com/) (předpověď a geokódování názvů měst), ukládají se do lokální databáze a aplikace volitelně využívá přibližnou polohu zařízení.

Cvičební projekt předmětu Mobilní technologie (AP7MT), UTB ve Zlíně.

<img src="docs/readme/seznam-mest.png" alt="Obrazovka Moje města se Zlínem a Brnem" width="300">

## Co aplikace umí

- **Seznam měst:** přidání města podle názvu (geokódování přes Open-Meteo), kontrola duplicit, mazání, ruční obnovení počasí.
- **Detail města:** teplota, vlhkost, rychlost větru, stav počasí a čas měření.
- **Offline režim:** měření se ukládají do databáze Room; bez sítě se zobrazí poslední uložená data a srozumitelná hláška podle druhu chyby (bez připojení, server neodpovídá, příliš mnoho dotazů, chyba serveru, neplatná odpověď …).
- **Práce na pozadí:** periodická úloha WorkManageru (každých 15 minut, jen se sítí, s opakováním při chybě), stav úlohy je vidět v UI.
- **Export a sdílení:** seznam měst jako CSV (UTF-8 s BOM) přes FileProvider a systémový share sheet.
- **ContentProvider:** `MestaProvider` zpřístupňuje města přes `ContentResolver` (`exported="false"`, jen pro vlastní aplikaci).
- **Oprávnění k poloze:** karta s celým tokem žádosti, vysvětlení i odkazu do Nastavení po trvalém odmítnutí.
- **Lokalizace:** čeština a angličtina, všechny texty ve `strings.xml`.

## Technologie

| Oblast | Knihovna / nástroj | Verze |
|---|---|---|
| Jazyk | Kotlin | 2.4.10 |
| Build | Android Gradle Plugin / Gradle | 9.3.0 / 9.6.0 |
| UI | Jetpack Compose (BOM), Material 3 | 2026.08.00 |
| Navigace | Navigation Compose (typované cesty) | 2.10.0 |
| Architektura | ViewModel + StateFlow (Lifecycle) | 2.11.0 |
| Závislosti | Hilt / androidx.hilt | 2.60.1 / 1.4.0 |
| Databáze | Room (KSP) | 2.8.4 |
| Síť | Retrofit + OkHttp + kotlinx.serialization | 3.0.0 / 5.4.0 / 1.11.0 |
| Pozadí | WorkManager (Hilt Worker) | 2.11.2 |

Architektura je vrstvená: Compose obrazovky → ViewModely → `MeteoRepository` → Room a Retrofit. Síťová volání obaluje `bezpecneVolani`, které výjimky převádí na `VysledekSite` s konkrétním důvodem selhání.

## Platforma a minSdk

| | Hodnota | Android |
|---|---|---|
| `minSdk` | 26 | 8.0 Oreo |
| `targetSdk` | 36 | 16 |
| `compileSdk` | 37 | |

Aplikace je určená pro telefony s Androidem 8.0 a novějším. Podle průvodce *Help me choose* v Android Studiu tím pokryjeme naprostou většinu aktivních zařízení a nepřicházíme o nic podstatného. API 26 navíc přináší `java.time` bez desugaringu (čas měření z Open-Meteo), notifikační kanály a adaptivní ikony. `targetSdk 36` znamená, že se systém k aplikaci chová podle pravidel Androidu 16: oprávnění k poloze se žádá za běhu, nešifrovaný HTTP je zakázaný a platí aktuální omezení práce na pozadí, se kterými počítá WorkManager. Za nižší minSdk platíme zbytkovým rizikem task hijackingu na Androidu 8–10 (viz [AUDIT.md](AUDIT.md), bod 11).

## Proč nativní Android

Rozhodlo, co musí aplikace dělat mimo vlastní obrazovku. MeteoDeník stahuje data pravidelně na pozadí i se zavřenou aplikací (WorkManager), ukládá je do lokální databáze pro offline režim, sdílí soubory s jinými aplikacemi přes FileProvider, nabízí data přes ContentProvider a žádá o oprávnění k poloze. To všechno jsou služby systému Android. Nativní Kotlin k nim má přímý přístup a dokumentace kurzu i Googlu je popisuje právě pro něj. Webová aplikace (PWA) by spolehlivou periodickou práci na pozadí ani ContentProvider nenabídla a bez sítě by byla jen tak dobrá jako cache prohlížeče.

Zamítnutou cestou byl multiplatformní framework (Flutter nebo Kotlin Multiplatform s Compose Multiplatform). Jeho hlavní přínos, jeden kód pro Android i iOS, tu nemá využití: zadání je jen pro Android a iOS zařízení k testování nemáme. Úlohy na pozadí, oprávnění a sdílení souborů by se navíc stejně psaly zvlášť pro každou platformu přes pluginy nebo `expect/actual`, takže by přibyla vrstva navíc bez úspory práce.

Opačně bych se rozhodl, kdyby se změnily požadavky. Kdyby aplikace musela vyjít zároveň na iOS a tým měl jen jednoho vývojáře, vyplatil by se Kotlin Multiplatform: síťová vrstva, mapování dat a databáze by se sdílely a nativní by zůstalo jen UI a práce na pozadí. Kdyby šlo jen o zobrazení aktuální předpovědi bez offline historie, úloh na pozadí a oprávnění, stačila by responzivní webová stránka bez instalace.

## Jak sestavit a spustit

Potřebujete Android Studio (aktuální stabilní verze, obsahuje JDK 17+) a v SDK Manageru SDK Platform 37 a obraz emulátoru s API 36 (např. Pixel 8).

1. Naklonujte repozitář a otevřete složku v Android Studiu; Gradle Sync stáhne závislosti.
2. Studio samo vytvoří `local.properties` s cestou k SDK. Soubor je v `.gitignore` a do Gitu nepatří.
3. Volitelně do `local.properties` přidejte řádek `meteoApiKlic=…` (ukázka z cvičení 13.2, Open-Meteo klíč nepotřebuje). Bez něj se build sestaví s prázdným klíčem.
4. Spusťte konfiguraci **app** na emulátoru (Run ▶).

Z terminálu v kořeni projektu (na Windows `gradlew.bat` místo `./gradlew`):

```bash
./gradlew assembleDebug              # debug APK: app/build/outputs/apk/debug/
./gradlew installDebug               # instalace na připojený emulátor/telefon
./gradlew testDebugUnitTest          # unit testy
./gradlew connectedDebugAndroidTest  # instrumentované testy (běžící emulátor)
./gradlew assembleRelease            # release APK s R8
```

Release build je zatím podepsaný ladicím klíčem, aby šel nainstalovat na emulátor (cvičení 13.2). Vlastní podpisový klíč mimo repozitář přijde v lekci 14.

## Struktura projektu

```
app/src/main/java/cz/utb/meteodenik/
├── data/          repository, bezpecneVolani, VysledekSite
│   ├── local/     Room: entity, DAO, MeteoDatabaze
│   └── remote/    Retrofit API, DTO, mapování a validace odpovědí
├── di/            Hilt moduly (síť, databáze, dispatchery, repository)
├── model/         doménové třídy (Mesto, MeteoZaznam …)
├── navigace/      NavHost a typované destinace
├── prace/         HistorieWorker a Planovac (WorkManager)
├── sdileni/       CSV export, MestaProvider a jeho klient
└── ui/            Compose obrazovky (mesta/, detail/), karta polohy, motiv
```

Složka `cv04/` a soubory `Pokusy.kt`, `VizitkaKarta.kt`, `RozbityMestaSeznam.kt` a `ZaznamUlozenReceiver.kt` jsou cvičení z lekcí 04–07; běh aplikace nepoužívá.

## Dokumentace

- [AUDIT.md](AUDIT.md): bezpečnostní audit podle třinácti bodů lekce 13, opravy a klíč k API (cvičení 13.1 a 13.2).
- [docs/](docs/): doklady ke cvičením po lekcích (snímky, rozbory chyb, výpisy z Logcatu).
- [pitva-protokol.md](pitva-protokol.md): protokol z lekce 04.

## Autor

Roman Vilčák, UTB ve Zlíně.
