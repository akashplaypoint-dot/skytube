package com.edureminder.skytube.core.common

/** A channel entry imported from an M3U/M3U8 IPTV playlist. */
data class IptvChannel(
    val name: String,
    val url: String,
    val group: String = "Other",
    val logo: String? = null,
    val tvgId: String? = null,
)

/** Lightweight parser for the de-facto M3U IPTV format used by most public playlists. */
object IptvPlaylistParser {
    private val attributeRegex = Regex("""([A-Za-z0-9_-]+)=("[^"]*"|[^\\s,]*)""")

    fun parse(text: String): List<IptvChannel> {
        val result = ArrayList<IptvChannel>()
        var pending: Pending? = null
        val seen = HashSet<String>()

        fun add(url: String, fallbackName: String = "Live channel") {
            val cleanUrl = url.trim()
            if (cleanUrl.isBlank() || cleanUrl.startsWith("#") || !seen.add(cleanUrl)) return
            val p = pending
            result += IptvChannel(
                name = p?.name?.ifBlank { fallbackName } ?: fallbackName,
                url = cleanUrl,
                group = p?.group?.ifBlank { "Other" } ?: "Other",
                logo = p?.logo,
                tvgId = p?.tvgId,
            )
            pending = null
        }

        text.lineSequence().forEach { raw ->
            val line = raw.trim().removePrefix("\\uFEFF")
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val comma = line.indexOf(',')
                    val metadata = if (comma >= 0) line.substring(comma + 1).trim() else "Live channel"
                    val attrs = attributeRegex.findAll(line.substringBefore(',')).associate { m ->
                        m.groupValues[1].lowercase() to m.groupValues[2].trim('"')
                    }
                    pending = Pending(
                        name = metadata,
                        group = attrs["group-title"] ?: attrs["group"] ?: "Other",
                        logo = attrs["tvg-logo"]?.takeIf { it.isNotBlank() },
                        tvgId = attrs["tvg-id"]?.takeIf { it.isNotBlank() },
                    )
                }
                line.isNotBlank() && !line.startsWith("#") -> add(line)
            }
        }
        return result
    }

    private data class Pending(
        val name: String,
        val group: String,
        val logo: String?,
        val tvgId: String?,
    )
}
