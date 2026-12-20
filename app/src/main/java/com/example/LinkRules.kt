package com.example

import java.util.Locale

data class UrlSpan(
    val start: Int,
    val end: Int,
    val url: String
)

object LinkRules {

    private val GLOBAL_EXACT_PARAMS = setOf(
        "fbclid",
        "gclid",
        "dclid",
        "msclkid",
        "mc_cid",
        "mc_eid"
    )

    private val GLOBAL_PREFIX_PARAMS = listOf(
        "utm_"
    )

    private data class SiteRule(
        val matchesHost: (String) -> Boolean,
        val exactParams: Set<String> = emptySet(),
        val prefixParams: List<String> = emptyList()
    )

    private val PINTEREST_HOST_REGEX =
        Regex("""^([a-z0-9-]+\.)*pinterest\.[a-z]{2,3}(\.[a-z]{2})?$""")

    private val AMAZON_HOST_REGEX =
        Regex("""^([a-z0-9-]+\.)*amazon\.[a-z]{2,3}(\.[a-z]{2})?$""")

    private val SITE_RULES = listOf(
        // Instagram
        SiteRule(
            matchesHost = { host ->
                matchesDomain(host, "instagram.com") ||
                    matchesDomain(host, "instagr.am")
            },
            exactParams = setOf("igsh", "igshid", "ig_rid")
        ),
        // Threads
        SiteRule(
            matchesHost = { host ->
                matchesDomain(host, "threads.net") ||
                    matchesDomain(host, "threads.com")
            },
            exactParams = setOf("xmt", "slof", "igshid")
        ),
        // TikTok
        SiteRule(
            matchesHost = { host ->
                matchesDomain(host, "tiktok.com") ||
                    matchesDomain(host, "tiktokv.com")
            },
            exactParams = setOf(
                "_r",
                "_t",
                "is_from_webapp",
                "sender_device",
                "share_app_id",
                "share_link_id"
            )
        ),
        // Facebook / Messenger
        SiteRule(
            matchesHost = { host ->
                matchesDomain(host, "facebook.com") ||
                    matchesDomain(host, "fb.com") ||
                    matchesDomain(host, "fb.watch") ||
                    matchesDomain(host, "messenger.com") ||
                    matchesDomain(host, "m.me")
            },
            exactParams = setOf("mibextid", "rdid", "share_url", "sfnsn", "__tn__"),
            prefixParams = listOf("__cft__")
        ),
        // YouTube
        SiteRule(
            matchesHost = { host ->
                matchesDomain(host, "youtube.com") ||
                    matchesDomain(host, "youtu.be") ||
                    matchesDomain(host, "youtube-nocookie.com")
            },
            exactParams = setOf("si", "feature", "pp")
        ),
        // X / Twitter
        SiteRule(
            matchesHost = { host ->
                matchesDomain(host, "x.com") ||
                    matchesDomain(host, "twitter.com")
            },
            exactParams = setOf("s", "t", "ref_src", "ref_url")
        ),
        // Reddit
        SiteRule(
            matchesHost = { host ->
                matchesDomain(host, "reddit.com") ||
                    matchesDomain(host, "redd.it")
            },
            exactParams = setOf("share_id", "ref", "ref_source", "rdt")
        ),
        // Snapchat
        SiteRule(
            matchesHost = { host ->
                matchesDomain(host, "snapchat.com")
            },
            exactParams = setOf("share_id", "sid")
        ),
        // LinkedIn
        SiteRule(
            matchesHost = { host ->
                matchesDomain(host, "linkedin.com") ||
                    matchesDomain(host, "lnkd.in")
            },
            exactParams = setOf("trk", "trackingid", "refid", "rcm")
        ),
        // Pinterest
        SiteRule(
            matchesHost = { host ->
                PINTEREST_HOST_REGEX.matches(host) ||
                    matchesDomain(host, "pin.it")
            },
            exactParams = setOf("invite_code", "sender", "sfo")
        ),
        // Spotify
        SiteRule(
            matchesHost = { host ->
                matchesDomain(host, "spotify.com") ||
                    matchesDomain(host, "spotify.link")
            },
            exactParams = setOf("si")
        ),
        // Amazon
        SiteRule(
            matchesHost = { host ->
                AMAZON_HOST_REGEX.matches(host) ||
                    matchesDomain(host, "amzn.to") ||
                    matchesDomain(host, "amzn.eu") ||
                    matchesDomain(host, "a.co")
            },
            exactParams = setOf("ref", "ref_", "tag"),
            prefixParams = listOf("pd_rd_", "pf_rd_")
        )
    )

