package io.github.oneuicontrol.app.data

import android.content.Context
import io.github.oneuicontrol.app.shizuku.ShellFailure
import io.github.oneuicontrol.app.shizuku.ShizukuClient
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * One line of the change record: the state before Xingtiao first touched [targetKey], and the
 * commands that put it back. [origin] names that first state in the caller's own terms
 * ("on"/"off", a mode name, "running"…); a later change back to [origin] restores the snapshot
 * instead of writing a new value, so the line disappears. Entries written by v0.3/v0.4 have no
 * origin and are only removed by an explicit undo.
 */
data class SnapshotEntry(
    val id: String,
    val targetKey: String,
    val title: String,
    val category: String,
    val timestamp: Long,
    val originalSummary: String,
    val appliedSummary: String,
    val restoreCommands: List<String>,
    val origin: String = "",
    val lastError: String = ""
) {
    val kind: String get() = targetKey.substringBefore(':')
}

class SnapshotStore(context: Context) {

    private val prefs = context.getSharedPreferences("oneui_care_snapshots", Context.MODE_PRIVATE)
    private val keySnapshots = "snapshots_json"

    @Synchronized
    fun listSnapshots(): List<SnapshotEntry> {
        val arr = try {
            JSONArray(prefs.getString(keySnapshots, "[]") ?: "[]")
        } catch (_: Throwable) {
            JSONArray()
        }
        val list = mutableListOf<SnapshotEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val cmdsArr = obj.optJSONArray("restoreCommands") ?: JSONArray()
            val cmds = (0 until cmdsArr.length()).map { cmdsArr.optString(it) }.filter { it.isNotBlank() }
            list.add(
                SnapshotEntry(
                    id = obj.optString("id"),
                    targetKey = obj.optString("targetKey"),
                    title = obj.optString("title"),
                    category = obj.optString("category"),
                    timestamp = obj.optLong("timestamp"),
                    originalSummary = obj.optString("originalSummary"),
                    appliedSummary = obj.optString("appliedSummary"),
                    restoreCommands = cmds,
                    origin = obj.optString("origin"),
                    lastError = obj.optString("lastError")
                )
            )
        }
        return list.sortedByDescending { it.timestamp }
    }

    fun find(targetKey: String): SnapshotEntry? = listSnapshots().firstOrNull { it.targetKey == targetKey }

    /** Keeps the earliest original state and restore commands; only the applied side moves. */
    @Synchronized
    fun recordIfFirstOrUpdate(
        targetKey: String,
        title: String,
        category: String,
        originalSummary: String,
        appliedSummary: String,
        restoreCommands: List<String>,
        origin: String = ""
    ) {
        val current = listSnapshots().toMutableList()
        val idx = current.indexOfFirst { it.targetKey == targetKey }
        if (idx >= 0) {
            current[idx] = current[idx].copy(
                timestamp = System.currentTimeMillis(),
                appliedSummary = appliedSummary,
                lastError = ""
            )
        } else {
            current.add(
                SnapshotEntry(
                    id = UUID.randomUUID().toString(),
                    targetKey = targetKey,
                    title = title,
                    category = category,
                    timestamp = System.currentTimeMillis(),
                    originalSummary = originalSummary,
                    appliedSummary = appliedSummary,
                    restoreCommands = restoreCommands,
                    origin = origin
                )
            )
        }
        saveAll(current)
    }

    @Synchronized
    fun removeById(id: String) = saveAll(listSnapshots().filterNot { it.id == id })

    @Synchronized
    private fun markError(id: String, error: String) =
        saveAll(listSnapshots().map { if (it.id == id) it.copy(lastError = error) else it })

    /**
     * Runs the restore commands one by one and stops at the first that fails. The line is
     * removed only when every command succeeded; otherwise it stays, carrying the error.
     */
    suspend fun restoreOne(entry: SnapshotEntry): Result<Unit> {
        for (cmd in entry.restoreCommands) {
            val res = ShizukuClient.runChecked(cmd)
            if (res.isFailure) {
                val e = res.exceptionOrNull()
                val detail = (e as? ShellFailure)?.output?.lines()?.firstOrNull { it.isNotBlank() } ?: e?.message.orEmpty()
                val msg = "「$cmd」未执行成功：$detail"
                markError(entry.id, msg)
                return Result.failure(RuntimeException(msg))
            }
        }
        removeById(entry.id)
        return Result.success(Unit)
    }

    /** Returns how many lines were restored and how many failed and stay in the record. */
    suspend fun restoreAll(): Pair<Int, Int> {
        var ok = 0
        var failed = 0
        for (entry in listSnapshots()) {
            if (restoreOne(entry).isSuccess) ok++ else failed++
        }
        return ok to failed
    }

    fun exportJson(): String = try {
        JSONArray(prefs.getString(keySnapshots, "[]") ?: "[]").toString(2)
    } catch (_: Throwable) {
        prefs.getString(keySnapshots, "[]") ?: "[]"
    }

    private fun saveAll(entries: List<SnapshotEntry>) {
        val arr = JSONArray()
        for (e in entries) {
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("targetKey", e.targetKey)
                    .put("title", e.title)
                    .put("category", e.category)
                    .put("timestamp", e.timestamp)
                    .put("originalSummary", e.originalSummary)
                    .put("appliedSummary", e.appliedSummary)
                    .put("restoreCommands", JSONArray(e.restoreCommands))
                    .put("origin", e.origin)
                    .put("lastError", e.lastError)
            )
        }
        prefs.edit().putString(keySnapshots, arr.toString()).apply()
    }
}
