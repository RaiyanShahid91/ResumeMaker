package co.resume.domain.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import co.resume.MainActivity
import co.resumeai.R

/**
 * Job-application follow-up reminders. One inexact alarm per application (keyed by its row id) that
 * fires [FollowUpReceiver], which posts a local notification. Inexact on purpose: a follow-up nudge
 * doesn't need to-the-minute accuracy, and it avoids the exact-alarm permission. Alarms don't
 * survive a reboot — acceptable for a nudge; reopening the tracker re-schedules every pending one.
 */
object FollowUpReminder {
    private const val CHANNEL_ID = "follow_up_reminders"
    private const val EXTRA_ID = "application_id"
    private const val EXTRA_COMPANY = "company"
    private const val EXTRA_ROLE = "role"

    fun schedule(context: Context, applicationId: Long, company: String, role: String, atMillis: Long) {
        if (atMillis <= System.currentTimeMillis()) return
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent(context, applicationId, company, role))
    }

    fun cancel(context: Context, applicationId: Long) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.cancel(pendingIntent(context, applicationId, "", ""))
    }

    private fun pendingIntent(context: Context, id: Long, company: String, role: String): PendingIntent {
        val intent = Intent(context, FollowUpReceiver::class.java)
            .putExtra(EXTRA_ID, id).putExtra(EXTRA_COMPANY, company).putExtra(EXTRA_ROLE, role)
        // requestCode = id so each application has its own alarm; the cancel() copy (blank extras)
        // still matches because extras aren't part of PendingIntent identity.
        return PendingIntent.getBroadcast(
            context, id.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun show(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, 0L)
        val company = intent.getStringExtra(EXTRA_COMPANY).orEmpty()
        val role = intent.getStringExtra(EXTRA_ROLE).orEmpty()
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.reminder_channel_name), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val subject = listOf(role, company).filter { it.isNotBlank() }.joinToString(" · ")
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            // Status-bar icons must be single-colour silhouettes; the launcher icon is full-colour.
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(context.getString(R.string.reminder_text, subject))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // areNotificationsEnabled() was checked above.
        manager.notify(id.toInt(), notification)
    }
}

class FollowUpReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = FollowUpReminder.show(context, intent)
}
