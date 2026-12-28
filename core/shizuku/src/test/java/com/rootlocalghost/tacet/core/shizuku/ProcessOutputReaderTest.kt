package com.rootlocalghost.tacet.core.shizuku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class ProcessOutputReaderTest {

    @Test
    fun readBounded_returnsTrimmedOutputWithinLimit() {
        val input = ByteArrayInputStream("  package:com.example.app\n  ".toByteArray())
        val result = ProcessOutputReader.readBounded(input, maxChars = 100)
        assertEquals("package:com.example.app", result)
        assertFalse(result.contains("truncated"))
    }

    @Test
    fun readBounded_truncatesLargeOutputWithNotice() {
        val large = "a".repeat(500)
        val input = ByteArrayInputStream(large.toByteArray())
        val result = ProcessOutputReader.readBounded(input, maxChars = 64)
        assertTrue(result.startsWith("a".repeat(64)))
        assertTrue(result.contains("[output truncated at limit]"))
    }
}
