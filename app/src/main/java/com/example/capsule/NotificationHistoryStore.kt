package com.example.capsule

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object NotificationArchiveSettings {
    private const val PREFS = "capsule"
    private const val KEY = "autoArchivePackages"

    fun packages(context: android.content.Context): Set<String> = context
        .getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        .getStringSet(KEY, emptySet()).orEmpty().toSet()

    fun isEnabled(context: android.content.Context, packageName: String): Boolean = packageName in packages(context)

    fun setPackages(context: android.content.Context, packages: Set<String>) {
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putStringSet(KEY, packages.toSet()).apply()
    }
}

internal data class NotificationHistoryEntry(
    val id: String,
    val key: String,
    val packageName: String,
    val title: String,
    val body: String,
    val postedAtMillis: Long,
    val removedAtMillis: Long? = null,
    val autoArchived: Boolean = false
)

/** On-device notification archive. Bounded so long-running use cannot grow storage indefinitely. */
internal object NotificationHistoryStore {
    const val PREFS_NAME = "history"
    private const val JSON_KEY = "notifications_json"
    private const val LEGACY_KEY = "list"
    private const val MAX_ENTRIES = 500

    @Synchronized
    fun record(
        prefs: SharedPreferences,
        key: String,
        packageName: String,
        title: String,
        body: String,
        postedAtMillis: Long,
        autoArchived: Boolean = false
    ) {
        val safeTitle = title.trim().takeIf(String::isNotEmpty) ?: return
        val notificationKey = key.ifBlank { "${packageName}_${postedAtMillis}" }
        val all = entries(prefs)
        // A repost with the same Android key becomes a new history row after removal;
        // updates to a still-active notification replace that active row instead.
        val current = all.firstOrNull { it.key == notificationKey && it.removedAtMillis == null }
        val entry = NotificationHistoryEntry(
            id = current?.id ?: java.util.UUID.randomUUID().toString(),
            key = notificationKey,
            packageName = packageName,
            title = safeTitle,
            body = body.trim(),
            postedAtMillis = postedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
            autoArchived = autoArchived
        )
        val next = (all.filterNot { it.id == entry.id } + entry)
            .sortedByDescending { it.postedAtMillis }
            .take(MAX_ENTRIES)
        save(prefs, next)
    }

    @Synchronized
    fun entries(prefs: SharedPreferences): List<NotificationHistoryEntry> {
        val raw = prefs.getString(JSON_KEY, null)
        if (!raw.isNullOrBlank()) {
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        val title = item.optString("title").trim()
                        val pkg = item.optString("packageName").trim()
                        if (title.isEmpty() || pkg.isEmpty()) continue
                        add(
                            NotificationHistoryEntry(
                                id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                                key = item.optString("key").ifBlank { "${pkg}_${item.optLong("postedAtMillis")}" },
                                packageName = pkg,
                                title = title,
                                body = item.optString("body"),
                                postedAtMillis = item.optLong("postedAtMillis", 0L)
                                    .takeIf { it > 0L } ?: System.currentTimeMillis(),
                                removedAtMillis = if (item.has("removedAtMillis") && !item.isNull("removedAtMillis")) {
                                    item.optLong("removedAtMillis")
                                } else null,
                                autoArchived = item.optBoolean("autoArchived", false)
                            )
                        )
                    }
                }.sortedByDescending { it.postedAtMillis }.take(MAX_ENTRIES)
            }.getOrDefault(emptyList())
        }

        // Migrate the original pipe-separated ten-entry format without discarding existing history.
        val legacy = prefs.getString(LEGACY_KEY, null).orEmpty()
        if (legacy.isBlank()) return emptyList()
        val migrated = legacy.lineSequence().mapNotNull { line ->
            val parts = line.split("|", limit = 4)
            if (parts.size < 4 || parts[1].isBlank() || parts[2].isBlank()) return@mapNotNull null
            val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            val time = runCatching {
                SimpleDateFormat("d MMM HH:mm yyyy", Locale.getDefault()).parse("${parts[0]} $year")?.time
            }.getOrNull() ?: 0L
            NotificationHistoryEntry(
                id = "legacy_${parts[1]}_${time}_${parts[2].hashCode()}",
                key = "legacy_${parts[1]}_${time}_${parts[2].hashCode()}",
                packageName = parts[1],
                title = parts[2],
                body = parts[3],
                postedAtMillis = time
            )
        }.take(MAX_ENTRIES).toList()
        save(prefs, migrated)
        return migrated
    }

    @Synchronized
    fun markRemoved(prefs: SharedPreferences, notificationKey: String, removedAtMillis: Long = System.currentTimeMillis()) {
        val history = entries(prefs).toMutableList()
        val index = history.indexOfLast { it.key == notificationKey && it.removedAtMillis == null }
        if (index < 0) return
        history[index] = history[index].copy(removedAtMillis = removedAtMillis)
        save(prefs, history)
    }

    @Synchronized
    fun remove(prefs: SharedPreferences, id: String) {
        save(prefs, entries(prefs).filterNot { it.id == id })
    }

    @Synchronized
    fun clear(prefs: SharedPreferences) {
        prefs.edit().remove(JSON_KEY).remove(LEGACY_KEY).apply()
    }

    @Synchronized
    fun prune(prefs: SharedPreferences, retentionDays: Int, maxEntries: Int = MAX_ENTRIES) {
        val now = System.currentTimeMillis()
        val cutoff = if (retentionDays > 0) now - retentionDays.toLong() * 24L * 60L * 60L * 1000L else Long.MIN_VALUE
        save(prefs, entries(prefs).filter { it.postedAtMillis >= cutoff }
            .sortedByDescending { it.postedAtMillis }.take(maxEntries.coerceIn(100, MAX_ENTRIES)))
    }

    private fun save(prefs: SharedPreferences, entries: List<NotificationHistoryEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("key", entry.key)
                    .put("packageName", entry.packageName)
                    .put("title", entry.title)
                    .put("body", entry.body)
                    .put("postedAtMillis", entry.postedAtMillis)
                    .put("autoArchived", entry.autoArchived)
                    .put("removedAtMillis", entry.removedAtMillis ?: JSONObject.NULL)
            )
        }
        prefs.edit().putString(JSON_KEY, array.toString()).remove(LEGACY_KEY).apply()
    }
}

