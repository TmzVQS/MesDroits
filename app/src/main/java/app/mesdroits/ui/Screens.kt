package app.mesdroits.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------- briques

@Composable
private fun Page(title: String, vm: AppViewModel, actions: @Composable () -> Unit = {}, scroll: ScrollState = rememberScrollState(), content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = { vm.back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour") } },
            actions = { actions() })
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp).padding(top = 4.dp, bottom = LocalBottomPad.current), content = content)
    }
}

@Composable
private fun Pill(text: String, bg: Color, fg: Color) {
    Text(text, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = fg,
        modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(bg).padding(horizontal = 10.dp, vertical = 3.dp))
}

@Composable
private fun StatusPill(r: Request, today: LocalDate) {
    val c = MaterialTheme.colorScheme
    val left = r.daysLeft(today)
    when {
        left != null && left < 0 -> Pill("En retard de ${-left} j", c.errorContainer, c.onErrorContainer)
        left != null -> Pill(if (left == 0L) "Échéance aujourd'hui" else "Encore $left j", c.secondaryContainer, c.onSecondaryContainer)
        r.status == Status.DRAFT -> Pill("Brouillon", c.surfaceContainerHigh, c.onSurfaceVariant)
        else -> Pill(r.status.label, c.tertiaryContainer, c.onTertiaryContainer)
    }
}

private val Right.icon: ImageVector get() = when (this) {
    Right.ACCESS -> Icons.Rounded.Visibility; Right.ERASURE -> Icons.Rounded.DeleteSweep; Right.OBJECTION -> Icons.Rounded.NotificationsOff
    Right.RECTIFICATION -> Icons.Rounded.Edit; Right.PORTABILITY -> Icons.Rounded.Download
}

private val Right.tint: Color get() = when (this) {
    Right.ACCESS -> Tint.blue; Right.ERASURE -> Tint.red; Right.OBJECTION -> Tint.orange; Right.RECTIFICATION -> Tint.teal; Right.PORTABILITY -> Tint.violet
}

/** Texte d'explication, dans une carte. */
@Composable
private fun Body(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) =
    Text(text, modifier, color = color, fontSize = 15.sp, lineHeight = 21.sp)

@Composable
private fun Head(text: String, color: Color = MaterialTheme.colorScheme.onSurface) =
    Text(text, color = color, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp).semantics { heading() })

// ---------------------------------------------------------------------- demandes

@Composable
fun HomeScreen(vm: AppViewModel) {
    val list by vm.store.requests.collectAsStateWithLifecycle()
    val me by vm.store.identity.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val c = MaterialTheme.colorScheme
    val waiting = list.filter { it.waiting }.sortedBy { it.deadline }
    val drafts = list.filter { it.status == Status.DRAFT }.sortedByDescending { it.created }
    val done = list.filter { it.status in setOf(Status.ANSWERED, Status.CNIL, Status.CLOSED) }.sortedByDescending { it.closedOn ?: it.created }
    val side = Modifier.padding(horizontal = 16.dp)
    TitledList("Mes droits", again = vm.tabAgain) {
        item {
            ScreenTitle("Mes droits")
            Body("Tes données personnelles, tes demandes, leurs délais.", Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp))
        }
        if (!me.complete) item {
            SoftCard(side.padding(bottom = 4.dp), color = c.secondaryContainer, onClick = { vm.push(Screen.Identity) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Head("Renseigne ton identité", c.onSecondaryContainer)
                        Body("Nom, adresse mail ou postale : ils remplissent les lettres. Ils restent sur ce téléphone.", color = c.onSecondaryContainer)
                    }
                    Spacer(Modifier.width(8.dp)); Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp), tint = c.onSecondaryContainer)
                }
            }
        }
        if (list.isEmpty()) item {
            SectionLabel("Ce que tu peux demander")
            MenuCard(side) {
                Right.entries.forEach { r ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(r.icon, r.tint); Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) { Text(r.short); Text(r.article, fontSize = 13.sp, lineHeight = 17.sp, color = c.onSurfaceVariant) }
                    }
                }
            }
            Footnote("Le RGPD te permet de savoir ce qu'une entreprise ou une administration sait sur toi, de le faire corriger ou supprimer, et d'arrêter la publicité. Elle doit répondre en un mois. Mes droits écrit la lettre, garde la date et te prévient si personne ne répond.", side)
            Button(onClick = { vm.push(Screen.New) }, modifier = side.fillMaxWidth().padding(top = 18.dp)) { Text("Nouvelle demande") }
        }
        listOf("En attente de réponse" to waiting, "À envoyer" to drafts, "Terminées" to done).forEach { (name, group) ->
            if (group.isNotEmpty()) {
                item(key = name) { SectionLabel(name) }
                itemsIndexed(group, key = { _, r -> r.id }) { i, r -> RequestRow(vm, r, today, i == 0, i == group.lastIndex) }
            }
        }
    }
}

