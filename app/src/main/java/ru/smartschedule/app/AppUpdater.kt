package ru.smartschedule.app

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL

internal data class AppUpdate(
    val buildId: String,
    val apkUrl: String,
    val releaseUrl: String
)

internal object AppUpdater {
    private const val REPOSITORY = "claude-agent-foxvuk/smart-school-schedule"
    private const val MANIFEST_URL = "https://github.com/$REPOSITORY/releases/download/latest/update-manifest.json"
    private const val UPDATE_PREFS = "app_update_manifest_cache"
    private const val ETAG_KEY = "manifest_etag"
    private const val BODY_KEY = "manifest_body"

    fun latest(context: Context): AppUpdate? {
        val prefs = context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
        val connection = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SmartSchoolSchedule-Updater")
            prefs.getString(ETAG_KEY, null)?.let { setRequestProperty("If-None-Match", it) }
        }
        try {
            val manifestText = when (connection.responseCode) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> prefs.getString(BODY_KEY, null)
                    ?: error("GitHub returned 304 without a cached update manifest")
                HttpURLConnection.HTTP_OK -> connection.inputStream.bufferedReader().use { it.readText() }.also { body ->
                    prefs.edit()
                        .putString(BODY_KEY, body)
                        .putString(ETAG_KEY, connection.getHeaderField("ETag"))
                        .apply()
                }
                else -> error("GitHub manifest HTTP ${connection.responseCode}")
            }
            val manifest = JSONObject(manifestText)
            val buildId = manifest.optString("buildId")
                .takeIf { it.matches(Regex("[0-9a-fA-F]{7,40}")) }
                ?: return null
            if (buildId.equals(BuildConfig.UPDATE_BUILD_ID, ignoreCase = true)) return null
            val asset = manifest.optString("apkAsset")
            if (asset != "app-release.apk") return null
            val apkUrl = "https://github.com/$REPOSITORY/releases/download/latest/$asset"
            return AppUpdate(
                buildId = buildId,
                apkUrl = apkUrl,
                releaseUrl = "https://github.com/$REPOSITORY/releases/tag/latest"
            )
        } finally {
            connection.disconnect()
        }
    }

    fun download(context: Context, update: AppUpdate): File {
        val folder = File(context.filesDir, "updates").apply { mkdirs() }
        val target = File(folder, "latest.apk")
        val partial = File(folder, "latest.apk.part")
        val connection = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 45_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "SmartSchoolSchedule-Updater")
            setRequestProperty("Accept", "application/octet-stream")
        }
        try {
            if (connection.responseCode !in 200..299) error("APK download failed: HTTP ${connection.responseCode}")
            connection.inputStream.use { input -> partial.outputStream().use { output -> input.copyTo(output) } }
            check(partial.length() > 1_000_000L) { "Downloaded APK is unexpectedly small" }
            if (target.exists()) target.delete()
            check(partial.renameTo(target)) { "Could not finalize downloaded APK" }
            File(folder, "latest.apk.commit").writeText(update.buildId)
            return target
        } finally {
            connection.disconnect()
            partial.delete()
        }
    }

    fun install(context: Context, apk: File) {
        require(apk.isFile && apk.length() > 0L) { "Update APK is missing or empty" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                installWithPackageInstaller(context, apk)
                return
            } catch (error: Exception) {
                AppLogger.warn("Updater", "Silent PackageInstaller path unavailable; falling back to system installer", error)
            }
        }
        openSystemInstaller(context, apk)
    }

    private fun installWithPackageInstaller(context: Context, apk: File) {
        val packageInstaller = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sessionId = packageInstaller.createSession(params)
        try {
            packageInstaller.openSession(sessionId).use { session ->
                FileInputStream(apk).use { input ->
                    session.openWrite("base.apk", 0L, apk.length()).use { output ->
                        input.copyTo(output)
                        session.fsync(output)
                    }
                }
                val statusIntent = Intent(context, AppInstallStatusReceiver::class.java)
                    .setAction(AppInstallStatusReceiver.ACTION_INSTALL_STATUS)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                )
                val statusPendingIntent = PendingIntent.getBroadcast(
                    context,
                    System.nanoTime().toInt(),
                    statusIntent,
                    flags
                )
                session.commit(statusPendingIntent.intentSender)
            }
            AppLogger.info("Updater", "PackageInstaller update session committed")
        } catch (error: Exception) {
            runCatching { packageInstaller.abandonSession(sessionId) }
            throw error
        }
    }

    internal fun openSystemInstaller(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        val intent = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    internal fun cachedApk(context: Context) = File(File(context.filesDir, "updates"), "latest.apk")

    internal fun hasCachedApk(context: Context, buildId: String): Boolean {
        val apk = cachedApk(context)
        val stamp = File(apk.parentFile, "latest.apk.commit")
        return apk.exists() && apk.length() > 1_000_000L && stamp.exists() && stamp.readText() == buildId
    }
}

