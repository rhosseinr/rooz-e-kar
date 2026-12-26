package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.SharedTodoList
import com.example.data.TodoTask
import org.json.JSONArray
import org.json.JSONObject

data class CachedReminder(
    val key: String,
    val taskId: String,
    val title: String,
    val subtitle: String,
    val triggerAtEpochMs: Long,
    val isShared: Boolean,
    val sharedListId: String?,
    val isGuest: Boolean,
)

object ReminderScheduler {
    const val CHANNEL_ID = "roozkar_reminders"
    const val ACTION_REMINDER_TRIGGER = "com.example.notifications.ACTION_REMINDER_TRIGGER"
    const val ACTION_MARK_DONE = "com.example.notifications.ACTION_MARK_DONE"

    const val EXTRA_REMINDER_KEY = "extra_reminder_key"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_TASK_SUBTITLE = "extra_task_subtitle"
    const val EXTRA_IS_SHARED = "extra_is_shared"
    const val EXTRA_SHARED_LIST_ID = "extra_shared_list_id"
    const val EXTRA_IS_GUEST = "extra_is_guest"

    private const val PREFS_NAME = "roozkar_reminders_cache"
    private const val KEY_ITEMS_JSON = "items_json"
    private const val TAG = "ReminderScheduler"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "یادآور کارها",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "اعلان یادآور زمان سررسید کارهای شخصی و اشتراکی"
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notificationRequestCode(key: String): Int {
        return (key.hashCode() and 0x7FFFFFFF).coerceAtLeast(1)
    }

    fun syncTaskReminders(
        context: Context,
        personalTasks: List<TodoTask>,
        sharedLists: List<SharedTodoList>,
        isGuest: Boolean,
    ) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        val now = System.currentTimeMillis()

        val desired = mutableMapOf<String, CachedReminder>()

        personalTasks.forEach { task ->
            val remMs = task.reminderAtEpochMs ?: return@forEach
            if (task.completed || remMs <= now) return@forEach
            val key = "personal_${task.id}"
            desired[key] = CachedReminder(
                key = key,
                taskId = task.id,
                title = task.title,
                subtitle = if (task.note.isNotBlank()) task.note.take(80) else "زمان انجام این کار رسیده است",
                triggerAtEpochMs = remMs,
                isShared = false,
                sharedListId = null,
                isGuest = isGuest,
            )
        }

        if (!isGuest) {
            sharedLists.forEach { sharedList ->
                sharedList.tasks.forEach { item ->
                    val remMs = item.reminderAtEpochMs ?: return@forEach
                    if (item.completed || remMs <= now) return@forEach
                    val key = "shared_${sharedList.id}_${item.id}"
                    desired[key] = CachedReminder(
                        key = key,
                        taskId = item.id,
                        title = item.title,
                        subtitle = "لیست اشتراکی: ${sharedList.name}",
                        triggerAtEpochMs = remMs,
                        isShared = true,
                        sharedListId = sharedList.id,
                        isGuest = false,
                    )
                }
            }
        }

        val previous = loadCachedReminders(appContext).associateBy { it.key }

        // Cancel removed or completed reminders
        previous.keys.forEach { oldKey ->
            if (!desired.containsKey(oldKey)) {
                cancelReminderAlarm(appContext, oldKey)
            }
        }

        // Schedule new or updated reminders
        desired.values.forEach { reminder ->
            val prev = previous[reminder.key]
            if (prev == null || prev.triggerAtEpochMs != reminder.triggerAtEpochMs || prev.title != reminder.title) {
                scheduleReminderAlarm(appContext, reminder)
            }
        }

        saveCachedReminders(appContext, desired.values.toList())
    }

    fun rescheduleAllFromCache(context: Context) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        val now = System.currentTimeMillis()
        val future = loadCachedReminders(appContext).filter { it.triggerAtEpochMs > now }
        future.forEach { scheduleReminderAlarm(appContext, it) }
        saveCachedReminders(appContext, future)
    }

    fun removeFromCache(context: Context, key: String) {
        val appContext = context.applicationContext
        val updated = loadCachedReminders(appContext).filterNot { it.key == key }
        saveCachedReminders(appContext, updated)
    }

    fun cancelReminderAlarm(context: Context, key: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ACTION_REMINDER_TRIGGER
            putExtra(EXTRA_REMINDER_KEY, key)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            notificationRequestCode(key),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pi)
        pi.cancel()
    }

    private fun scheduleReminderAlarm(context: Context, reminder: CachedReminder) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            action = ACTION_REMINDER_TRIGGER
            putExtra(EXTRA_REMINDER_KEY, reminder.key)
            putExtra(EXTRA_TASK_ID, reminder.taskId)
            putExtra(EXTRA_TASK_TITLE, reminder.title)
            putExtra(EXTRA_TASK_SUBTITLE, reminder.subtitle)
            putExtra(EXTRA_IS_SHARED, reminder.isShared)
            putExtra(EXTRA_SHARED_LIST_ID, reminder.sharedListId)
            putExtra(EXTRA_IS_GUEST, reminder.isGuest)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            notificationRequestCode(reminder.key),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        try {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminder.triggerAtEpochMs,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminder.triggerAtEpochMs,
                    pendingIntent,
                )
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm denied, falling back to inexact alarm", se)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                reminder.triggerAtEpochMs,
                pendingIntent,
            )
        }
    }

    private fun loadCachedReminders(context: Context): List<CachedReminder> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ITEMS_JSON, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val key = obj.optString("key")
                    val taskId = obj.optString("taskId")
                    val title = obj.optString("title")
                    if (key.isBlank() || taskId.isBlank() || title.isBlank()) continue
                    add(
                        CachedReminder(
                            key = key,
                            taskId = taskId,
                            title = title,
                            subtitle = obj.optString("subtitle", ""),
                            triggerAtEpochMs = obj.optLong("triggerAtEpochMs", 0L),
                            isShared = obj.optBoolean("isShared", false),
                            sharedListId = obj.optString("sharedListId").takeIf { it.isNotBlank() },
                            isGuest = obj.optBoolean("isGuest", false),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCachedReminders(context: Context, items: List<CachedReminder>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("key", item.key)
                    put("taskId", item.taskId)
                    put("title", item.title)
                    put("subtitle", item.subtitle)
                    put("triggerAtEpochMs", item.triggerAtEpochMs)
                    put("isShared", item.isShared)
                    put("sharedListId", item.sharedListId ?: "")
                    put("isGuest", item.isGuest)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS_JSON, array.toString())
            .apply()
    }
}
