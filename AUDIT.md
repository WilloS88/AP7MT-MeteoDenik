# Bezpečnostní audit MeteoDeníku (cvičení 13.1)

Stav projektu po lekci 10, kontrolní seznam třinácti bodů z lekce 13 (koncept 5).
Merged Manifest je z release varianty (`app/build/intermediates/merged_manifest/release/…`).
Řádky souborů platí pro stav před opravami.

| # | Bod | Nález | Závažnost | Oprava | Stav |
|---|-----|-------|-----------|--------|------|
| 1 | Tajemství v kódu | `git grep -n -i -E "api[_-]?key\|secret\|password\|token\|Bearer "` nic nenašel. Open-Meteo žádný klíč nevyžaduje, v kódu není heslo ani token. | N/A | Až bude klíč potřeba, patří do `local.properties` + `buildConfigField` (cvičení 13.2). | ok |
| 2 | Tajemství v historii Gitu | `git log -p --all` s filtrem `api[_-]?key *=\|secret *=\|password *=` nic nenašel; `git log --oneline -- local.properties` je prázdný, `.gitignore` obsahuje `local.properties`. | N/A | – | ok |
| 3 | Exportovaná komponenta bez ochrany | `exported="true"` má jen `.MainActivity` (`AndroidManifest.xml:26`, LAUNCHER – vstupní bod). `MestaProvider` (`:57`) a `FileProvider` (`:40`) mají `false`; `adb shell content query` na `MestaProvider` končí `SecurityException`. Z knihoven mají `true` jen `SystemJobService` (chráněná `BIND_JOB_SERVICE`, smí jen systém) a `DiagnosticsReceiver` + `ProfileInstallReceiver` (chráněné `DUMP`, smí jen systém a adb). `InitializationProvider` a ostatní služby a receivery WorkManageru a Roomu mají `false`. `ZaznamUlozenReceiver.kt` z lekce 05 se nikde neregistruje. | N/A | – | ok |
| 4 | Intent redirection | `getParcelableExtra` se nepoužívá. Obě `startActivity` spouštějí vlastní intent (share sheet v `SeznamMestObrazovka.kt:55`, Nastavení v `PolohaKarta.kt:116`), žádný přijatý zvenčí. | N/A | – | ok |
| 5 | WebView s JavaScriptem | Netýká se – aplikace WebView nemá (hledání `WebView`, `javaScriptEnabled` bez výsledku). | N/A | – | ok |
| 6 | `addJavascriptInterface` | Netýká se – bez WebView, hledání bez výsledku. | N/A | – | ok |
| 7 | SQL injekce | `rawQuery`, `execSQL` ani `@RawQuery` se nepoužívají; dotazy Roomu mají parametry (`:id`). `MestaProvider.query()` a `delete()` parametr `selection` odmítnou (`MestaProvider.kt:67`, `:112`), do SQL se nikdy neskládá; jediný filtr je `/<id>` přes `ContentUris.parseId`. | N/A | – | ok |
| 8 | Osobní údaje a tokeny v logu | Síťový log (`HttpLoggingInterceptor`, `Level.BODY`) je jen v `if (BuildConfig.DEBUG)` (`SitModul.kt:42`). V release ale zůstávají `Log.d/i/w` s názvy měst a jmény vláken (`HistorieZdroj.kt:21`, `HistorieWorker.kt:29`, `ProviderViewModel.kt:53` …). Žádné tokeny ani souřadnice polohy uživatele. Do `inputData` Workeru jde jen název města (`Planovac.kt:32`), žádné tajemství. | nízká | Ladicí logy v release vypustit pravidlem R8 `-assumenosideeffects` pro `Log.d`. | odloženo |
| 9 | `debuggable="true"` v release | Merged Manifest release varianty `debuggable` nemá, ručně ho nenastavujeme; o hodnotě rozhoduje build type. | N/A | – | ok |
| 10 | Nevalidovaný vstup z intentů a sítě | Odpověď Open-Meteo se do databáze zapisuje bez kontroly rozsahu: `PredpovedDto.toDomain()` (`Mapovani.kt:10`) vezme jakoukoli teplotu, vlhkost i vítr (např. 9999 °C nebo vlhkost −5 %) a `GeoMistoDto.toDomain()` (`Mapovani.kt:18`) uloží město s prázdným nebo kilometrovým názvem a souřadnicemi mimo rozsah. Argument navigace `mestoId` je v pořádku – neexistující id ukáže „Město se nepodařilo najít“. `MestaProvider.insert()` vstup kontroluje (povinné sloupce, rozsah souřadnic). | střední | Kontrola rozsahu v mapování: nesmyslná předpověď → `NEPLATNA_ODPOVED`, neplatné výsledky geokódování se zahodí. | opraveno |
| 11 | Task hijacking | V manifestu není `taskAffinity`, `allowTaskReparenting` ani `launchMode`. S `minSdk = 26` zůstává na Androidu 8–10 zbytkové riziko; úplná oprava je na straně systému (Google doporučuje minSdk 30). | nízká | Zvýšit minSdk na 30 – kurz drží 26 kvůli pokrytí zařízení. | přijaté riziko |
| 12 | Nezabezpečený deep link | Žádný `intent-filter` s `VIEW` a schématem `http/https`; jediný filtr je `MAIN/LAUNCHER`. | N/A | – | ok |
| 13 | Zastaralé závislosti | `gradle/libs.versions.toml` odpovídá tabulce „Verze & prostředí“ (31. 8. 2026): AGP 9.3.0, Kotlin 2.4.10, KSP 2.3.9, Compose BOM 2026.08.00, Navigation 2.10.0, Lifecycle 2.11.0, Room 2.8.4, Hilt 2.60.1, androidx.hilt 1.4.0, WorkManager 2.11.2, Retrofit 3.0.0, OkHttp 5.4.0, kotlinx.serialization 1.11.0. | nízká | Kontrolovat při každé lekci proti tabulce kurzu. | průběžně |

