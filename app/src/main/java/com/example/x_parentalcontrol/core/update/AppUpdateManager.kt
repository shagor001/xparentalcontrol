package com.example.x_parentalcontrol.core.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.charset.StandardCharsets

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data class Downloading(
        val progress: Float?,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateUiState

    data class WaitingInstallPermission(val apkFile: File) : UpdateUiState
    data class ReadyOrInstalling(val apkFile: File) : UpdateUiState
    data class Error(
        val message: String,
        val fallbackUrl: String
    ) : UpdateUiState
}

sealed interface InstallLaunchResult {
    data object Launched : InstallLaunchResult
    data object NeedsUnknownSourcesPermission : InstallLaunchResult
    data class Failed(val reason: String) : InstallLaunchResult
}

object AppUpdateManager {

    private const val TAG = "AppUpdateManager"
    private const val UPDATES_SUBDIR = "updates"
    private const val APK_FILE_NAME = "xparental-update.apk"
    private const val PART_FILE_NAME = "xparental-update.apk.part"
    private const val MAX_REDIRECTS = 8
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 45_000
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Mobile Safari/537.36"

    fun getInstalledVersionCode(context: Context): Long {
        return try {
            val info = getSelfPackageInfo(context)
            PackageInfoCompat.getLongVersionCode(info)
        } catch (_: Exception) {
            1L
        }
    }

    fun getInstalledVersionName(context: Context): String {
        return try {
            getSelfPackageInfo(context).versionName?.takeIf { it.isNotBlank() } ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    private fun getSelfPackageInfo(context: Context): PackageInfo {
        val pm = context.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun openUnknownAppSourcesSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${context.packageName}".toUri()
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    fun openUrlInBrowser(context: Context, rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, trimmed.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Failed opening browser URL: ${e.message}")
        }
    }

    fun launchInstaller(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return InstallLaunchResult.Failed("Downloaded APK file is missing. Please try downloading again.")
        }
        if (!canRequestPackageInstalls(context)) {
            return InstallLaunchResult.NeedsUnknownSourcesPermission
        }
        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.Launched
        } catch (e: Exception) {
            Log.e(TAG, "launchInstaller failed: ${e.message}", e)
            InstallLaunchResult.Failed(e.localizedMessage ?: "Unable to open Android package installer.")
        }
    }

    suspend fun downloadApk(
        context: Context,
        rawUrl: String,
        onProgress: (progress: Float?, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val candidates = AppUpdateUrlHelper.buildCandidateDownloadUrls(rawUrl)
        if (candidates.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Invalid APK download link. Please paste a valid Google Drive or HTTPS APK link in X-Admin.")
            )
        }

        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        val finalFile = File(updatesDir, APK_FILE_NAME)
        val partFile = File(updatesDir, PART_FILE_NAME)
        if (finalFile.exists()) finalFile.delete()
        if (partFile.exists()) partFile.delete()

        var lastError: Throwable? = null

        for (candidateUrl in candidates) {
            currentCoroutineContext().ensureActive()
            try {
                val downloaded = attemptDownloadCandidate(
                    candidateUrl = candidateUrl,
                    partFile = partFile,
                    onProgress = onProgress
                )
                validateDownloadedApk(context, downloaded)
                if (finalFile.exists()) finalFile.delete()
                if (!downloaded.renameTo(finalFile)) {
                    downloaded.copyTo(finalFile, overwrite = true)
                    downloaded.delete()
                }
                return@withContext Result.success(finalFile)
            } catch (e: DriveAccessDeniedException) {
                if (partFile.exists()) partFile.delete()
                return@withContext Result.failure(e)
            } catch (e: WrongApkPackageException) {
                if (partFile.exists()) partFile.delete()
                return@withContext Result.failure(e)
            } catch (e: Exception) {
                if (partFile.exists()) partFile.delete()
                Log.w(TAG, "Candidate download failed ($candidateUrl): ${e.message}")
                lastError = e
            }
        }

        Result.failure(
            lastError ?: IllegalStateException("Could not download the APK update. Please check your internet connection or use Open in Browser.")
        )
    }

