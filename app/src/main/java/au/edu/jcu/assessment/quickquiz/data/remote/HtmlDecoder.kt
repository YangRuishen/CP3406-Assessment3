package au.edu.jcu.assessment.quickquiz.data.remote

/**
 * Decodes the HTML entities used by Open Trivia DB ("&amp;", "&#039;", "&quot;" and similar).
 *
 * Android exposes Html.fromHtml for this, but it is unavailable in local JVM tests,
 * so a small decoder is implemented here. It keeps the mapping layer testable without
 * an emulator and avoids pulling in a full HTML parser for a handful of entities.
 */
class HtmlDecoder {

    /** Replaces known named entities and numeric character references in [input]. */
    fun decode(input: String): String {
        if (input.isEmpty() || '&' !in input) return input

        val output = StringBuilder(input.length)
        var index = 0
        while (index < input.length) {
            val current = input[index]
            if (current == '&') {
                val semicolon = input.indexOf(';', startIndex = index)
                if (semicolon > index + 1) {
                    val token = input.substring(index + 1, semicolon)
                    val replacement = NAMED_ENTITIES[token] ?: decodeNumeric(token)
                    if (replacement != null) {
                        output.append(replacement)
                        index = semicolon + 1
                        continue
                    }
                }
            }
            output.append(current)
            index++
        }
        return output.toString()
    }

    private fun decodeNumeric(token: String): Char? {
        if (!token.startsWith("#")) return null
        val body = token.substring(1)
        val codePoint = if (body.startsWith("x") || body.startsWith("X")) {
            body.substring(1).toIntOrNull(16)
        } else {
            body.toIntOrNull()
        }
        return codePoint?.takeIf { it in 1..0xFFFF }?.let { Char(it) }
    }

    private companion object {
        val NAMED_ENTITIES: Map<String, String> = mapOf(
            "amp" to "&",
            "quot" to "\"",
            "apos" to "'",
            "lt" to "<",
            "gt" to ">",
            "nbsp" to " ",
            "hellip" to "\u2026",
            "mdash" to "\u2014",
            "ndash" to "\u2013",
            "lsquo" to "\u2018",
            "rsquo" to "\u2019",
            "ldquo" to "\u201C",
            "rdquo" to "\u201D",
            "eacute" to "\u00E9",
            "egrave" to "\u00E8",
            "agrave" to "\u00E0",
            "aacute" to "\u00E1",
            "oacute" to "\u00F3",
            "ouml" to "\u00F6",
            "uuml" to "\u00FC",
            "szlig" to "\u00DF",
            "deg" to "\u00B0",
            "times" to "\u00D7",
            "divide" to "\u00F7",
            "frac12" to "\u00BD",
        )
    }
}
