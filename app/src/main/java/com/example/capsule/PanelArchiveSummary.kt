package com.example.capsule

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.ContextCompat

/** Low-noise Android shade entry point for the separate Panel Archive. */
internal object PanelArchiveSummary {
    private const val CHANNEL_ID = "panel_archive_summary"
    private const val NOTIFICATION_ID = 7002

    fun refresh(context: Context) {
        try {
            refreshInternal(context)
        } catch (error: Exception) {
            android.util.Log.e("PanelArchiveSummary", "Could not refresh archive shortcut", error)
        }
    }

    private fun refreshInternal(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val enabled = context.getSharedPreferences("capsule", Context.MODE_PRIVATE)
            .getBoolean("panelArchiveEnabled", false)
        val entries = PanelArchiveStore.entries(context)
        if (!enabled ||
            !PrivacyDisclosures.accepted(context, PrivacyDisclosures.NOTIFICATION_ACCEPTED) ||
            !PrivacyDisclosures.accepted(context, PrivacyDisclosures.PANEL_ARCHIVE_ACCEPTED) ||
            entries.isEmpty()
        ) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        if (!manager.areNotificationsEnabled()) {
            manager.cancel(NOTIFICATION_ID)
            return
        }

        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL_ID, "Panel Archive", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "A quiet shortcut to notifications saved in Panel Archive"; setShowBadge(false) })
        }
        val openArchive = Intent(context, HistoryActivity::class.java)
            .putExtra(HistoryActivity.EXTRA_OPEN_PANEL_ARCHIVE, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val contentIntent = PendingIntent.getActivity(
            context, 702, openArchive,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val row = RemoteViews(context.packageName, R.layout.notification_panel_archive)
        val latestApps = entries.map { it.packageName }.distinct().take(3)
        val imageIds = intArrayOf(R.id.archive_app_1, R.id.archive_app_2, R.id.archive_app_3)
        imageIds.forEachIndexed { index, viewId ->
            val pkg = latestApps.getOrNull(index)
            if (pkg == null) row.setViewVisibility(viewId, android.view.View.GONE)
            else {
                row.setViewVisibility(viewId, android.view.View.VISIBLE)
                val appLabel = runCatching {
                    context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault(pkg)
                val icon = runCatching { context.packageManager.getApplicationIcon(pkg) }.getOrNull()
                val bitmap = icon?.let {
                    Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888).also { bmp ->
                        val canvas = Canvas(bmp); it.setBounds(0, 0, canvas.width, canvas.height); it.draw(canvas)
                    }
                }
                if (bitmap != null) row.setImageViewBitmap(viewId, bitmap)
                else row.setImageViewResource(viewId, R.drawable.ic_cat_notifications)
                row.setContentDescription(viewId, "$appLabel archived notifications")
                row.setOnClickPendingIntent(viewId, contentIntent)
            }
        }
        val overflow = (entries.size - latestApps.size).coerceAtLeast(0)
        row.setTextViewText(R.id.archive_overflow, if (overflow > 0) "+$overflow" else "")
        row.setViewVisibility(R.id.archive_overflow, if (overflow > 0) android.view.View.VISIBLE else android.view.View.GONE)
        row.setTextViewText(R.id.archive_count, "${entries.size} saved")
        row.setContentDescription(R.id.archive_root, "Open Panel Archive, ${entries.size} saved notifications")
        val night = context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        val appTheme = context.getSharedPreferences("capsule", Context.MODE_PRIVATE).getString("appTheme", "dark") ?: "dark"
        val lightMode = appTheme == "light" || (appTheme == "system" && night == android.content.res.Configuration.UI_MODE_NIGHT_NO)
        val labelColor = if (lightMode) 0xFF202124.toInt() else 0xFFFFFFFF.toInt()
        row.setTextColor(R.id.archive_count, labelColor)
        row.setTextColor(R.id.archive_overflow, 0xFFFFFFFF.toInt())
        if (overflow > 0) row.setContentDescription(R.id.archive_overflow, "$overflow more archived alerts")
        row.setOnClickPendingIntent(R.id.archive_root, contentIntent)
        row.setOnClickPendingIntent(R.id.archive_overflow, contentIntent)
        row.setOnClickPendingIntent(R.id.archive_count, contentIntent)

        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, CHANNEL_ID) else Notification.Builder(context)
        val notification = builder
            .setSmallIcon(R.drawable.ic_cat_notifications)
            .setContentTitle("Panel Archive")
            .setContentText("${entries.size} saved notifications · tap to open")
            .setCustomContentView(row)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setContentIntent(contentIntent)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }
}
