package io.github.oneuicontrol.app.data

import android.content.Context
import android.content.pm.PackageManager
import io.github.oneuicontrol.app.shizuku.ShizukuClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TopDrainerUi(
    val uid: Int,
    val packageName: String,
    val appLabel: String,
    val totalMah: Double,
    val backgroundNote: String
)

data class DeviceDiagnostics(
    val model: String = "三星 Galaxy",
    val androidVersion: String = "-",
    val oneUiVersion: String = "-",
    val cscCode: String = "-",
    val batteryLevel: Int = -1,
    val batteryHealthAsoc: Int = -1,
    val batteryTempC: Double = 0.0,
    val protectBatteryMode: Int = -1,
    val protectBatteryText: String = "未知",
    val totalDischargeMah: Int = 0,
    val screenOnMah: Int = 0,
    val screenOffMah: Int = 0,
    val connectivityChanges: Int = 0,
    /** Minutes since the last full charge, from batterystats; 0 when unknown. */
    val onBatteryMinutes: Int = 0,
    val ramTotalMb: Int = 0,
    val swapTotalMb: Int = 0,
    val swapUsedMb: Int = 0,
    val ramPlusMb: Int = -1,
    val knoxWarrantyBit: String = "0",
    val knoxDeviceOwnerProp: String = "false",
    val activeDeviceOwnerCount: Int = 0,
    val topDrainers: List<TopDrainerUi> = emptyList(),
    val allAppMahByUid: Map<Int, Double> = emptyMap()
) {
    val hasStaleDeviceOwnerWarning: Boolean
        get() = knoxDeviceOwnerProp == "true" && activeDeviceOwnerCount == 0

    val screenOffRatioPercent: Int
        get() = if (totalDischargeMah > 0) (screenOffMah * 100 / totalDischargeMah) else 0
}

class DiagnosticsRepository(private val context: Context) {

