package app.mesdroits.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.mesdroits.MesDroitsApp
import app.mesdroits.data.Channel
import app.mesdroits.data.Identity
import app.mesdroits.data.Letter
import app.mesdroits.data.LetterPdf
import app.mesdroits.data.Request
import app.mesdroits.data.Right
import app.mesdroits.data.Status
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

sealed interface Screen {
    data object Home : Screen
    data object New : Screen
    data class Detail(val id: String) : Screen
    data object Identity : Screen
    data object About : Screen
}

/** Les onglets de la barre du bas. */
enum class Tab(val label: String) { REQUESTS("Demandes"), PROFILE("Profil") }

class AppViewModel(application: Application) : AndroidViewModel(application) {
    val app = application as MesDroitsApp
    val store get() = app.store
    val updater get() = app.updater

    val stack = mutableStateListOf<Screen>(Screen.Home)
    val screen: Screen get() = stack.last()
    fun push(s: Screen) { if (stack.last() != s) stack += s }
    /** Referme les écrans ouverts par-dessus les onglets. */
    fun home() { while (stack.size > 1) stack.removeAt(stack.lastIndex) }

    var tab by mutableStateOf(Tab.REQUESTS)
    /** Compte les appuis sur l'onglet déjà ouvert : la liste remonte en haut. */
    var tabAgain by mutableIntStateOf(0)
        private set
    fun selectTab(t: Tab) { if (tab == t) tabAgain++ else tab = t }

    /** Apparence choisie : « auto » (suit le téléphone), « light » ou « dark ». */
    var theme by mutableStateOf(app.store.theme)
        private set
    fun chooseTheme(t: String) { app.store.theme = t; theme = t }

    fun back(): Boolean = if (stack.size > 1) { stack.removeAt(stack.lastIndex); true } else false
    fun open(id: String) { home(); tab = Tab.REQUESTS; stack += Screen.Detail(id) }

    fun create(right: Right, org: String, contact: String, customerId: String, details: String) {
        val r = store.create(right, org, contact, customerId, details)
        stack.removeAt(stack.lastIndex)
        push(Screen.Detail(r.id))
    }

    fun update(r: Request) = store.update(r)
    fun delete(id: String) { store.delete(id); back() }
    fun setIdentity(i: Identity) = store.setIdentity(i)

    fun markSent(r: Request, channel: Channel, on: LocalDate) =
        store.update(r.copy(status = Status.SENT, channel = channel, sent = on, closedOn = null))
    fun markReminded(r: Request) = store.update(r.copy(reminded = LocalDate.now()))
    fun markExtended(r: Request, extended: Boolean) = store.update(r.copy(extended = extended))
    fun close(r: Request, status: Status, notes: String) = store.update(r.copy(status = status, notes = notes, closedOn = LocalDate.now()))
    fun reopen(r: Request) = store.update(r.copy(status = if (r.sent != null) Status.SENT else Status.DRAFT, closedOn = null))

    // ------------------------------------------------------------------ envoi

    fun email(context: Context, to: String, letter: Letter) {
        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(to.trim()))
            .putExtra(Intent.EXTRA_SUBJECT, letter.subject)
            .putExtra(Intent.EXTRA_TEXT, letter.body)
        runCatching { context.startActivity(i) }.onFailure { toast(context, "Aucune appli de mail trouvée : copie la lettre.") }
    }

    fun copy(context: Context, label: String, text: String) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
        toast(context, "Copié")
    }

    fun sharePdf(context: Context, letter: Letter, name: String) = viewModelScope.launch {
        val uri = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "exports").apply { deleteRecursively(); mkdirs() }
                val f = File(dir, name.replace(Regex("""[^\p{L}\p{N} ._-]"""), "_") + ".pdf")
                f.outputStream().use { LetterPdf.write(letter, it) }
                FileProvider.getUriForFile(context, context.packageName + ".files", f)
            }.getOrNull()
        }
        if (uri == null) { toast(context, "PDF impossible"); return@launch }
        val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, letter.subject).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { context.startActivity(Intent.createChooser(send, "Lettre en PDF")) }
    }

    fun openUrl(context: Context, url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    private fun toast(context: Context, m: String) = Toast.makeText(context, m, Toast.LENGTH_SHORT).show()

    // ------------------------------------------------------------------ mises à jour

    fun checkUpdate() = viewModelScope.launch { updater.check() }
    fun installUpdate(r: app.mesdroits.update.Updater.Release) = viewModelScope.launch { updater.downloadAndInstall(r) }
}
