package io.github.oneuicontrol.app.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import io.github.oneuicontrol.app.shizuku.ShizukuClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class BackgroundPolicyMode(val label: String, val desc: String) {
    KEEP_ALIVE("后台常驻", "不受休眠限制，消息与设备联动保持连接。"),
    DEFAULT("系统托管", "由 One UI 统一调度，有通知时唤起。"),
    STRICT_LOCK("禁止后台", "离开即停止运行并断开后台网络，前台使用不受影响。")
}

data class ManagedAppUi(
    val packageName: String,
    val appLabel: String,
    val uid: Int,
    val icon: Drawable?,
    val recentMah: Double,
    val policyMode: BackgroundPolicyMode,
    val adviceTier: AppAdviceTier,
    val adviceDesc: String,
    /** The system "Restricted" battery setting: background running off, background network still on. */
    val systemPartialRestricted: Boolean,
    val inUserWhitelist: Boolean,
    val inSystemWhitelist: Boolean,
    val inNetBlacklist: Boolean
) {
    val recommended: BackgroundPolicyMode? get() = adviceTier.recommended
    /** Scenario-dependent apps are only flagged when their background is fully cut off. */
    val needsChange: Boolean
        get() = !inSystemWhitelist && when (adviceTier) {
            AppAdviceTier.CAUTION -> policyMode == BackgroundPolicyMode.STRICT_LOCK
            else -> recommended != null && recommended != policyMode
        }
}

class BackgroundManagerRepository(private val context: Context) {

    // Labels and icons do not change between reloads; reading 200+ of them each time was the lag.
    private val labelCache = HashMap<String, String>()
    private val iconCache = HashMap<String, Drawable?>()

    suspend fun loadApps(mahByUid: Map<Int, Double>): Result<List<ManagedAppUi>> {
        val pm = context.packageManager
        val selfPkg = context.packageName

        val installed = withContext(Dispatchers.Default) {
            pm.getInstalledApplications(0).filter { info ->
                if (info.packageName == selfPkg || isProtected(info.packageName)) return@filter false
                val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystem = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                !isSystem || isUpdatedSystem || pm.getLaunchIntentForPackage(info.packageName) != null
            }
        }

        val cmd = buildString {
            append("echo '@@WL@@'; dumpsys deviceidle whitelist; ")
            append("echo '@@NET@@'; cmd netpolicy list restrict-background-blacklist; ")
            append("echo '@@OPS_BG@@'; cmd appops query-op --user 0 RUN_IN_BACKGROUND ignore 2>/dev/null; ")
            append("echo '@@OPS_ANY@@'; cmd appops query-op --user 0 RUN_ANY_IN_BACKGROUND ignore 2>/dev/null")
        }
        val res = ShizukuClient.runShell(cmd)
        if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: RuntimeException("读取后台状态失败"))
        val sections = sections(res.getOrThrow())

        val userWl = mutableSetOf<String>()
        val systemWl = mutableSetOf<String>()
        sections["WL"]?.forEach { l ->
            val parts = l.trim().split(',')
            if (parts.size >= 2) when (parts[0]) {
                "user" -> userWl.add(parts[1].trim())
                "system", "system-excidle" -> systemWl.add(parts[1].trim())
            }
        }
        val netBlackUids = sections["NET"].orEmpty()
            .flatMap { l -> Regex("\\b(\\d{4,7})\\b").findAll(l).mapNotNull { it.groupValues[1].toIntOrNull() }.toList() }
            .toSet()
        val runBgIgnored = sections["OPS_BG"].orEmpty().map { it.trim() }.filter { it.contains('.') }.toSet()
        val runAnyIgnored = sections["OPS_ANY"].orEmpty().map { it.trim() }.filter { it.contains('.') }.toSet()