    suspend fun collect(): Result<DeviceDiagnostics> {
        val cmd = buildString {
            append("echo '@@PROPS@@'; ")
            append("echo \"model=$(getprop ro.product.model)\"; ")
            append("echo \"android=$(getprop ro.build.version.release)\"; ")
            append("echo \"oneui=$(getprop ro.build.version.oneui)\"; ")
            append("echo \"csc=$(getprop ro.csc.sales_code)\"; ")
            append("echo \"knox=$(getprop ro.boot.warranty_bit)\"; ")
            append("echo \"knox_do=$(getprop persist.sys.knox.device_owner)\"; ")
            append("echo \"owners=$(dpm list-owners 2>/dev/null | wc -l)\"; ")
            append("echo \"protect_battery=$(settings get global protect_battery)\"; ")
            append("echo \"ram_plus=$(settings get global ram_expand_size)\"; ")
            append("echo '@@MEM@@'; free -m; ")
            append("echo '@@BATT@@'; dumpsys battery | grep -E 'level:|temperature:|mProtectBatteryMode:|mSavedBatteryAsoc:'; ")
            append("echo '@@UIDS@@'; pm list packages -U --user 0; ")
            append("echo '@@BATTSTATS@@'; dumpsys batterystats | grep -E 'Time on battery:|Discharge:|Screen on discharge:|Screen off discharge:|^[[:space:]]+UID[[:space:]]+[^[:space:]]+:[[:space:]]+[0-9]' | head -n 140; ")
            append("echo '@@CONN@@'; dumpsys batterystats --history | grep -o 'conn=[^ ]*'")
        }

        val res = ShizukuClient.runShell(cmd)
        if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: RuntimeException("体检采集失败"))
        return Result.success(withContext(Dispatchers.Default) { parseOutput(res.getOrThrow()) })
    }

    private fun parseOutput(raw: String): DeviceDiagnostics {
        val sections = mutableMapOf<String, MutableList<String>>()
        var current = "ROOT"
        for (line in raw.lines()) {
            if (line.startsWith("@@") && line.endsWith("@@")) {
                current = line.removeSurrounding("@@")
                sections.putIfAbsent(current, mutableListOf())
            } else {
                sections.getOrPut(current) { mutableListOf() }.add(line)
            }
        }

        val props = mutableMapOf<String, String>()
        sections["PROPS"]?.forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) props[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
        }

        var ramTotal = 0
        var swapTotal = 0
        var swapUsed = 0
        sections["MEM"]?.forEach { line ->
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.firstOrNull() == "Mem:" && parts.size >= 2) {
                ramTotal = parts[1].toIntOrNull() ?: 0
            } else if (parts.firstOrNull() == "Swap:" && parts.size >= 3) {
                swapTotal = parts[1].toIntOrNull() ?: 0
                swapUsed = parts[2].toIntOrNull() ?: 0
            }
        }

        var level = -1
        var temp = 0.0
        var asoc = -1
        var protectFromDump = -1
        sections["BATT"]?.forEach { line ->
            val t = line.trim()
            when {
                t.startsWith("level:") -> level = t.substringAfter(":").trim().toIntOrNull() ?: -1
                t.startsWith("temperature:") -> temp = (t.substringAfter(":").trim().toIntOrNull() ?: 0) / 10.0
                t.startsWith("mProtectBatteryMode:") -> protectFromDump = t.substringAfter(":").trim().toIntOrNull() ?: -1
                t.startsWith("mSavedBatteryAsoc:") -> {
                    val m = Regex("(\\d+)").find(t)
                    if (m != null) asoc = m.groupValues[1].toIntOrNull() ?: -1
                }
            }
        }

        val protectMode = props["protect_battery"]?.toIntOrNull() ?: protectFromDump
        val protectText = when (protectMode) {
            0 -> "充至 100%（未开保护）"
            1, 2 -> "基础保护"
            3 -> "上限 80% 保护"
            4 -> "自适应保护（睡前停 80% 醒前充满）"
            else -> if (protectMode >= 0) "模式 $protectMode" else "未检测到"
        }

        val uidToPkg = mutableMapOf<Int, MutableList<String>>()
        sections["UIDS"]?.forEach { line ->
            val m = Regex("package:(\\S+)\\s+uid:(\\d+)").find(line)
            if (m != null) {
                val pkg = m.groupValues[1]
                val uid = m.groupValues[2].toIntOrNull() ?: return@forEach
                uidToPkg.getOrPut(uid) { mutableListOf() }.add(pkg)
            }
        }

        var totalDis = 0
        var onDis = 0
        var offDis = 0
        var onBattMin = 0
        val drainers = mutableListOf<TopDrainerUi>()
        val mahMap = mutableMapOf<Int, Double>()
        val pm = context.packageManager

        sections["BATTSTATS"]?.forEach { line ->
            val t = line.trim()
            when {
                t.startsWith("Time on battery:") && onBattMin == 0 -> onBattMin = parseMinutes(t.substringAfter(':').substringBefore('('))
                t.startsWith("Discharge:") -> totalDis = Regex("(\\d+)").find(t)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                t.startsWith("Screen on discharge:") -> onDis = Regex("(\\d+)").find(t)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                t.startsWith("Screen off discharge:") -> offDis = Regex("(\\d+)").find(t)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                t.startsWith("UID ", ignoreCase = true) -> {
                    val m = Regex("^UID\\s+(\\S+):\\s+([0-9.]+)\\s*(.*)$", RegexOption.IGNORE_CASE).find(t)
                    if (m != null) {
                        val uidToken = m.groupValues[1]
                        val mah = m.groupValues[2].toDoubleOrNull() ?: 0.0
                        val rest = m.groupValues[3]
                        val numericUid = when {
                            uidToken.startsWith("u0a") -> 10000 + (uidToken.substring(3).toIntOrNull() ?: -10000)
                            uidToken.all { it.isDigit() } -> uidToken.toIntOrNull() ?: -1
                            else -> -1
                        }
                        if (numericUid >= 10000 && mah >= 0.5) {
                            mahMap[numericUid] = (mahMap[numericUid] ?: 0.0) + mah
                            val pkgs = uidToPkg[numericUid].orEmpty()
                            val primaryPkg = pkgs.firstOrNull() ?: uidToken
                            val label = resolveAppLabel(pm, primaryPkg)
                            val fgMatch = Regex("fg:\\s+[0-9.]+\\s*\\(([^)]+)\\)").find(rest)
                            val bgMatch = Regex("bg:\\s+[0-9.]+\\s*\\(([^)]+)\\)").find(rest)
                            val note = buildString {
                                if (fgMatch != null) append("前台使用 ").append(formatDuration(fgMatch.groupValues[1]))
                                if (bgMatch != null) {
                                    if (isNotEmpty()) append(" · ")
                                    append("后台活动 ").append(formatDuration(bgMatch.groupValues[1]))
                                }
                            }.ifBlank { "包含后台联网与系统唤醒" }
                            drainers.add(
                                TopDrainerUi(
                                    uid = numericUid,
                                    packageName = primaryPkg,
                                    appLabel = label,
                                    totalMah = mah,
                                    backgroundNote = note
                                )
                            )
                        }
                    }
                }
            }
        }

        return DeviceDiagnostics(
            model = props["model"].orEmpty().ifBlank { "Samsung Galaxy" },
            androidVersion = props["android"].orEmpty().ifBlank { "-" },
            oneUiVersion = formatOneUiVersion(props["oneui"].orEmpty()),
            cscCode = props["csc"].orEmpty().ifBlank { "-" },
            batteryLevel = level,
            batteryHealthAsoc = asoc,
            batteryTempC = temp,
            protectBatteryMode = protectMode,
            protectBatteryText = protectText,
            totalDischargeMah = totalDis,
            screenOnMah = onDis,
            screenOffMah = offDis,
            connectivityChanges = countNetworkSwitches(sections["CONN"].orEmpty()),
            onBatteryMinutes = onBattMin,
            ramTotalMb = ramTotal,
            swapTotalMb = swapTotal,
            swapUsedMb = swapUsed,
            ramPlusMb = props["ram_plus"]?.toIntOrNull() ?: -1,
            knoxWarrantyBit = props["knox"].orEmpty().ifBlank { "0" },
            knoxDeviceOwnerProp = props["knox_do"].orEmpty().ifBlank { "false" },
            activeDeviceOwnerCount = props["owners"]?.toIntOrNull() ?: 0,
            topDrainers = drainers.sortedByDescending { it.totalMah }.take(6),
            allAppMahByUid = mahMap
        )
    }

    private fun resolveAppLabel(pm: PackageManager, pkg: String): String {
        return try {
            val info = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: Throwable) {
            pkg
        }
    }

    /** "1h 36m 21s 123ms" -> 96 */
    /**
     * Real network switches since the last charge, from the battery history's `conn=TYPE:"STATE"` events.
     * The "Connectivity changes" total also counts the "connected" notice the system re-sends every time
     * an app starts listening for network changes: on one test day it read 986 against 9 real switches.
     * A switch is reaching mobile data, Wi-Fi or Ethernet after a different one, or after a drop.
     */
    private fun countNetworkSwitches(events: List<String>): Int {
        var last: Int? = null
        var dropped = false
        var switches = 0
        for (e in events) {
            val m = Regex("conn=(-?\\d+):\"(\\w+)\"").find(e) ?: continue
            val type = m.groupValues[1].toInt()
            when (m.groupValues[2]) {
                "DISCONNECTED" -> dropped = true
                "CONNECTED" -> if (type == 0 || type == 1 || type == 9) {
                    if (last != null && (type != last || dropped)) switches++
                    last = type
                    dropped = false
                }
            }
        }
        return switches
    }

    private fun parseMinutes(raw: String): Int {
        val d = Regex("(\\d+)d").find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val h = Regex("(\\d+)h").find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val m = Regex("(\\d+)m(?!s)").find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return d * 1440 + h * 60 + m
    }

    private fun formatOneUiVersion(raw: String): String {
        val v = raw.toIntOrNull() ?: return raw.ifBlank { "-" }
        val major = v / 10000
        val minor = (v % 10000) / 100
        return if (minor > 0) "$major.$minor" else "$major.0"
    }

    private fun formatDuration(raw: String): String {
        return raw.replace("h ", "小时")
            .replace("m ", "分")
            .replace("s ", "秒")
            .replace(Regex("\\d+ms"), "")
            .trim()
            .ifBlank { "不足1秒" }
    }
}
