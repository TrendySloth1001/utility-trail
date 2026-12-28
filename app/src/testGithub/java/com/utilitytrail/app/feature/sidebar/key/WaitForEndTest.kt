package com.utilitytrail.app.feature.sidebar.key

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

class WaitForEndTest {
    private val failing =
        object : InputStream() {
            override fun read(): Int = throw IOException("Stream closed.")
        }

    @Test
    fun `a command that ends without output is done, not failed`() {
        waitForEnd(failing) { true }
    }

    @Test
    fun `a lost connection is still an error`() {
        assertThat(
            runCatching { waitForEnd(failing) { false } }.exceptionOrNull(),
        ).isInstanceOf(IOException::class.java)
    }

    @Test
    fun `reads all output`() {
        val output = ByteArrayInputStream(ByteArray(5_000))
        waitForEnd(output) { false }
        assertThat(output.available()).isEqualTo(0)
    }
}