@Composable
private fun RequestRow(vm: AppViewModel, r: Request, today: LocalDate, first: Boolean, last: Boolean) {
    GroupRow(first, last, inset = 72.dp, padding = PaddingValues(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), onClick = { vm.push(Screen.Detail(r.id)) }) {
        IconBadge(r.right.icon, r.right.tint, 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(r.org.ifBlank { "Organisme" }, fontWeight = FontWeight.SemiBold)
            Text(r.right.title + (r.sent?.let { " · envoyée le ${Letters.date(it)}" } ?: ""), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, lineHeight = 19.sp)
            Box(Modifier.padding(top = 2.dp)) { StatusPill(r, today) }
        }
        Spacer(Modifier.width(4.dp)); Chevron()
    }
}

// ---------------------------------------------------------------------- nouvelle demande

@Composable
fun NewScreen(vm: AppViewModel) {
    var right by rememberSaveable { mutableStateOf<Right?>(null) }
    var org by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var customer by rememberSaveable { mutableStateOf("") }
    var details by rememberSaveable { mutableStateOf("") }
    val c = MaterialTheme.colorScheme
    Page("Nouvelle demande", vm) {
        GroupLabel("1. Ce que tu veux")
        MenuCard {
            Right.entries.forEach { r ->
                val on = right == r
                Row(Modifier.fillMaxWidth().selectable(on, role = Role.RadioButton) { right = r }.heightIn(min = 58.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = if (on) Alignment.Top else Alignment.CenterVertically) {
                    IconBadge(r.icon, r.tint); Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.short, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                        Text("${r.title} · ${r.article} du RGPD", fontSize = 13.sp, lineHeight = 17.sp, color = if (on) c.primary else c.onSurfaceVariant)
                        if (on) Body(r.explain, Modifier.padding(top = 6.dp, bottom = 2.dp))
                    }
                    if (on) Icon(Icons.Rounded.Check, null, Modifier.padding(start = 8.dp).size(22.dp), tint = c.primary) else Spacer(Modifier.width(30.dp))
                }
            }
        }
        GroupLabel("2. À qui")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
        }
        val ok = right != null && org.isNotBlank() && (right != Right.RECTIFICATION || details.isNotBlank())
        Button(onClick = { vm.create(right!!, org, contact, customer, details) }, enabled = ok, modifier = Modifier.fillMaxWidth().padding(top = 22.dp).heightIn(min = 52.dp)) {
            Text("Écrire la lettre")
        }
    }
}

// ---------------------------------------------------------------------- détail

