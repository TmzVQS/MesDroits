package app.mesdroits.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Les droits qu'on peut exercer auprès d'un organisme (RGPD). */
enum class Right(val title: String, val article: String, val short: String, val explain: String) {
    ACCESS("Accès", "article 15", "Savoir ce qu'ils ont sur moi",
        "L'organisme doit te dire s'il a des données sur toi, t'en donner une copie, et expliquer pourquoi il les a, à qui il les transmet, combien de temps il les garde et d'où elles viennent."),
    ERASURE("Effacement", "article 17", "Faire supprimer mes données",
        "Tu peux demander la suppression de tes données, notamment si elles ne sont plus utiles, si tu retires ton consentement ou si tu t'opposes à leur utilisation. Certaines obligations légales (factures, par exemple) peuvent limiter l'effacement."),
    OBJECTION("Opposition à la prospection", "article 21", "Ne plus recevoir de publicité",
        "Pour la prospection commerciale (mails, SMS, appels, courriers publicitaires, profilage publicitaire), l'opposition est absolue : l'organisme doit arrêter, sans que tu aies à te justifier."),
    RECTIFICATION("Rectification", "article 16", "Corriger des données fausses",
        "Tu peux faire corriger des données inexactes et compléter des données incomplètes."),
    PORTABILITY("Portabilité", "article 20", "Récupérer mes données dans un fichier",
        "Pour les données que tu as fournies (compte, historique…), tu peux les recevoir dans un format courant et lisible par une machine, pour les réutiliser ailleurs."),
}

enum class Status(val label: String) {
    DRAFT("Brouillon"), SENT("Envoyée"), ANSWERED("Réponse reçue"), CNIL("Plainte à la CNIL"), CLOSED("Classée"),
}

enum class Channel(val label: String) { EMAIL("Par mail"), POST("Par courrier recommandé"), FORM("Par un formulaire en ligne") }

data class Identity(
    val firstName: String = "", val lastName: String = "", val address: String = "", val email: String = "", val phone: String = "",
) {
    val fullName: String get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
    val complete: Boolean get() = firstName.isNotBlank() && lastName.isNotBlank() && (email.isNotBlank() || address.isNotBlank())

    fun toJson() = JSONObject().put("fn", firstName).put("ln", lastName).put("adr", address).put("mail", email).put("tel", phone)

    companion object {
        fun fromJson(o: JSONObject) = Identity(o.optString("fn"), o.optString("ln"), o.optString("adr"), o.optString("mail"), o.optString("tel"))
    }
}

/** Une demande adressée à un organisme, et son suivi. */
data class Request(
    val id: String,
    val right: Right,
    val org: String,
    /** Adresse mail du délégué à la protection des données, ou adresse postale. */
    val contact: String,
    /** Numéro de client, identifiant de compte, adresse mail utilisée chez eux… */
    val customerId: String = "",
    /** Précisions : ce qu'il faut corriger, les données visées, le contexte. */
    val details: String = "",
    val created: LocalDate,
    val sent: LocalDate? = null,
    val channel: Channel? = null,
    /** L'organisme a annoncé une prolongation (deux mois de plus, article 12.3). */
    val extended: Boolean = false,
    val status: Status = Status.DRAFT,
    val reminded: LocalDate? = null,
    val closedOn: LocalDate? = null,
    val notes: String = "",
) {
    val contactIsEmail: Boolean get() = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""").matches(contact.trim())

    /** Date limite de réponse : un mois après l'envoi, trois si l'organisme a prolongé. */
    val deadline: LocalDate? get() = sent?.plusMonths(if (extended) 3 else 1)

    val waiting: Boolean get() = status == Status.SENT

    /** Jours restants (négatif : en retard), seulement pour une demande en attente. */
    fun daysLeft(today: LocalDate): Long? = deadline?.takeIf { waiting }?.let { ChronoUnit.DAYS.between(today, it) }

    fun overdue(today: LocalDate): Boolean = (daysLeft(today) ?: 0) < 0

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("right", right.name); put("org", org); put("contact", contact); put("cid", customerId); put("details", details)
        put("created", created.toString()); sent?.let { put("sent", it.toString()) }; channel?.let { put("channel", it.name) }
        put("ext", extended); put("status", status.name); reminded?.let { put("reminded", it.toString()) }
        closedOn?.let { put("closed", it.toString()) }; put("notes", notes)
    }

    companion object {
        private fun date(o: JSONObject, k: String) = o.optString(k).takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        fun fromJson(o: JSONObject): Request? = runCatching {
            Request(
                id = o.getString("id"), right = Right.valueOf(o.getString("right")), org = o.optString("org"), contact = o.optString("contact"),
                customerId = o.optString("cid"), details = o.optString("details"), created = date(o, "created") ?: LocalDate.now(),
                sent = date(o, "sent"), channel = o.optString("channel").let { c -> Channel.entries.firstOrNull { it.name == c } },
                extended = o.optBoolean("ext"), status = o.optString("status").let { s -> Status.entries.firstOrNull { it.name == s } } ?: Status.DRAFT,
                reminded = date(o, "reminded"), closedOn = date(o, "closed"), notes = o.optString("notes"),
            )
        }.getOrNull()

        fun listToJson(list: List<Request>): String = JSONArray(list.map { it.toJson() }).toString(1)
        fun listFromJson(s: String): List<Request> = runCatching {
            val a = JSONArray(s); (0 until a.length()).mapNotNull { fromJson(a.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }
}
