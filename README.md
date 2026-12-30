# NHL Live

NHL Live är en Android-app för Samsung Galaxy S23 som visar live-statistik från pågående NHL-matcher. All text är på svenska och alla tider visas i svensk tid (Europe/Stockholm).

## Ladda ner och installera på Galaxy S23

1. Öppna **Releases** på GitHub: [https://github.com/nhltop15swe/nhl-live-android/releases](https://github.com/nhltop15swe/nhl-live-android/releases)
2. Öppna den senaste releasen och ladda ner filen **`nhl-live.apk`**.
3. Om telefonen frågar, tillåt nedladdning från webbläsaren.
4. Öppna den nedladdade filen. Första gången kan Android be dig tillåta installation från den här källan:
   - Gå till **Inställningar → Säkerhet och sekretess → Fler säkerhetsinställningar → Installera okända appar**.
   - Välj webbläsaren eller **Mina filer** och slå på **Tillåt från den här källan**.
5. Tryck **Installera** och sedan **Öppna**.
6. Appen behöver internet för att hämta matcher från NHL:s öppna API.

Du kan också hämta samma APK från en lyckad körning under fliken **Actions** (artifact `nhl-live-apk`) om en release ännu inte finns.

## Vad appen visar

- Dagens NHL-matcher med ställning, period, tid kvar, paus och status **LIVE / KOMMANDE / SLUT** (inklusive ÖT/SO).
- Matchvy med **Händelser** (målskytt, assist, måltyp, ställning efter målet och utvisningar), statistik, målvakter och spelare.
- Svenska spelare markeras med 🇸🇪 utifrån NHL:s nationalitetsuppgift.
- Knapp för att hålla skärmen vaken.
- Stående och liggande läge, med två paneler i liggande läge.

## Bygga själv

Kräver JDK 17 och Android SDK 35.

```bash
./gradlew assembleDebug test
```

Debug-APK:n hamnar i `app/build/outputs/apk/debug/app-debug.apk`.
