package com.egredzija.gwork.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/** Način prikaza obavijesti. */
enum class NotifMode(val label: String) {
    SYSTEM("Prati postavke sustava"),
    BANNER("Baner u centru obavijesti"),
    DOT("Samo točkica na ikoni"),
    OFF("Isključeno");
}

/** Vrste obavijesti; svaka može naslijediti globalni način ili imati svoj. */
enum class NotifKind(val label: String, val sub: String) {
    REMINDER("Moji podsjetnici", "Osobni, samo na ovom uređaju"),
    CAL_REMINDER("Podsjetnici iz kalendara", "Kao u Google kalendaru, npr. 10 min prije"),
    DAILY("Jutarnji pregled", "Svako jutro popis današnjih događaja"),
    NEW_EVENT("Novi događaji", "Netko je dodao događaj u kalendar"),
    CHANGE("Promjene događaja", "Novo vrijeme, lokacija, naslov ili opis"),
    REMOVED("Otkazani događaji", "Događaj je obrisan iz kalendara"),
    INVITE("Nove pozivnice", "Stigla je pozivnica za potvrdu"),
    RESPONSE("Odgovori sudionika", "Tko je prihvatio ili odbio tvoj događaj"),
    ATTACHMENT("Novi prilozi", "Događaju je dodan prilog"),
    KEYWORD("Spomenut si", "Pronađena ključna riječ"),
    ACCOUNT("Račun i sinkronizacija", "Kad račun treba ponovnu prijavu");
}

enum class ThemeMode(val label: String) { SYSTEM("Sustav"), LIGHT("Svijetla"), DARK("Tamna") }

/** Google račun dodan u aplikaciju (samo unutar gWorka). */
data class AccountInfo(
    val id: String, val color: Long, val visible: Boolean = true,
    /** Prikazuje li se „Potvrđeno” za događaje s ovog računa. */
    val confirmed: Boolean = true,
    /** Smiju li se s ovog računa stvarati, brisati i mijenjati događaji. */
    val editable: Boolean = true,
    /** Traže li se ključne riječi u događajima s ovog računa. */
    val keywords: Boolean = true,
    /** Boja kojom se u mreži označi dan s događajem koji si kreirao s ovog računa; 0 = bez oznake. */
    val markColor: Long = 0L,
    /** Vrste obavijesti (NotifKind.name) isključene za ovaj račun – ne javljaju se ni u novostima. */
    val notifOff: Set<String> = emptySet(),
    /** Ne šalji obavijest za novosti s ovog računa, samo ih zapiši u Novosti. */
    val newsOnly: Boolean = false,
) {
    val short: String get() = id.substringBefore('@')
}

val AccountPalette = listOf(0xFF3584E4, 0xFFE95420, 0xFF2EC27E, 0xFF9141AC, 0xFFE62D42, 0xFF2190A4, 0xFFC88800, 0xFFD56199, 0xFF6F8396)

data class Settings(
    val clientId: String = "",
    val accountEmail: String = "",
    val accounts: List<AccountInfo> = emptyList(),
    val colorByAccount: Boolean = true,
    /** Prikazuju se samo događaji ovog maila; prazno = svi mailovi. */
    val viewAccount: String = "",
    /** Filtar po odgovoru: "accepted", "pending", "declined" ili prazno = sve. */
    val viewResponse: String = "",
    /** Račun čiji se odgovor („Potvrđeno”) prikazuje; prazno = svaki račun svoj. */
    val confirmAccount: String = "",
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** Ikona aplikacije pokazuje današnji datum. */
    val dateIcon: Boolean = false,
    /** Jezik aplikacije: "hr" (zadano) ili "en". */
    val language: String = "hr",
    val accent: Long = 0xFFE95420,
    val notifMode: NotifMode = NotifMode.SYSTEM,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val kindModes: Map<NotifKind, NotifMode?> = emptyMap(),
    val quietEnabled: Boolean = false,
    val quietFrom: Int = 22 * 60,
    val quietTo: Int = 7 * 60,
    val dailyTime: Int = 7 * 60,
    val keywords: List<String> = emptyList(),
    val kwTitle: Boolean = true,
    val kwDescription: Boolean = true,
    val kwLocation: Boolean = false,
    val kwWholeWords: Boolean = true,
    val syncMinutes: Int = 30,
    val wifiOnly: Boolean = false,
    val syncOnOpen: Boolean = true,
    val hiddenCalendars: Set<String> = emptySet(),
    val lastSync: Long = 0L,
)

