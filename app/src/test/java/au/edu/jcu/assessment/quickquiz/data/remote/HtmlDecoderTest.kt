package au.edu.jcu.assessment.quickquiz.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HtmlDecoderTest {

    private val decoder = HtmlDecoder()

    @Test
    fun decodesNamedEntities() {
        assertEquals("Rock & Roll", decoder.decode("Rock &amp; Roll"))
        assertEquals("\"quoted\"", decoder.decode("&quot;quoted&quot;"))
        assertEquals("<tag>", decoder.decode("&lt;tag&gt;"))
    }

    @Test
    fun decodesNumericReferences() {
        assertEquals("It's", decoder.decode("It&#039;s"))
        assertEquals("é", decoder.decode("&eacute;"))
        assertEquals("A", decoder.decode("&#65;"))
    }

    @Test
    fun keepsPlainTextUntouched() {
        val plain = "Which city hosted the 2000 Olympics?"
        assertEquals(plain, decoder.decode(plain))
    }

    @Test
    fun leavesUnknownEntitiesReadable() {
        assertEquals("&unknown;", decoder.decode("&unknown;"))
        assertFalse(decoder.decode("&unknown;").isEmpty())
    }
}