    private val URL_CANDIDATE_REGEX = Regex(
        """(?<![@\w])(?:https?://[^\s<>]+|(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(?:/[^\s<>]*|\?[^\s<>]+))""",
        RegexOption.IGNORE_CASE
    )

    fun matchesDomain(host: String, domain: String): Boolean {
        val normalizedHost = host.lowercase(Locale.ROOT).trimEnd('.')
        val normalizedDomain = domain.lowercase(Locale.ROOT).trimEnd('.')
        return normalizedHost == normalizedDomain || normalizedHost.endsWith(".$normalizedDomain")
    }

    fun extractHost(url: String): String {
        val schemeIndex = url.indexOf("://")
        val afterScheme = if (schemeIndex >= 0) url.substring(schemeIndex + 3) else url
        val authorityEnd = afterScheme.indexOfAny(charArrayOf('/', '?', '#'))
        val authority = if (authorityEnd >= 0) afterScheme.substring(0, authorityEnd) else afterScheme
        val withoutUserInfo = authority.substringAfterLast('@')
        val hostPart = if (withoutUserInfo.startsWith("[")) {
            withoutUserInfo.substringBefore(']') + "]"
        } else {
            withoutUserInfo.substringBefore(':')
        }
        return hostPart.lowercase(Locale.ROOT).trimEnd('.')
    }

    fun extractPath(url: String): String {
        val schemeIndex = url.indexOf("://")
        val afterScheme = if (schemeIndex >= 0) url.substring(schemeIndex + 3) else url
        val pathStart = afterScheme.indexOf('/')
        if (pathStart < 0) return ""
        val pathAndRest = afterScheme.substring(pathStart)
        val endIdx = pathAndRest.indexOfAny(charArrayOf('?', '#'))
        return if (endIdx >= 0) pathAndRest.substring(0, endIdx) else pathAndRest
    }

    fun isShortLink(url: String): Boolean {
        val host = extractHost(url)
        val path = extractPath(url).lowercase(Locale.ROOT)
        return when {
            matchesDomain(host, "vm.tiktok.com") -> true
            matchesDomain(host, "vt.tiktok.com") -> true
            matchesDomain(host, "tiktok.com") && (path == "/t" || path.startsWith("/t/")) -> true
            matchesDomain(host, "facebook.com") && (path == "/share" || path.startsWith("/share/")) -> true
            matchesDomain(host, "fb.watch") -> true
            matchesDomain(host, "reddit.com") && path.contains("/s/") -> true
            matchesDomain(host, "pin.it") -> true
            matchesDomain(host, "bit.ly") -> true
            matchesDomain(host, "tinyurl.com") -> true
            else -> false
        }
    }

    fun shouldRemoveParam(host: String, rawParamName: String): Boolean {
        val key = percentDecode(rawParamName).lowercase(Locale.ROOT)
        if (key.isEmpty()) return false

        if (key in GLOBAL_EXACT_PARAMS) return true
        for (prefix in GLOBAL_PREFIX_PARAMS) {
            if (key.startsWith(prefix)) return true
        }

        for (rule in SITE_RULES) {
            if (rule.matchesHost(host)) {
                if (key in rule.exactParams) return true
                for (prefix in rule.prefixParams) {
                    if (key.startsWith(prefix)) return true
                }
            }
        }
        return false
    }

