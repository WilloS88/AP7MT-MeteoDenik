# Lekce 06 – cvičení 6.2: oprávnění k poloze

Karta `PolohaKarta` na seznamu měst žádá o `ACCESS_COARSE_LOCATION`. Stav drží enum
`StavOpravneni` a karta ho pro kontrolu vypisuje pod sebou („Stav karty: …“).
Ověřeno na emulátoru Pixel 8, API 36. Mezi pokusy jsem příznaky oprávnění resetoval:

```
adb shell pm revoke cz.utb.meteodenik android.permission.ACCESS_COARSE_LOCATION
adb shell pm clear-permission-flags cz.utb.meteodenik android.permission.ACCESS_COARSE_LOCATION user-set user-fixed
```

## Čtyři stavy

| Stav | Jak se do něj aplikace dostane | Co karta ukazuje | Snímek |
|---|---|---|---|
| `NEZNAMY` | První spuštění, oprávnění ještě nikdo nežádal (`checkSelfPermission` vrací `DENIED`). | Tlačítko „Zjistit polohu“. Klepnutí rovnou otevře systémový dialog. | `lekce-06/6-2-1-neznamy.png` |
| `ODMITNUTO` | V systémovém dialogu jednou „Nepovolovat“. V callbacku je `povoleno == false` a `shouldShowRequestPermissionRationale` vrací `true`. | Po dalším klepnutí nejdřív vlastní vysvětlení, proč polohu chceme, a tlačítko „Pokračovat“. Systémový dialog až po potvrzení. | `lekce-06/6-2-3-odmitnuto-vysvetleni.png` |
| `ODMITNUTO_NATRVALO` | Druhé „Nepovolovat“. V callbacku je `povoleno == false` a `shouldShowRequestPermissionRationale` vrací `false`, systém se už znovu nezeptá. | Text „Bez oprávnění k poloze vyberte město ručně.“ a tlačítko „Otevřít nastavení“ do detailu aplikace. Systémový dialog se už neukazuje. | `lekce-06/6-2-4-odmitnuto-natrvalo.png` |
| `UDELENO` | V dialogu „Při používání aplikace“, nebo povolení v Nastavení a návrat do aplikace (kontrola v `ON_RESUME`). | „Poloha je povolena“ a šířka a délka z `getLastKnownLocation`. Když systém polohu nezná, text „Poslední poloha zatím není známá.“ | `lekce-06/6-2-5-udeleno.png` |

Na snímku `UDELENO` jsou souřadnice 37,4234 a −122,0940, což je výchozí poloha emulátoru.

## Proč se trvalé zamítnutí pozná až v callbacku

`shouldShowRequestPermissionRationale` vrací `false` ve dvou různých situacích: před
úplně první žádostí a po trvalém zamítnutí. Před žádostí je tedy nejde rozlišit.
Teprve v callbacku po zamítnutí platí, že `false` znamená trvalé zamítnutí, protože
žádost už proběhla. Proto se `ODMITNUTO` a `ODMITNUTO_NATRVALO` nastavují až tam.

## Proč COARSE, a ne FINE

`ACCESS_COARSE_LOCATION` dává přibližnou polohu s přesností zhruba na 3 km².
`ACCESS_FINE_LOCATION` dává co nejpřesnější polohu, obvykle do 50 m, někdy na pár
metrů ([Android Developers – Location permissions](https://developer.android.com/develop/sensors-and-location/location/permissions)).

MeteoDeník potřebuje jen vědět, ve kterém městě uživatel je, aby nabídl jeho počasí.
Počasí se v rámci kilometrů nemění, takže přesná poloha by nic nepřidala. Aplikace
by jen sbírala citlivější údaj, než potřebuje. Uživatel navíc u FINE vidí v dialogu
volbu mezi přesnou a přibližnou polohou, u COARSE dostane rovnou méně invazivní žádost.
