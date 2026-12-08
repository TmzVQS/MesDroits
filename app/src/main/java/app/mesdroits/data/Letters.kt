package app.mesdroits.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class Letter(val subject: String, val body: String)

/**
 * Lettres de demande, de relance et résumé pour une plainte, d'après le RGPD et les modèles de la CNIL.
 * Aucune formule juridique inventée : chaque lettre cite l'article du droit exercé et le délai de l'article 12.
 */
object Letters {
    private val longDate = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH)
    fun date(d: LocalDate): String = longDate.format(d)

    private fun header(me: Identity, r: Request, today: LocalDate): String = buildString {
        if (me.fullName.isNotBlank()) appendLine(me.fullName)
        if (me.address.isNotBlank()) appendLine(me.address.trim())
        if (me.email.isNotBlank()) appendLine(me.email)
        if (me.phone.isNotBlank()) appendLine(me.phone)
        appendLine()
        appendLine(r.org.ifBlank { "Madame, Monsieur" })
        appendLine("À l'attention du délégué à la protection des données")
        if (!r.contactIsEmail && r.contact.isNotBlank()) appendLine(r.contact.trim())
        appendLine()
        appendLine("Le ${date(today)}")
        appendLine()
    }

    private fun who(me: Identity, r: Request): String = buildString {
        append("Je m'appelle ${me.fullName.ifBlank { "[prénom nom]" }}")
        val ids = listOfNotNull(
            r.customerId.trim().takeIf { it.isNotEmpty() }?.let { "identifiant chez vous : $it" },
            me.email.trim().takeIf { it.isNotEmpty() }?.let { "adresse mail : $it" },
        )
        if (ids.isNotEmpty()) append(" (${ids.joinToString(" ; ")})")
        append(".")
    }

    private const val IDENTITY_NOTE = "Si vous avez un doute raisonnable sur mon identité, vous pouvez me demander les informations nécessaires pour la vérifier (article 12.6 du RGPD)."
    private const val DEADLINE_NOTE = "Je vous remercie de me répondre dans un délai d'un mois à compter de la réception de cette demande (article 12.3 du RGPD). Si vous devez prolonger ce délai, merci de m'en informer dans ce même délai, en m'en donnant les raisons."

    fun request(r: Request, me: Identity, today: LocalDate = LocalDate.now()): Letter {
        val details = r.details.trim()
        val (subject, core) = when (r.right) {
            Right.ACCESS -> "Demande d'accès à mes données personnelles (article 15 du RGPD)" to buildString {
                appendLine("En application de l'article 15 du Règlement général sur la protection des données (RGPD), je vous demande :")
                appendLine("- de me confirmer si vous traitez des données personnelles me concernant ;")
                appendLine("- de m'en communiquer une copie ;")
                appendLine("- de m'indiquer les finalités de ces traitements, les catégories de données, les destinataires à qui elles ont été ou seront communiquées, leur durée de conservation, leur source si elles n'ont pas été collectées auprès de moi, et l'existence éventuelle d'une prise de décision automatisée ou d'un profilage.")
                if (details.isNotEmpty()) { appendLine(); appendLine("Précisions : $details") }
                appendLine()
                append("Cette communication est gratuite (article 12.5 du RGPD). Une copie sous forme électronique me convient.")
            }
            Right.ERASURE -> "Demande d'effacement de mes données personnelles (article 17 du RGPD)" to buildString {
                appendLine("En application de l'article 17 du Règlement général sur la protection des données (RGPD), je vous demande d'effacer l'ensemble des données personnelles me concernant que vous détenez, ainsi que mon compte s'il existe.")
                if (details.isNotEmpty()) { appendLine(); appendLine("Précisions : $details") }
                appendLine()
                appendLine("Si vous avez transmis ces données à d'autres organismes, je vous demande de les informer de cette demande (article 19 du RGPD).")
                append("Si une obligation légale vous impose de conserver certaines données, merci de me préciser lesquelles, pour quelle raison et jusqu'à quand.")
            }
            Right.OBJECTION -> "Opposition à la prospection commerciale (article 21 du RGPD)" to buildString {
                appendLine("En application des articles 21.2 et 21.3 du Règlement général sur la protection des données (RGPD), je m'oppose à toute utilisation de mes données personnelles à des fins de prospection commerciale, y compris le profilage lié à cette prospection, par vous-même et par vos partenaires.")
                appendLine()
                appendLine("Je vous demande en conséquence de ne plus m'adresser de sollicitations commerciales, par quelque moyen que ce soit (mail, SMS, téléphone, courrier), et de ne plus transmettre mes données à des tiers à ces fins.")
                if (details.isNotEmpty()) { appendLine(); appendLine("Précisions : $details") }
                appendLine()
                append("Ce droit d'opposition n'a pas à être motivé.")
            }
            Right.RECTIFICATION -> "Demande de rectification de mes données personnelles (article 16 du RGPD)" to buildString {
                appendLine("En application de l'article 16 du Règlement général sur la protection des données (RGPD), je vous demande de rectifier les données inexactes me concernant, ou de compléter les données incomplètes, comme suit :")
                appendLine(details.ifEmpty { "[données à corriger, et leur valeur exacte]" })
                appendLine()
                append("Merci de m'adresser une confirmation des modifications effectuées et d'en informer les destinataires de ces données (article 19 du RGPD).")
            }
            Right.PORTABILITY -> "Demande de portabilité de mes données personnelles (article 20 du RGPD)" to buildString {
                appendLine("En application de l'article 20 du Règlement général sur la protection des données (RGPD), je vous demande de me transmettre les données personnelles me concernant que je vous ai fournies, dans un format structuré, couramment utilisé et lisible par machine (par exemple CSV ou JSON).")
                if (details.isNotEmpty()) { appendLine(); appendLine("Précisions : $details") }
            }
        }
        val body = buildString {
            append(header(me, r, today))
            appendLine("Objet : $subject")
            appendLine()
            appendLine("Madame, Monsieur,")
            appendLine()
            appendLine(who(me, r))
            appendLine()
            appendLine(core.trim())
            appendLine()
            appendLine(DEADLINE_NOTE)
            appendLine()
            appendLine(IDENTITY_NOTE)
            appendLine()
            appendLine("Je vous prie d'agréer, Madame, Monsieur, l'expression de mes salutations distinguées.")
            appendLine()
            append(me.fullName.ifBlank { "[prénom nom]" })
        }
        return Letter(subject, body)
    }

    /** Relance après le délai : rappelle la première demande et la possibilité de saisir la CNIL. */
    fun reminder(r: Request, me: Identity, today: LocalDate = LocalDate.now()): Letter {
        val sent = r.sent ?: today
        val subject = "Relance : ${request(r, me, sent).subject.replaceFirstChar { it.lowercase() }}"
        val body = buildString {
            append(header(me, r, today))
            appendLine("Objet : $subject")
            appendLine()
            appendLine("Madame, Monsieur,")
            appendLine()
            appendLine("Le ${date(sent)}, je vous ai adressé ${if (r.channel != null) r.channel.label.lowercase() + " " else ""}une demande au titre de l'${r.right.article} du Règlement général sur la protection des données (RGPD) : ${r.right.short.replaceFirstChar { it.lowercase() }}. ${who(me, r)}")
            appendLine()
            appendLine("Le délai d'un mois prévu par l'article 12.3 du RGPD${if (r.extended) ", prolongé de deux mois," else ""} est dépassé et je n'ai pas reçu de réponse complète.")
            appendLine()
            appendLine("Je vous demande d'y donner suite sans délai. À défaut de réponse dans les quinze jours, je saisirai la Commission nationale de l'informatique et des libertés (CNIL).")
            appendLine()
            appendLine("Vous trouverez ci-dessous le texte de ma demande initiale.")
            appendLine()
            appendLine("Je vous prie d'agréer, Madame, Monsieur, l'expression de mes salutations distinguées.")
            appendLine()
            appendLine(me.fullName.ifBlank { "[prénom nom]" })
            appendLine()
            appendLine("— Demande du ${date(sent)} —")
            appendLine()
            append(request(r, me, sent).body)
        }
        return Letter(subject, body)
    }

    /** Ce qu'il faut pour une plainte en ligne à la CNIL, prêt à copier. */
    fun complaint(r: Request, me: Identity, today: LocalDate = LocalDate.now()): String = buildString {
        appendLine("Organisme mis en cause : ${r.org}")
        if (r.contact.isNotBlank()) appendLine("Contact utilisé : ${r.contact.trim()}")
        appendLine("Droit exercé : ${r.right.title} (${r.right.article} du RGPD)")
        r.sent?.let { appendLine("Demande envoyée le ${date(it)}${r.channel?.let { c -> " " + c.label.lowercase() } ?: ""}") }
        r.reminded?.let { appendLine("Relance envoyée le ${date(it)}") }
        r.deadline?.let { appendLine("Date limite de réponse : ${date(it)}${if (r.extended) " (après prolongation annoncée par l'organisme)" else ""}") }
        appendLine()
        appendLine("Faits : le ${r.sent?.let { date(it) } ?: "[date]"}, j'ai demandé à ${r.org} ${when (r.right) {
            Right.ACCESS -> "l'accès à mes données personnelles"
            Right.ERASURE -> "l'effacement de mes données personnelles"
            Right.OBJECTION -> "de ne plus utiliser mes données à des fins de prospection commerciale"
            Right.RECTIFICATION -> "la rectification de mes données personnelles"
            Right.PORTABILITY -> "la portabilité de mes données personnelles"
        }}. ${if (r.status == Status.ANSWERED) "La réponse reçue est insatisfaisante." else "Au ${date(today)}, je n'ai pas obtenu de réponse satisfaisante dans le délai légal."}")
        if (r.notes.isNotBlank()) appendLine("Remarques : ${r.notes.trim()}")
        appendLine()
        append("Pièces à joindre : la demande initiale, la relance éventuelle, les preuves d'envoi (accusé de réception, mail) et la réponse reçue s'il y en a une.")
    }

    /** Adresse de la plainte en ligne. */
    const val CNIL_URL = "https://www.cnil.fr/fr/plaintes"
}
