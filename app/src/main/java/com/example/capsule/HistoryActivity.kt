package com.example.capsule

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Searchable, on-device notification inbox and archive. */
class HistoryActivity : Activity() {
    companion object { const val EXTRA_OPEN_PANEL_ARCHIVE = "openPanelArchive" }
    private val historyPrefs by lazy { getSharedPreferences(NotificationHistoryStore.PREFS_NAME, MODE_PRIVATE) }
    private val appPrefs by lazy { getSharedPreferences("capsule", MODE_PRIVATE) }
    private lateinit var entriesBox: LinearLayout
    private lateinit var accessStatus: TextView
    private lateinit var searchField: EditText
    private lateinit var tabActive: TextView
    private lateinit var tabHistory: TextView
    private lateinit var tabPanelArchive: TextView
    private lateinit var settingsAction: TextView
    private lateinit var clearAction: TextView
    private var currentTab = 0 // 0 inbox, 1 Capsule History, 2 separate Panel Archive
    private val collapsedGroups = mutableSetOf<String>()
    private var lightMode = false
    private var foreground = 0xFFE7EDF5.toInt()
    private var secondary = 0xFF9AAABD.toInt()
    private var surface = 0xFF192431.toInt()
    private var stroke = 0xFF344150.toInt()
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentTab = if (intent.getBooleanExtra(EXTRA_OPEN_PANEL_ARCHIVE, false)) 2 else 0
        resolvePalette()
        window.statusBarColor = if (lightMode) 0xFFF4F6F9.toInt() else 0xFF0A111B.toInt()
        window.navigationBarColor = window.statusBarColor
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (lightMode) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(28))
            setBackgroundColor(if (lightMode) 0xFFF4F6F9.toInt() else 0xFF0A111B.toInt())
        }
        val heading = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        heading.addView(TextView(this).apply {
            text = "‹"; textSize = 36f; gravity = Gravity.CENTER; setTextColor(this@HistoryActivity.foreground)
            contentDescription = "Back"; isClickable = true; isFocusable = true
            setPadding(0, 0, dp(18), 0); setOnClickListener { finish() }
        })
        heading.addView(TextView(this).apply {
            text = "Notifications"; textSize = 25f; setTypeface(typeface, Typeface.BOLD); setTextColor(this@HistoryActivity.foreground)
        })
        page.addView(heading)
        page.addView(TextView(this).apply {
            text = "A private inbox for notifications you want to find again."; textSize = 13f
            setTextColor(secondary); setPadding(dp(3), dp(1), dp(3), dp(10))
        })

        accessStatus = actionChip("")
        accessStatus.setOnClickListener { openListenerSettings() }
        page.addView(accessStatus, matchParams(bottom = 8))
        settingsAction = actionChip("Notification Manager settings").apply {
            setOnClickListener { startActivity(Intent(this@HistoryActivity, NotificationManagerSettingsActivity::class.java)) }
        }
        page.addView(settingsAction, matchParams(bottom = 10))

        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8)) }
        tabActive = actionChip("Inbox")
        tabHistory = actionChip("History")
        tabPanelArchive = actionChip("Panel Archive")
        tabPanelArchive.textSize = 12f
        tabPanelArchive.setPadding(dp(4), dp(12), dp(4), dp(12))
        tabs.addView(tabActive, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(3) })
        tabs.addView(tabHistory, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(2); marginEnd = dp(2) })
        tabs.addView(tabPanelArchive, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(3) })
        tabActive.setOnClickListener { currentTab = 0; updateTabs(); refresh() }
        tabHistory.setOnClickListener { currentTab = 1; updateTabs(); refresh() }
        tabPanelArchive.setOnClickListener { currentTab = 2; updateTabs(); refresh() }
        page.addView(tabs)

        searchField = EditText(this).apply {
            hint = "Search apps and notification text"
            textSize = 15f; setSingleLine(true); setTextColor(this@HistoryActivity.foreground); setHintTextColor(secondary)
            setPadding(dp(16), dp(5), dp(16), dp(5))
            background = roundedSurface(dp(17), surface, stroke)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = refresh()
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        page.addView(searchField, LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(8) })

        clearAction = actionChip("Clear saved history").apply {
            setOnClickListener {
                val panelArchive = currentTab == 2
                AlertDialog.Builder(this@HistoryActivity).setTitle(if (panelArchive) "Clear Panel Archive?" else "Clear saved history?")
                    .setMessage(if (panelArchive) "This permanently removes archived notification text and app details from this phone. It does not affect Capsule History or current Android notifications." else "This permanently removes saved notification text from this device. Panel Archive is stored separately.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Clear") { _, _ ->
                        if (panelArchive) {
                            PanelArchiveStore.clear(this@HistoryActivity)
                            PanelArchiveSummary.refresh(this@HistoryActivity)
                        } else NotificationHistoryStore.clear(historyPrefs)
                        refresh()
                    }
                    .show()
            }
        }
        page.addView(clearAction, matchParams(bottom = 10))

        entriesBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(entriesBox)
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(page) })
        updateTabs()
        updateAccessStatus()
        refresh()
        if (!PrivacyDisclosures.accepted(this, PrivacyDisclosures.NOTIFICATION_ACCEPTED)) {
            PrivacyDisclosures.showNotifications(this) { updateAccessStatus(); refresh() }
        }
    }

    override fun onResume() {
        super.onResume()
        updateAccessStatus()
        refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_PANEL_ARCHIVE, false)) {
            currentTab = 2
            updateTabs()
            refresh()
        }
    }

    private fun matchParams(bottom: Int = 0) = LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(bottom) }
    private fun resolvePalette() {
        val mode = appPrefs.getString("appTheme", "dark") ?: "dark"
        val night = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        lightMode = mode == "light" || (mode == "system" && night == android.content.res.Configuration.UI_MODE_NIGHT_NO)
        if (lightMode) { foreground = 0xFF17202B.toInt(); secondary = 0xFF5D6B7B.toInt(); surface = Color.WHITE; stroke = 0xFFE1E5EA.toInt() }
    }

    private fun roundedSurface(radius: Int, color: Int, border: Int) = GradientDrawable().apply {
        cornerRadius = radius.toFloat(); setColor(color); setStroke(dp(1), border)
    }

    private fun actionChip(label: String) = TextView(this).apply {
        text = label; textSize = 13f; gravity = Gravity.CENTER; setTextColor(this@HistoryActivity.foreground)
        setPadding(dp(10), dp(12), dp(10), dp(12)); minHeight = dp(48)
        background = roundedSurface(dp(16), surface, stroke); isClickable = true; isFocusable = true
    }

    private fun updateTabs() {
        if (!::tabActive.isInitialized) return
        tabActive.text = if (currentTab == 0) "●  Inbox" else "Inbox"
        tabHistory.text = if (currentTab == 1) "●  History" else "History"
        if (::tabPanelArchive.isInitialized) tabPanelArchive.text = if (currentTab == 2) "●  Panel Archive" else "Panel Archive"
    }

    private fun updateAccessStatus() {
        if (!::accessStatus.isInitialized) return
        val enabled = KeepAlive.isListenerEnabled(this)
        val connected = CapsuleService.notificationAccessConnected()
        accessStatus.text = when {
            !PrivacyDisclosures.accepted(this, PrivacyDisclosures.NOTIFICATION_ACCEPTED) -> "Capsule paused · tap to review disclosure"
            connected -> "Notification access connected"
            enabled -> "Access enabled · tap to retry connection"
            else -> "Notification access is off · tap to enable"
        }
        accessStatus.contentDescription = accessStatus.text
    }

    private fun openListenerSettings() {
        PrivacyDisclosures.showNotifications(this) {
            if (KeepAlive.isListenerEnabled(this)) {
                runCatching { android.service.notification.NotificationListenerService.requestRebind(ComponentName(this, CapsuleService::class.java)) }
                Toast.makeText(this, "Reconnection requested", Toast.LENGTH_SHORT).show()
            } else {
                runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            }
            updateAccessStatus(); refresh()
        }
    }

    private fun refresh() {
        if (!::entriesBox.isInitialized) return
        entriesBox.removeAllViews()
        val sensitive = appPrefs.getBoolean("historyShowSensitive", true)
        clearAction.text = if (currentTab == 2) "Clear Panel Archive" else "Clear saved history"
        clearAction.visibility = if (currentTab == 1 || currentTab == 2) View.VISIBLE else View.GONE
        val history = NotificationHistoryStore.entries(historyPrefs)
        val all = when (currentTab) {
            0 -> CapsuleService.activeNotificationsForManager()
            1 -> history
            else -> PanelArchiveStore.entries(this)
        }
        val hiddenPackages = appPrefs.getStringSet("managerHiddenPackages", emptySet()).orEmpty()
        val query = searchField.text?.toString()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val visible = all.asSequence()
            .filter { it.packageName !in hiddenPackages }
            .filter { currentTab == 0 || currentTab == 2 || it.removedAtMillis != null }
            .filter { query.isBlank() || appName(it.packageName).contains(query, true) ||
                (sensitive && (it.title.contains(query, true) || it.body.contains(query, true))) }
            .toList()
        if (visible.isEmpty()) {
            entriesBox.addView(TextView(this).apply {
                text = when {
                    hiddenPackages.isNotEmpty() && all.any { it.packageName in hiddenPackages } -> "Nothing here. Some apps are hidden by your filter; adjust Hidden apps to review them."
                    currentTab == 0 && !CapsuleService.notificationAccessConnected() -> "The inbox needs notification access. Tap the status card above to connect or retry."
                    currentTab == 0 -> "Inbox is clear. New notifications appear here while access is connected."
                    currentTab == 2 -> "Panel Archive is empty. Choose apps under Notification Manager → App filters, then enable Save alerts in Panel Archive."
                    else -> "No saved notifications match this search. History stays on this device and is capped at 500 entries."
                }
                textSize = 15f; setTextColor(secondary); setPadding(dp(8), dp(18), dp(8), dp(18))
            })
            return
        }
        if (appPrefs.getBoolean("historyGroupByApp", false)) {
            visible.groupBy { it.packageName }.entries
                .sortedByDescending { (_, rows) -> rows.maxOfOrNull { it.postedAtMillis } ?: 0L }
                .forEach { (pkg, rows) ->
                    val name = appName(pkg); val groupKey = "$currentTab:$pkg"; val collapsed = groupKey in collapsedGroups
                    entriesBox.addView(TextView(this).apply {
                        text = "$name  ·  ${rows.size}  ${if (collapsed) "›" else "⌄"}"
                        textSize = 15f; setTypeface(typeface, Typeface.BOLD); setTextColor(this@HistoryActivity.foreground)
                        setPadding(dp(8), dp(14), dp(8), dp(8)); minHeight = dp(48); isClickable = true; isFocusable = true
                        contentDescription = "$name, ${rows.size} notifications. Tap to ${if (collapsed) "expand" else "collapse"}."
                        setOnClickListener { if (!collapsedGroups.add(groupKey)) collapsedGroups.remove(groupKey); refresh() }
                    })
                    if (!collapsed) rows.forEach { addEntryCard(it, name, sensitive) }
                }
        } else visible.forEach { addEntryCard(it, appName(it.packageName), sensitive) }
    }

    private fun addEntryCard(entry: NotificationHistoryEntry, label: String, sensitive: Boolean) {
        val archived = currentTab == 2
        val active = currentTab == 0 && entry.removedAtMillis == null
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(12))
            background = roundedSurface(dp(20), surface, stroke); elevation = dp(1).toFloat()
        }
        val meta = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        meta.addView(TextView(this).apply {
            text = label; textSize = 13f; setTypeface(typeface, Typeface.BOLD); setTextColor(secondary)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        meta.addView(TextView(this).apply {
            text = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault()).format(Date(entry.postedAtMillis))
            textSize = 12f; setTextColor(secondary); gravity = Gravity.END
        })
        card.addView(meta)
        val status = when {
            archived -> "Archived from Android panel · saved on this device"
            active -> "In Android panel"
            entry.autoArchived -> "Auto-archived from Android panel"
            else -> "Dismissed or cleared"
        }
        card.addView(TextView(this).apply { text = status; textSize = 11f; setTextColor(secondary); setPadding(0, dp(4), 0, 0) })
        card.addView(TextView(this).apply {
            text = if (sensitive) entry.title else "Notification content hidden"
            textSize = 17f; setTypeface(typeface, Typeface.BOLD); setTextColor(this@HistoryActivity.foreground)
            setPadding(0, dp(8), 0, if (entry.body.isBlank()) dp(5) else dp(4))
        })
        if (sensitive && entry.body.isNotBlank()) card.addView(TextView(this).apply {
            text = entry.body; textSize = 14f; setTextColor(this@HistoryActivity.foreground); setLineSpacing(dp(2).toFloat(), 1f); setPadding(0, 0, 0, dp(8))
        })
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        actions.addView(actionChip(if (active) "Open notification" else "Open app").apply {
            setOnClickListener {
                val opened = if (active) CapsuleService.openNotificationFromManager(entry.key) else false
                if (opened) finish() else openApp(entry.packageName)
            }
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(4) }
        })
        if (active) {
            actions.addView(actionChip("Snooze").apply {
                setOnClickListener { chooseSnooze(entry) }
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4); marginEnd = dp(4) }
            })
            actions.addView(actionChip("Dismiss").apply {
                setOnClickListener {
                    if (CapsuleService.dismissNotificationFromManager(entry.key)) refresh()
                    else Toast.makeText(this@HistoryActivity, "Notification access is not connected", Toast.LENGTH_SHORT).show()
                }
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4) }
            })
        } else {
            actions.addView(actionChip("Remove").apply {
                setOnClickListener {
                    if (archived) {
                        PanelArchiveStore.remove(this@HistoryActivity, entry.id)
                        PanelArchiveSummary.refresh(this@HistoryActivity)
                    } else NotificationHistoryStore.remove(historyPrefs, entry.id)
                    refresh()
                }
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4) }
            })
        }
        card.addView(actions)
        entriesBox.addView(card, matchParams(bottom = 10))
    }

    private fun chooseSnooze(entry: NotificationHistoryEntry) {
        val durations = longArrayOf(15 * 60_000L, 60 * 60_000L, 2 * 60 * 60_000L, 24 * 60 * 60_000L)
        val labels = arrayOf("15 minutes", "1 hour", "2 hours", "1 day")
        AlertDialog.Builder(this).setTitle("Snooze ${appName(entry.packageName)}")
            .setItems(labels) { _, which ->
                if (CapsuleService.snoozeNotificationFromManager(entry.key, durations[which])) refresh()
                else Toast.makeText(this, "Could not snooze. Check notification access and try again.", Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun appName(packageName: String): String = runCatching {
        val info = packageManager.getApplicationInfo(packageName, 0)
        packageManager.getApplicationLabel(info).toString()
    }.getOrDefault(packageName)

    private fun openApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) { Toast.makeText(this, "This app has no launch screen", Toast.LENGTH_SHORT).show(); return }
        try { startActivity(intent) } catch (_: RuntimeException) { Toast.makeText(this, "Could not open $packageName", Toast.LENGTH_SHORT).show() }
    }
}