/** Separate store for alerts the user explicitly chose to remove from Android's shade. */
internal object PanelArchiveStore {
    const val PREFS_NAME = "panel_archive"
    private const val JSON_KEY = "entries_json"
    private const val MAX_ENTRIES = 500

    @Synchronized
    fun record(context: android.content.Context, key: String, packageName: String, title: String, body: String, postedAtMillis: Long) {
        val safeTitle = title.trim().takeIf(String::isNotEmpty) ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        val all = entries(context).toMutableList()
        val item = NotificationHistoryEntry(
            id = java.util.UUID.randomUUID().toString(), key = key,
            packageName = packageName, title = safeTitle.take(1_000), body = body.trim().take(8_000),
            postedAtMillis = postedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
            autoArchived = true
        )
        val next = (all.filterNot { it.id == item.id } + item).sortedByDescending { it.postedAtMillis }
            .take(MAX_ENTRIES)
        save(prefs, next)
    }

    @Synchronized
    fun entries(context: android.content.Context): List<NotificationHistoryEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        val raw = prefs.getString(JSON_KEY, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val pkg = item.optString("packageName").trim()
                    val title = item.optString("title").trim()
                    if (pkg.isBlank() || title.isBlank()) continue
                    add(NotificationHistoryEntry(
                        id = item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        key = item.optString("key"), packageName = pkg, title = title,
                        body = item.optString("body"), postedAtMillis = item.optLong("postedAtMillis"),
                        autoArchived = true
                    ))
                }
            }.sortedByDescending { it.postedAtMillis }.take(MAX_ENTRIES)
        }.getOrDefault(emptyList())
    }

    @Synchronized fun remove(context: android.content.Context, id: String) = save(
        context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE), entries(context).filterNot { it.id == id }
    )

    @Synchronized fun clear(context: android.content.Context) = context
        .getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE).edit().remove(JSON_KEY).apply()

    @Synchronized fun prune(context: android.content.Context, retentionDays: Int) {
        val cutoff = if (retentionDays > 0) System.currentTimeMillis() - retentionDays * 86_400_000L else Long.MIN_VALUE
        save(context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE),
            entries(context).filter { it.postedAtMillis >= cutoff }.take(MAX_ENTRIES))
    }

    private fun save(prefs: SharedPreferences, entries: List<NotificationHistoryEntry>) {
        val json = JSONArray()
        entries.take(MAX_ENTRIES).forEach { entry -> json.put(JSONObject()
            .put("id", entry.id).put("key", entry.key).put("packageName", entry.packageName)
            .put("title", entry.title).put("body", entry.body).put("postedAtMillis", entry.postedAtMillis)) }
        prefs.edit().putString(JSON_KEY, json.toString()).apply()
    }
}
