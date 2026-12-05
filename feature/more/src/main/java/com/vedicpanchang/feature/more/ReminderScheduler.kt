package com.vedicpanchang.feature.more

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.vedicpanchang.core.config.AppBrandConfig
import com.vedicpanchang.core.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private const val REMINDER_CHANNEL_ID = "vedic_panchang_reminders"

class VedicReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val titleHi = inputData.getString("title") ?: AppBrandConfig.APP_DISPLAY_NAME
        val bodyHi = inputData.getString("body") ?: "आज का शुभ मुहूर्त, व्रत व साधना स्मरण।"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        ReminderScheduler.ensureChannel(applicationContext)
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return Result.success()

        val notification = NotificationCompat.Builder(applicationContext, REMINDER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(titleHi)
            .setContentText(bodyHi)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyHi))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        nm.notify(titleHi.hashCode(), notification)
        return Result.success()
    }
}

class BootReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val enabled = AppDatabase.getInstance(context).reminderDao().getAll().filter { it.enabled }
                enabled.forEach { cfg ->
                    ReminderScheduler.scheduleDailyWorkFallback(context, cfg.key, cfg.titleHi)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

object ReminderScheduler {
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "व्रत एवं साधना रिमाइंडर",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "एकादशी, प्रदोष, परिवार तिथि एवं ब्रह्ममुहूर्त साधना सूचनाएँ"
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return am.canScheduleExactAlarms()
    }

    fun scheduleDailyWorkFallback(context: Context, key: String, titleHi: String) {
        ensureChannel(context)
        val req = PeriodicWorkRequestBuilder<VedicReminderWorker>(24, TimeUnit.HOURS)
            .setInputData(workDataOf("title" to titleHi, "body" to "आज के $titleHi हेतु शुभ स्मरण — ${AppBrandConfig.APP_DISPLAY_NAME}"))
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "vedic_reminder_$key",
            ExistingPeriodicWorkPolicy.UPDATE,
            req
        )
    }

    fun cancelReminder(context: Context, key: String) {
        WorkManager.getInstance(context).cancelUniqueWork("vedic_reminder_$key")
    }
}