@Composable
fun DetailScreen(vm: AppViewModel, id: String) {
    val list by vm.store.requests.collectAsStateWithLifecycle()
    val me by vm.store.identity.collectAsStateWithLifecycle()
    // Demande supprimée : on continue de montrer la dernière version pendant que l'écran s'en va
    val last = remember { arrayOfNulls<Request>(1) }
    list.firstOrNull { it.id == id }?.let { last[0] = it }
    val r = last[0]
    if (r == null) { LaunchedEffect(Unit) { vm.back() }; return }
    val context = LocalContext.current
    val today = LocalDate.now()
    val c = MaterialTheme.colorScheme
    var sending by rememberSaveable { mutableStateOf(false) }
    var closing by rememberSaveable { mutableStateOf<Status?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var showReminder by rememberSaveable { mutableStateOf(false) }
    val letter = if (showReminder) Letters.reminder(r, me, today) else Letters.request(r, me, if (r.sent != null) r.sent else today)

    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var letterTop by remember { mutableIntStateOf(0) }

    Page(r.org.ifBlank { "Demande" }, vm, scroll = scroll, actions = {
        MoreMenu(listOf(
            MenuItem("Modifier la demande", Icons.Rounded.Edit) { editing = true },
            MenuItem("Supprimer la demande", Icons.Rounded.Delete, danger = true) { confirmDelete = true },
        ))
    }) {
        SoftCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val left = r.daysLeft(today)
                if (left != null && r.sent != null) {
                    val total = ChronoUnit.DAYS.between(r.sent, r.deadline!!).coerceAtLeast(1)
                    val gone = ChronoUnit.DAYS.between(r.sent, today).coerceIn(0, total)
                    Ring(gone.toFloat() / total, if (left < 0) c.error else c.primary, 84.dp, 9.dp) {
                        Column(Modifier.width(58.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            OneLine("${abs(left)} j", TextStyle(fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), 21.sp)
                            OneLine(if (left < 0) "de retard" else "restants", TextStyle(color = c.onSurfaceVariant, textAlign = TextAlign.Center), 12.sp)
                        }
                    }
                } else IconBadge(r.right.icon, r.right.tint, 58.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(r.right.short, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 25.sp)
                    Text("${r.right.title} · ${r.right.article} du RGPD", fontSize = 13.5.sp, lineHeight = 18.sp, color = c.primary)
                    if (left == null) StatusPill(r, today)   // sinon l'anneau le dit déjà
                }
            }
            val lines = buildList {
                if (r.contact.isNotBlank()) add(r.contact)
                if (r.sent != null) add("Envoyée le ${Letters.date(r.sent)} ${r.channel?.label?.lowercase().orEmpty()}. Réponse attendue au plus tard le ${Letters.date(r.deadline!!)}${if (r.extended) " (délai prolongé)" else ""}.")
                r.reminded?.let { add("Relance envoyée le ${Letters.date(it)}.") }
                if (r.notes.isNotBlank()) add("Note : ${r.notes}")
            }
            if (lines.isNotEmpty()) Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(Modifier.padding(bottom = 4.dp))
                lines.forEach { Body(it, color = if (it.startsWith("Envoyée le")) c.onSurface else c.onSurfaceVariant) }
            }
            TextButton(onClick = { editing = true }, modifier = Modifier.padding(top = 12.dp)) { Text("Modifier l'organisme ou les précisions") }
        }
        Spacer(Modifier.height(12.dp))

        // Ce qu'il y a à faire maintenant
        when {
            r.status == Status.DRAFT -> SoftCard(color = c.primaryContainer) {
                Head("Prochaine étape : envoyer la lettre", c.onPrimaryContainer)
                Body(if (r.contactIsEmail) "Envoie-la par mail, puis indique-le ici : le délai d'un mois commence." else
                    "Pour un courrier, garde la preuve d'envoi (recommandé avec accusé de réception). Puis indique-le ici.", color = c.onPrimaryContainer)
                Button(onClick = { sending = true }, modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) { Text("J'ai envoyé la demande") }
            }
            r.waiting && r.overdue(today) -> SoftCard(color = c.errorContainer) {
                Head("Le délai est dépassé", c.onErrorContainer)
                Body("Relance d'abord l'organisme (lettre ci-dessous). Sans réponse sous quinze jours, tu peux porter plainte auprès de la CNIL : c'est gratuit et en ligne.", color = c.onErrorContainer)
                Buttons {
                    Button(onClick = { showReminder = true; scope.launch { scroll.animateScrollTo(letterTop) } }) { Text("Lettre de relance") }
                    CardButton("Saisir la CNIL") { closing = Status.CNIL }
                    CardButton("Réponse reçue") { closing = Status.ANSWERED }
                }
            }
            r.waiting -> SoftCard {
                Head("En attente")
                Body("Tu seras prévenu si l'organisme n'a pas répondu à la date limite.")
                Buttons {
                    Button(onClick = { closing = Status.ANSWERED }) { Text("Réponse reçue") }
                    OutlinedButton(onClick = { vm.markExtended(r, !r.extended) }) { Text(if (r.extended) "Annuler la prolongation" else "Ils prolongent le délai") }
                }
                Text("Un organisme peut prolonger de deux mois s'il te prévient dans le premier mois, en expliquant pourquoi (article 12.3).",
                    fontSize = 13.sp, lineHeight = 17.sp, color = c.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
            }
            else -> SoftCard {
                Head(r.status.label + (r.closedOn?.let { " le ${Letters.date(it)}" } ?: ""))
                Buttons {
                    if (r.status != Status.CNIL) OutlinedButton(onClick = { closing = Status.CNIL }) { Text("Saisir la CNIL") }
                    OutlinedButton(onClick = { vm.reopen(r) }) { Text("Rouvrir") }
                }
            }
        }
        if (r.status == Status.CNIL) {
            Spacer(Modifier.height(12.dp))
            SoftCard(color = c.tertiaryContainer) {
                Head("Porter plainte auprès de la CNIL", c.onTertiaryContainer)
                CnilText(r, me, c.onTertiaryContainer)
                Buttons {
                    Button(onClick = { vm.copy(context, "Plainte CNIL", Letters.complaint(r, me)) }) { Text("Copier le résumé") }
                    CardButton("Ouvrir cnil.fr") { vm.openUrl(context, Letters.CNIL_URL) }
                }
            }
        }

        SectionLabel(if (showReminder) "Lettre de relance" else "Ta lettre", Modifier.offset(x = (-16).dp).onGloballyPositioned { letterTop = it.positionInParent().y.toInt() })
        if (r.waiting || showReminder) Segmented(listOf(false to "La demande", true to "La relance"), showReminder, Modifier.padding(bottom = 12.dp)) { showReminder = it }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (r.contactIsEmail) Tile(Icons.Rounded.Mail, "Envoyer par mail") { vm.email(context, r.contact, letter); if (showReminder) vm.markReminded(r) }
            Tile(Icons.Rounded.ContentCopy, "Copier") { vm.copy(context, "Lettre", letter.body); if (showReminder) vm.markReminded(r) }
            Tile(Icons.Rounded.PictureAsPdf, "PDF à imprimer") {
                vm.sharePdf(context, letter, "${if (showReminder) "Relance" else "Demande"} ${r.right.title} - ${r.org}"); if (showReminder) vm.markReminded(r)
            }
        }
        if (!me.complete) Text("Ton identité n'est pas complète : la lettre contient des [crochets] à remplir.", color = c.error, fontSize = 14.sp, lineHeight = 19.sp,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
        Spacer(Modifier.height(12.dp))
        SoftCard(padding = 20.dp) { Text(letter.body, fontFamily = FontFamily.Serif, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp) }
    }

    if (sending) SentDialog(r.contactIsEmail, onDismiss = { sending = false }) { ch, d -> vm.markSent(r, ch, d); sending = false }
    closing?.let { st -> if (st != Status.CNIL) CloseDialog(r, st, onDismiss = { closing = null }) { notes -> vm.close(r, st, notes); closing = null } }
    if (closing == Status.CNIL) AlertDialog(onDismissRequest = { closing = null }, title = { Text("Porter plainte auprès de la CNIL") },
        text = { SoftCard { CnilText(r, me, c.onSurface) } },
        confirmButton = { Button(onClick = {
            vm.openUrl(context, Letters.CNIL_URL)
            if (r.status != Status.CNIL) vm.close(r, Status.CNIL, r.notes)
            closing = null
        }) { Text("Ouvrir cnil.fr") } },
        dismissButton = { OutlinedButton(onClick = { vm.copy(context, "Plainte CNIL", Letters.complaint(r, me)) }, modifier = Modifier.fillMaxWidth()) { Text("Copier le résumé") } })
    if (confirmDelete) Alert(onDismissRequest = { confirmDelete = false }, danger = true,
        title = { Text("Supprimer cette demande ?") }, text = { Text("Son suivi sera perdu. La lettre déjà envoyée reste valable.") },
        confirmButton = { Button(onClick = { confirmDelete = false; vm.delete(r.id) }) { Text("Supprimer") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annuler") } })
    if (editing) EditDialog(r, onDismiss = { editing = false }) { vm.update(it); editing = false }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Buttons(content: @Composable () -> Unit) =
    FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }

/** Bouton secondaire d'une carte de couleur : fond de carte, pour rester lisible. */
@Composable
private fun CardButton(text: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(Modifier.clip(RoundedCornerShape(50)).background(c.surfaceContainerLowest).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center) { Text(text, color = c.onSurface, fontWeight = FontWeight.SemiBold) }
}

/** Action en tuile : icône au-dessus du nom. */
@Composable
private fun RowScope.Tile(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(c.surfaceContainerLowest).clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 76.dp).padding(horizontal = 6.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, Modifier.size(24.dp), tint = c.primary)
        Text(label, color = c.primary, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 5.dp))
    }
}

