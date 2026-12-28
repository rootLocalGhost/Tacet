package com.rootlocalghost.tacet.core.shizuku

import androidx.annotation.Keep
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Runs inside Shizuku's privileged user service process (UID 2000 ADB shell or UID 0 root).
 * Replaces deprecated Shizuku.newProcess APIs in Shizuku API 13.1.5+.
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
            var stdout = ""
            var stderr = ""

            val outThread = Thread {
                stdout = runCatching { ProcessOutputReader.readBounded(process.inputStream) }
                    .getOrDefault("")
            }
            val errThread = Thread {
                stderr = runCatching { ProcessOutputReader.readBounded(process.errorStream) }
                    .getOrDefault("")
            }

            outThread.start()
            errThread.start()

            val finished = process.waitFor(20, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                outThread.join(1_000)
                errThread.join(1_000)
                return arrayOf("124", stdout, "Command timed out after 20s")
            }

            outThread.join(2_000)
            errThread.join(2_000)

            arrayOf(
                process.exitValue().toString(),
                stdout,
                stderr,
            )
        } catch (t: Throwable) {
            arrayOf("1", "", t.message ?: t.javaClass.simpleName)
        }
    }
}