    private suspend fun attemptDownloadCandidate(
        candidateUrl: String,
        partFile: File,
        onProgress: (progress: Float?, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File {
        val cookies = mutableMapOf<String, String>()
        var (conn, resolvedUrl) = openWithRedirects(candidateUrl, cookies)

        try {
            val statusCode = conn.responseCode
            if (statusCode !in 200..299) {
                throw IllegalStateException("Server returned HTTP $statusCode while fetching APK.")
            }

            val contentType = conn.contentType
            val firstBuffer = ByteArray(16 * 1024)
            var input: InputStream = conn.inputStream
            val firstRead = readChunk(input, firstBuffer)

            if (firstRead <= 0) {
                throw IllegalStateException("Download returned an empty file.")
            }

            if (AppUpdateUrlHelper.isLikelyHtml(firstBuffer, firstRead, contentType)) {
                val html = readRemainingAsString(firstBuffer, firstRead, input)
                conn.disconnect()

                if (AppUpdateUrlHelper.isDriveAccessDeniedHtml(html)) {
                    throw DriveAccessDeniedException(
                        "Google Drive requires sign-in or permission. Ask the admin to share the APK link as 'Anyone with the link'."
                    )
                }

                val confirmUrl = AppUpdateUrlHelper.extractDriveConfirmDownloadUrl(html, resolvedUrl)
                    ?: throw IllegalStateException(
                        "Google Drive returned a preview page instead of the APK file. Ensure the file is shared publicly ('Anyone with the link')."
                    )

                val (confirmConn, _) = openWithRedirects(confirmUrl, cookies)
                conn = confirmConn
                val confirmCode = conn.responseCode
                if (confirmCode !in 200..299) {
                    throw IllegalStateException("Google Drive confirmation returned HTTP $confirmCode.")
                }

                input = conn.inputStream
                val secondRead = readChunk(input, firstBuffer)
                if (secondRead <= 0) {
                    throw IllegalStateException("Confirmed download returned an empty response.")
                }
                if (!AppUpdateUrlHelper.isValidApkMagicBytes(firstBuffer, secondRead)) {
                    val maybeHtml = if (AppUpdateUrlHelper.isLikelyHtml(firstBuffer, secondRead, conn.contentType)) {
                        readRemainingAsString(firstBuffer, secondRead, input)
                    } else ""
                    if (maybeHtml.isNotBlank() && AppUpdateUrlHelper.isDriveAccessDeniedHtml(maybeHtml)) {
                        throw DriveAccessDeniedException(
                            "Google Drive requires permission. Ensure the APK link is set to 'Anyone with the link'."
                        )
                    }
                    throw IllegalStateException("Downloaded file is not a valid Android APK package.")
                }

                streamToFile(
                    firstChunk = firstBuffer,
                    firstLen = secondRead,
                    input = input,
                    totalBytes = conn.contentLengthLong,
                    partFile = partFile,
                    onProgress = onProgress
                )
            } else {
                if (!AppUpdateUrlHelper.isValidApkMagicBytes(firstBuffer, firstRead)) {
                    throw IllegalStateException("Downloaded file is not a valid Android APK package.")
                }

                streamToFile(
                    firstChunk = firstBuffer,
                    firstLen = firstRead,
                    input = input,
                    totalBytes = conn.contentLengthLong,
                    partFile = partFile,
                    onProgress = onProgress
                )
            }
            return partFile
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun openWithRedirects(
        startUrl: String,
        cookies: MutableMap<String, String>
    ): Pair<HttpURLConnection, String> = withContext(Dispatchers.IO) {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS + 1) {
            currentCoroutineContext().ensureActive()
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "*/*")
                if (cookies.isNotEmpty()) {
                    setRequestProperty(
                        "Cookie",
                        cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
                    )
                }
            }

            conn.connect()
            collectCookies(conn, cookies)

            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect ($code) missing Location header.")
                }
                currentUrl = URI(currentUrl).resolve(location).toString()
                return@repeat
            }
            return@withContext conn to currentUrl
        }
        throw IllegalStateException("Too many redirects while downloading APK.")
    }

    private fun collectCookies(conn: HttpURLConnection, cookies: MutableMap<String, String>) {
        val headers = conn.headerFields ?: return
        for ((key, values) in headers) {
            if (key != null && key.equals("Set-Cookie", ignoreCase = true)) {
                for (rawCookie in values) {
                    val nameValue = rawCookie.substringBefore(';').trim()
                    val eqIdx = nameValue.indexOf('=')
                    if (eqIdx > 0) {
                        val cName = nameValue.substring(0, eqIdx).trim()
                        val cVal = nameValue.substring(eqIdx + 1).trim()
                        cookies[cName] = cVal
                    }
                }
            }
        }
    }

    private fun readChunk(input: InputStream, buffer: ByteArray): Int {
        var offset = 0
        while (offset < buffer.size) {
            val n = input.read(buffer, offset, buffer.size - offset)
            if (n == -1) break
            offset += n
            // Return as soon as we have at least 64 bytes for magic-byte / HTML detection
            if (offset >= 64) break
        }
        return offset
    }

    private fun readRemainingAsString(
        firstChunk: ByteArray,
        firstLen: Int,
        input: InputStream,
        maxBytes: Int = 512 * 1024
    ): String {
        val out = ByteArrayOutputStream()
        out.write(firstChunk, 0, firstLen)
        val buf = ByteArray(8 * 1024)
        while (out.size() < maxBytes) {
            val n = input.read(buf)
            if (n == -1) break
            val allowed = minOf(n, maxBytes - out.size())
            out.write(buf, 0, allowed)
        }
        return out.toByteArray().toString(StandardCharsets.UTF_8)
    }

    private suspend fun streamToFile(
        firstChunk: ByteArray,
        firstLen: Int,
        input: InputStream,
        totalBytes: Long,
        partFile: File,
        onProgress: (progress: Float?, downloadedBytes: Long, totalBytes: Long) -> Unit
    ) {
        var downloaded = 0L
        var lastEmitMs = 0L

        FileOutputStream(partFile).use { fos ->
            fos.write(firstChunk, 0, firstLen)
            downloaded += firstLen
            onProgress(
                if (totalBytes > 0L) (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null,
                downloaded,
                totalBytes
            )

            val buf = ByteArray(16 * 1024)
            while (true) {
                currentCoroutineContext().ensureActive()
                val n = input.read(buf)
                if (n == -1) break
                fos.write(buf, 0, n)
                downloaded += n

                val now = System.currentTimeMillis()
                if (now - lastEmitMs >= 120L) {
                    lastEmitMs = now
                    val fraction = if (totalBytes > 0L) {
                        (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else null
                    onProgress(fraction, downloaded, totalBytes)
                }
            }
            fos.flush()
        }

        val finalFraction = if (totalBytes > 0L) 1f else null
        onProgress(finalFraction, downloaded, totalBytes)
    }

    private fun validateDownloadedApk(context: Context, apkFile: File) {
        if (!apkFile.exists() || apkFile.length() < 100_000L) {
            throw IllegalStateException("Downloaded APK file is incomplete (${apkFile.length()} bytes).")
        }
        val pm = context.packageManager
        val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
        } ?: throw IllegalStateException("Downloaded file is not a valid Android APK archive.")

        if (archiveInfo.packageName != context.packageName) {
            throw WrongApkPackageException(
                "This APK (${archiveInfo.packageName}) is for a different app. Expected ${context.packageName} (app-release.apk)."
            )
        }
    }

    private class DriveAccessDeniedException(message: String) : IllegalStateException(message)
    private class WrongApkPackageException(message: String) : IllegalStateException(message)
}
