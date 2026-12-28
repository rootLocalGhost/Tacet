package com.rootlocalghost.tacet.core.shizuku

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

/**
 * Reads process output with a hard character limit to prevent OOM errors
 * when a shell command produces very large output (for example dumpsys).
 */
internal object ProcessOutputReader {
    const val MAX_OUTPUT_CHARS = 1_048_576 // 1 MiB of UTF-16 chars cap per stream
    private const val TRUNCATION_NOTICE = "\n... [output truncated at limit]"

    fun readBounded(inputStream: InputStream, maxChars: Int = MAX_OUTPUT_CHARS): String {
        val builder = StringBuilder()
        var truncated = false
        BufferedReader(InputStreamReader(inputStream)).use { reader ->
            val buffer = CharArray(4096)
            while (true) {
                val read = reader.read(buffer)
                if (read == -1) break
                val remaining = maxChars - builder.length
                if (remaining > 0) {
                    builder.append(buffer, 0, minOf(read, remaining))
                    if (read > remaining) {
                        truncated = true
                    }
                } else {
                    truncated = true
                }
            }
        }
        if (truncated) {
            builder.append(TRUNCATION_NOTICE)
        }
        return builder.toString().trim()
    }
}
