package com.reolinktv.adapter.onvif

/**
 * Minimal, dependency-free XML extraction for ONVIF SOAP messages.
 *
 * The ONVIF wire shapes this module consumes are small and well-formed, so a
 * full DOM/SAX parser is overkill (and none ships consistently on both the JVM
 * and Android). These helpers extract text, attributes and repeated element
 * blocks by *local* tag name (the part after any namespace prefix). They handle
 * both paired and self-closing tags.
 */
object OnvifXml {

    private fun tag(localName: String) = "(?:[A-Za-z_][\\w.-]*:)?$localName\\b"

    /** First text content of the first element with the given local name, or null. */
    fun firstText(xml: String, localName: String): String? =
        blocks(xml, localName).firstOrNull()?.inner?.let { unescape(it).trim() }

    /** All text contents of elements with the given local name. */
    fun allText(xml: String, localName: String): List<String> =
        blocks(xml, localName).map { unescape(it.inner).trim() }

    /**
     * All elements (attributes + inner text) with the given local name, in
     * document order. Self-closing tags yield an element with empty inner text.
     */
    fun blocks(xml: String, localName: String): List<XmlElement> {
        val open = Regex("<${tag(localName)}([^>]*)>")
        val close = Regex("</${tag(localName)}\\s*>")
        val result = mutableListOf<XmlElement>()
        var searchFrom = 0
        while (true) {
            val match = open.find(xml, searchFrom) ?: break
            val rawAttrs = match.groupValues[1]
            val contentStart = match.range.last + 1
            if (rawAttrs.trimEnd().endsWith("/")) {
                result += XmlElement(rawAttrs.removeSuffix("/").trimEnd(), "")
                searchFrom = contentStart
                continue
            }
            val closing = close.find(xml, contentStart) ?: break
            val inner = xml.substring(contentStart, closing.range.first)
            result += XmlElement(rawAttrs, inner)
            searchFrom = closing.range.last + 1
        }
        return result
    }

    /** A single parsed element: its raw attribute text and its inner XML. */
    class XmlElement(val attributes: String, val inner: String) {

        fun attr(name: String): String? =
            Regex("""(?:^|\s)$name\s*=\s*["']([^"']*)["']""")
                .find(attributes)
                ?.groupValues
                ?.get(1)

        fun text(localName: String): String? = firstText(inner, localName)
    }

    private fun unescape(s: String): String =
        s.replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
}
