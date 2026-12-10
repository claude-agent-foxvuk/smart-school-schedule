package ru.smartschedule.app

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.io.OutputStream
import java.nio.charset.StandardCharsets

class MainActivity : ComponentActivity() {
    private var pendingBackupJson: String? = null
    private var importedBackup by mutableStateOf<String?>(null)
    private var isAppInForeground by mutableStateOf(false)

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
        } catch (error: Exception) {
            AppLogger.error("Backup", "Export failed", error)
            Toast.makeText(this, "Не удалось сохранить резервную копию", Toast.LENGTH_LONG).show()
        } finally {
            pendingBackupJson = null
        }
    }

    private val exportLogsLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        try {
            val contents = AppLogger.exportText(this)
            contentResolver.openOutputStream(uri)?.bufferedWriter(StandardCharsets.UTF_8)?.use { it.write(contents) }
                ?: error("Не удалось открыть файл журнала")
            Toast.makeText(this, "Диагностический лог сохранён", Toast.LENGTH_SHORT).show()
        } catch (error: Exception) {
            AppLogger.error("Diagnostics", "Log export failed", error)
            Toast.makeText(this, "Не удалось сохранить лог: ${error.message}", Toast.LENGTH_LONG).show()
        }
    }

    private val openBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        try {
            importedBackup = contentResolver.openInputStream(uri)?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }
                ?: error("Не удалось прочитать файл")
        } catch (error: Exception) {
            AppLogger.error("Backup", "Import file read failed", error)
            Toast.makeText(this, "Не удалось прочитать файл резервной копии", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        AppLogger.info("MainActivity", "onResume")
        isAppInForeground = true
    }

    override fun onPause() {
        AppLogger.info("MainActivity", "onPause")
        isAppInForeground = false
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLogger.info("MainActivity", "onCreate")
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
                    isAppInForeground = isAppInForeground,
                    onImportConsumed = { importedBackup = null },
                    onExport = { json ->
                        pendingBackupJson = json
                        createBackupLauncher.launch("smart-school-schedule-backup.json")
                    },
                    onImport = {
                        openBackupLauncher.launch(arrayOf("application/json", "text/*"))
                    },
                    onExportLogs = {
                        exportLogsLauncher.launch("smart-school-schedule-diagnostics.txt")
                    }
                )
            }
        }
    }
}