@Composable
private fun CnilText(r: Request, me: Identity, color: Color) {
    Body("La plainte se fait en ligne sur cnil.fr, rubrique « Plaintes ». Copie ce résumé et joins tes preuves d'envoi.", color = color)
    Text(Letters.complaint(r, me), fontSize = 14.sp, lineHeight = 20.sp, color = color, modifier = Modifier.padding(top = 10.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SentDialog(email: Boolean, onDismiss: () -> Unit, onDone: (Channel, LocalDate) -> Unit) {
    var channel by rememberSaveable { mutableStateOf(if (email) Channel.EMAIL else Channel.POST) }
    var pick by rememberSaveable { mutableStateOf(false) }
    var day by rememberSaveable { mutableStateOf(LocalDate.now()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Demande envoyée") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Choices(Channel.entries.map { it to it.label }, channel) { channel = it }
                Cell("Le ${Letters.date(day)}") { TextButton(onClick = { pick = true }) { Text("Autre date") } }
                Footnote("Le délai court à partir de la réception : pour un courrier, garde l'accusé de réception.")
            }
        },
        confirmButton = { Button(onClick = { onDone(channel, day) }) { Text("Enregistrer") } })
    if (pick) {
        val utc = ZoneOffset.UTC
        val todayMs = LocalDate.now().atStartOfDay(utc).toInstant().toEpochMilli()
        val st = rememberDatePickerState(day.atStartOfDay(utc).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates { override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMs })
        val dates = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
        DatePickerDialog(onDismissRequest = { pick = false }, shape = RoundedCornerShape(34.dp), colors = dates,
            confirmButton = { TextButton(onClick = { st.selectedDateMillis?.let { day = Instant.ofEpochMilli(it).atZone(utc).toLocalDate() }; pick = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { pick = false }) { Text("Annuler") } }) { DatePicker(st, colors = dates) }
    }
}

@Composable
private fun CloseDialog(r: Request, status: Status, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var notes by rememberSaveable { mutableStateOf(r.notes) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(status.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("La réponse est-elle complète ? Si elle ne l'est pas, tu pourras toujours relancer ou saisir la CNIL depuis cette demande.",
                    fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(notes, { notes = it }, label = { Text("Note (facultatif)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onDone(notes.trim()) }) { Text("Enregistrer") } })
}

@Composable
private fun EditDialog(r: Request, onDismiss: () -> Unit, onDone: (Request) -> Unit) {
    var org by rememberSaveable { mutableStateOf(r.org) }
    var contact by rememberSaveable { mutableStateOf(r.contact) }
    var customer by rememberSaveable { mutableStateOf(r.customerId) }
    var details by rememberSaveable { mutableStateOf(r.details) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Modifier") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(org, { org = it }, label = { Text("Organisme") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(contact, { contact = it }, label = { Text("Mail ou adresse") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(customer, { customer = it }, label = { Text("Identifiant chez eux") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(details, { details = it }, label = { Text("Précisions") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onDone(r.copy(org = org.trim(), contact = contact.trim(), customerId = customer.trim(), details = details.trim())) }) { Text("Enregistrer") } })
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
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(fn, { fn = it }, label = { Text("Prénom") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(ln, { ln = it }, label = { Text("Nom") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(mail, { mail = it }, label = { Text("Adresse mail") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(adr, { adr = it }, label = { Text("Adresse postale (pour les courriers)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(tel, { tel = it }, label = { Text("Téléphone (facultatif)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
        }
        Button(onClick = { vm.setIdentity(Identity(fn.trim(), ln.trim(), adr.trim(), mail.trim(), tel.trim())); vm.back() },
            modifier = Modifier.fillMaxWidth().padding(top = 22.dp).heightIn(min = 52.dp)) { Text("Enregistrer") }
    }
}

// ---------------------------------------------------------------------- profil

private val looks = listOf("auto" to "Système", "light" to "Clair", "dark" to "Sombre")

@Composable
fun ProfileScreen(vm: AppViewModel) {
    val me by vm.store.identity.collectAsStateWithLifecycle()
    val update by vm.updater.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val side = Modifier.padding(horizontal = 16.dp)
    var look by rememberSaveable { mutableStateOf(false) }
    TitledList("Profil", again = vm.tabAgain, spacing = 22.dp) {
        item {
            ScreenTitle("Profil")
            Row(side.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surfaceContainerLowest).clickable(role = Role.Button) { vm.push(Screen.Identity) }
                .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(60.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(Color(0xFF4A66A8), Color(0xFF27407A)))), contentAlignment = Alignment.Center) {
                    if (me.fullName.isBlank()) Icon(Icons.Rounded.Person, null, Modifier.size(34.dp), tint = Color.White)
                    else Box(Modifier.width(44.dp), contentAlignment = Alignment.Center) {
                        OneLine((me.firstName.trim().take(1) + me.lastName.trim().take(1)).uppercase(), TextStyle(color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center), 24.sp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Mon identité", fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold)
                    Text(when {
                        me.fullName.isBlank() -> "À renseigner : elle remplit tes lettres"
                        me.complete -> me.fullName
                        else -> "${me.fullName} · à compléter"
                    }, fontSize = 14.sp, lineHeight = 19.sp, color = c.onSurfaceVariant)
                }
                Chevron()
            }
        }
        item {
            val u = update
            MenuCard(side) {
                MenuRow(Icons.Outlined.LightMode, Tint.blue, "Apparence", value = looks.first { it.first == vm.theme }.second) { look = true }
                MenuRow(Icons.Rounded.Gavel, Tint.teal, "Tes droits expliqués par la CNIL") { vm.openUrl(context, CNIL_RIGHTS) }
                MenuRow(Icons.Outlined.Info, Tint.gray, "Mises à jour et à propos", if (u is Updater.State.Available) "Version ${u.release.version} disponible" else null,
                    value = if (u is Updater.State.Available) null else BuildConfig.VERSION_NAME) { vm.push(Screen.About) }
            }
            Footnote("Ce n'est pas un avis juridique.", side)
        }
    }
    if (look) AlertDialog(onDismissRequest = { look = false }, title = { Text("Apparence") },
        text = { Choices(looks, vm.theme, detail = { if (it == "auto") "Suit le réglage du téléphone" else null }) { vm.chooseTheme(it) } })
}

// ---------------------------------------------------------------------- à propos

private const val CNIL_RIGHTS = "https://www.cnil.fr/fr/les-droits-pour-maitriser-vos-donnees-personnelles"

@Composable
fun AboutScreen(vm: AppViewModel) {
    val update by vm.updater.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var auto by remember { mutableStateOf(vm.store.autoCheckUpdates) }
    Page("À propos", vm) {
        SoftCard {
            Text("Mes droits ${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 25.sp, modifier = Modifier.padding(bottom = 6.dp))
            Body("Aucun compte, aucun serveur, aucun traqueur. Tes demandes et ton identité restent sur ce téléphone, exclues des sauvegardes d'Android. L'appli ne se connecte à Internet que pour chercher ses propres mises à jour sur GitHub.")
        }
        GroupLabel("Mises à jour")
        MenuCard(inset = 16.dp) {
            SwitchRow("Vérifier automatiquement", "Au lancement de l'appli", auto) { auto = it; vm.store.autoCheckUpdates = it }
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Body(when (val u = update) {
                    Updater.State.Checking -> "Recherche…"
                    Updater.State.UpToDate -> "À jour"
                    is Updater.State.Available -> "Version ${u.release.version} disponible" + (u.note?.let { "\n$it" } ?: "")
                    is Updater.State.Downloading -> "Téléchargement… ${(u.progress * 100).toInt()} %"
                    Updater.State.Installing -> "Installation…"
                    is Updater.State.Error -> u.message
                    else -> "Version ${BuildConfig.VERSION_NAME} installée"
                })
                Buttons {
                    (update as? Updater.State.Available)?.let { a -> Button(onClick = { vm.installUpdate(a.release) }) { Text("Installer") } }
                    OutlinedButton(onClick = { vm.checkUpdate() }) { Text("Vérifier") }
                }
            }
        }
        GroupLabel("Sources")
        MenuCard {
            Body("Lettres rédigées d'après le Règlement général sur la protection des données (RGPD, articles 12 à 21) et les modèles de courriers de la CNIL. Ce n'est pas un avis juridique.",
                Modifier.padding(16.dp))
            MenuRow(Icons.Rounded.Gavel, Tint.teal, "Tes droits expliqués par la CNIL") { vm.openUrl(context, CNIL_RIGHTS) }
            MenuRow(Icons.Rounded.Code, Tint.gray, "Code source (GPL-3.0)") { vm.openUrl(context, "https://github.com/TmzVQS/MesDroits") }
        }
    }
}
