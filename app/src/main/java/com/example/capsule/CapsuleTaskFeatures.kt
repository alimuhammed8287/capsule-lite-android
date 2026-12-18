package com.example.capsule

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal data class CapsuleTaskFilter(
    val id: String,
    val name: String,
    val listName: String = "",
    val dueMode: String = "any",
    val starredOnly: Boolean = false,
    val query: String = ""
)

/** Saved local filters; each rule stays intentionally small and understandable. */
internal object CapsuleTaskFilters {
    private const val KEY = "capsuleTaskFiltersJson"
    const val PREFIX = "custom:"

    @Synchronized
    fun load(prefs: SharedPreferences): List<CapsuleTaskFilter> = runCatching {
        val array = JSONArray(prefs.getString(KEY, "[]"))
        buildList {
            for (index in 0 until array.length()) {
                val row = array.optJSONObject(index) ?: continue
                val name = row.optString("name").trim().take(32)
                if (name.isBlank()) continue
                val due = row.optString("due", "any").takeIf { it in setOf("any", "today", "overdue", "upcoming", "no_date") } ?: "any"
                add(CapsuleTaskFilter(
                    id = PREFIX + row.optString("id"),
                    name = name,
                    listName = row.optString("list"),
                    dueMode = due,
                    starredOnly = row.optBoolean("starred"),
                    query = row.optString("query").trim().take(80)
                ))
            }
        }
    }.getOrDefault(emptyList())

    @Synchronized
    fun save(prefs: SharedPreferences, filters: List<CapsuleTaskFilter>) {
        val array = JSONArray()
        filters.take(30).forEach { filter ->
            array.put(JSONObject()
                .put("id", filter.id.removePrefix(PREFIX))
                .put("name", filter.name.trim().take(32))
                .put("list", filter.listName)
                .put("due", filter.dueMode)
                .put("starred", filter.starredOnly)
                .put("query", filter.query.trim().take(80)))
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    fun find(prefs: SharedPreferences, id: String): CapsuleTaskFilter? =
        if (id.startsWith(PREFIX)) load(prefs).firstOrNull { it.id == id } else null

    fun matches(filter: CapsuleTaskFilter, task: CapsuleTask, includeCompleted: Boolean, now: Long): Boolean {
        if (!includeCompleted && task.completed) return false
        if (filter.listName.isNotBlank() && filter.listName != task.listName) return false
        if (filter.starredOnly && !task.starred) return false
        val start = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = start + 24L * 60L * 60L * 1000L
        val due = task.dueAtMillis
        val dueMatches = when (filter.dueMode) {
            "today" -> due != null && due >= start && due < end
            "overdue" -> due != null && due < now
            "upcoming" -> due != null && due >= end
            "no_date" -> due == null
            else -> true
        }
        if (!dueMatches) return false
        val query = filter.query.trim().lowercase(Locale.ROOT)
        return query.isBlank() || task.title.lowercase(Locale.ROOT).contains(query) ||
            task.details.lowercase(Locale.ROOT).contains(query)
    }

    fun nameFor(prefs: SharedPreferences, id: String): String? = find(prefs, id)?.name
}

/** The selected daily focus tasks are a dated view; the tasks remain in their original lists. */
internal object CapsuleTaskFocusStore {
    private const val DATE_KEY = "taskFocusLocalDate"
    private const val IDS_KEY = "taskFocusIdsJson"

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())

    @Synchronized
    fun ids(prefs: SharedPreferences): Set<String> {
        if (prefs.getString(DATE_KEY, null) != todayKey()) return emptySet()
        return runCatching {
            val array = JSONArray(prefs.getString(IDS_KEY, "[]"))
            (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }.toSet()
        }.getOrDefault(emptySet())
    }

    @Synchronized
    fun set(prefs: SharedPreferences, taskId: String, selected: Boolean) {
        val next = ids(prefs).toMutableSet()
        if (selected) next.add(taskId) else next.remove(taskId)
        val array = JSONArray().apply { next.forEach(::put) }
        prefs.edit().putString(DATE_KEY, todayKey()).putString(IDS_KEY, array.toString()).apply()
    }

    fun contains(prefs: SharedPreferences, taskId: String): Boolean = taskId in ids(prefs)
}

internal data class CapsuleFocusTimerState(
    val endAtMillis: Long = 0L,
    val pausedRemainingMillis: Long = 0L,
    val durationMinutes: Int = 25,
    val taskId: String = ""
) {
    val running: Boolean get() = endAtMillis > 0L
    val paused: Boolean get() = !running && pausedRemainingMillis > 0L
}

/** Epoch-based deadline survives Activity recreation and process restarts without keeping a screen alive. */
internal object CapsuleFocusTimerStore {
    private const val KEY = "taskFocusTimerJson"

    fun load(prefs: SharedPreferences): CapsuleFocusTimerState = runCatching {
        val row = JSONObject(prefs.getString(KEY, "{}"))
        CapsuleFocusTimerState(
            endAtMillis = row.optLong("end", 0L),
            pausedRemainingMillis = row.optLong("remaining", 0L).coerceAtLeast(0L),
            durationMinutes = row.optInt("duration", 25).coerceIn(5, 90),
            taskId = row.optString("task", "")
        )
    }.getOrDefault(CapsuleFocusTimerState())

    fun save(prefs: SharedPreferences, state: CapsuleFocusTimerState) {
        prefs.edit().putString(KEY, JSONObject()
            .put("end", state.endAtMillis.coerceAtLeast(0L))
            .put("remaining", state.pausedRemainingMillis.coerceAtLeast(0L))
            .put("duration", state.durationMinutes.coerceIn(5, 90))
            .put("task", state.taskId).toString()).apply()
    }
}
