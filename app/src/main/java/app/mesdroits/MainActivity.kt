package app.mesdroits

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mesdroits.data.Deadlines
import app.mesdroits.ui.AppViewModel
import app.mesdroits.ui.DarkColors
import app.mesdroits.ui.DroitsType
import app.mesdroits.ui.LightColors
import app.mesdroits.ui.Root

class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_REQUEST = "demande" }

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Après une rotation, on reste où l'on est : la notification a déjà été ouverte
        if (savedInstanceState == null) handle(intent)
        setContent {
            val dark = when (vm.theme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
            LaunchedEffect(dark) {
                val clear = android.graphics.Color.TRANSPARENT
                val bars = SystemBarStyle.auto(clear, clear) { dark }
                enableEdgeToEdge(bars, bars)
            }
            MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, typography = DroitsType) {
                val list by vm.store.requests.collectAsStateWithLifecycle()
                val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                // Les notifications ne servent qu'aux délais : on ne les demande qu'une fois une demande envoyée
                val waiting = list.any { it.waiting }
                LaunchedEffect(waiting) {
                    if (waiting && Build.VERSION.SDK_INT >= 33 && !Deadlines.canNotify(this@MainActivity)) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                Root(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        intent?.getStringExtra(EXTRA_REQUEST)?.let { id -> if (vm.store.get(id) != null) vm.open(id) }
    }

    override fun onResume() {
        super.onResume()
        vm.updater.onAppVisible()
        Deadlines.check(this)
    }

    override fun onStop() {
        super.onStop()
        vm.updater.onAppHidden()
    }
}
