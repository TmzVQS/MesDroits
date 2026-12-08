package app.mesdroits.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mesdroits.BuildConfig
import app.mesdroits.data.Channel
import app.mesdroits.data.Identity
import app.mesdroits.data.Letters
import app.mesdroits.data.Request
import app.mesdroits.data.Right
import app.mesdroits.data.Status
import app.mesdroits.update.Updater
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// ---------------------------------------------------------------------- briques

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Page(title: String, vm: AppViewModel, actions: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(title, maxLines = 1) },
            navigationIcon = { IconButton(onClick = { vm.back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour") } },
            actions = { actions() })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(horizontal = 16.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.surfaceContainerLow, onClick: (() -> Unit)? = null,
                  content: @Composable ColumnScope.() -> Unit) {
    Card(modifier.fillMaxWidth().then(if (onClick != null) Modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = color)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

@Composable
private fun Label(t: String) = Text(t, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = 8.dp))

@Composable
private fun Pill(text: String, bg: Color, fg: Color) {
    Text(text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = fg,
        modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(bg).padding(horizontal = 10.dp, vertical = 3.dp))
}

@Composable
private fun StatusPill(r: Request, today: LocalDate) {
    val c = MaterialTheme.colorScheme
    val left = r.daysLeft(today)
    when {
        left != null && left < 0 -> Pill("En retard de ${-left} j", c.errorContainer, c.onErrorContainer)
        left != null -> Pill(if (left == 0L) "Échéance aujourd'hui" else "Encore $left j", c.secondaryContainer, c.onSecondaryContainer)
        r.status == Status.DRAFT -> Pill("Brouillon", c.surfaceContainerHighest, c.onSurfaceVariant)
        else -> Pill(r.status.label, c.tertiaryContainer, c.onTertiaryContainer)
    }
}

// ---------------------------------------------------------------------- accueil

@Composable
fun HomeScreen(vm: AppViewModel) {
    val list by vm.store.requests.collectAsStateWithLifecycle()
    val me by vm.store.identity.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val c = MaterialTheme.colorScheme
    val waiting = list.filter { it.waiting }.sortedBy { it.deadline }
    val drafts = list.filter { it.status == Status.DRAFT }.sortedByDescending { it.created }
    val done = list.filter { it.status in setOf(Status.ANSWERED, Status.CNIL, Status.CLOSED) }.sortedByDescending { it.closedOn ?: it.created }
    Scaffold(floatingActionButton = {
        ExtendedFloatingActionButton(onClick = { vm.push(Screen.New) }, icon = { Icon(Icons.Rounded.Add, null) }, text = { Text("Nouvelle demande") })
    }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Mes droits", fontSize = 30.sp, fontWeight = FontWeight.Bold)
                        Text("Tes données personnelles, tes demandes, leurs délais.", color = c.onSurfaceVariant)
                    }
                    IconButton(onClick = { vm.push(Screen.Identity) }) { Icon(Icons.Rounded.Badge, "Mon identité") }
                    IconButton(onClick = { vm.push(Screen.About) }) { Icon(Icons.Rounded.Info, "À propos") }
                }
            }
            if (!me.complete) item {
                Panel(color = c.secondaryContainer, onClick = { vm.push(Screen.Identity) }) {
                    Text("Renseigne ton identité", fontWeight = FontWeight.SemiBold, color = c.onSecondaryContainer)
                    Text("Nom, adresse mail ou postale : ils remplissent les lettres. Ils restent sur ce téléphone.", color = c.onSecondaryContainer, fontSize = 14.sp)
                }
            }
            if (list.isEmpty()) item {
                Panel {
                    Text("Ce que tu peux demander", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    Text("Le RGPD te permet de savoir ce qu'une entreprise ou une administration sait sur toi, de le faire corriger ou supprimer, et d'arrêter la publicité. Elle doit répondre en un mois. Mes droits écrit la lettre, garde la date et te prévient si personne ne répond.",
                        color = c.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Right.entries.forEach { r -> Text("• ${r.short} (${r.article})", fontSize = 14.5.sp) }
                }
            }
            if (waiting.isNotEmpty()) { item { Label("En attente de réponse") }; items(waiting, key = { it.id }) { RequestRow(vm, it, today) } }
            if (drafts.isNotEmpty()) { item { Label("À envoyer") }; items(drafts, key = { it.id }) { RequestRow(vm, it, today) } }
            if (done.isNotEmpty()) { item { Label("Terminées") }; items(done, key = { it.id }) { RequestRow(vm, it, today) } }
        }
    }
}

@Composable
private fun RequestRow(vm: AppViewModel, r: Request, today: LocalDate) {
    Panel(onClick = { vm.push(Screen.Detail(r.id)) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.org.ifBlank { "Organisme" }, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
            StatusPill(r, today)
        }
        Text(r.right.title + (r.sent?.let { " · envoyée le ${Letters.date(it)}" } ?: ""), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
    }
}

// ---------------------------------------------------------------------- nouvelle demande

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewScreen(vm: AppViewModel) {
    var right by rememberSaveable { mutableStateOf<Right?>(null) }
    var org by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var customer by rememberSaveable { mutableStateOf("") }
    var details by rememberSaveable { mutableStateOf("") }
    val c = MaterialTheme.colorScheme
    Page("Nouvelle demande", vm) {
        Label("1. Ce que tu veux")
        Right.entries.forEach { r ->
            val on = right == r
            Card(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { right = r }, shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = if (on) c.primaryContainer else c.surfaceContainerLow),
                border = if (on) BorderStroke(2.dp, c.primary) else null) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(r.short, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text("${r.title} · ${r.article} du RGPD", fontSize = 13.sp, color = c.primary)
                    if (on) Text(r.explain, fontSize = 14.5.sp, color = c.onSurfaceVariant)
                }
            }
        }
        Label("2. À qui")
        OutlinedTextField(org, { org = it }, label = { Text("Entreprise ou administration") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(contact, { contact = it }, label = { Text("Mail du délégué à la protection des données, ou adresse postale") },
            supportingText = { Text("Souvent dans la « politique de confidentialité » du site, cherche « DPO » ou « données personnelles ».") },
            minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(customer, { customer = it }, label = { Text("Ton identifiant chez eux (facultatif)") },
            supportingText = { Text("Numéro de client, adresse mail ou téléphone utilisés chez eux.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(details, { details = it },
            label = { Text(if (right == Right.RECTIFICATION) "Ce qu'il faut corriger" else "Précisions (facultatif)") },
            placeholder = { Text(when (right) {
                Right.RECTIFICATION -> "Mon adresse est … et non …"
                Right.OBJECTION -> "Je reçois des SMS publicitaires au 06…"
                Right.ERASURE -> "Je n'utilise plus mon compte depuis 2022."
                else -> "Contexte, données visées…"
            }) }, minLines = 3, modifier = Modifier.fillMaxWidth())
        val ok = right != null && org.isNotBlank() && (right != Right.RECTIFICATION || details.isNotBlank())
        Button(onClick = { vm.create(right!!, org, contact, customer, details) }, enabled = ok, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Écrire la lettre")
        }
    }
}

// ---------------------------------------------------------------------- détail

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(vm: AppViewModel, id: String) {
    val list by vm.store.requests.collectAsStateWithLifecycle()
    val me by vm.store.identity.collectAsStateWithLifecycle()
    val r = list.firstOrNull { it.id == id } ?: run { vm.back(); return }
    val context = LocalContext.current
    val today = LocalDate.now()
    val c = MaterialTheme.colorScheme
    var sending by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf<Status?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var showReminder by rememberSaveable { mutableStateOf(false) }
    val letter = if (showReminder) Letters.reminder(r, me, today) else Letters.request(r, me, if (r.sent != null) r.sent else today)

    Page(r.org.ifBlank { "Demande" }, vm, actions = {
        IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, "Supprimer la demande") }
    }) {
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(r.right.short, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
                StatusPill(r, today)
            }
            Text("${r.right.title} · ${r.right.article} du RGPD", fontSize = 13.5.sp, color = c.primary)
            if (r.contact.isNotBlank()) Text(r.contact, color = c.onSurfaceVariant, fontSize = 14.5.sp)
            if (r.sent != null) {
                val d = r.deadline!!
                Text("Envoyée le ${Letters.date(r.sent)} ${r.channel?.label?.lowercase().orEmpty()}. Réponse attendue au plus tard le ${Letters.date(d)}${if (r.extended) " (délai prolongé)" else ""}.",
                    fontSize = 14.5.sp)
                if (r.waiting) {
                    val total = java.time.temporal.ChronoUnit.DAYS.between(r.sent, d).coerceAtLeast(1)
                    val gone = java.time.temporal.ChronoUnit.DAYS.between(r.sent, today).coerceIn(0, total)
                    LinearProgressIndicator({ gone.toFloat() / total }, Modifier.fillMaxWidth().padding(top = 4.dp),
                        color = if (r.overdue(today)) c.error else c.primary)
                }
                r.reminded?.let { Text("Relance envoyée le ${Letters.date(it)}.", fontSize = 14.sp, color = c.onSurfaceVariant) }
            }
            if (r.notes.isNotBlank()) Text("Note : ${r.notes}", fontSize = 14.sp, color = c.onSurfaceVariant)
            TextButton(onClick = { editing = true }, contentPadding = PaddingValues(0.dp)) { Text("Modifier l'organisme ou les précisions") }
        }

        // Ce qu'il y a à faire maintenant
        when {
            r.status == Status.DRAFT -> Panel(color = c.primaryContainer) {
                Text("Prochaine étape : envoyer la lettre", fontWeight = FontWeight.SemiBold, color = c.onPrimaryContainer)
                Text(if (r.contactIsEmail) "Envoie-la par mail, puis indique-le ici : le délai d'un mois commence." else
                    "Pour un courrier, garde la preuve d'envoi (recommandé avec accusé de réception). Puis indique-le ici.", fontSize = 14.5.sp, color = c.onPrimaryContainer)
                Button(onClick = { sending = true }) { Text("J'ai envoyé la demande") }
            }
            r.waiting && r.overdue(today) -> Panel(color = c.errorContainer) {
                Text("Le délai est dépassé", fontWeight = FontWeight.SemiBold, color = c.onErrorContainer)
                Text("Relance d'abord l'organisme (lettre ci-dessous). Sans réponse sous quinze jours, tu peux porter plainte auprès de la CNIL : c'est gratuit et en ligne.",
                    fontSize = 14.5.sp, color = c.onErrorContainer)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showReminder = true }) { Text("Lettre de relance") }
                    OutlinedButton(onClick = { closing = Status.CNIL }) { Text("Saisir la CNIL") }
                    TextButton(onClick = { closing = Status.ANSWERED }) { Text("Réponse reçue") }
                }
            }
            r.waiting -> Panel {
                Text("En attente", fontWeight = FontWeight.SemiBold)
                Text("Tu seras prévenu si l'organisme n'a pas répondu à la date limite.", fontSize = 14.5.sp, color = c.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { closing = Status.ANSWERED }) { Text("Réponse reçue") }
                    OutlinedButton(onClick = { vm.markExtended(r, !r.extended) }) { Text(if (r.extended) "Annuler la prolongation" else "Ils prolongent le délai") }
                }
                Text("Un organisme peut prolonger de deux mois s'il te prévient dans le premier mois, en expliquant pourquoi (article 12.3).", fontSize = 13.sp, color = c.onSurfaceVariant)
            }
            else -> Panel {
                Text(r.status.label + (r.closedOn?.let { " le ${Letters.date(it)}" } ?: ""), fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (r.status != Status.CNIL) OutlinedButton(onClick = { closing = Status.CNIL }) { Text("Saisir la CNIL") }
                    TextButton(onClick = { vm.reopen(r) }) { Text("Rouvrir") }
                }
            }
        }
        if (r.waiting && !r.overdue(today)) TextButton(onClick = { showReminder = !showReminder }) {
            Text(if (showReminder) "Revoir la demande" else "Préparer une relance")
        }
        if (r.status == Status.CNIL || closing == Status.CNIL) CnilPanel(vm, r, me)

        Label(if (showReminder) "Lettre de relance" else "Ta lettre")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (r.contactIsEmail) Button(onClick = { vm.email(context, r.contact, letter); if (showReminder) vm.markReminded(r) }) {
                Icon(Icons.Rounded.Mail, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Envoyer par mail")
            }
            OutlinedButton(onClick = { vm.copy(context, "Lettre", letter.body); if (showReminder) vm.markReminded(r) }) {
                Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Copier")
            }
            OutlinedButton(onClick = { vm.sharePdf(context, letter, "${if (showReminder) "Relance" else "Demande"} ${r.right.title} - ${r.org}"); if (showReminder) vm.markReminded(r) }) {
                Icon(Icons.Rounded.PictureAsPdf, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("PDF à imprimer")
            }
        }
        if (!me.complete) Text("Ton identité n'est pas complète : la lettre contient des [crochets] à remplir.", color = c.error, fontSize = 14.sp)
        Panel(color = c.surfaceContainerLowest) {
            Text(letter.body, fontFamily = FontFamily.Serif, fontSize = 14.5.sp, lineHeight = 21.sp)
        }
    }

    if (sending) SentDialog(r.contactIsEmail, onDismiss = { sending = false }) { ch, d -> vm.markSent(r, ch, d); sending = false }
    closing?.let { st -> if (st != Status.CNIL) CloseDialog(r, st, onDismiss = { closing = null }) { notes -> vm.close(r, st, notes); closing = null } }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false },
        title = { Text("Supprimer cette demande ?") }, text = { Text("Son suivi sera perdu. La lettre déjà envoyée reste valable.") },
        confirmButton = { Button(onClick = { confirmDelete = false; vm.delete(r.id) }) { Text("Supprimer") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annuler") } })
    if (editing) EditDialog(r, onDismiss = { editing = false }) { vm.update(it); editing = false }
}

@Composable
private fun CnilPanel(vm: AppViewModel, r: Request, me: Identity) {
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val summary = Letters.complaint(r, me)
    Panel(color = c.tertiaryContainer) {
        Text("Porter plainte auprès de la CNIL", fontWeight = FontWeight.SemiBold, color = c.onTertiaryContainer)
        Text("La plainte se fait en ligne sur cnil.fr, rubrique « Plaintes ». Copie ce résumé et joins tes preuves d'envoi.",
            fontSize = 14.5.sp, color = c.onTertiaryContainer)
        Text(summary, fontSize = 13.5.sp, color = c.onTertiaryContainer, modifier = Modifier.padding(vertical = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.copy(context, "Plainte CNIL", summary) }) { Text("Copier le résumé") }
            OutlinedButton(onClick = {
                vm.openUrl(context, Letters.CNIL_URL)
                if (r.status != Status.CNIL) vm.close(r, Status.CNIL, r.notes)
            }) { Text("Ouvrir cnil.fr") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SentDialog(email: Boolean, onDismiss: () -> Unit, onDone: (Channel, LocalDate) -> Unit) {
    var channel by remember { mutableStateOf(if (email) Channel.EMAIL else Channel.POST) }
    var pick by remember { mutableStateOf(false) }
    var day by remember { mutableStateOf(LocalDate.now()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Demande envoyée") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Channel.entries.forEach { ch -> FilterChip(channel == ch, { channel = ch }, label = { Text(ch.label) }) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Le ${Letters.date(day)}", Modifier.weight(1f))
                    TextButton(onClick = { pick = true }) { Text("Autre date") }
                }
                Text("Le délai court à partir de la réception : pour un courrier, garde l'accusé de réception.", fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(onClick = { onDone(channel, day) }) { Text("Enregistrer") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } })
    if (pick) {
        val utc = ZoneOffset.UTC
        val todayMs = LocalDate.now().atStartOfDay(utc).toInstant().toEpochMilli()
        val st = rememberDatePickerState(day.atStartOfDay(utc).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates { override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMs })
        DatePickerDialog(onDismissRequest = { pick = false },
            confirmButton = { TextButton(onClick = { st.selectedDateMillis?.let { day = Instant.ofEpochMilli(it).atZone(utc).toLocalDate() }; pick = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { pick = false }) { Text("Annuler") } }) { DatePicker(st) }
    }
}

@Composable
private fun CloseDialog(r: Request, status: Status, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var notes by remember { mutableStateOf(r.notes) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(status.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("La réponse est-elle complète ? Si elle ne l'est pas, tu pourras toujours relancer ou saisir la CNIL depuis cette demande.",
                    fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(notes, { notes = it }, label = { Text("Note (facultatif)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onDone(notes.trim()) }) { Text("Enregistrer") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } })
}

@Composable
private fun EditDialog(r: Request, onDismiss: () -> Unit, onDone: (Request) -> Unit) {
    var org by remember { mutableStateOf(r.org) }
    var contact by remember { mutableStateOf(r.contact) }
    var customer by remember { mutableStateOf(r.customerId) }
    var details by remember { mutableStateOf(r.details) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Modifier") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(org, { org = it }, label = { Text("Organisme") }, singleLine = true)
                OutlinedTextField(contact, { contact = it }, label = { Text("Mail ou adresse") }, minLines = 2)
                OutlinedTextField(customer, { customer = it }, label = { Text("Identifiant chez eux") }, singleLine = true)
                OutlinedTextField(details, { details = it }, label = { Text("Précisions") }, minLines = 3)
            }
        },
        confirmButton = { Button(onClick = { onDone(r.copy(org = org.trim(), contact = contact.trim(), customerId = customer.trim(), details = details.trim())) }) { Text("Enregistrer") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } })
}

// ---------------------------------------------------------------------- identité

@Composable
fun IdentityScreen(vm: AppViewModel) {
    val me by vm.store.identity.collectAsStateWithLifecycle()
    var fn by rememberSaveable { mutableStateOf(me.firstName) }
    var ln by rememberSaveable { mutableStateOf(me.lastName) }
    var adr by rememberSaveable { mutableStateOf(me.address) }
    var mail by rememberSaveable { mutableStateOf(me.email) }
    var tel by rememberSaveable { mutableStateOf(me.phone) }
    Page("Mon identité", vm) {
        Text("Ces informations remplissent tes lettres. Elles restent sur ce téléphone et ne sont envoyées qu'aux organismes à qui tu écris.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(fn, { fn = it }, label = { Text("Prénom") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(ln, { ln = it }, label = { Text("Nom") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(mail, { mail = it }, label = { Text("Adresse mail") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(adr, { adr = it }, label = { Text("Adresse postale (pour les courriers)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(tel, { tel = it }, label = { Text("Téléphone (facultatif)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.setIdentity(Identity(fn.trim(), ln.trim(), adr.trim(), mail.trim(), tel.trim())); vm.back() },
            modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Enregistrer") }
    }
}

// ---------------------------------------------------------------------- à propos

@Composable
fun AboutScreen(vm: AppViewModel) {
    val update by vm.updater.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    var auto by remember { mutableStateOf(vm.store.autoCheckUpdates) }
    Page("À propos", vm) {
        Panel {
            Text("Mes droits ${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            Text("Aucun compte, aucun serveur, aucun traqueur. Tes demandes et ton identité restent sur ce téléphone, exclues des sauvegardes d'Android. L'appli ne se connecte à Internet que pour chercher ses propres mises à jour sur GitHub.",
                color = c.onSurfaceVariant, fontSize = 14.5.sp)
        }
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mises à jour", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Switch(auto, { auto = it; vm.store.autoCheckUpdates = it })
            }
            Text(when (val u = update) {
                Updater.State.Checking -> "Recherche…"
                Updater.State.UpToDate -> "À jour"
                is Updater.State.Available -> "Version ${u.release.version} disponible" + (u.note?.let { "\n$it" } ?: "")
                is Updater.State.Downloading -> "Téléchargement… ${(u.progress * 100).toInt()} %"
                Updater.State.Installing -> "Installation…"
                is Updater.State.Error -> u.message
                else -> "Vérifier automatiquement au lancement"
            }, color = c.onSurfaceVariant, fontSize = 14.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.checkUpdate() }) { Text("Vérifier") }
                (update as? Updater.State.Available)?.let { a -> Button(onClick = { vm.installUpdate(a.release) }) { Text("Installer") } }
            }
        }
        Panel {
            Text("Sources", fontWeight = FontWeight.SemiBold)
            Text("Lettres rédigées d'après le Règlement général sur la protection des données (RGPD, articles 12 à 21) et les modèles de courriers de la CNIL. Ce n'est pas un avis juridique.",
                color = c.onSurfaceVariant, fontSize = 14.5.sp)
            TextButton(onClick = { vm.openUrl(context, "https://www.cnil.fr/fr/les-droits-pour-maitriser-vos-donnees-personnelles") }, contentPadding = PaddingValues(0.dp)) {
                Icon(Icons.Rounded.Gavel, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Tes droits expliqués par la CNIL")
            }
            TextButton(onClick = { vm.openUrl(context, "https://github.com/TmzVQS/MesDroits") }, contentPadding = PaddingValues(0.dp)) { Text("Code source (GPL-3.0)") }
        }
    }
}

@Composable
fun Root(vm: AppViewModel) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        when (val s = vm.screen) {
            Screen.Home -> HomeScreen(vm)
            Screen.New -> NewScreen(vm)
            is Screen.Detail -> DetailScreen(vm, s.id)
            Screen.Identity -> IdentityScreen(vm)
            Screen.About -> AboutScreen(vm)
        }
    }
}

