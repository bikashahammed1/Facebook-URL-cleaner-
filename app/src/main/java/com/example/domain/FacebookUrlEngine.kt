package com.example.domain

import java.net.URI
import java.net.URLDecoder
import java.util.Locale

/**
 * Pure Kotlin/JVM URL parsing & Facebook redirect extraction engine.
 * Works identically on Android runtime and local JVM unit tests with zero network access.
 */
object FacebookUrlEngine {

    private const val MAX_REDIRECT_DEPTH = 4
    private const val MAX_DECODE_PASSES = 3

    private val ALLOWED_FB_HOSTS = setOf(
        "facebook.com",
        "www.facebook.com",
        "m.facebook.com",
        "mbasic.facebook.com",
        "mobile.facebook.com",
        "web.facebook.com",
        "touch.facebook.com",
        "free.facebook.com",
        "business.facebook.com",
        "l.facebook.com",
        "lm.facebook.com",
        "en-gb.facebook.com",
        "en-us.facebook.com",
        "es-la.facebook.com",
        "fr-fr.facebook.com",
        "de-de.facebook.com",
        "pt-br.facebook.com",
        "bn-in.facebook.com",
        "hi-in.facebook.com",
        "ar-ar.facebook.com",
        "fb.com",
        "www.fb.com",
        "m.fb.com",
        "fb.me",
        "www.fb.me",
    )

    private val REDIRECT_PATHS = setOf(
        "/login",
        "/login/",
        "/login.php",
        "/login/device-based/regular/login",
        "/login/device-based/regular/login/",
        "/login/identify",
        "/login/identify/",
        "/checkpoint",
        "/checkpoint/",
        "/r.php",
        "/l.php",
        "/flx/warn",
        "/flx/warn/",
        "/sharer.php",
        "/sharer/sharer.php",
    )

    private val REJECTED_EMPTY_PATHS = setOf(
        "/login",
        "/logout",
        "/recover",
        "/checkpoint",
        "/l.php",
        "/r.php",
        "/flx/warn",
        "/ajax",
        "/dialog",
    )

    private val TRACKING_PARAM_PREFIXES = listOf(
        "utm_",
        "__cft__",
        "__tn__",
        "hc_",
        "notif_",
        "acontext",
        "fref",
        "ref_",
    )

    private val TRACKING_PARAM_EXACT = setOf(
        "fbclid",
        "ref",
        "refsrc",
        "refid",
        "mibextid",
        "sfnsn",
        "paipv",
        "eav",
        "wtsid",
        "h",
        "_rdr",
        "rdid",
        "share_url",
        "locale",
        "locale2",
        "source",
        "s",
        "pnref",
        "__xts__",
        "__eep__",
        "epa",
        "fref",
        "tn",
        "extragetparams",
        "entry_point",
        "__a",
        "cquick",
        "cquick_token",
        "ctarget",
        "__req",
        "__user",
        "__hs",
        "dpr",
        "av",
        "wtsid",
    )

    private val MEANINGFUL_PARAMS = setOf(
        "id",
        "fbid",
        "story_fbid",
        "v",
        "set",
        "comment_id",
        "reply_comment_id",
        "multi_permalinks",
        "tab",
        "sk",
        "q",
        "profile_id",
    )

