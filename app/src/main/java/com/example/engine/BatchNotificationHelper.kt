package com.example.engine

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object BatchNotificationHelper {

    const val EXTRA_OPEN_BATCH_RESULTS = "extra_open_batch_results"
    private const val CHANNEL_PROGRESS_ID = "learning_reason_batch_progress"
    private const val CHANNEL_DONE_ID = "learning_reason_batch_done"
    private const val NOTIFICATION_ID = 4201

    fun canPostNotifications(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureChannels(context: Context, isChichewa: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val progressChannel = NotificationChannel(
                CHANNEL_PROGRESS_ID,
                if (isChichewa) "Kumasulira Mndandanda (Progress)" else "Batch Decompilation Progress",
                NotificationManager.IMPORTANCE_LOW
            )
            val doneChannel = NotificationChannel(
                CHANNEL_DONE_ID,
                if (isChichewa) "Mndandanda Wakonzeka (Batch Ready)" else "Batch Decompilation Ready",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(progressChannel)
            manager.createNotificationChannel(doneChannel)
        }
    }

    private fun buildLaunchIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_BATCH_RESULTS, true)
        }
        return PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showBatchProgress(
        context: Context,
        completed: Int,
        total: Int,
        currentFileName: String,
        isChichewa: Boolean
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context, isChichewa)

        val title = if (isChichewa) {
            "Ikusintha Mafayilo ($completed/$total)..."
        } else {
            "Decompiling Batch ($completed/$total)..."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_PROGRESS_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(currentFileName)
            .setProgress(total.coerceAtLeast(1), completed.coerceIn(0, total), false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(buildLaunchIntent(context))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    fun showBatchCompleted(
        context: Context,
        completed: Int,
        failed: Int,
        total: Int,
        isChichewa: Boolean
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context, isChichewa)

        val title = if (isChichewa) {
            "Mndandanda wa Smali Wakonzeka!"
        } else {
            "Batch Decompilation Ready!"
        }
        val body = if (isChichewa) {
            if (failed == 0) {
                "Mafayilo onse $completed asinthidwa kukhala Java. Dinani kuti muwerenge."
            } else {
                "Mafayilo $completed/$total asinthidwa ($failed zakanika). Dinani kuti muwerenge."
            }
        } else {
            if (failed == 0) {
                "All $completed files converted to Java. Tap to inspect."
            } else {
                "$completed of $total files converted ($failed failed). Tap to inspect."
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_DONE_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(buildLaunchIntent(context))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