class Prefs(context: Context) {
    private val sp: SharedPreferences = context.getSharedPreferences("gwork", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<Settings> = _state.asStateFlow()
    val value: Settings get() = _state.value

    private fun load(): Settings {
        val kinds = NotifKind.entries.associateWith { k ->
            sp.getString("kind_${k.name}", null)?.let { runCatching { NotifMode.valueOf(it) }.getOrNull() }
        }
        val kw = runCatching {
            val a = JSONArray(sp.getString("keywords", "[]"))
            List(a.length()) { a.getString(it) }
        }.getOrDefault(emptyList())
        val accounts = runCatching {
            val a = JSONArray(sp.getString("accounts", "[]"))
            List(a.length()) {
                val o = a.getJSONObject(it)
                AccountInfo(o.getString("id"), o.getLong("color"), o.optBoolean("visible", true), o.optBoolean("confirmed", true), o.optBoolean("editable", true), o.optBoolean("keywords", true), o.optLong("markColor", 0L),
                    o.optString("notifOff", "").split(",").filter { it.isNotBlank() }.toSet(), o.optBoolean("newsOnly", false))
            }
        }.getOrDefault(emptyList())
        return Settings(
            accounts = accounts,
            colorByAccount = sp.getBoolean("colorByAccount", true),
            viewAccount = sp.getString("viewAccount", "") ?: "",
            viewResponse = sp.getString("viewResponse", "") ?: "",
            confirmAccount = sp.getString("confirmAccount", "") ?: "",
            clientId = sp.getString("clientId", "") ?: "",
            accountEmail = sp.getString("accountEmail", "") ?: "",
            dateIcon = sp.getBoolean("dateIcon", false),
            language = sp.getString("language", "hr") ?: "hr",
            theme = runCatching { ThemeMode.valueOf(sp.getString("theme", "SYSTEM")!!) }.getOrDefault(ThemeMode.SYSTEM),
            accent = sp.getLong("accent", 0xFFE95420),
            notifMode = runCatching { NotifMode.valueOf(sp.getString("notifMode", "SYSTEM")!!) }.getOrDefault(NotifMode.SYSTEM),
            sound = sp.getBoolean("sound", true),
            vibration = sp.getBoolean("vibration", true),
            kindModes = kinds,
            quietEnabled = sp.getBoolean("quietEnabled", false),
            quietFrom = sp.getInt("quietFrom", 22 * 60),
            quietTo = sp.getInt("quietTo", 7 * 60),
            dailyTime = sp.getInt("dailyTime", 7 * 60),
            keywords = kw,
            kwTitle = sp.getBoolean("kwTitle", true),
            kwDescription = sp.getBoolean("kwDescription", true),
            kwLocation = sp.getBoolean("kwLocation", false),
            kwWholeWords = sp.getBoolean("kwWholeWords", true),
            syncMinutes = sp.getInt("syncMinutes", 30),
            wifiOnly = sp.getBoolean("wifiOnly", false),
            syncOnOpen = sp.getBoolean("syncOnOpen", true),
            hiddenCalendars = sp.getStringSet("hiddenCalendars", emptySet())?.toSet() ?: emptySet(),
            lastSync = sp.getLong("lastSync", 0L),
        )
    }

    fun update(block: (Settings) -> Settings) {
        val n = block(_state.value)
        sp.edit().apply {
            putString("clientId", n.clientId)
            putString("accountEmail", n.accountEmail)
            putString("accounts", JSONArray(n.accounts.map {
                org.json.JSONObject().put("id", it.id).put("color", it.color).put("visible", it.visible).put("confirmed", it.confirmed).put("editable", it.editable).put("keywords", it.keywords).put("markColor", it.markColor).put("notifOff", it.notifOff.joinToString(",")).put("newsOnly", it.newsOnly)
            }).toString())
            putBoolean("colorByAccount", n.colorByAccount)
            putString("viewAccount", n.viewAccount)
            putString("viewResponse", n.viewResponse)
            putString("confirmAccount", n.confirmAccount)
            putString("theme", n.theme.name)
            putBoolean("dateIcon", n.dateIcon)
            putString("language", n.language)
            putLong("accent", n.accent)
            putString("notifMode", n.notifMode.name)
            putBoolean("sound", n.sound)
            putBoolean("vibration", n.vibration)
            NotifKind.entries.forEach { k ->
                val m = n.kindModes[k]
                if (m == null) remove("kind_${k.name}") else putString("kind_${k.name}", m.name)
            }
            putBoolean("quietEnabled", n.quietEnabled)
            putInt("quietFrom", n.quietFrom)
            putInt("quietTo", n.quietTo)
            putInt("dailyTime", n.dailyTime)
            putString("keywords", JSONArray(n.keywords).toString())
            putBoolean("kwTitle", n.kwTitle)
            putBoolean("kwDescription", n.kwDescription)
            putBoolean("kwLocation", n.kwLocation)
            putBoolean("kwWholeWords", n.kwWholeWords)
            putInt("syncMinutes", n.syncMinutes)
            putBoolean("wifiOnly", n.wifiOnly)
            putBoolean("syncOnOpen", n.syncOnOpen)
            putStringSet("hiddenCalendars", n.hiddenCalendars)
            putLong("lastSync", n.lastSync)
        }.apply()
        _state.value = n
    }
}
