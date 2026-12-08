package com.example.x_parentalcontrol.core.update

import com.example.x_parentalcontrol.core.model.AppReleaseConfig
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Pure Kotlin helpers for version comparison and normalizing Google Drive / direct APK URLs.
 */
object AppUpdateUrlHelper {

    private val DRIVE_FILE_D_REGEX = Regex(
        """https?://drive\.google\.com/file/d/([a-zA-Z0-9_-]{10,128})(?:[/?#].*)?$""",
        RegexOption.IGNORE_CASE
    )
    private val DRIVE_QUERY_ID_REGEX = Regex(
        """[?&]id=([a-zA-Z0-9_-]{10,128})(?:[&#]|$)"""
    )
    private val DRIVE_HOST_REGEX = Regex(
        """^https?://(?:drive\.google\.com|drive\.usercontent\.google\.com|docs\.google\.com)/.*$""",
        RegexOption.IGNORE_CASE
    )
    private val VALID_ID_REGEX = Regex("""^[a-zA-Z0-9_-]{10,128}$""")

    private val FORM_ACTION_REGEX = Regex(
        """<form[^>]*\bid=["']download-form["'][^>]*\baction=["']([^"']+)["']|<form[^>]*\baction=["']([^"']+)["'][^>]*\bid=["']download-form["']|<form[^>]*\baction=["']([^"']*download[^"']*)["']""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val HIDDEN_INPUT_REGEX = Regex(
        """<input\b[^>]*type=["']hidden["'][^>]*>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val NAME_ATTR_REGEX = Regex("""\bname=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val VALUE_ATTR_REGEX = Regex("""\bvalue=["']([^"']*)["']""", RegexOption.IGNORE_CASE)
    private val CONFIRM_HREF_REGEX = Regex(
        """href=["'](https?://[^"']*(?:uc\?export=download|usercontent\.google\.com/download)[^"']*)["']""",
        RegexOption.IGNORE_CASE
    )
    private val CONFIRM_TOKEN_REGEX = Regex("""[?&]confirm=([0-9A-Za-z_-]+)""")

    fun isUpdateAvailable(config: AppReleaseConfig?, currentVersionCode: Long): Boolean {
        if (config == null) return false
        if (config.apkUrl.isBlank()) return false
        return config.latestVersionCode > currentVersionCode
    }

    fun isUpdateMandatory(config: AppReleaseConfig?, currentVersionCode: Long): Boolean {
        if (!isUpdateAvailable(config, currentVersionCode)) return false
        val c = config ?: return false
        return c.forceUpdate || currentVersionCode < c.minSupportedVersionCode
    }

    fun extractGoogleDriveFileId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null

        DRIVE_FILE_D_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.let { id ->
            if (VALID_ID_REGEX.matches(id)) return id
        }

        if (DRIVE_HOST_REGEX.matches(trimmed)) {
            DRIVE_QUERY_ID_REGEX.find(trimmed)?.groupValues?.getOrNull(1)?.let { id ->
                val decoded = runCatching {
                    URLDecoder.decode(id, StandardCharsets.UTF_8.name())
                }.getOrDefault(id)
                if (VALID_ID_REGEX.matches(decoded)) return decoded
            }
        }
        return null
    }

    fun isGoogleDriveUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        return DRIVE_HOST_REGEX.matches(trimmed) || extractGoogleDriveFileId(trimmed) != null
    }

    fun buildCandidateDownloadUrls(rawUrl: String): List<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return emptyList()

        val driveId = extractGoogleDriveFileId(trimmed)
        if (driveId != null) {
            return listOf(
                "https://drive.usercontent.google.com/download?id=$driveId&export=download&confirm=t",
                "https://drive.google.com/uc?export=download&confirm=t&id=$driveId",
                "https://drive.google.com/uc?export=download&id=$driveId"
            )
        }

        val lower = trimmed.lowercase()
        return if (lower.startsWith("https://") || lower.startsWith("http://")) {
            listOf(trimmed)
        } else {
            emptyList()
        }
    }

    /**
     * Parses Google Drive's large-file virus scan warning HTML to extract the confirmed download URL.
     */
    fun extractDriveConfirmDownloadUrl(html: String, baseUrl: String): String? {
        if (html.isBlank()) return null

        val formMatch = FORM_ACTION_REGEX.find(html)
        val rawAction = formMatch?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }
        if (!rawAction.isNullOrBlank()) {
            val actionUrl = decodeHtmlEntities(rawAction).let { action ->
                resolveRelativeUrl(baseUrl, action)
            }
            val formScope = html.substring(formMatch.range.first)
                .substringBefore("</form>")
            val params = mutableListOf<Pair<String, String>>()
            for (inputMatch in HIDDEN_INPUT_REGEX.findAll(formScope)) {
                val tag = inputMatch.value
                val name = NAME_ATTR_REGEX.find(tag)?.groupValues?.getOrNull(1) ?: continue
                val value = VALUE_ATTR_REGEX.find(tag)?.groupValues?.getOrNull(1).orEmpty()
                params.add(name to decodeHtmlEntities(value))
            }
            if (params.isNotEmpty()) {
                val separator = if ('?' in actionUrl) '&' else '?'
                val query = params.joinToString("&") { (k, v) ->
                    "${URLEncoder.encode(k, StandardCharsets.UTF_8.name())}=${URLEncoder.encode(v, StandardCharsets.UTF_8.name())}"
                }
                return "$actionUrl$separator$query"
            }
            if (actionUrl.startsWith("http")) return actionUrl
        }

        CONFIRM_HREF_REGEX.find(html)?.groupValues?.getOrNull(1)?.let { href ->
            return decodeHtmlEntities(href)
        }

        val driveId = extractGoogleDriveFileId(baseUrl)
        val confirmToken = CONFIRM_TOKEN_REGEX.find(html)?.groupValues?.getOrNull(1)
        if (driveId != null && !confirmToken.isNullOrBlank()) {
            return "https://drive.usercontent.google.com/download?id=$driveId&export=download&confirm=$confirmToken"
        }

        return null
    }

    fun isDriveAccessDeniedHtml(html: String): Boolean {
        val lower = html.lowercase()
        return "servicelogin" in lower ||
            "request access" in lower ||
            "you need access" in lower ||
            "accounts.google.com" in lower
    }

    fun isValidApkMagicBytes(bytes: ByteArray, length: Int): Boolean {
        return length >= 4 &&
            bytes[0] == 'P'.code.toByte() &&
            bytes[1] == 'K'.code.toByte() &&
            bytes[2] == 3.toByte() &&
            bytes[3] == 4.toByte()
    }

    fun isLikelyHtml(bytes: ByteArray, length: Int, contentType: String?): Boolean {
        if (contentType != null && contentType.lowercase().contains("text/html")) {
            return true
        }
        val preview = bytes.copyOf(length.coerceAtMost(64))
            .toString(StandardCharsets.UTF_8)
            .trimStart()
            .lowercase()
        return preview.startsWith("<!doctype") ||
            preview.startsWith("<html") ||
            preview.startsWith("<head") ||
            preview.startsWith("<script")
    }

    private fun decodeHtmlEntities(raw: String): String {
        return raw.replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&quot;", "\"")
    }

    private fun resolveRelativeUrl(baseUrl: String, target: String): String {
        return try {
            URI(baseUrl).resolve(target).toString()
        } catch (_: Exception) {
            target
        }
    }
}
