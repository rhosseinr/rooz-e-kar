package com.example.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.SharedListRepository
import com.example.data.TodoRepository
import com.example.data.local.GUEST_USER_ID
import com.example.data.local.LocalAppDatabase
import com.example.data.local.LocalTodoRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val key = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_KEY) ?: return
        val taskId = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_ID) ?: return
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_TITLE) ?: "یادآور کار"
        val subtitle = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_SUBTITLE) ?: "زمان انجام این کار رسیده است"
        val isShared = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_SHARED, false)
        val sharedListId = intent.getStringExtra(ReminderScheduler.EXTRA_SHARED_LIST_ID)
        val isGuest = intent.getBooleanExtra(ReminderScheduler.EXTRA_IS_GUEST, false)

        val notifId = ReminderScheduler.notificationRequestCode(key)

        when (intent.action) {
            ReminderScheduler.ACTION_REMINDER_TRIGGER -> {
                ReminderScheduler.removeFromCache(appContext, key)
                if (!ReminderScheduler.hasNotificationPermission(appContext)) return
                ReminderScheduler.ensureNotificationChannel(appContext)

                val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val contentPendingIntent = PendingIntent.getActivity(
                    appContext,
                    notifId,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val doneIntent = Intent(appContext, ReminderBroadcastReceiver::class.java).apply {
                    action = ReminderScheduler.ACTION_MARK_DONE
                    putExtra(ReminderScheduler.EXTRA_REMINDER_KEY, key)
                    putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
                    putExtra(ReminderScheduler.EXTRA_IS_SHARED, isShared)
                    putExtra(ReminderScheduler.EXTRA_SHARED_LIST_ID, sharedListId)
                    putExtra(ReminderScheduler.EXTRA_IS_GUEST, isGuest)
                }
                val donePendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    notifId + 100_000,
                    doneIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val notification = NotificationCompat.Builder(appContext, ReminderScheduler.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification_bell)
                    .setContentTitle(title)
                    .setContentText(subtitle)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setAutoCancel(true)
                    .setContentIntent(contentPendingIntent)
                    .addAction(0, "انجام شد", donePendingIntent)
                    .build()

                val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
                manager.notify(notifId, notification)
            }

            ReminderScheduler.ACTION_MARK_DONE -> {
                val manager = appContext.getSystemService(NotificationManager::class.java)
                manager?.cancel(notifId)
                ReminderScheduler.removeFromCache(appContext, key)

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (isGuest) {
                            val dao = LocalAppDatabase.getInstance(appContext).localTodoDao()
                            val localRepo = LocalTodoRepository(dao)
                            localRepo.updateTaskFields(
                                userId = GUEST_USER_ID,
                                taskId = taskId,
                                updates = mapOf(
                                    "completed" to true,
                                    "completedAtEpochMs" to System.currentTimeMillis(),
                                ),
                            )
                        } else {
                            val uid = Firebase.auth.currentUser?.uid ?: return@launch
                            val dbId = appContext.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(dbId)
                            if (isShared && !sharedListId.isNullOrBlank()) {
                                val sharedRepo = SharedListRepository(db)
                                sharedRepo.mutateTasks(uid, sharedListId) { current, _ ->
                                    current.map { item ->
                                        if (item.id == taskId && !item.completed) {
                                            item.copy(
                                                completed = true,
                                                completedAtEpochMs = System.currentTimeMillis(),
                                            )
                                        } else {
                                            item
                                        }
                                    }
                                }
                            } else {
                                val repo = TodoRepository(db)
                                repo.updateTaskFields(
                                    userId = uid,
                                    taskId = taskId,
                                    updates = mapOf(
                                        "completed" to true,
                                        "completedAtEpochMs" to System.currentTimeMillis(),
                                        "reminderAtEpochMs" to FieldValue.delete(),
                                    ),
                                )
                            }
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to mark task done from notification", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private companion object {
        const val TAG = "ReminderReceiver"
    }
}
