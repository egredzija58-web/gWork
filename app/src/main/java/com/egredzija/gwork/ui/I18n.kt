package com.egredzija.gwork.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

/**
 * Jezik aplikacije. Tekst je u kodu na hrvatskom; za engleski se prevodi pri prikazu
 * (točan prijevod, pa obrasci s brojevima/imenima, pa dijelovi odvojeni s „ · ”).
 */
object I18n {
    private var lang by mutableStateOf("hr")
    val en: Boolean get() = lang == "en"

    fun set(code: String) { lang = if (code == "en") "en" else "hr" }

    fun t(s: String): String {
        if (!en || s.isBlank()) return s
        return tr(s)
    }

    private fun tr(s: String): String {
        EN[s]?.let { return it }
        val trimmed = s.trim()
        if (trimmed != s && trimmed.isNotEmpty()) {
            EN[trimmed]?.let { return s.replace(trimmed, it) }
        }
        for ((re, rep) in PATTERNS) {
            val m = re.matchEntire(s) ?: continue
            var out = rep
            m.groupValues.drop(1).forEachIndexed { i, g -> out = out.replace("$${i + 1}", tr(g)) }
            return out
        }
        // dijelovi: „A · B”, više redaka, „A — B”
        for (sep in listOf("\n", " · ", " — ", " – ")) {
            if (s.contains(sep)) return s.split(sep).joinToString(sep) { tr(it) }
        }
        return s
    }

    private val PATTERNS: List<Pair<Regex, String>> = listOf(
        "Ažurirano prije (\\d+) min" to "Updated $1 min ago",
        "Ažurirano prije (\\d+) h" to "Updated $1 h ago",
        "Ažurirano prije (\\d+) d" to "Updated $1 d ago",
        "Sudionici \\((\\d+)\\)" to "Attendees ($1)",
        "Prilozi \\((\\d+)\\)" to "Attachments ($1)",
        "Svakih (\\d+) min" to "Every $1 min",
        "Svakih (\\d+) h" to "Every $1 h",
        "(\\d+) kalendara" to "$1 calendars",
        "(\\d+) novost" to "$1 item",
        "(\\d+) novosti" to "$1 items",
        "(\\d+) događaj" to "$1 event",
        "(\\d+) događaja" to "$1 events",
        "(\\d+) obavijesti" to "$1 notifications",
        "(\\d+) str\\." to "$1 p.",
        "Inačica (.+)" to "Version $1",
        "Greška: (.*)" to "Error: $1",
        "greška: (.*)" to "error: $1",
        "Brisanje nije uspjelo: (.*)" to "Delete failed: $1",
        "Prijava nije uspjela: (.*)" to "Sign-in failed: $1",
        "Nije moguće otvoriti prozor za prijavu: (.*)" to "Can't open the sign-in window: $1",
        "Kopirano: (.*)" to "Copied: $1",
        "Ključna riječ: (.*)" to "Keyword: $1",
        "Spremljeno u Preuzimanja/gWork: (.*)" to "Saved to Downloads/gWork: $1",
        "Preuzmi (.+)" to "Download $1",
        "Ukloni (.+)" to "Remove $1",
        "isključeno: (\\d+)" to "off: $1",
        "Uključeno, osim (\\d+) vrste" to "On, except $1 type",
        "Uključeno, osim (\\d+) vrsta" to "On, except $1 types",
        "Prilog „(.*)” nije spremljen na Drive: (.*)" to "Attachment “$1” wasn't saved to Drive: $2",
        "„(.*)” bit će obrisan iz Google kalendara i nestat će i drugima koji ga vide\\. Kod ponavljajućeg događaja briše se samo ovaj termin\\." to
            "“$1” will be deleted from Google Calendar and disappear for everyone who sees it. For a recurring event only this occurrence is deleted.",
        "Događaj „(.*)” bit će obrisan iz Google kalendara za sve koji ga vide\\." to "Event “$1” will be deleted from Google Calendar for everyone who sees it.",
        "Račun (.*) i njegovi događaji bit će uklonjeni s ovog telefona\\. Google kalendar ostaje netaknut\\." to
            "Account $1 and its events will be removed from this phone. Google Calendar stays untouched.",
        "„(.*)”" to "“$1”",
        // obavijesti
        "Spomenut si: (.*)" to "You're mentioned: $1",
        "Nova pozivnica: (.*)" to "New invitation: $1",
        "Novi događaj: (.*)" to "New event: $1",
        "Promjena: (.*)" to "Changed: $1",
        "Novi prilog: (.*)" to "New attachment: $1",
        "Otkazano: (.*)" to "Cancelled: $1",
        "Bilo je zakazano za (.*)" to "Was scheduled for $1",
        "otvori i odgovori Da / Možda / Ne(.*)" to "open and reply Yes / Maybe / No$1",
        "novo vrijeme: (.*)" to "new time: $1",
        "lokacija: (.*)" to "location: $1",
        "prije: (.*)" to "was: $1",
        "(.+) prihvatio/la" to "$1 accepted",
        "(.+) odbio/la" to "$1 declined",
        "(.+) možda dolazi" to "$1 might attend",
        "(.+) još nije odgovorio/la" to "$1 hasn't replied yet",
        "Danas imaš (\\d+) događaja" to "You have $1 events today",
        "Počinje (.+)" to "Starts $1",
        "Za (\\d+) h (\\d+) min" to "In $1 h $2 min",
        "Za (\\d+) min" to "In $1 min",
        "Za (\\d+) h" to "In $1 h",
        "Za (\\d+) d" to "In $1 d",
        "(.+): otvori gWork → Postavke → Računi → ⋮ → Obnovi prijavu" to "$1: open gWork → Settings → Accounts → ⋮ → Renew sign-in",
        // vrijeme „… u 10:00”
        "(.+) u (\\d{1,2}:\\d{2})" to "$1 at $2",
    ).map { Regex(it.first) to it.second }

