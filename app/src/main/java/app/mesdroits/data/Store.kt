package app.mesdroits.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.UUID

/** Demandes et identité : un petit fichier JSON dans le stockage privé de l'appli, rien d'autre. */
class Store(context: Context) {
    private val file = File(context.filesDir, "demandes.json")
    private val prefs = context.getSharedPreferences("mesdroits", Context.MODE_PRIVATE)

    private val _requests = MutableStateFlow(load())
    val requests: StateFlow<List<Request>> = _requests.asStateFlow()

    private val _identity = MutableStateFlow(runCatching { Identity.fromJson(JSONObject(prefs.getString("identite", "{}")!!)) }.getOrDefault(Identity()))
    val identity: StateFlow<Identity> = _identity.asStateFlow()

    var autoCheckUpdates: Boolean
        get() = prefs.getBoolean("maj_auto", true)
        set(v) { prefs.edit().putBoolean("maj_auto", v).apply() }

    /** Apparence : « auto », « light » ou « dark ». */
    var theme: String
        get() = prefs.getString("apparence", null)?.takeIf { it == "light" || it == "dark" } ?: "auto"
        set(v) { prefs.edit().putString("apparence", v).apply() }

    /** Demandes dont l'échéance dépassée a déjà été notifiée. */
    var notified: Set<String>
        get() = prefs.getStringSet("notifiees", emptySet()).orEmpty()
        set(v) { prefs.edit().putStringSet("notifiees", v).apply() }

    private fun load(): List<Request> = if (file.exists()) Request.listFromJson(file.readText()) else emptyList()

    @Synchronized private fun save(list: List<Request>) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(Request.listToJson(list))
        tmp.renameTo(file)
        _requests.value = list
    }

    fun get(id: String): Request? = _requests.value.firstOrNull { it.id == id }

    fun create(right: Right, org: String, contact: String, customerId: String, details: String): Request {
        val r = Request(UUID.randomUUID().toString(), right, org.trim(), contact.trim(), customerId.trim(), details.trim(), LocalDate.now())
        save(_requests.value + r)
        return r
    }

    fun update(r: Request) { save(_requests.value.map { if (it.id == r.id) r else it }) }

    fun delete(id: String) { save(_requests.value.filterNot { it.id == id }) }

    fun setIdentity(i: Identity) {
        prefs.edit().putString("identite", i.toJson().toString()).apply()
        _identity.value = i
    }
}