    private val URL_REGEX = Regex(
        """https?://[^\s"'<>,;)\]]+""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Extracts individual candidate URLs from raw multiline text, CSV fragments, or messy pastes.
     */
    fun extractLines(rawInput: String, autoDetect: Boolean): List<String> {
        if (rawInput.isBlank()) return emptyList()

        if (autoDetect) {
            val found = mutableListOf<String>()
            val lines = rawInput.lineSequence()
            for (rawLine in lines) {
                val trimmed = rawLine.trim().trim('"', '\'', ',', ';')
                if (trimmed.isEmpty()) continue
                val matches = URL_REGEX.findAll(trimmed).map {
                    it.value.trimEnd('.', ',', ';', ')', ']', '"', '\'')
                }.toList()
                if (matches.isNotEmpty()) {
                    found.addAll(matches)
                } else {
                    // Check for bare facebook domains without scheme (e.g. "facebook.com/SomePage")
                    val bare = extractBareFacebookOrLine(trimmed)
                    if (bare != null) found.add(bare)
                }
            }
            return found
        }

        return rawInput
            .lineSequence()
            .map { it.trim().trim('"', '\'') }
            .filter { it.isNotEmpty() }
            .toList()
    }

    private fun extractBareFacebookOrLine(line: String): String? {
        val cleaned = line.trim()
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase(Locale.ROOT)
        if (
            lower.startsWith("www.facebook.com") ||
            lower.startsWith("facebook.com") ||
            lower.startsWith("m.facebook.com") ||
            lower.startsWith("web.facebook.com") ||
            lower.startsWith("mobile.facebook.com") ||
            lower.startsWith("mbasic.facebook.com") ||
            lower.startsWith("fb.com/") ||
            lower.startsWith("www.fb.com/") ||
            lower.startsWith("fb.me/")
        ) {
            return "https://$cleaned"
        }
        // Keep unrecognized non-empty lines so invalid URLs are never silently discarded
        return cleaned
    }

    /**
     * Converts a single raw input URL string according to [options].
     */
    fun convertSingle(
        rawInput: String,
        id: Long = 0L,
        options: ConversionOptions = ConversionOptions(),
        seenCanonicalKeys: MutableSet<String>? = null,
        timestampMs: Long = System.currentTimeMillis(),
    ): UrlResultItem {
        val original = rawInput.trim()
        if (original.isEmpty()) {
            return UrlResultItem(
                id = id,
                originalUrl = "",
                cleanUrl = "",
                status = ConversionStatus.FAILED,
                sourceType = UrlSourceType.UNKNOWN,
                reason = "Empty URL input.",
                timestampMs = timestampMs,
            )
        }

        // Reject dangerous schemes explicitly
        val lowerOriginal = original.lowercase(Locale.ROOT)
        if (
            lowerOriginal.startsWith("javascript:") ||
            lowerOriginal.startsWith("data:") ||
            lowerOriginal.startsWith("file:") ||
            lowerOriginal.startsWith("vbscript:") ||
            lowerOriginal.startsWith("intent:")
        ) {
            return UrlResultItem(
                id = id,
                originalUrl = original,
                cleanUrl = "",
                status = ConversionStatus.FAILED,
                sourceType = UrlSourceType.UNKNOWN,
                reason = "Rejected unsafe URL scheme.",
                timestampMs = timestampMs,
            )
        }

        var working = normalizeRawInput(original)
        var wasRedirect = false
        var wasLinkShim = false
        var wasEncoded = working.contains("%3A", ignoreCase = true) ||
            working.contains("%2F", ignoreCase = true)
        var wasMobile = false
        var hadTrackingParams = false

        var currentUri = parseUriSafely(working)
            ?: return UrlResultItem(
                id = id,
                originalUrl = original,
                cleanUrl = "",
                status = ConversionStatus.FAILED,
                sourceType = UrlSourceType.UNKNOWN,
                reason = "Invalid URL format.",
                timestampMs = timestampMs,
            )

        val initialScheme = currentUri.scheme?.lowercase(Locale.ROOT)
        if (initialScheme != "http" && initialScheme != "https") {
            return UrlResultItem(
                id = id,
                originalUrl = original,
                cleanUrl = "",
                status = ConversionStatus.FAILED,
                sourceType = UrlSourceType.UNKNOWN,
                reason = "Invalid URL format: missing http/https scheme.",
                timestampMs = timestampMs,
            )
        }

        val initialHost = currentUri.host?.lowercase(Locale.ROOT)
        if (initialHost.isNullOrBlank() || !isAllowedFacebookHost(initialHost)) {
            return UrlResultItem(
                id = id,
                originalUrl = original,
                cleanUrl = "",
                status = ConversionStatus.FAILED,
                sourceType = UrlSourceType.UNKNOWN,
                reason = if (initialHost.isNullOrBlank()) {
                    "Invalid URL format: missing host."
                } else {
                    "Unsupported domain: $initialHost"
                },
                timestampMs = timestampMs,
            )
        }

        if (isMobileHost(initialHost)) wasMobile = true

        // Iteratively unwrap Facebook login redirects and link shims
        var depth = 0
        while (depth < MAX_REDIRECT_DEPTH) {
            val host = currentUri.host?.lowercase(Locale.ROOT).orEmpty()
            val path = currentUri.rawPath?.lowercase(Locale.ROOT).orEmpty().ifEmpty { "/" }
            val queryParams = parseQueryParams(currentUri.rawQuery)

            val isLoginRedirect = path in REDIRECT_PATHS ||
                path.startsWith("/login/") ||
                path.startsWith("/login.php") ||
                path.startsWith("/checkpoint/")

            val isLinkShimHost = host == "l.facebook.com" || host == "lm.facebook.com"

            if (!isLoginRedirect && !isLinkShimHost) {
                break
            }

            if (isLinkShimHost || path == "/l.php") {
                wasLinkShim = true
            } else {
                wasRedirect = true
            }

            val rawTarget = when {
                isLinkShimHost || path == "/l.php" -> queryParams["u"] ?: queryParams["next"]
                path.startsWith("/sharer") -> queryParams["u"] ?: queryParams["next"]
                else -> queryParams["next"] ?: queryParams["refurl"] ?: queryParams["u"]
            }

            if (rawTarget.isNullOrBlank()) {
                return UrlResultItem(
                    id = id,
                    originalUrl = original,
                    cleanUrl = "",
                    status = ConversionStatus.FAILED,
                    sourceType = if (wasLinkShim) UrlSourceType.LINK_SHIM else UrlSourceType.LOGIN_REDIRECT,
                    reason = "Missing redirect destination (\"next\" parameter).",
                    timestampMs = timestampMs,
                )
            }

            val decodedTarget = decodeUrlValueSafely(rawTarget)
                ?: return UrlResultItem(
                    id = id,
                    originalUrl = original,
                    cleanUrl = "",
                    status = ConversionStatus.FAILED,
                    sourceType = UrlSourceType.ENCODED_LINK,
                    reason = "Invalid URL-encoded characters in destination.",
                    timestampMs = timestampMs,
                )

            if (decodedTarget != rawTarget) wasEncoded = true

            // Handle relative destination paths like "/Olivasroofingandsolar/"
            val resolvedTarget = when {
                decodedTarget.startsWith("/") && !decodedTarget.startsWith("//") ->
                    "https://www.facebook.com$decodedTarget"
                decodedTarget.startsWith("//") ->
                    "https:$decodedTarget"
                else -> normalizeRawInput(decodedTarget)
            }

            val targetUri = parseUriSafely(resolvedTarget)
                ?: return UrlResultItem(
                    id = id,
                    originalUrl = original,
                    cleanUrl = "",
                    status = ConversionStatus.FAILED,
                    sourceType = UrlSourceType.ENCODED_LINK,
                    reason = "Malformed destination URL inside redirect.",
                    timestampMs = timestampMs,
                )

            val targetScheme = targetUri.scheme?.lowercase(Locale.ROOT)
            if (targetScheme != "http" && targetScheme != "https") {
                return UrlResultItem(
                    id = id,
                    originalUrl = original,
                    cleanUrl = "",
                    status = ConversionStatus.FAILED,
                    sourceType = UrlSourceType.UNKNOWN,
                    reason = "Rejected unsafe destination scheme.",
                    timestampMs = timestampMs,
                )
            }

            val targetHost = targetUri.host?.lowercase(Locale.ROOT)
            if (targetHost.isNullOrBlank() || !isAllowedFacebookHost(targetHost)) {
                return UrlResultItem(
                    id = id,
                    originalUrl = original,
                    cleanUrl = "",
                    status = ConversionStatus.FAILED,
                    sourceType = UrlSourceType.UNKNOWN,
                    reason = "Rejected unsupported external destination: ${targetHost ?: "unknown"}",
                    timestampMs = timestampMs,
                )
            }

            if (isMobileHost(targetHost)) wasMobile = true
            working = resolvedTarget
            currentUri = targetUri
            depth++
        }

        // Check final path validity
        val finalHost = currentUri.host?.lowercase(Locale.ROOT).orEmpty()
        if (!isAllowedFacebookHost(finalHost)) {
            return UrlResultItem(
                id = id,
                originalUrl = original,
                cleanUrl = "",
                status = ConversionStatus.FAILED,
                sourceType = UrlSourceType.UNKNOWN,
                reason = "Rejected unsafe or non-Facebook destination domain.",
                timestampMs = timestampMs,
            )
        }

        var finalPath = decodePathSafely(currentUri.rawPath.orEmpty())
            ?: return UrlResultItem(
                id = id,
                originalUrl = original,
                cleanUrl = "",
                status = ConversionStatus.FAILED,
                sourceType = UrlSourceType.ENCODED_LINK,
                reason = "Invalid URL-encoded characters in path.",
                timestampMs = timestampMs,
            )

        // Collapse accidental double slashes in path
        finalPath = finalPath.replace(Regex("/{2,}"), "/")
        if (finalPath.isEmpty()) finalPath = "/"

        val pathNoSlash = finalPath.trimEnd('/').lowercase(Locale.ROOT)
        if (pathNoSlash in REJECTED_EMPTY_PATHS) {
            return UrlResultItem(
                id = id,
                originalUrl = original,
                cleanUrl = "",
                status = ConversionStatus.FAILED,
                sourceType = UrlSourceType.LOGIN_REDIRECT,
                reason = "Unsupported Facebook URL path or missing redirect destination.",
                timestampMs = timestampMs,
            )
        }

        // Filter query parameters
        val rawParams = parseQueryPairs(currentUri.rawQuery)
        val keptParams = mutableListOf<Pair<String, String>>()
        for ((k, v) in rawParams) {
            val lowerKey = k.lowercase(Locale.ROOT)
            val isTracking = lowerKey in TRACKING_PARAM_EXACT ||
                TRACKING_PARAM_PREFIXES.any { lowerKey.startsWith(it) }
            if (isTracking) {
                hadTrackingParams = true
                if (!options.removeTrackingParams) {
                    keptParams.add(k to v)
                }
            } else if (lowerKey in MEANINGFUL_PARAMS || !options.removeTrackingParams) {
                keptParams.add(k to v)
            } else {
                // Unknown extra parameter stripped only when tracking removal is on
                hadTrackingParams = true
            }
        }

        // Reject bare profile.php with no id parameter
        if (pathNoSlash == "/profile.php" && keptParams.none { it.first.equals("id", true) && it.second.isNotBlank() }) {
            return UrlResultItem(
                id = id,
                originalUrl = original,
                cleanUrl = "",
                status = ConversionStatus.FAILED,
                sourceType = UrlSourceType.NUMERIC_ID_PROFILE,
                reason = "Unsupported Facebook profile URL: missing profile id.",
                timestampMs = timestampMs,
            )
        }

        // Reject bare homepage with no path and no meaningful query params
        if (pathNoSlash.isEmpty() && keptParams.isEmpty()) {
            return UrlResultItem(
                id = id,
                originalUrl = original,
                cleanUrl = "",
                status = ConversionStatus.FAILED,
                sourceType = UrlSourceType.UNKNOWN,
                reason = "Unsupported Facebook URL: no profile or page identifier found.",
                timestampMs = timestampMs,
            )
        }

        if (options.removeTrailingSlash && finalPath.length > 1) {
            finalPath = finalPath.trimEnd('/')
        }

        // Build clean direct Facebook URL
        val canonicalHost = "www.facebook.com"
        val queryString = if (keptParams.isEmpty()) {
            ""
        } else {
            "?" + keptParams.joinToString("&") { (k, v) -> "$k=$v" }
        }

        val cleanUrl = "https://$canonicalHost$finalPath$queryString"

        val sourceType = when {
            wasRedirect -> UrlSourceType.LOGIN_REDIRECT
            wasLinkShim -> UrlSourceType.LINK_SHIM
            pathNoSlash == "/profile.php" -> UrlSourceType.NUMERIC_ID_PROFILE
            wasMobile -> UrlSourceType.MOBILE_LINK
            hadTrackingParams -> UrlSourceType.TRACKING_LINK
            wasEncoded -> UrlSourceType.ENCODED_LINK
            else -> UrlSourceType.PROFILE_OR_PAGE
        }

        // Canonical key ignores case & trailing slash for duplicate detection
        val canonicalKey = "https://www.facebook.com${finalPath.trimEnd('/').lowercase(Locale.ROOT)}${queryString.lowercase(Locale.ROOT)}"

        if (seenCanonicalKeys != null && !seenCanonicalKeys.add(canonicalKey)) {
            return UrlResultItem(
                id = id,
                originalUrl = original,
                cleanUrl = cleanUrl,
                status = ConversionStatus.DUPLICATE,
                sourceType = sourceType,
                reason = "Duplicate Facebook URL detected.",
                timestampMs = timestampMs,
            )
        }

        val reason = when {
            wasRedirect -> "Extracted from Facebook login redirect"
            wasLinkShim -> "Extracted from Facebook redirect shim"
            wasMobile -> "Normalized mobile link to direct URL"
            hadTrackingParams && options.removeTrackingParams -> "Removed tracking parameters"
            original.trimEnd('/') == cleanUrl.trimEnd('/') && !options.removeTrailingSlash -> "Already clean Facebook URL"
            else -> "Normalized direct Facebook URL"
        }

        return UrlResultItem(
            id = id,
            originalUrl = original,
            cleanUrl = cleanUrl,
            status = ConversionStatus.SUCCESS,
            sourceType = sourceType,
            reason = reason,
            timestampMs = timestampMs,
        )
    }

    /**
     * Converts a batch of raw lines sequentially, tagging duplicates accurately.
     */
    fun convertBatch(
        urls: List<String>,
        options: ConversionOptions = ConversionOptions(),
        startId: Long = 1L,
    ): List<UrlResultItem> {
        val seenKeys = mutableSetOf<String>()
        val results = ArrayList<UrlResultItem>(urls.size)
        val now = System.currentTimeMillis()
        urls.forEachIndexed { index, raw ->
            val item = convertSingle(
                rawInput = raw,
                id = startId + index,
                options = options,
                seenCanonicalKeys = seenKeys,
                timestampMs = now,
            )
            results.add(item)
        }
        return results
    }

    fun isAllowedFacebookHost(rawHost: String): Boolean {
        val host = rawHost.lowercase(Locale.ROOT).trimEnd('.')
        return host in ALLOWED_FB_HOSTS
    }

    private fun isMobileHost(host: String): Boolean {
        return host == "m.facebook.com" ||
            host == "mbasic.facebook.com" ||
            host == "mobile.facebook.com" ||
            host == "touch.facebook.com" ||
            host == "free.facebook.com" ||
            host == "m.fb.com"
    }

    private fun normalizeRawInput(input: String): String {
        val trimmed = input.trim()
        // If user pasted a URL starting with "www.facebook.com/..." add https://
        val lower = trimmed.lowercase(Locale.ROOT)
        return when {
            lower.startsWith("http://") || lower.startsWith("https://") -> trimmed
            lower.startsWith("//") -> "https:$trimmed"
            lower.startsWith("www.facebook.") ||
                lower.startsWith("facebook.") ||
                lower.startsWith("m.facebook.") ||
                lower.startsWith("web.facebook.") ||
                lower.startsWith("mobile.facebook.") ||
                lower.startsWith("mbasic.facebook.") ||
                lower.startsWith("l.facebook.") ||
                lower.startsWith("lm.facebook.") ||
                lower.startsWith("fb.com") ||
                lower.startsWith("www.fb.com") ||
                lower.startsWith("fb.me") -> "https://$trimmed"
            else -> trimmed
        }
    }

    private fun parseUriSafely(url: String): URI? {
        return try {
            val sanitized = url.replace(" ", "%20")
            URI(sanitized)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseQueryPairs(rawQuery: String?): List<Pair<String, String>> {
        if (rawQuery.isNullOrBlank()) return emptyList()
        return rawQuery.split('&').mapNotNull { part ->
            if (part.isBlank()) return@mapNotNull null
            val idx = part.indexOf('=')
            if (idx == -1) {
                part to ""
            } else {
                part.substring(0, idx) to part.substring(idx + 1)
            }
        }
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        val map = linkedMapOf<String, String>()
        for ((k, v) in parseQueryPairs(rawQuery)) {
            val key = k.lowercase(Locale.ROOT)
            if (key !in map) {
                map[key] = v
            }
        }
        return map
    }

    /**
     * Decodes URL-encoded strings up to [MAX_DECODE_PASSES] times (handles double-encoded redirects).
     * Returns null if malformed percent-encoding is encountered.
     */
    internal fun decodeUrlValueSafely(raw: String): String? {
        var current = raw
        repeat(MAX_DECODE_PASSES) {
            if (!current.contains('%') && !current.contains('+')) return current
            val decoded = try {
                // Reject blatantly invalid % sequences before URLDecoder runs
                if (!hasValidPercentEncoding(current)) return null
                URLDecoder.decode(current, Charsets.UTF_8.name())
            } catch (_: Exception) {
                return null
            }
            if (decoded == current) return current
            current = decoded
        }
        return current
    }

    private fun decodePathSafely(rawPath: String): String? {
        if (!rawPath.contains('%')) return rawPath
        if (!hasValidPercentEncoding(rawPath)) return null
        return try {
            // Preserve literal '+' signs in path segments
            URLDecoder.decode(rawPath.replace("+", "%2B"), Charsets.UTF_8.name())
        } catch (_: Exception) {
            null
        }
    }

    private fun hasValidPercentEncoding(value: String): Boolean {
        var i = 0
        while (i < value.length) {
            if (value[i] == '%') {
                if (i + 2 >= value.length) return false
                val h1 = value[i + 1]
                val h2 = value[i + 2]
                if (!h1.isHexDigit() || !h2.isHexDigit()) return false
                i += 3
            } else {
                i++
            }
        }
        return true
    }

    private fun Char.isHexDigit(): Boolean =
        this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

    fun summarize(items: List<UrlResultItem>): ConversionSummary {
        var success = 0
        var failed = 0
        var duplicate = 0
        for (item in items) {
            when (item.status) {
                ConversionStatus.SUCCESS -> success++
                ConversionStatus.FAILED -> failed++
                ConversionStatus.DUPLICATE -> duplicate++
            }
        }
        return ConversionSummary(
            total = items.size,
            success = success,
            failed = failed,
            duplicate = duplicate,
        )
    }

    const val EXAMPLE_URL_1 =
        "https://www.facebook.com/login/?next=https%3A%2F%2Fwww.facebook.com%2FOlivasroofingandsolar%2F"
    const val EXAMPLE_URL_2 =
        "https://www.facebook.com/login/?next=https%3A%2F%2Fwww.facebook.com%2Fpremiererebuildersinc%2F"
}
