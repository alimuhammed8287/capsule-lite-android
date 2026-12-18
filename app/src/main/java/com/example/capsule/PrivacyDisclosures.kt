package com.example.capsule

import android.app.Activity
import android.app.AlertDialog
import android.content.Context

/** Separate, affirmative disclosures for notification access and the optional Accessibility service. */
internal object PrivacyDisclosures {
    const val NOTIFICATION_ACCEPTED = "notificationDataDisclosureAccepted"
    const val PANEL_ARCHIVE_ACCEPTED = "panelArchiveDisclosureAccepted"
    const val ACCESSIBILITY_ACCEPTED = "accessibilityDisclosureAccepted"

    fun accepted(context: Context, key: String): Boolean =
        context.getSharedPreferences(preferenceFile(key), Context.MODE_PRIVATE).getBoolean(key, false)

    fun setAccepted(context: Context, key: String, accepted: Boolean) {
        context.getSharedPreferences(preferenceFile(key), Context.MODE_PRIVATE).edit()
            .putBoolean(key, accepted).apply()
    }

    private fun preferenceFile(key: String): String =
        if (key == PANEL_ARCHIVE_ACCEPTED) "panel_archive_consent" else "capsule"

    fun showNotifications(activity: Activity, onAccepted: () -> Unit) {
        if (accepted(activity, NOTIFICATION_ACCEPTED)) { onAccepted(); return }
        AlertDialog.Builder(activity)
            .setTitle("How Capsule uses notification access")
            .setMessage(
                "Capsule reads notification titles, text, app names, and available actions so it can show alerts in the pill and Notification Manager. This access can expose notifications from any app. Notification history is saved on this device only when you turn it on; panel auto-archive is limited to the apps you select and clearable alerts. Capsule does not send notification content to a server. You can decline and continue using parts of Capsule that do not need this access."
            )
            .setPositiveButton("Agree and continue") { _, _ ->
                activity.getSharedPreferences("capsule", Context.MODE_PRIVATE).edit()
                    .putBoolean(NOTIFICATION_ACCEPTED, true).apply()
                onAccepted()
            }
            .setNegativeButton("Not now", null)
            .show()
    }

    fun showPanelArchive(activity: Activity, onAccepted: () -> Unit, onDeclined: () -> Unit) {
        if (accepted(activity, PANEL_ARCHIVE_ACCEPTED)) { onAccepted(); return }
        AlertDialog.Builder(activity)
            .setTitle("Save alerts in Panel Archive?")
            .setMessage("Capsule will save the app name, notification title, text, and time on this device for clearable notifications from apps you selected for Android panel auto-archive. A quiet notification with app icons will open the full Panel Archive. The archive is separate from Capsule History, stays on this phone, and can be cleared in Notification Manager settings. Android's original notification may not reopen after it has been dismissed; archived items can open the sending app.")
            .setPositiveButton("Enable Panel Archive") { _, _ ->
                setAccepted(activity, PANEL_ARCHIVE_ACCEPTED, true)
                onAccepted()
            }
            .setNegativeButton("Not now") { _, _ -> onDeclined() }
            .show()
    }

    fun showAccessibility(activity: Activity, onAccepted: () -> Unit) {
        if (accepted(activity, ACCESSIBILITY_ACCEPTED)) { onAccepted(); return }
        AlertDialog.Builder(activity)
            .setTitle("Optional Maps screen reading")
            .setMessage(
                "Capsule's optional Accessibility service receives app-window change events so it can stop Maps screen reading when you leave Maps. When Show navigation from Maps is enabled, it reads visible text from Google Maps only to extract turn, distance, and arrival details for the pill. Capsule does not read screen text from other apps, save Maps screen text, or send it to a server. The service can also help Android reconnect Capsule. You can decline and use notification-based Maps directions instead."
            )
            .setPositiveButton("Agree and continue") { _, _ ->
                activity.getSharedPreferences("capsule", Context.MODE_PRIVATE).edit()
                    .putBoolean(ACCESSIBILITY_ACCEPTED, true).apply()
                onAccepted()
            }
            .setNegativeButton("Not now", null)
            .show()
    }
}