    fun cleanUrl(rawUrl: String): String {
        val hashIndex = rawUrl.indexOf('#')
        val beforeFragment = if (hashIndex >= 0) rawUrl.substring(0, hashIndex) else rawUrl
        val fragment = if (hashIndex >= 0) rawUrl.substring(hashIndex) else ""

        val queryIndex = beforeFragment.indexOf('?')
        if (queryIndex < 0) {
            return rawUrl
        }

        val base = beforeFragment.substring(0, queryIndex)
        val query = beforeFragment.substring(queryIndex + 1)
        if (query.isEmpty()) {
            return base + fragment
        }

        val host = extractHost(base)
        val keptParams = ArrayList<String>()
        for (part in query.split('&')) {
            if (part.isEmpty()) continue
            val eqIndex = part.indexOf('=')
            val rawName = if (eqIndex >= 0) part.substring(0, eqIndex) else part
            if (!shouldRemoveParam(host, rawName)) {
                keptParams.add(part)
            }
        }

        return buildString(rawUrl.length) {
            append(base)
            if (keptParams.isNotEmpty()) {
                append('?')
                keptParams.forEachIndexed { index, param ->
                    if (index > 0) append('&')
                    append(param)
                }
            }
            append(fragment)
        }
    }

    fun extractUrlSpans(text: String): List<UrlSpan> {
        if (text.isBlank()) return emptyList()
        val spans = ArrayList<UrlSpan>()
        for (match in URL_CANDIDATE_REGEX.findAll(text)) {
            val start = match.range.first
            var end = match.range.last + 1
            var candidate = text.substring(start, end)

            while (candidate.isNotEmpty()) {
                val last = candidate.last()
                val shouldTrim = when (last) {
                    '.', ',', ';', ':', '!', '?', '"', '\'', ']', '}', '>' -> true
                    ')' -> candidate.count { it == '(' } < candidate.count { it == ')' }
                    else -> false
                }
                if (shouldTrim) {
                    candidate = candidate.dropLast(1)
                    end--
                } else {
                    break
                }
            }

            if (candidate.isNotEmpty() && extractHost(candidate).contains('.')) {
                spans.add(UrlSpan(start, end, candidate))
            }
        }
        return spans
    }

    fun containsLink(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        return extractUrlSpans(text).isNotEmpty()
    }

    fun cleanTextOffline(text: String): String {
        val spans = extractUrlSpans(text)
        if (spans.isEmpty()) return text
        return replaceSpans(text, spans) { span -> cleanUrl(span.url) }
    }

    fun replaceSpans(
        text: String,
        spans: List<UrlSpan>,
        transform: (UrlSpan) -> String
    ): String {
        if (spans.isEmpty()) return text
        val sb = StringBuilder(text.length)
        var cursor = 0
        for (span in spans) {
            if (span.start > cursor) {
                sb.append(text, cursor, span.start)
            }
            sb.append(transform(span))
            cursor = span.end
        }
        if (cursor < text.length) {
            sb.append(text, cursor, text.length)
        }
        return sb.toString()
    }

    private fun percentDecode(value: String): String {
        if ('%' !in value && '+' !in value) return value
        val bytes = ArrayList<Byte>(value.length)
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '+') {
                bytes.add(' '.code.toByte())
                i++
            } else if (c == '%' && i + 2 < value.length) {
                val hi = Character.digit(value[i + 1], 16)
                val lo = Character.digit(value[i + 2], 16)
                if (hi >= 0 && lo >= 0) {
                    bytes.add(((hi shl 4) or lo).toByte())
                    i += 3
                } else {
                    for (b in c.toString().toByteArray(Charsets.UTF_8)) bytes.add(b)
                    i++
                }
            } else {
                for (b in c.toString().toByteArray(Charsets.UTF_8)) bytes.add(b)
                i++
            }
        }
        return String(bytes.toByteArray(), Charsets.UTF_8)
    }
}
