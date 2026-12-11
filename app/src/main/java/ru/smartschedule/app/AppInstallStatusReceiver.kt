package ru.smartschedule.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build

internal class AppInstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_STATUS) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_SUCCESS -> {
                AppLogger.info("Updater", "PackageInstaller update completed successfully")
            }
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT) as? Intent
                }
                if (confirmation != null) {
                    AppLogger.warn("Updater", "Android requires confirmation for this update")
                    confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(confirmation) }
                        .onFailure { AppLogger.error("Updater", "Could not show Android update confirmation", it) }
                } else {
                    AppLogger.error("Updater", "Android requested confirmation but supplied no intent")
                }
            }
            else -> {
                val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                AppLogger.error("Updater", "PackageInstaller update failed with status $status: $message")
                val apk = AppUpdater.cachedApk(context)
                if (apk.isFile) {
                    runCatching { AppUpdater.openSystemInstaller(context, apk) }
                        .onFailure { AppLogger.error("Updater", "System installer fallback also failed", it) }
                }
            }
        }
    }

    companion object {
        const val ACTION_INSTALL_STATUS = "ru.smartschedule.app.action.INSTALL_STATUS"
    }
}
