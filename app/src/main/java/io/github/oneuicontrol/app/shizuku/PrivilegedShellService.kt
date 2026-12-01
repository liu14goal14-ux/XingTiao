package io.github.oneuicontrol.app.shizuku

import io.github.oneuicontrol.app.IShellService
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

class PrivilegedShellService : IShellService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(command: String): String {
        val (out, code) = run(command, 20)
        return when (code) {
            -1 -> out
            -2 -> "$out\n[TIMEOUT after 20s]"
            else -> if (code != 0 && out.isEmpty()) "[EXIT_CODE=$code]" else out
        }
    }

    override fun execChecked(command: String, timeoutSec: Int): String {
        val (out, code) = run(command, timeoutSec)
        return "$out\n@@EXIT=$code@@"
    }

    private fun run(command: String, timeoutSec: Int): Pair<String, Int> {
        val sb = StringBuilder()
        var process: Process? = null
        try {
            process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val readThread = Thread {
                try {
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        if (sb.length < 512_000) sb.append(line).append('\n')
                    }
                } catch (_: Throwable) {
                }
            }
            readThread.start()
            if (!process.waitFor(timeoutSec.toLong(), TimeUnit.SECONDS)) {
                process.destroyForcibly()
                return sb.toString().trimEnd() to -2
            }
            readThread.join(1500)
            return sb.toString().trimEnd() to process.exitValue()
        } catch (t: Throwable) {
            return "[ERROR] ${t.javaClass.simpleName}: ${t.message}" to -1
        } finally {
            try {
                process?.destroy()
            } catch (_: Throwable) {
            }
        }
    }
}