        val result = withContext(Dispatchers.Default) { installed.map { info ->
            val pkg = info.packageName
            val label = labelCache.getOrPut(pkg) { runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(pkg) }
            val inUserWl = pkg in userWl
            val inSysWl = pkg in systemWl
            val inNet = info.uid in netBlackUids
            val bgIgnored = pkg in runBgIgnored || pkg in runAnyIgnored
            val mode = modeOf(inUserWl || inSysWl, inNet, bgIgnored)
            val advice = AppKnowledgeBase.getAdvice(pkg, label)
            ManagedAppUi(
                packageName = pkg,
                appLabel = label,
                uid = info.uid,
                icon = iconCache.getOrPut(pkg) { runCatching { pm.getApplicationIcon(info) }.getOrNull() },
                recentMah = mahByUid[info.uid] ?: 0.0,
                policyMode = mode,
                adviceTier = advice.tier,
                adviceDesc = advice.description,
                systemPartialRestricted = bgIgnored && !inNet && mode == BackgroundPolicyMode.DEFAULT,
                inUserWhitelist = inUserWl,
                inSystemWhitelist = inSysWl,
                inNetBlacklist = inNet
            )
        }.sortedWith(
            compareByDescending<ManagedAppUi> { it.recentMah }
                .thenBy { it.adviceTier.sortOrder }
                .thenBy { it.appLabel }
        ) }
        return Result.success(result)
    }

    fun targetKey(app: ManagedAppUi) = "bg:${app.packageName}"

    /** Secure Folder, Knox and app clones: limiting them can break Secure Folder, so they are not listed. */
    private fun isProtected(pkg: String) =
        pkg.startsWith("com.samsung.knox.") || pkg.startsWith("com.sec.knox.") || pkg.startsWith("com.samsung.android.knox.") ||
            pkg == "com.samsung.klmsagent" || pkg == "com.samsung.android.da.daagent"

    private fun modeOf(inWhitelist: Boolean, inNet: Boolean, bgIgnored: Boolean) = when {
        inWhitelist -> BackgroundPolicyMode.KEEP_ALIVE
        inNet && bgIgnored -> BackgroundPolicyMode.STRICT_LOCK
        else -> BackgroundPolicyMode.DEFAULT
    }

    /** After a change to one app, re-reads that app only; the list is not rebuilt. */
    suspend fun reloadOne(app: ManagedAppUi): ManagedAppUi? {
        val pkg = app.packageName
        val out = ShizukuClient.runShell(
            "echo '@@WL@@'; dumpsys deviceidle whitelist | grep -F ',$pkg,'; " +
                "echo '@@NET@@'; cmd netpolicy list restrict-background-blacklist; " +
                "echo '@@BG@@'; cmd appops get --user 0 $pkg RUN_IN_BACKGROUND; " +
                "echo '@@ANY@@'; cmd appops get --user 0 $pkg RUN_ANY_IN_BACKGROUND"
        ).getOrNull() ?: return null
        val s = sections(out)
        val wl = s["WL"].orEmpty().map { it.trim().split(',') }.filter { it.size >= 2 && it[1].trim() == pkg }.map { it[0] }
        val inUser = "user" in wl
        val inSys = "system" in wl || "system-excidle" in wl
        val inNet = s["NET"].orEmpty().any { l -> Regex("\\b${app.uid}\\b").containsMatchIn(l) }
        val bgIgnored = opMode(s["BG"], "RUN_IN_BACKGROUND") == "ignore" || opMode(s["ANY"], "RUN_ANY_IN_BACKGROUND") == "ignore"
        val mode = modeOf(inUser || inSys, inNet, bgIgnored)
        return app.copy(
            policyMode = mode,
            systemPartialRestricted = bgIgnored && !inNet && mode == BackgroundPolicyMode.DEFAULT,
            inUserWhitelist = inUser,
            inSystemWhitelist = inSys,
            inNetBlacklist = inNet
        )
    }

    suspend fun applyPolicy(
        app: ManagedAppUi,
        targetMode: BackgroundPolicyMode,
        snapshotStore: SnapshotStore
    ): Result<Unit> {
        // Read the exact current state first, so an undo puts back what the system had
        // (a "Restricted" setting, the standby bucket), not the default of the old mode.
        val restoreCmds = if (snapshotStore.find(targetKey(app)) == null) captureRestoreCommands(app) else emptyList()

        // Recorded before the first command, so a run that stops halfway can still be undone.
        snapshotStore.recordIfFirstOrUpdate(
            targetKey = targetKey(app),
            title = app.appLabel,
            category = "应用后台",
            originalSummary = if (app.systemPartialRestricted) "${app.policyMode.label}（受限）" else app.policyMode.label,
            appliedSummary = targetMode.label,
            restoreCommands = restoreCmds,
            origin = if (app.systemPartialRestricted) "" else app.policyMode.name
        )
        return ShizukuClient.runAllChecked(commandsForMode(app, targetMode)).map { }
    }

    private suspend fun captureRestoreCommands(app: ManagedAppUi): List<String> {
        val pkg = app.packageName
        val out = ShizukuClient.runShell(
            "echo '@@BG@@'; cmd appops get --user 0 $pkg RUN_IN_BACKGROUND; " +
                "echo '@@ANY@@'; cmd appops get --user 0 $pkg RUN_ANY_IN_BACKGROUND; " +
                "echo '@@BUCKET@@'; am get-standby-bucket $pkg"
        ).getOrNull().orEmpty()
        val s = sections(out)
        val cmds = mutableListOf<String>()
        if (!app.inSystemWhitelist) {
            cmds += if (app.inUserWhitelist) "dumpsys deviceidle whitelist +$pkg" else "dumpsys deviceidle whitelist -$pkg"
        }
        cmds += "cmd appops set --user 0 $pkg RUN_IN_BACKGROUND ${opMode(s["BG"], "RUN_IN_BACKGROUND")}"
        cmds += "cmd appops set --user 0 $pkg RUN_ANY_IN_BACKGROUND ${opMode(s["ANY"], "RUN_ANY_IN_BACKGROUND")}"
        bucketName(s["BUCKET"].orEmpty().joinToString("").trim().toIntOrNull())?.let {
            cmds += "am set-standby-bucket $pkg $it 2>/dev/null || true"
        }
        cmds += if (app.inNetBlacklist) {
            "cmd netpolicy add restrict-background-blacklist ${app.uid}"
        } else {
            "cmd netpolicy remove restrict-background-blacklist ${app.uid}"
        }
        return cmds
    }

    /** `cmd appops get` prints "OP: mode; ..." when set, "No operations." when at default. */
    private fun opMode(lines: List<String>?, op: String): String {
        val line = lines.orEmpty().map { it.trim().removePrefix("Uid mode:").trim() }.firstOrNull { it.startsWith("$op:") }
            ?: return "default"
        return line.substringAfter(':').substringBefore(';').trim().ifBlank { "default" }
    }

    private fun bucketName(bucket: Int?): String? = when (bucket) {
        10 -> "active"
        20 -> "working_set"
        30 -> "frequent"
        40 -> "rare"
        45 -> "restricted"
        else -> null // exempted / never / unknown: not ours to set
    }

    private fun commandsForMode(app: ManagedAppUi, mode: BackgroundPolicyMode): List<String> {
        val pkg = app.packageName
        val uid = app.uid
        return when (mode) {
            BackgroundPolicyMode.KEEP_ALIVE -> listOfNotNull(
                if (app.inSystemWhitelist) null else "dumpsys deviceidle whitelist +$pkg",
                "cmd appops set --user 0 $pkg RUN_IN_BACKGROUND allow",
                "cmd appops set --user 0 $pkg RUN_ANY_IN_BACKGROUND allow",
                "am set-standby-bucket $pkg active 2>/dev/null || true",
                "cmd netpolicy remove restrict-background-blacklist $uid"
            )
            BackgroundPolicyMode.DEFAULT -> listOfNotNull(
                if (app.inUserWhitelist) "dumpsys deviceidle whitelist -$pkg" else null,
                "cmd appops set --user 0 $pkg RUN_IN_BACKGROUND default",
                "cmd appops set --user 0 $pkg RUN_ANY_IN_BACKGROUND default",
                "am set-standby-bucket $pkg active 2>/dev/null || true",
                "cmd netpolicy remove restrict-background-blacklist $uid"
            )
            BackgroundPolicyMode.STRICT_LOCK -> listOfNotNull(
                if (app.inUserWhitelist) "dumpsys deviceidle whitelist -$pkg" else null,
                "cmd appops set --user 0 $pkg RUN_IN_BACKGROUND ignore",
                "cmd appops set --user 0 $pkg RUN_ANY_IN_BACKGROUND ignore",
                "am set-standby-bucket $pkg restricted 2>/dev/null || true",
                "cmd netpolicy add restrict-background-blacklist $uid"
            )
        }
    }

    private fun sections(raw: String): Map<String, List<String>> {
        val map = mutableMapOf<String, MutableList<String>>()
        var cur = "ROOT"
        for (line in raw.lines()) {
            if (line.startsWith("@@") && line.endsWith("@@")) {
                cur = line.removeSurrounding("@@")
                map.putIfAbsent(cur, mutableListOf())
            } else {
                map.getOrPut(cur) { mutableListOf() }.add(line)
            }
        }
        return map
    }
}