## Doplňující nálezy (mimo třináct bodů)

| # | Bod | Nález | Závažnost | Oprava | Stav |
|---|-----|-------|-----------|--------|------|
| Z1 | Zálohy | `android:allowBackup="true"` (`AndroidManifest.xml:15`), `data_extraction_rules.xml` i `backup_rules.xml` jsou prázdné šablony. Do zálohy na Disk Google i při přenosu na nový telefon tak odchází databáze Room (`meteo.db`), DataStore i exportované CSV. | střední | `allowBackup="false"` a pravidla, která vyloučí všechny domény i z přenosu mezi zařízeními. | opraveno |
| Z2 | Sdílené soubory | `file_paths.xml` zpřístupňuje jen `files/export/` (žádné `root-path` ani `path="."`), takže databáze se přes FileProvider ven nedostane. Exportované `meteodenik.csv` ale po sdílení zůstává ležet v `files/export/` (`CsvExport.kt:41`). Obsahuje jen názvy měst a teploty a každý export ho přepíše. | nízká | Mazat soubor po odeslání, nebo psát do `cacheDir`. | přijaté riziko |
| Z3 | Šifrovaný přenos | Projekt nemá `network_security_config.xml`. Nešifrovaný HTTP dnes blokuje jen výchozí hodnota pro `targetSdk ≥ 28`; adresy v `SitModul.kt:23` jsou `https://`, ale pravidlo nikde výslovně není. | nízká | `res/xml/network_security_config.xml` s `cleartextTrafficPermitted="false"` a odkaz z manifestu. | opraveno |

## Klíč k API mimo Git (cvičení 13.2)

Smyšlený klíč `meteoApiKlic=demo-neni-to-pravy-klic-1234567890` leží v `local.properties`, který je v `.gitignore`. Gradle ho načte do `BuildConfig.METEO_API_KLIC` (`app/build.gradle.kts`); když řádek chybí, dosadí prázdný řetězec a build projde i po čerstvém naklonování. `KlicInterceptor` ho posílá v hlavičce `X-MeteoDenik-Klic` a debugový síťový log ho maskuje (`redactHeader`). `git grep "demo-neni-to-pravy-klic"` v repozitáři nic nenajde.

Release build se zapnutým R8 (`optimization { enable = true }`) jsem rozbalil a prohledal:

```powershell
Copy-Item app\build\outputs\apk\release\app-release.apk $env:TEMP\md.zip
Expand-Archive $env:TEMP\md.zip $env:TEMP\md -Force
Select-String -Path $env:TEMP\md\classes*.dex -Pattern "demo-neni-to-pravy-klic" -SimpleMatch -List
```

Výsledek: klíč je v `classes.dex` celý a čitelný.

### Proč to stále není bezpečné

`local.properties` chrání klíč jen před Gitem, ne před uživateli aplikace. Při buildu se hodnota zapíše jako řetězcová konstanta do `BuildConfig` a odtud do `classes.dex` v každém APK. R8 přejmenuje třídy a metody, ale řetězce nechává beze změny, protože je aplikace za běhu potřebuje. Kdokoli si APK stáhne, rozbalí ho jako ZIP a jedním hledáním klíč najde. Stejně snadno ho přečte z hlavičky požadavku přes proxy na vlastním telefonu. Šifrování klíče v aplikaci nepomůže, protože aplikace musí mít i dešifrovací klíč. Skutečné tajemství proto do aplikace nepatří vůbec: má ležet na vlastním serveru, který volá placené API sám (viz první bod níže). `buildConfigField` je vhodný jen pro hodnoty, které tajné nejsou, například adresu serveru nebo veřejný identifikátor.

## Co bych doplnil v produkci

1. **Vlastní server mezi aplikací a poskytovatelem dat.** Případný placený klíč k API by ležel jen na serveru; aplikace by se ptala serveru, který může omezit počet dotazů a klíč kdykoli vyměnit bez nové verze aplikace.
2. **Přihlašování a synchronizace přes server.** Deník by se zálohoval na účet uživatele místo systémové zálohy, s tokenem uloženým přes Android Keystore a s možností odhlásit všechna zařízení.
3. **Play Integrity API.** Server by u každého požadavku ověřil, že ho posílá nezměněná aplikace z Google Play na skutečném zařízení, ne upravené APK nebo skript.
