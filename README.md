# gWork

Kalendar aplikacija za Android koja se sinkronizira s Google računom. Račun postoji **samo unutar aplikacije**: ne dodaje se u Android račune pa ga druge aplikacije ne vide.

## Mogućnosti

- Dnevni, tjedni, mjesečni i godišnji prikaz te brzo prebacivanje između mreže i popisa
- U mjesečnom prikazu popis ispod mreže prati skrolanje i označava dan u mreži
- Oznaka „Potvrđeno” za događaje koje si prihvatio (Da / Možda / Ne šalje se organizatoru)
- Ključne riječi: aplikacija u naslovima i opisima traži zadane riječi (npr. ime) i šalje obavijest
- Osobni podsjetnici koji se spremaju samo na telefonu, ne u Google kalendar
- Prilozi iz Google Drivea: pregled PDF-ova i slika unutar aplikacije te preuzimanje u `Download/gWork`
- Obavijesti: prema sustavu, baner, samo točkica na ikoni ili isključeno; zvuk, vibracija i tihi sati
- Svijetla i tamna tema (GTK4 / Adwaita izgled) i izbor boje naglaska
- Više Google računa, svaki sa svojom bojom (događaji se mogu bojati bojom računa)

## Preuzimanje

Svaki push na `main` pokreće GitHub Actions koji izgradi APK i objavi ga pod **Releases**.

## Postavljanje Google prijave (jednom)

1. Otvori [Google Cloud Console](https://console.cloud.google.com/) i napravi projekt.
2. **APIs & Services → Library**: uključi **Google Calendar API** i **Google Drive API**.
3. **OAuth consent screen**: tip *External*, status *Testing*, pod *Test users* dodaj svoju Gmail adresu.
   Dodaj scopeove `.../auth/calendar` i `.../auth/drive.readonly`.
4. **Credentials → Create credentials → OAuth client ID → Android**:
   - Package name: `com.egredzija.gwork`
   - SHA-1: `FC:1A:97:29:B3:6D:AE:27:2F:9C:C4:F0:BB:CC:72:D9:C6:46:90:06`
   - U *Advanced settings* uključi **Enable custom URI scheme**.
5. Kopiraj *Client ID* i zalijepi ga na zaslonu za prijavu u aplikaciji (ili ga spremi kao GitHub secret `GOOGLE_CLIENT_ID` pa će biti ugrađen u APK).

Dok je aplikacija u statusu *Testing*, Google svakih 7 dana traži ponovnu prijavu.

## Potpisni ključ

`app/gwork.keystore` je ključ kojim se APK potpisuje, tako da SHA-1 ostaje isti i nove verzije se instaliraju preko starih. Repozitorij je javan pa taj ključ može vidjeti svatko; za osobnu upotrebu to je prihvatljivo, a za veću sigurnost repozitorij prebaci u privatni.
