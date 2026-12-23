package com.example.notely.domain

/**
 * The addresses a note may link to, and the rules a typed one has to pass before it is stored.
 * A link is a string a person will later tap, so only the four schemes the spec allows get through
 * and anything else, `javascript:` above all, is refused rather than stored and opened.
 */
object Links {

    /** The only schemes a note link may carry. */
    val ALLOWED = listOf("http", "https", "mailto", "tel")

    private val SCHEME = Regex("^([a-zA-Z][a-zA-Z0-9+.\\-]*):")

    /** The scheme of [url] in lower case, or null when it has none. A host with a port is not one. */
    fun schemeOf(url: String): String? {
        val match = SCHEME.find(url.trim()) ?: return null
        val candidate = match.groupValues[1]
        // "example.com:8080/x" reads as a scheme to a regex; a dotted name is a host.
        return if (candidate.contains('.')) null else candidate.lowercase()
    }

    /**
     * The address to store for what was typed, or null when it cannot be a link: no scheme gets
     * `https://`, a scheme that is not allowed is refused, and spaces or an empty field are not
     * an address at all.
     */
    fun normalise(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        val scheme = schemeOf(trimmed)
        if (scheme == null) {
            val host = trimmed.substringBefore('/').substringBefore(':')
            // A bare word is not an address; a host has a dot in it or is localhost.
            if (host != "localhost" && !host.contains('.')) return null
            return "https://$trimmed"
        }
        if (scheme !in ALLOWED) return null
        val rest = trimmed.substringAfter(':')
        if (scheme == "http" || scheme == "https") {
            val withoutSlashes = rest.removePrefix("//")
            if (withoutSlashes.isEmpty()) return null
        } else if (rest.isBlank()) {
            return null
        }
        return trimmed
    }

    /** True when [url] may be handed to the system to open. */
    fun isOpenable(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val scheme = schemeOf(url) ?: return false
        return scheme in ALLOWED && normalise(url) != null
    }
}
