package app.mesdroits.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.mesdroits.MainActivity
import app.mesdroits.MesDroitsApp
import app.mesdroits.R
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Une fois par jour : prévient quand un organisme n'a pas répondu dans le délai. */
object Deadlines {
    private const val CHANNEL = "delais"

    /** Demandes en retard pas encore notifiées. */
    fun due(list: List<Request>, notified: Set<String>, today: LocalDate): List<Request> =
        list.filter { it.overdue(today) && it.id + ":" + it.deadline !in notified }

    fun schedule(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("delais",
            ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<Worker>(1, TimeUnit.DAYS).build())
    }

    fun canNotify(context: Context) = Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun check(context: Context) {
        val store = (context.applicationContext as MesDroitsApp).store
        val list = due(store.requests.value, store.notified, LocalDate.now())
        // Pas encore autorisé : rien n'est marqué comme prévenu, on préviendra dès que ce sera permis
        if (list.isEmpty() || !canNotify(context)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Délais dépassés", NotificationManager.IMPORTANCE_DEFAULT))
        list.forEach { r ->
            val open = PendingIntent.getActivity(context, r.id.hashCode(),
                Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_REQUEST, r.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            nm.notify(r.id.hashCode(), NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif).setColor(context.getColor(R.color.icon_background))
                .setContentTitle("${r.org} n'a pas répondu à temps")
                .setContentText("Demande « ${r.right.title} » : tu peux relancer, puis saisir la CNIL.")
                .setContentIntent(open).setAutoCancel(true).build())
        }
        store.notified = store.notified + list.map { it.id + ":" + it.deadline }
    }

    class Worker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result { check(applicationContext); return Result.success() }
    }
}
