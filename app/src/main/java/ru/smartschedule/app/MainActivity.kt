package ru.smartschedule.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.io.OutputStream
import java.nio.charset.StandardCharsets

class MainActivity : ComponentActivity() {
    private var pendingBackupJson: String? = null
    private var importedBackup by mutableStateOf<String?>(null)
    private var resumeToken by mutableIntStateOf(0)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val createBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        try {
            val contents = pendingBackupJson ?: return@registerForActivityResult
            contentResolver.openOutputStream(uri)?.use { output: OutputStream ->
                output.write(contents.toByteArray(StandardCharsets.UTF_8))
            } ?: error("Не удалось открыть файл для записи")
            Toast.makeText(this, "Резервная копия сохранена", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось сохранить резервную копию", Toast.LENGTH_LONG).show()
        } finally {
            pendingBackupJson = null
        }
    }

    private val openBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        try {
            importedBackup = contentResolver.openInputStream(uri)?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }
                ?: error("Не удалось прочитать файл")
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось прочитать файл резервной копии", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        resumeToken++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            try {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } catch (_: Exception) {
                // Notification permission is optional; never let its dialog prevent app startup.
            }
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT

        setContent {
            ScheduleTheme {
                val dark = androidx.compose.foundation.isSystemInDarkTheme()
                androidx.compose.runtime.SideEffect {
                    WindowInsetsControllerCompat(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
                ScheduleRoot(
                    importedBackupJson = importedBackup,
                    resumeToken = resumeToken,
                    onImportConsumed = { importedBackup = null },
                    onExport = { json ->
                        pendingBackupJson = json
                        createBackupLauncher.launch("smart-school-schedule-backup.json")
                    },
                    onImport = {
                        openBackupLauncher.launch(arrayOf("application/json", "text/*"))
                    }
                )
            }
        }
    }
}
