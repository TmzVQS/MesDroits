package app.mesdroits

import android.app.Application
import app.mesdroits.data.Deadlines
import app.mesdroits.data.Store
import app.mesdroits.update.Updater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MesDroitsApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    lateinit var store: Store; private set
    lateinit var updater: Updater; private set

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        updater = Updater(this)
        Deadlines.schedule(this)
        scope.launch { if (store.autoCheckUpdates) updater.check() }
    }
}
