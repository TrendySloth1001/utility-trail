package com.utilitytrail.app.core.update

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ReleaseTest {
    @Test
    fun `compares versions by number`() {
        assertThat("0.10.0".isNewerThan("0.9.0")).isTrue()
        assertThat("v1.0".isNewerThan("0.9.9-debug")).isTrue()
        assertThat("0.3.0".isNewerThan("0.3.0-debug")).isFalse()
        assertThat("0.3".isNewerThan("0.3.0")).isFalse()
        assertThat("0.2.9".isNewerThan("0.3.0")).isFalse()
    }

    @Test
    fun `reads what GitHub answers`() {
        assertThat(parseRelease(answer(digest = "\"sha256:AB12\"")))
            .isEqualTo(Release("0.4.0", "Notes", "https://page", "https://apk", 2120706, "ab12"))
    }

    @Test
    fun `ignores a release that can not be verified`() {
        assertThat(parseRelease(answer(digest = "null"))).isNull()
        assertThat(parseRelease("""{"tag_name":"v1","html_url":"","assets":[]}""")).isNull()
    }

    @Test
    fun `keeps only what changed from the notes`() {
        val notes =
            "**New**\r\n- The arc [rolls](https://x) like a `dial`.\r\n\r\n" +
                "**Install or update:** open it\r\nSHA-256: x"

        assertThat(readableNotes(notes)).containsExactly("The arc rolls like a dial.")
    }

    private fun answer(digest: String) =
        """
        {"tag_name":"v0.4.0","html_url":"https://page","body":"Notes","draft":false,"assets":[
          {"name":"notes.txt","size":1,"browser_download_url":"https://notes"},
          {"name":"utility-trail-0.4.0.apk","size":2120706,"digest":$digest,"browser_download_url":"https://apk"}
        ]}
        """.trimIndent()
}
