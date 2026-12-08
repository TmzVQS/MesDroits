package app.mesdroits

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.mesdroits.data.Deadlines
import app.mesdroits.ui.AppViewModel
import app.mesdroits.ui.MesDroitsTheme
import app.mesdroits.ui.Root

class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_REQUEST = "demande" }

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handle(intent)
        setContent {
            MesDroitsTheme {
                val list by vm.store.requests.collectAsStateWithLifecycle()
                val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                // Les notifications ne servent qu'aux délais : on ne les demande qu'une fois une demande envoyée
                val waiting = list.any { it.waiting }
                LaunchedEffect(waiting) {
                    if (waiting && Build.VERSION.SDK_INT >= 33 && !Deadlines.canNotify(this@MainActivity)) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                BackHandler(enabled = vm.stack.size > 1) { vm.back() }
                Box(Modifier.fillMaxSize()) { Root(vm) }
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