    val EN: Map<String, String> = mapOf(
        // općenito
        "Natrag" to "Back", "Odustani" to "Cancel", "U redu" to "OK", "Zatvori" to "Close", "Spremi" to "Save",
        "Obriši" to "Delete", "Ukloni" to "Remove", "Kopiraj" to "Copy", "Dodaj" to "Add", "Traži" to "Search",
        "Danas" to "Today", "Postavke" to "Settings", "Novosti" to "News", "Gotovo" to "Done", "Više" to "More",
        "Da" to "Yes", "Ne" to "No", "Možda" to "Maybe", "Čeka odgovor" to "Awaiting reply",
        "Sve" to "All", "Svi" to "All", "Ostalo" to "Other", "Kasnije" to "Later", "Dopusti" to "Allow",
        "Greška" to "Error", "Učitavanje…" to "Loading…", "Spremam…" to "Saving…", "Od" to "From", "Do" to "To",
        "Datum" to "Date", "Vrijeme" to "Time", "Dan" to "Day", "Tjedan" to "Week", "Mjesec" to "Month", "Godina" to "Year",
        "Ti" to "You", "Organizator" to "Organizer", "Opis" to "Description", "Detalji" to "Details",
        "Slika" to "Photo", "Kamera" to "Camera", "Datoteka" to "File", "Prilog" to "Attachment", "Prilozi" to "Attachments",
        "Kalendar" to "Calendar", "Kalendari" to "Calendars", "Naslov" to "Title", "Lokacija" to "Location",
        "Početak" to "Start", "Završetak" to "End", "Bilješke" to "Notes", "Podsjetnik" to "Reminder",
        "Događaj" to "Event", "Isključeno" to "Off", "Baner" to "Banner", "Točkica" to "Dot",
        // birači
        "Odaberi vrijeme" to "Pick a time", "Povuci brojeve gore ili dolje" to "Drag the numbers up or down",
        "Odaberi datum" to "Pick a date",
        // datum / vrijeme
        "Cijeli dan" to "All day", "cijeli dan" to "all day", "cijeli\ndan" to "all\nday",
        "Još nije sinkronizirano" to "Not synced yet", "Ažurirano upravo" to "Updated just now",
        // boje
        "Lavanda" to "Lavender", "Kadulja" to "Sage", "Grožđe" to "Grape", "Flamingo" to "Flamingo", "Banana" to "Banana",
        "Mandarina" to "Tangerine", "Paun" to "Peacock", "Grafit" to "Graphite", "Borovnica" to "Blueberry",
        "Bosiljak" to "Basil", "Rajčica" to "Tomato",
        "Ubuntu narančasta" to "Ubuntu orange", "Plava" to "Blue", "Tirkizna" to "Teal", "Zelena" to "Green",
        "Žuta" to "Yellow", "Narančasta" to "Orange", "Crvena" to "Red", "Ružičasta" to "Pink",
        "Ljubičasta" to "Purple", "Škriljevac" to "Slate",
        // podsjetnici
        "15 min prije" to "15 min before", "1 sat prije" to "1 hour before", "Dan prije u 19:00" to "Day before at 19:00",
        "Ujutro u 7:00" to "In the morning at 7:00", "Dan prije" to "Day before", "Prilagođeno" to "Custom",
        "Želiš li podsjetnik?" to "Set a reminder?", "Napomena (neobavezno)" to "Note (optional)",
        "npr. ponijeti alat i nacrt" to "e.g. bring tools and the drawing", "Prilozi (neobavezno)" to "Attachments (optional)",
        "Vidiš ga samo ti, ne upisuje se u Google kalendar." to "Only you see it; it isn't added to Google Calendar.",
        "Spremi podsjetnik" to "Save reminder", "Što želiš dodati?" to "What do you want to add?",
        "Novi događaj" to "New event", "Upisuje se u Google kalendar" to "Added to Google Calendar",
        "Podsjetnik na postojeći događaj" to "Reminder for an existing event",
        "Odabereš događaj iz kalendara · vidiš ga samo ti" to "Pick an event from the calendar · only you see it",
        "Podsjetnik na događaj ovog dana" to "Reminder for an event on this day",
        "Postavi podsjetnik" to "Set reminder", "Otvori događaj" to "Open event", "Novi događaj ovog dana" to "New event on this day",
        "Obriši događaj" to "Delete event", "Moji podsjetnici" to "My reminders", "Ukloni podsjetnik" to "Remove reminder",
        "Dodaj podsjetnik" to "Add reminder",
        "Vidiš ih samo ti, u ovoj aplikaciji na ovom telefonu. Ne spremaju se u Google kalendar." to
            "Only you see them, in this app on this phone. They aren't saved to Google Calendar.",
        "U trenutku početka" to "At start time", "Novi osobni podsjetnik" to "New personal reminder",
        "Odaberi datum i vrijeme…" to "Pick date and time…", "Podsjetnik spremljen" to "Reminder saved",
        "Prikaži u kalendaru" to "Show in calendar",
        // sinkronizacija
        "Sinkronizacija…" to "Syncing…", "Dohvaćam kalendare s Googlea" to "Fetching calendars from Google",
        "Sinkronizirano" to "Synced", "Sinkronizacija nije uspjela" to "Sync failed", "Sinkroniziraj" to "Sync",
        "Sinkronizacija" to "Sync", "Sinkroniziram…" to "Syncing…", "Sinkroniziraj sada" to "Sync now",
        "Učestalost" to "Frequency", "Sinkroniziraj pri otvaranju" to "Sync when opened", "I pokaži što je novo" to "And show what's new",
        "Samo na Wi-Fi mreži" to "Wi-Fi only", "Rad u pozadini" to "Background activity",
        "Dopušteno – sinkronizacija radi i kad je aplikacija zatvorena" to "Allowed – sync works even when the app is closed",
        "Ograničeno štednjom baterije – dodirni i odaberi „Dopusti”" to "Restricted by battery saver – tap and choose “Allow”",
        "Postavke baterije za gWork" to "Battery settings for gWork",
        "Na nekim telefonima (OnePlus, OPPO, Xiaomi…) uključi i „Dopusti aktivnost u pozadini” ili „Automatsko pokretanje”" to
            "On some phones (OnePlus, OPPO, Xiaomi…) also enable “Allow background activity” or “Auto-launch”",
        "Zadnja sinkronizacija u pozadini" to "Last background sync", "Još nije bilo" to "Not yet",
        "uspjela" to "succeeded", "Ručno (bez pozadine)" to "Manual (no background)",
        "Sinkronizacija u pozadini" to "Background sync",
        "Telefon štedi bateriju pa gWork ne može sam provjeravati kalendar dok je zatvoren. Dodirni „Dopusti” i potvrdi da gWork smije raditi u pozadini.\n\nKasnije: Postavke → Sinkronizacija → Rad u pozadini." to
            "The phone is saving battery, so gWork can't check the calendar while it's closed. Tap “Allow” and confirm that gWork may run in the background.\n\nLater: Settings → Sync → Background activity.",
        // novosti
        "Ključne riječi" to "Keywords", "Nema novosti." to "No news.", "Nema novosti" to "No news",
        "Počisti sve" to "Clear all", "Počisti" to "Clear", "Označi pročitano" to "Mark as read",
        "Novo u kalendaru" to "New in calendar",
        // mail
        "Pošalji mail" to "Send email", "Nema aplikacije za e-poštu" to "No email app", "Kopiraj adresu" to "Copy address",
        "E-pošta" to "Email", "Adresa kopirana" to "Address copied", "Mail svima" to "Email everyone",
        "Kopiraj adrese" to "Copy addresses", "Adrese kopirane" to "Addresses copied",
        // pretraga
        "svi mailovi" to "all accounts", "Svi mailovi" to "All accounts", "Rezultati pretrage" to "Search results",
        "Ništa nije pronađeno." to "Nothing found.", "Poništi traženje" to "Clear search",
        "Na kojem mailu tražiš?" to "Which account to search?", "Traži događaje" to "Search events",
        "Prema razdoblju" to "By period", "Točan datum" to "Exact date", "Ključna riječ" to "Keyword",
        "Riječ u naslovu, opisu ili mjestu" to "Word in title, description or location", "npr. mario" to "e.g. mario",
        // kalendar
        "Potvrđeno" to "Confirmed", "✓ Potvrđeno" to "✓ Confirmed", "Spominju me" to "Mentions me",
        "Pregled godine" to "Year overview", "Nepoznata greška" to "Unknown error",
        "Obrisati događaj?" to "Delete event?", "Događaj obrisan" to "Event deleted",
        "Uređivanje je isključeno za sve račune" to "Editing is off for all accounts",
        "Prikaz mailova" to "Accounts shown", "Prikaži mrežu" to "Show grid", "Prikaži samo popis" to "Show list only",
        "Čije događaje prikazati?" to "Whose events to show?", "Koje događaje?" to "Which events?",
        "Neodgovoreno" to "Not answered", "Odbijeno" to "Declined", "Ima priloge" to "Has attachments",
        "Prethodni mjesec" to "Previous month", "Sljedeći mjesec" to "Next month",
        "Nema takvih događaja u ovom mjesecu." to "No such events this month.", "Nema događaja" to "No events",
        "Nema događaja u ovom razdoblju." to "No events in this period.",
        "Odaberi događaj" to "Pick an event", "za osobni podsjetnik" to "for a personal reminder",
        "Traži po nazivu ili mjestu" to "Search by name or location", "Nema nadolazećih događaja." to "No upcoming events.",
        // prijava
        "Povezivanje računa…" to "Connecting account…", "Učitavanje kalendara…" to "Loading calendars…",
        "Nedostaje dopuštenje za kalendar.\nDodirni „Prijavi se” ponovno i na Googleovom zaslonu ostavi SVE kvačice označene." to
            "Calendar permission is missing.\nTap “Sign in” again and leave ALL boxes checked on Google's screen.",
        "Prijava je prekinuta. Dodirni „Prijavi se” za ponovni pokušaj." to "Sign-in was interrupted. Tap “Sign in” to try again.",
        "Nedostaje Client ID" to "Client ID missing", "Dodaj račun" to "Add account", "Dobrodošli u gWork" to "Welcome to gWork",
        "Prijava traje pola minute. Lozinku vidi samo Google." to "Signing in takes half a minute. Only Google sees your password.",
        "Prijavi se" to "Sign in", "Što će se dogoditi" to "What will happen", "Odaberi svoj račun" to "Choose your account",
        "Nema ga na popisu? Dodirni „Upotrijebi drugi račun”, upiši poslovni ili Gmail mail, lozinku i potvrdni kod ako ga Google traži" to
            "Not on the list? Tap “Use another account”, enter your work or Gmail address, password and the code if Google asks for it",
        "„Google nije provjerio ovu aplikaciju”" to "“Google hasn't verified this app”",
        "Dodirni Napredno, zatim Idi na gWork. To je normalno." to "Tap Advanced, then Go to gWork. That's normal.",
        "Ostavi sve kvačice označene" to "Leave all boxes checked", "Zatim dodirni Nastavi" to "Then tap Continue",
        "Prozor se sam zatvori i kalendar se učita" to "The window closes by itself and the calendar loads",
        "Račun ostaje samo u gWorku i ne dodaje se u postavke telefona." to "The account stays only in gWork and isn't added to the phone's settings.",
        "Sakrij napredno" to "Hide advanced", "Napredno: Google OAuth klijent" to "Advanced: Google OAuth client",
        // događaj
        "Nema aplikacije za otvaranje" to "No app to open it", "Nema aplikacije za ovu vrstu datoteke" to "No app for this file type",
        "Otvori u Google kalendaru" to "Open in Google Calendar", "Događaj nije pronađen" to "Event not found",
        "Potvrdio si" to "You accepted", "Čeka tvoj odgovor" to "Awaiting your reply", "Tvoj odgovor" to "Your reply",
        "Promjena se šalje organizatoru." to "The change is sent to the organizer.", "Otvori u kartama" to "Open in maps",
        "Videopoziv" to "Video call", "Pridruži se" to "Join", "Preuzmi sve" to "Download all",
        "Google dokument · otvara se kao PDF" to "Google document · opens as PDF", "Spremljeno u Preuzimanja/gWork" to "Saved to Downloads/gWork",
        "Prilog nije moguće otvoriti" to "Can't open the attachment", "Preuzmi" to "Download",
        "Otvori u drugoj aplikaciji" to "Open in another app", "Otvori na Google Driveu" to "Open in Google Drive",
        "Otvori u pregledniku" to "Open in browser", "Ovu vrstu datoteke nije moguće prikazati unutar aplikacije." to "This file type can't be shown inside the app.",
        "Događaj nije spremljen" to "Event not saved", "S kojeg maila kreiraš događaj?" to "Which account creates the event?",
        "Prilozi se spremaju na Google Drive računa i dodaju događaju, pa ih vide svi sudionici." to
            "Attachments are saved to the account's Google Drive and added to the event, so all attendees see them.",
        "Nema kalendara za pisanje" to "No writable calendar", "Boja u kalendaru" to "Colour in calendar", "Boja kalendara" to "Calendar colour",
        "Spremanje nije uspjelo" to "Saving failed",
        // postavke
        "Računi" to "Accounts", "Svaki račun ostaje samo unutar gWorka. Dodirni boju za promjenu." to "Each account stays only inside gWork. Tap the colour to change it.",
        "skriveno" to "hidden", "Potrebna ponovna prijava" to "Sign-in needed again", "Mogućnosti računa" to "Account options",
        "Promijeni boju" to "Change colour", "Boja markiranja" to "Highlight colour", "Sakrij događaje" to "Hide events",
        "Prikaži događaje" to "Show events", "Obnovi prijavu" to "Renew sign-in", "Prijavi se ponovno" to "Sign in again",
        "Ukloni račun" to "Remove account", "Boji događaje bojom računa" to "Colour events by account",
        "Inače se koristi boja kalendara" to "Otherwise the calendar colour is used",
        "Izgled" to "Appearance", "Stil" to "Style", "Sustav" to "System", "Svijetla" to "Light", "Tamna" to "Dark",
        "Boja naglaska" to "Accent colour", "Jezik" to "Language", "Ikona s datumom" to "Date icon",
        "Ikona pokazuje današnji datum (tamna ili svijetla prema temi). Na nekim telefonima ikona pri promjeni nestane s početnog zaslona – tada je vrati iz ladice aplikacija ili koristi widget „gWork datum”." to
            "The icon shows today's date (dark or light by theme). On some phones the icon disappears from the home screen when it changes – put it back from the app drawer or use the “gWork date” widget.",
        "Općenito" to "General", "Obavijesti" to "Notifications", "Nijedna" to "None", "O aplikaciji gWork" to "About gWork",
        "Prikazani kalendari" to "Shown calendars", "Još nema kalendara" to "No calendars yet", "Pokreni sinkronizaciju" to "Start sync",
        "Prikaži „Potvrđeno”" to "Show “Confirmed”", "Označava događaje koje si potvrdio s ovog računa" to "Marks events you accepted with this account",
        "Uređivanje" to "Editing", "Možeš stvarati, brisati i odgovarati na događaje" to "You can create, delete and reply to events",
        "Samo pregled – događaji se ne mogu mijenjati" to "View only – events can't be changed",
        "Traži tvoje ključne riječi u događajima ovog računa" to "Search your keywords in this account's events",
        "Ključne riječi se ovdje ne traže" to "Keywords aren't searched here",
        "Samo u novostima" to "Only in News", "Samo u novostima, bez obavijesti" to "Only in News, no notifications",
        "Sve uključeno" to "All on", "Ukloniti račun?" to "Remove account?",
        "Dan u mreži kalendara bit će zaokružen ovom bojom kad na njemu imaš događaj koji si kreirao s ovog maila." to
            "The day in the calendar grid is circled in this colour when it has an event you created or accepted with this account.",
        "Standardno (bez markiranja)" to "Default (no highlight)", "Boja računa" to "Account colour",
        "Način prikaza" to "Display mode", "Android odlučuje kako prikazati" to "Android decides how to show it",
        "Iskače na vrhu i ostaje u popisu" to "Pops up on top and stays in the list", "Bez banera i bez zvuka" to "No banner and no sound",
        "Nikakve obavijesti" to "No notifications", "Zvuk i vibracija" to "Sound and vibration",
        "Vrijedi za način „Baner”. Kod „Prati postavke sustava” zvuk biraš u postavkama Androida." to
            "Applies to “Banner” mode. With “Follow system settings” you pick the sound in Android settings.",
        "Zvuk" to "Sound", "Vibracija" to "Vibration", "Sistemske postavke obavijesti" to "System notification settings",
        "Ton, zaključani zaslon, točkica" to "Tone, lock screen, dot", "Po vrsti obavijesti" to "By notification type",
        "Svaka vrsta može imati svoj način. Ako ništa ne mijenjaš, prati gornji izbor." to "Each type can have its own mode. If you change nothing, it follows the choice above.",
        "Kao gore" to "As above", "Jutarnji pregled" to "Morning summary",
        "Svako jutro jedna obavijest s popisom današnjih događaja. Isključuje se gore pod „Jutarnji pregled”." to
            "Every morning one notification listing today's events. Turn it off above under “Morning summary”.",
        "Tihi sati" to "Quiet hours", "U tihim satima obavijesti se prikazuju samo kao točkica." to "During quiet hours notifications show only as a dot.",
        "Utišaj noću" to "Silence at night", "Od – do" to "From – to",
        "Aplikacija pretražuje događaje u kalendaru i javi ti kad pronađe neku od ovih riječi, i kad ti nitko nije poslao pozivnicu." to
            "The app searches calendar events and tells you when it finds one of these words, even if nobody sent you an invitation.",
        "Nova riječ" to "New word", "Gdje tražiti" to "Where to search",
        "Velika i mala slova i kvačice se ne razlikuju: „mario” pronalazi i „MARIO” i „Mário”." to
            "Case and accents don't matter: “mario” also finds “MARIO” and “Mário”.",
        "Naslov događaja" to "Event title", "Opis i bilješke" to "Description and notes", "Samo cijele riječi" to "Whole words only",
        "Pronađeno" to "Found", "Još ništa nije pronađeno" to "Nothing found yet",
        "Šalji obavijesti" to "Send notifications",
        "Isključeno – novosti s ovog maila vide se samo u prozoru Novosti" to "Off – news from this account is only in the News window",
        "Novosti s ovog maila stižu kao obavijest i u Novosti" to "News from this account arrives as a notification and in News",
        "Vrste obavijesti" to "Notification types",
        "Isključena vrsta se za ovaj mail uopće ne javlja – ni kao obavijest ni u Novostima." to
            "A type that is off isn't reported for this account at all – neither as a notification nor in News.",
        // vrste i načini obavijesti
        "Prati postavke sustava" to "Follow system settings", "Baner u centru obavijesti" to "Banner in notification centre",
        "Samo točkica na ikoni" to "Only a dot on the icon", "Osobni, samo na ovom uređaju" to "Personal, only on this device",
        "Podsjetnici iz kalendara" to "Calendar reminders", "Kao u Google kalendaru, npr. 10 min prije" to "As in Google Calendar, e.g. 10 min before",
        "Svako jutro popis današnjih događaja" to "Every morning a list of today's events", "Novi događaji" to "New events",
        "Netko je dodao događaj u kalendar" to "Someone added an event to the calendar", "Promjene događaja" to "Event changes",
        "Novo vrijeme, lokacija, naslov ili opis" to "New time, location, title or description", "Otkazani događaji" to "Cancelled events",
        "Događaj je obrisan iz kalendara" to "An event was deleted from the calendar", "Nove pozivnice" to "New invitations",
        "Stigla je pozivnica za potvrdu" to "An invitation to confirm has arrived", "Odgovori sudionika" to "Attendee replies",
        "Tko je prihvatio ili odbio tvoj događaj" to "Who accepted or declined your event", "Novi prilozi" to "New attachments",
        "Događaju je dodan prilog" to "An attachment was added to an event", "Spomenut si" to "You're mentioned",
        "Pronađena ključna riječ" to "A keyword was found", "Račun i sinkronizacija" to "Account and sync",
        "Kad račun treba ponovnu prijavu" to "When an account needs to sign in again",
        "Obavijesti (prema sustavu)" to "Notifications (system)", "Baner, zvuk i vibracija" to "Banner, sound and vibration",
        "Baner i zvuk" to "Banner and sound", "Baner bez zvuka" to "Banner without sound",
        // obavijesti – tekst
        "Nisi prijavljen" to "Not signed in", "Račun treba ponovnu prijavu" to "Account needs to sign in again",
        "lokacija uklonjena" to "location removed", "opis je izmijenjen" to "description changed",
        "Danas nemaš zakazanih događaja." to "You have no events today.", "Dobro jutro" to "Good morning",
        "Danas imaš 1 događaj" to "You have 1 event today", "Počinje sada" to "Starting now",
        "Prijavi se Google računom" to "Sign in with Google", "Prijavi se Microsoft računom" to "Sign in with Microsoft",
        "Outlook, Hotmail ili poslovni Microsoft 365" to "Outlook, Hotmail or work Microsoft 365",
        "Prilozi za Outlook kalendar još nisu podržani" to "Attachments for Outlook calendar aren't supported yet",
        "Hrvatski" to "Hrvatski", "English" to "English",
    )
}

/** Isto kao Material3 Text, ali prevodi tekst prema odabranom jeziku. */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) = androidx.compose.material3.Text(
    I18n.t(text), modifier, color, fontSize, fontStyle, fontWeight, fontFamily, letterSpacing, textDecoration,
    textAlign, lineHeight, overflow, softWrap, maxLines, minLines, onTextLayout, style,
)
