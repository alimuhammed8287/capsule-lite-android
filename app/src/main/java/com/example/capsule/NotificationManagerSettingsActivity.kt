package com.example.capsule

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

/** Dedicated settings for the Notification Manager, separate from its inbox and from pill theme. */
class NotificationManagerSettingsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("capsule", MODE_PRIVATE) }
    private val historyPrefs by lazy { getSharedPreferences(NotificationHistoryStore.PREFS_NAME, MODE_PRIVATE) }
    private var light = false
    private var fg = 0xFFE7EDF5.toInt()
    private var muted = 0xFF9AAABD.toInt()
    private var surface = 0xFF192431.toInt()
    private var border = 0xFF344150.toInt()
    private lateinit var archiveAppsButton: TextView
    private lateinit var hiddenAppsButton: TextView
    private lateinit var retentionButton: TextView
    private lateinit var archiveHistorySwitch: Switch
    private lateinit var panelArchiveSwitch: Switch
    private lateinit var panelArchiveStatus: TextView
    private lateinit var accessButton: TextView
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mode = prefs.getString("appTheme", "dark") ?: "dark"
        val night = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        light = mode == "light" || (mode == "system" && night == android.content.res.Configuration.UI_MODE_NIGHT_NO)
        if (light) { fg = 0xFF17202B.toInt(); muted = 0xFF5D6B7B.toInt(); surface = Color.WHITE; border = 0xFFE1E5EA.toInt() }
        val bg = if (light) 0xFFF4F6F9.toInt() else 0xFF0A111B.toInt()
        window.statusBarColor = bg; window.navigationBarColor = bg
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (light) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0

        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(12), dp(20), dp(28)); setBackgroundColor(bg) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(TextView(this).apply {
            text = "‹"; textSize = 36f; gravity = Gravity.CENTER; setTextColor(fg); setPadding(0, 0, dp(18), 0)
            contentDescription = "Back"; minHeight = dp(48); isClickable = true; isFocusable = true; setOnClickListener { finish() }
        })
        top.addView(TextView(this).apply { text = "Notification Manager"; textSize = 23f; setTypeface(typeface, Typeface.BOLD); setTextColor(fg) })
        page.addView(top)
        page.addView(TextView(this).apply {
            text = "Control what Capsule saves, shows, and archives."; textSize = 13f; setTextColor(muted); setPadding(dp(3), 0, dp(3), dp(14))
        })

        val access = card()
        access.addView(TextView(this).apply {
            text = "Notification access"; textSize = 17f; setTypeface(typeface, Typeface.BOLD); setTextColor(fg)
        })
        accessButton = chip("")
        accessButton.setOnClickListener { openAccessSettings() }
        access.addView(accessButton, match(bottom = dp(5)))
        access.addView(note("Capsule ignores notification content until you agree to the disclosure and Android access is enabled."))
        page.addView(access, match(bottom = dp(12)))

        val inbox = card("Inbox and history")
        addSwitch(inbox, "Save notification history on this phone", "historyOn", false)
        addSwitch(inbox, "Group notifications by app", "historyGroupByApp", false)
        addSwitch(inbox, "Show full notification content", "historyShowSensitive", true)
        retentionButton = chip("")
        retentionButton.setOnClickListener { chooseRetention() }
        inbox.addView(retentionButton, match(bottom = dp(5)))
        inbox.addView(note("Capsule History stays on this phone and holds up to 500 recent items. Panel Archive has its own separate queue and clear control."))
        page.addView(inbox, match(bottom = dp(12)))

        val filters = card("App filters")
        archiveAppsButton = chip("")
        archiveAppsButton.setOnClickListener { chooseApps("autoArchivePackages", "Archive from Android panel") }
        filters.addView(archiveAppsButton, match(bottom = dp(6)))
        archiveHistorySwitch = addSwitch(filters, "Also save panel-archived alerts in Capsule History", "autoArchiveAlsoHistory", false)
        panelArchiveSwitch = Switch(this).apply {
            text = "Save alerts in Panel Archive"
            textSize = 14f; setTextColor(fg); minHeight = dp(54); setPadding(dp(2), dp(7), dp(2), dp(7))
            isChecked = prefs.getBoolean("panelArchiveEnabled", false)
            setOnCheckedChangeListener { _, checked ->
                if (checked && !PrivacyDisclosures.accepted(this@NotificationManagerSettingsActivity, PrivacyDisclosures.PANEL_ARCHIVE_ACCEPTED)) {
                    PrivacyDisclosures.showPanelArchive(this@NotificationManagerSettingsActivity, {
                        prefs.edit().putBoolean("panelArchiveEnabled", true).apply()
                        isChecked = true
                        PanelArchiveSummary.refresh(this@NotificationManagerSettingsActivity)
                        refresh()
                    }, { isChecked = false })
                } else {
                    prefs.edit().putBoolean("panelArchiveEnabled", checked).apply()
                    PanelArchiveSummary.refresh(this@NotificationManagerSettingsActivity)
                    refresh()
                }
            }
        }
        filters.addView(panelArchiveSwitch, match(bottom = dp(2)))
        panelArchiveStatus = chip("").apply {
            setOnClickListener {
                try {
                    val destination = if (android.os.Build.VERSION.SDK_INT >= 26) {
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    } else {
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", packageName, null))
                    }
                    startActivity(destination)
                } catch (_: android.content.ActivityNotFoundException) {
                    Toast.makeText(this@NotificationManagerSettingsActivity, "Open Android App info to allow Capsule notifications", Toast.LENGTH_SHORT).show()
                }
            }
        }
        filters.addView(panelArchiveStatus, match(bottom = dp(6)))
        filters.addView(note("Panel archiving dismisses only clearable alerts from apps you choose. Saved entries appear in the separate Panel Archive; the +N count includes archived alerts beyond the three recent app icons. Every part of the strip opens the full archive. The separate Capsule filter hides selected apps from the manager without changing Android's notification panel."))
        hiddenAppsButton = chip("")
        hiddenAppsButton.setOnClickListener { chooseApps("managerHiddenPackages", "Hide from Capsule manager") }
        filters.addView(hiddenAppsButton, match(bottom = dp(3)))
        page.addView(filters, match(bottom = dp(12)))

        val privacy = card("Privacy controls")
        privacy.addView(note("Notification access can expose alerts from any app. Capsule processes these details on device. Capsule History and Panel Archive are separate local stores with independent controls."))
        privacy.addView(chip("Review notification data disclosure").apply {
            setOnClickListener {
                PrivacyDisclosures.showNotifications(this@NotificationManagerSettingsActivity) { refresh() }
            }
        }, match(bottom = dp(6)))
        privacy.addView(chip("Clear saved notification history").apply {
            setOnClickListener {
                AlertDialog.Builder(this@NotificationManagerSettingsActivity)
                    .setTitle("Clear saved history?")
                    .setMessage("This permanently removes saved notification text from this device.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Clear") { _, _ -> NotificationHistoryStore.clear(historyPrefs) }
                    .show()
            }
        })
        privacy.addView(chip("Clear Panel Archive").apply {
            setOnClickListener {
                AlertDialog.Builder(this@NotificationManagerSettingsActivity)
                    .setTitle("Clear Panel Archive?")
                    .setMessage("This permanently removes archived notification text and app details from this phone. It does not affect Capsule History or current Android notifications.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Clear archive") { _, _ ->
                        PanelArchiveStore.clear(this@NotificationManagerSettingsActivity)
                        PanelArchiveSummary.refresh(this@NotificationManagerSettingsActivity)
                        refresh()
                    }.show()
            }
        }, match(bottom = dp(6)))
        privacy.addView(chip("Stop Capsule processing notifications").apply {
            setOnClickListener {
                AlertDialog.Builder(this@NotificationManagerSettingsActivity)
                    .setTitle("Stop notification processing?")
                    .setMessage("Capsule will stop reading notification content. Android's notification access permission remains enabled until you turn it off in system settings.")
                    .setNegativeButton("Keep enabled", null)
                    .setPositiveButton("Stop processing") { _, _ ->
                        prefs.edit()
                            .putBoolean(PrivacyDisclosures.NOTIFICATION_ACCEPTED, false)
                            .putBoolean("panelArchiveEnabled", false)
                            .apply()
                        PrivacyDisclosures.setAccepted(this@NotificationManagerSettingsActivity, PrivacyDisclosures.PANEL_ARCHIVE_ACCEPTED, false)
                        PanelArchiveSummary.refresh(this@NotificationManagerSettingsActivity)
                        updateAccessButton()
                        Toast.makeText(this@NotificationManagerSettingsActivity, "Capsule notification processing is paused", Toast.LENGTH_LONG).show()
                    }.show()
            }
        })
        page.addView(privacy)

        setContentView(ScrollView(this).apply { isFillViewport = true; addView(page) })
        refresh()
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun match(bottom: Int = 0) = LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = bottom }
    private fun rounded(radius: Int, fill: Int = surface) = GradientDrawable().apply { cornerRadius = dp(radius).toFloat(); setColor(fill); setStroke(dp(1), border) }
    private fun chip(label: String) = TextView(this).apply {
        text = label; textSize = 13f; gravity = Gravity.CENTER; setTextColor(fg); minHeight = dp(48); setPadding(dp(12), dp(10), dp(12), dp(10))
        background = rounded(16); isClickable = true; isFocusable = true
    }
    private fun card(title: String? = null) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(15), dp(16), dp(14)); background = rounded(22)
        if (title != null) addView(TextView(this@NotificationManagerSettingsActivity).apply {
            text = title; textSize = 17f; setTypeface(typeface, Typeface.BOLD); setTextColor(fg); setPadding(0, 0, 0, dp(9))
        })
    }
    private fun note(textValue: String) = TextView(this).apply {
        text = textValue; textSize = 12f; setTextColor(muted); setLineSpacing(dp(2).toFloat(), 1f); setPadding(dp(3), dp(3), dp(3), dp(8))
    }
    private fun addSwitch(parent: LinearLayout, label: String, key: String, default: Boolean): Switch {
        val control = Switch(this).apply {
            text = label; textSize = 14f; setTextColor(fg); minHeight = dp(54); setPadding(dp(2), dp(7), dp(2), dp(7))
            isChecked = prefs.getBoolean(key, default)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
        }
        parent.addView(control, match(bottom = dp(2)))
        return control
    }
    private fun updateAccessButton() {
        val accepted = PrivacyDisclosures.accepted(this, PrivacyDisclosures.NOTIFICATION_ACCEPTED)
        val enabled = KeepAlive.isListenerEnabled(this)
        val connected = CapsuleService.notificationAccessConnected()
        accessButton.text = when {
            !accepted -> "Review disclosure and connect"
            connected -> "Connected · open Android settings"
            enabled -> "Enabled · tap to reconnect"
            else -> "Not connected · tap to enable"
        }
        archiveAppsButton.text = "Archive from Android panel · ${NotificationArchiveSettings.packages(this).size} apps"
        val notificationsAllowed = (android.os.Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) &&
            getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled()
        panelArchiveStatus.text = if (notificationsAllowed) "Android icon strip notifications are allowed · tap to manage" else
            "Android notifications are blocked · tap to enable the icon strip"
        hiddenAppsButton.text = "Hide from Capsule manager · ${prefs.getStringSet("managerHiddenPackages", emptySet()).orEmpty().size} apps"
        val days = prefs.getInt("historyRetentionDays", 0)
        retentionButton.text = "Saved alert retention · ${when (days) { 7 -> "7 days"; 30 -> "30 days"; 90 -> "90 days"; else -> "until cleared" }}"
    }
    private fun refresh() {
        if (!::accessButton.isInitialized) return
        if (prefs.getBoolean("panelArchiveEnabled", false) &&
            !PrivacyDisclosures.accepted(this, PrivacyDisclosures.PANEL_ARCHIVE_ACCEPTED)) {
            prefs.edit().putBoolean("panelArchiveEnabled", false).apply()
        }
        updateAccessButton()
        archiveHistorySwitch.isChecked = prefs.getBoolean("autoArchiveAlsoHistory", false)
        if (::panelArchiveSwitch.isInitialized) panelArchiveSwitch.isChecked = prefs.getBoolean("panelArchiveEnabled", false)
        if (::panelArchiveStatus.isInitialized) updateAccessButton()
        PanelArchiveSummary.refresh(this)
    }
    private fun openAccessSettings() {
        PrivacyDisclosures.showNotifications(this) {
            if (KeepAlive.isListenerEnabled(this)) {
                runCatching { android.service.notification.NotificationListenerService.requestRebind(android.content.ComponentName(this, CapsuleService::class.java)) }
                Toast.makeText(this, "Reconnection requested", Toast.LENGTH_SHORT).show()
            } else runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            refresh()
        }
    }
    private fun chooseRetention() {
        val values = intArrayOf(0, 7, 30, 90)
        val labels = arrayOf("Keep until manually cleared", "7 days", "30 days", "90 days")
        val current = prefs.getInt("historyRetentionDays", 0)
        AlertDialog.Builder(this).setTitle("Notification history retention")
            .setSingleChoiceItems(labels, values.indexOf(current).coerceAtLeast(0)) { dialog, which ->
                prefs.edit().putInt("historyRetentionDays", values[which]).apply()
                NotificationHistoryStore.prune(historyPrefs, values[which])
                PanelArchiveStore.prune(this, values[which])
                PanelArchiveSummary.refresh(this)
                dialog.dismiss(); refresh()
            }.setNegativeButton("Cancel", null).show()
    }
    private fun chooseApps(key: String, title: String) {
        val apps = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to (it.loadLabel(packageManager)?.toString() ?: it.activityInfo.packageName) }
            .distinctBy { it.first }.filter { it.first != packageName }.sortedBy { it.second.lowercase(Locale.getDefault()) }
        val selected = prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet()
        AlertDialog.Builder(this).setTitle(title)
            .setMultiChoiceItems(apps.map { it.second }.toTypedArray(), BooleanArray(apps.size) { apps[it].first in selected }) { _, which, checked ->
                if (checked) selected.add(apps[which].first) else selected.remove(apps[which].first)
            }
            .setNeutralButton("What this does") { _, _ ->
                val message = if (key == "autoArchivePackages") {
                    "For new notifications from these apps, Capsule dismisses only alerts Android marks clearable. When Panel Archive is enabled, it saves the notification text on this phone and shows the app-icon shortcut in Android's notification panel. Saving a second copy in Capsule History is controlled separately."
                } else {
                    "These apps are filtered out of Capsule Inbox and History. Their saved records remain on this phone; remove an app from this filter to show them again. Android's notification panel is unchanged."
                }
                AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("OK", null).show()
            }
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ -> prefs.edit().putStringSet(key, selected.toSet()).apply(); refresh() }
            .show()
    }
}
