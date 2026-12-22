package com.rootlocalghost.tacet.core.shizuku

import androidx.annotation.Keep
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Executed inside Shizuku's privileged user service process (UID 2000 ADB shell or UID 0 root).
 * Replaces deprecated/private Shizuku.newProcess APIs cleanly in Shizuku API 13.1.5+.
 */
@Keep
class ShellUserService : IShellUserService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(command: Array<String>): Array<String> {
        if (command.isEmpty()) {
            return arrayOf("1", "", "Empty command")
        }
        return try {
            val process = ProcessBuilder(*command).start()
            val stdoutBuilder = StringBuilder()
            val stderrBuilder = StringBuilder()

            val outThread = Thread {
                BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        stdoutBuilder.appendLine(line)
                        line = reader.readLine()
                    }
                }
            }
            val errThread = Thread {
                BufferedReader(InputStreamReader(process.errorStream)).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        stderrBuilder.appendLine(line)
                        line = reader.readLine()
                    }
                }
            }

            outThread.start()
            errThread.start()

            val finished = process.waitFor(20, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                outThread.join(1_000)
                errThread.join(1_000)
                return arrayOf("124", stdoutBuilder.toString().trim(), "Command timed out after 20s")
            }

            outThread.join(2_000)
            errThread.join(2_000)

            arrayOf(
                process.exitValue().toString(),
                stdoutBuilder.toString().trim(),
                stderrBuilder.toString().trim(),
            )
        } catch (t: Throwable) {
            arrayOf("1", "", t.message ?: t.javaClass.simpleName)
        }
    }
}
