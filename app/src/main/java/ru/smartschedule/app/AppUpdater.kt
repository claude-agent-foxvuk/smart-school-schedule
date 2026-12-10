package ru.smartschedule.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.annotation.Keep
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

internal data class AppUpdate(
    val buildId: String,
    val apkUrl: String,
    val releaseUrl: String
)

internal object AppUpdater {
    private const val REPOSITORY = "claude-agent-foxvuk/smart-school-schedule"
    private const val CHANNEL_ID = "mandatory_app_updates"
    private const val WORK_NAME = "mandatory_app_update_check"
    private const val API_URL = "https://api.github.com/repos/$REPOSITORY/releases/tags/latest"

    fun schedule(context: Context) {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val periodic = PeriodicWorkRequestBuilder<UpdateWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, periodic
        )
    }

    fun latest(): AppUpdate? {
        val connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "SmartSchoolSchedule-Updater")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) error("GitHub HTTP ${connection.responseCode}")
            val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val body = release.optString("body")
            val releaseCommit = Regex("(?i)(?:commit\\s+`?)([0-9a-f]{7,40})").find(body)?.groupValues?.get(1)
                ?: release.optString("target_commitish").takeIf { it.matches(Regex("[0-9a-fA-F]{7,40}")) }
                ?: return null
            if (releaseCommit.equals(BuildConfig.UPDATE_BUILD_ID, ignoreCase = true)) return null
            val asset = release.optJSONArray("assets") ?: return null
            val apkUrl = (0 until asset.length()).asSequence()
                .map { asset.optJSONObject(it) }
                .filterNotNull()
                .firstOrNull { it.optString("name") == "app-release.apk" }
                ?.optString("browser_download_url")
                ?.takeIf { it.startsWith("https://") }
                ?: return null
            return AppUpdate(releaseCommit, apkUrl, release.optString("html_url"))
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

    internal fun postUpdateNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Обязательные обновления", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context, 712, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Доступно обязательное обновление")
            .setContentText("Нажмите, чтобы установить новую версию расписания")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        if (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(context).notify(712, notification)
        }
    }

    internal fun cachedApk(context: Context) = File(File(context.filesDir, "updates"), "latest.apk")

    internal fun hasCachedApk(context: Context, buildId: String): Boolean {
        val apk = cachedApk(context)
        val stamp = File(apk.parentFile, "latest.apk.commit")
        return apk.exists() && apk.length() > 1_000_000L && stamp.exists() && stamp.readText() == buildId
    }
}

@Keep
internal class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val update = AppUpdater.latest() ?: return Result.success()
        AppUpdater.download(applicationContext, update)
        AppUpdater.postUpdateNotification(applicationContext)
        Result.success()
    } catch (_: Exception) {
        if (runAttemptCount < 3) Result.retry() else Result.success()
    }
}
