package com.example.habits.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.habits.data.Habit
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object Reminders {
    fun schedule(ctx: Context, h: Habit) {
        val hour = h.reminderHour ?: return
        val minute = h.reminderMinute ?: 0
        val now = LocalDateTime.now()
        var next = now.withHour(hour).withMinute(minute).withSecond(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("id" to h.id, "name" to h.name, "emoji" to h.emoji,
                "h" to hour, "m" to minute))
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("habit_${h.id}", ExistingWorkPolicy.REPLACE, req)
    }

    fun cancel(ctx: Context, id: Long) =
        WorkManager.getInstance(ctx).cancelUniqueWork("habit_$id")
}

class ReminderWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val id = inputData.getLong("id", 0)
        val name = inputData.getString("name") ?: return Result.failure()
        val emoji = inputData.getString("emoji") ?: ""

        val nm = applicationContext.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("habits", "تذكير العادات", NotificationManager.IMPORTANCE_DEFAULT))

        val granted = ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val n = NotificationCompat.Builder(applicationContext, "habits")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("$emoji $name")
                .setContentText("وقت عادتك، متنساش تسجلها!")
                .setAutoCancel(true).build()
            NotificationManagerCompat.from(applicationContext).notify(id.toInt(), n)
        }
        // نجدول تاني لبكرة
        Reminders.schedule(applicationContext, Habit(id = id, name = name, emoji = emoji, category = "",
            reminderHour = inputData.getInt("h", 9), reminderMinute = inputData.getInt("m", 0)))
        return Result.success()
    }
}
