package ru.smartschedule.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.sin

private enum class Mood { LESSON, FREEDOM, BREAK, ALARM, CRITICAL, BEFORE, DONE, OFF, SUNDAY }
private enum class Screen { HOME, GAMES, NEURAL, SETTINGS }
private data class LessonAt(val index: Int, val lesson: Lesson, val slot: BellSlot)
private data class Highlights(val active: Int? = null, val next: Int? = null)
private data class HeroState(
    val mood: Mood,
    val title: String,
    val detail: String,
    val timer: String,
    val timerCaption: String,
    val progress: Float,
    val current: LessonAt? = null,
    val next: LessonAt? = null,
    val warning: String? = null,
    val elapsedMinutes: Int = 0,
    val durationMinutes: Int = 0
)
private data class HeroPalette(val container: Color, val onContainer: Color, val accent: Color)

private val HeroDateFormatter = DateTimeFormatter.ofPattern("d MMMM", Locale("ru"))
private val HeaderDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru"))

private fun twoDigits(value: Int): String = if (value < 10) "0$value" else value.toString()

@Composable
internal fun ScheduleTheme(content: @Composable () -> Unit) {
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFFD0BCFF), onPrimary = Color(0xFF381E72),
            primaryContainer = Color(0xFF4F378B), onPrimaryContainer = Color(0xFFEADDFF),
            secondary = Color(0xFF83DDBD), onSecondary = Color(0xFF00382A),
            secondaryContainer = Color(0xFF1D5140), onSecondaryContainer = Color(0xFFB9F1D8),
            tertiary = Color(0xFFFFA9E9), onTertiary = Color(0xFF56104F),
            tertiaryContainer = Color(0xFF702B68), onTertiaryContainer = Color(0xFFFFD7F2),
            error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
            background = Color(0xFF12101A), onBackground = Color(0xFFE9E0F2),
            surface = Color(0xFF17141F), onSurface = Color(0xFFE9E0F2),
            surfaceVariant = Color(0xFF302B39), onSurfaceVariant = Color(0xFFD0C4D8),
            outline = Color(0xFF9A8FA2), outlineVariant = Color(0xFF4B4353)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF6750A4), onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEADDFF), onPrimaryContainer = Color(0xFF21005D),
            secondary = Color(0xFF176B52), onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFB7F1D8), onSecondaryContainer = Color(0xFF002114),
            tertiary = Color(0xFF9A277B), onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFD7F2), onTertiaryContainer = Color(0xFF390038),
            error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
            background = Color(0xFFFCF8FF), onBackground = Color(0xFF1D1A24),
            surface = Color(0xFFFCF8FF), onSurface = Color(0xFF1D1A24),
            surfaceVariant = Color(0xFFE9E0EE), onSurfaceVariant = Color(0xFF4B4452),
            outline = Color(0xFF7D7484), outlineVariant = Color(0xFFCDC4D4)
        )
    }
    val base = MaterialTheme.typography
    val typography = androidx.compose.material3.Typography(
        displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-3).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold)
    )
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

private fun currentDayIndex(date: LocalDate = LocalDate.now()): Int = date.dayOfWeek.value - 1

private fun effectiveDay(data: ScheduleData, day: Int): List<Lesson> {
    val base = data.baseSchedule.getOrNull(day) ?: List(7) { Lesson() }
    val changes = data.overrides[day].orEmpty()
    return (0..6).map { slot ->
        if (!changes.containsKey(slot)) base.getOrNull(slot) ?: Lesson()
        else changes[slot] ?: Lesson()
    }
}

private fun scheduledLessons(data: ScheduleData, day: Int): List<LessonAt> {
    if (day !in 0..5) return emptyList()
    return effectiveDay(data, day).mapIndexedNotNull { index, lesson ->
        if (lesson.subject.isBlank()) null else LessonAt(index, lesson, Timetable.slots[index])
    }
}

private fun highlights(data: ScheduleData, day: Int, nowMillis: Long): Highlights {
    if (day !in 0..5 || day != currentDayIndex()) return Highlights()
    val now = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), ZoneId.systemDefault())
    val minute = now.hour * 60 + now.minute + now.second / 60.0
    val lessons = scheduledLessons(data, day)
    val active = lessons.firstOrNull { minute >= it.slot.start && minute < it.slot.end }
    val next = if (active == null) lessons.firstOrNull { it.slot.start > minute } else null
    return Highlights(active?.index, next?.index)
}

private fun computeHero(data: ScheduleData, nowMillis: Long): HeroState {
    val now = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), ZoneId.systemDefault())
    val day = now.dayOfWeek.value - 1
    if (day == 6) {
        val nextMonday = data.baseSchedule.firstOrNull()?.mapIndexedNotNull { index, lesson ->
            if (lesson.subject.isBlank()) null else LessonAt(index, lesson, Timetable.slots[index])
        }?.firstOrNull()
        return HeroState(Mood.SUNDAY, "Воскресенье", "День для отдыха и перезагрузки.", "-", "никаких звонков", 0f, next = nextMonday)
    }

    val minute = now.hour * 60.0 + now.minute + now.second / 60.0 + now.nano / 60_000_000_000.0
    val lessons = scheduledLessons(data, day)
    val active = lessons.firstOrNull { minute >= it.slot.start && minute < it.slot.end }
    val previous = lessons.lastOrNull { it.slot.end <= minute }
    val next = lessons.firstOrNull { it.slot.start > minute }
    fun timer(target: Int): String {
        val seconds = ceil((target - minute) * 60.0).toInt().coerceAtLeast(0)
        return "${twoDigits(seconds / 60)}:${twoDigits(seconds % 60)}"
    }

    if (active != null) {
        val seconds = ceil((active.slot.end - minute) * 60).toInt().coerceAtLeast(0)
        return HeroState(
            mood = if (seconds <= 300) Mood.FREEDOM else Mood.LESSON,
            title = "${active.index + 1} урок",
            detail = active.lesson.subject,
            timer = timer(active.slot.end),
            timerCaption = when {
                seconds <= 60 -> "Последняя минута"
                seconds <= 300 -> "Финишная прямая"
                else -> "до звонка"
            },
            progress = ((minute - active.slot.start) / (active.slot.end - active.slot.start)).toFloat().coerceIn(0f, 1f),
            current = active,
            next = lessons.firstOrNull { it.slot.start > active.slot.start },
            warning = if (seconds <= 300) "ПОЧТИ СВОБОДА" else null,
            elapsedMinutes = (minute - active.slot.start).toInt(),
            durationMinutes = active.slot.end - active.slot.start
        )
    }

    if (next != null) {
        val isBreak = previous != null
        val seconds = ceil((next.slot.start - minute) * 60).toInt().coerceAtLeast(0)
        val duration = if (isBreak) (next.slot.start - previous!!.slot.end).coerceAtLeast(1) else 0
        val elapsed = if (isBreak) (minute - previous!!.slot.end).coerceAtLeast(0.0) else 0.0
        val mood = when {
            !isBreak -> Mood.BEFORE
            seconds <= 60 -> Mood.CRITICAL
            seconds <= 120 -> Mood.ALARM
            else -> Mood.BREAK
        }
        return HeroState(
            mood = mood,
            title = if (isBreak) "Перемена" else "До первого урока",
            detail = if (isBreak) "Пауза · $duration минут" else "Первый урок начнётся в ${next.slot.startText}",
            timer = timer(next.slot.start),
            timerCaption = when (mood) {
                Mood.CRITICAL -> "Звонок вот-вот"
                Mood.ALARM -> "Пора двигаться"
                else -> if (isBreak) "до конца перемены" else "до первого звонка"
            },
            progress = if (isBreak) (elapsed / duration).toFloat().coerceIn(0f, 1f) else 0f,
            next = next,
            warning = when (mood) {
                Mood.CRITICAL -> "ЗВОНОК СЕЙЧАС БУДЕТ"
                Mood.ALARM -> "БЕГОМ В КАБИНЕТ ${next.lesson.room.ifBlank { "?" }}"
                else -> null
            },
            elapsedMinutes = elapsed.toInt(),
            durationMinutes = duration
        )
    }

    return if (previous != null) {
        HeroState(Mood.DONE, "На сегодня всё", "Уроки закончились. Можно выдыхать.", "-", "отличного отдыха", 1f, current = previous)
    } else {
        HeroState(Mood.OFF, "Пустой день", "Добавь уроки в настройках или выбери пресет.", "-", "", 0f)
    }
}

private fun paletteFor(mood: Mood, scheme: androidx.compose.material3.ColorScheme): HeroPalette = when (mood) {
    Mood.LESSON, Mood.BEFORE -> HeroPalette(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primary)
    Mood.FREEDOM, Mood.SUNDAY -> HeroPalette(scheme.tertiaryContainer, scheme.onTertiaryContainer, scheme.tertiary)
    Mood.BREAK -> HeroPalette(scheme.secondaryContainer, scheme.onSecondaryContainer, scheme.secondary)
    Mood.ALARM, Mood.CRITICAL -> HeroPalette(scheme.errorContainer, scheme.onErrorContainer, scheme.error)
    Mood.DONE -> HeroPalette(scheme.surfaceVariant, scheme.onSurfaceVariant, scheme.secondary)
    Mood.OFF -> HeroPalette(scheme.surface, scheme.onSurface, scheme.primary)
}

@Composable
private fun ParticleBackdrop(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val motion = rememberInfiniteTransition(label = "ambient-particle-field")
    val drift by motion.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
        label = "particle-drift"
    )
    val breathe by motion.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "particle-breathe"
    )
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val palette = listOf(colors.primary, colors.secondary, colors.tertiary)
        for (index in 0 until 24) {
            val baseX = ((index * 73 + 29) % 101) / 100f * w
            val baseY = ((index * 47 + 13) % 97) / 100f * h
            val phase = drift * (0.35f + index % 4 * 0.11f) + index * 1.73f
            val x = baseX + sin(phase) * 8f * density
            val y = baseY + sin(phase * 0.72f + breathe) * 12f * density
            val pulse = 0.5f + 0.5f * sin(breathe + index * 1.31f)
            val radius = (1.1f + pulse * 1.5f) * density
            val tint = palette[index % palette.size]
            val center = Offset(x, y)
            drawCircle(tint.copy(alpha = 0.035f + pulse * 0.035f), radius * 3.2f, center)
            drawCircle(tint.copy(alpha = 0.07f + pulse * 0.08f), radius, center)
            if (index % 4 == 0) {
                val tail = Offset(x - sin(phase) * radius * 2.5f, y + sin(phase + 1f) * radius * 1.8f)
                drawLine(tint.copy(alpha = 0.055f), tail, center, strokeWidth = radius * 0.55f)
                drawCircle(colors.tertiary.copy(alpha = 0.11f), radius * 0.36f, tail)
            }
        }
    }
}

@Composable
internal fun ScheduleRoot(
    importedBackupJson: String?,
    isAppInForeground: Boolean,
    onImportConsumed: () -> Unit,
    onExport: (String) -> Unit,
    onImport: () -> Unit,
    onExportLogs: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    var data by remember { mutableStateOf<ScheduleData?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loadAttempt by remember { mutableIntStateOf(0) }
    var showImportPrompt by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<ScheduleData?>(null) }
    var updateCheckComplete by remember { mutableStateOf(false) }
    var initialCheckComplete by remember { mutableStateOf(false) }
    var requiredUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    var updateDownloaded by remember { mutableStateOf(false) }
    var updateWorking by remember { mutableStateOf(false) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var installerLaunched by remember { mutableStateOf(false) }
    var updateRetrySignal by remember { mutableIntStateOf(0) }
    var screen by remember { mutableStateOf(Screen.HOME) }
    var neuralDevMode by remember { mutableStateOf(false) }
    var neuralChatState by remember { mutableStateOf(NeuralPreviewState(listOf(NeuralPreviewChat(1L, "Новый чат")))) }
    var selectedDay by remember { mutableIntStateOf(currentDayIndex().coerceIn(0, 5)) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val writeQueue = remember(context, scope) {
        ScheduleWriteQueue(
            scope = scope,
            writer = { snapshot -> ScheduleCodec.save(context, snapshot) },
            onError = { error ->
                AppLogger.error("Schedule", "Persist failed", error)
                scope.launch { snackbar.showSnackbar("Не удалось сохранить расписание: ${error.message ?: "ошибка записи"}") }
            }
        )
    }

    fun persist(next: ScheduleData) {
        data = next
        writeQueue.submit(next)
    }
    fun announce(message: String) { scope.launch { snackbar.showSnackbar(message) } }
    fun requestImport() { showImportPrompt = true }
    fun startFreshSchedule() {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { ScheduleCodec.clear(context) }
                val fresh = ScheduleCodec.emptyData()
                data = fresh
                loadError = null
                writeQueue.submit(fresh)
                snackbar.showSnackbar("Создано пустое расписание")
            } catch (error: Exception) {
                loadError = error.message ?: "Не удалось создать пустое расписание"
            }
        }
    }
    fun exportSchedule(schedule: ScheduleData) {
        scope.launch {
            val json = withContext(Dispatchers.IO) { ScheduleCodec.encode(schedule) }
            onExport(json)
        }
    }
    fun launchInstaller() {
        try {
            AppLogger.info("Updater", "Launching Android package installer")
            AppUpdater.install(context, AppUpdater.cachedApk(context))
        } catch (error: Exception) {
            AppLogger.error("Updater", "Could not open package installer", error)
            updateError = error.message ?: "Не удалось открыть системный установщик"
        }
    }
    fun openInstallPermissionSafely() {
        try {
            AppUpdater.openInstallPermission(context)
        } catch (error: Exception) {
            AppLogger.error("Updater", "Could not open install permission settings", error)
            updateError = error.message ?: "Не удалось открыть настройки установки"
        }
    }

    LaunchedEffect(context, isAppInForeground, updateRetrySignal) {
        if (!isAppInForeground) return@LaunchedEffect
        while (true) {
            updateCheckComplete = false
            updateError = null
            AppLogger.info("Updater", "Foreground release check started")
            try {
                val found = withContext(Dispatchers.IO) { AppUpdater.latest(context) }
                AppLogger.info("Updater", if (found == null) "Installed build is current" else "New build ${found.buildId} found")
                requiredUpdate = found
                if (found == null) {
                    updateDownloaded = false
                } else {
                    updateDownloaded = AppUpdater.hasCachedApk(context, found.buildId)
                    if (!updateDownloaded) {
                        updateWorking = true
                        try {
                            withContext(Dispatchers.IO) { AppUpdater.download(context, found) }
                            AppLogger.info("Updater", "APK download completed")
                            updateDownloaded = true
                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            AppLogger.error("Updater", "APK download failed", error)
                            updateError = error.message ?: "Не удалось скачать APK"
                        } finally {
                            updateWorking = false
                        }
                    }
                }
                initialCheckComplete = true
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppLogger.error("Updater", "Release check failed", error)
                updateError = error.message ?: "Не удалось проверить обновление"
                initialCheckComplete = true
            } finally {
                updateCheckComplete = true
            }
            delay(10_000)
        }
    }

    LaunchedEffect(requiredUpdate?.buildId) { installerLaunched = false }

    LaunchedEffect(requiredUpdate, updateDownloaded, updateCheckComplete, isAppInForeground) {
        if (isAppInForeground && updateCheckComplete && requiredUpdate != null && updateDownloaded &&
            AppUpdater.canInstallPackages(context) && !installerLaunched
        ) {
            installerLaunched = true
            launchInstaller()
        }
    }

    LaunchedEffect(context, loadAttempt) {
        data = null
        loadError = null
        try {
            data = withContext(Dispatchers.IO) { ScheduleCodec.load(context) }
        } catch (error: Exception) {
            AppLogger.error("Schedule", "Failed to load saved schedule", error)
            loadError = error.message ?: "Не удалось прочитать сохранённое расписание"
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val current = data
            val week = ScheduleCodec.currentWeekId()
            if (current != null && current.overrideWeekId != week) {
                persist(current.copy(overrideWeekId = week, overrides = emptyMap()))
                snackbar.showSnackbar("Новая неделя - замены сброшены")
            }
            delay(60_000)
        }
    }
    LaunchedEffect(importedBackupJson) {
        val payload = importedBackupJson ?: return@LaunchedEffect
        try {
            pendingImport = withContext(Dispatchers.IO) { ScheduleCodec.decodeBackup(payload) }
        } catch (error: Exception) {
            snackbar.showSnackbar(error.message ?: "Не удалось импортировать файл")
        } finally {
            onImportConsumed()
        }
    }
    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }
    BackHandler(enabled = !initialCheckComplete || requiredUpdate != null) { }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.background,
                MaterialTheme.colorScheme.surfaceContainerLow
            )))
            .safeDrawingPadding()
    ) {
        ParticleBackdrop(Modifier.fillMaxSize())
        val currentData = data
        if (currentData == null) {
            val failure = loadError
            if (failure == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                ScheduleLoadErrorScreen(
                    message = failure,
                    onRetry = { loadAttempt++ },
                    onStartFresh = ::startFreshSchedule
                )
            }
        } else {
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 7 } + fadeIn()) togetherWith
                        (slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 7 } + fadeOut())
                },
                label = "main-settings-navigation"
            ) { target ->
                when (target) {
                    Screen.HOME -> HomeScreen(
                        data = currentData,
                        selectedDay = selectedDay,
                        onSelectDay = { selectedDay = it },
                        onSettings = { screen = Screen.SETTINGS; selectedDay = currentDayIndex().coerceIn(0, 5) },
                        onExport = { exportSchedule(currentData) },
                        onImport = ::requestImport,
                        onNavigate = { destination ->
                            if (destination == Screen.SETTINGS) selectedDay = currentDayIndex().coerceIn(0, 5)
                            screen = destination
                        }
                    )
                    Screen.GAMES -> Column(Modifier.fillMaxSize()) {
                        GamesScreen(Modifier.weight(1f))
                        AppNavigationBar(Screen.GAMES) { destination ->
                            if (destination == Screen.SETTINGS) selectedDay = currentDayIndex().coerceIn(0, 5)
                            screen = destination
                        }
                    }
                    Screen.NEURAL -> Column(Modifier.fillMaxSize()) {
                        NeuralNetworkScreen(
                            modifier = Modifier.weight(1f),
                            developerMode = neuralDevMode,
                            chatState = neuralChatState,
                            onChatStateChange = { neuralChatState = it },
                            onDeveloperModeEnabled = { neuralDevMode = true }
                        )
                        AppNavigationBar(Screen.NEURAL, developerMode = neuralDevMode) { destination ->
                            if (destination == Screen.SETTINGS) selectedDay = currentDayIndex().coerceIn(0, 5)
                            screen = destination
                        }
                    }
                    Screen.SETTINGS -> SettingsScreen(
                        data = currentData,
                        initialDay = selectedDay,
                        onBack = { screen = Screen.HOME },
                        onNavigate = { destination ->
                            if (destination == Screen.SETTINGS) selectedDay = currentDayIndex().coerceIn(0, 5)
                            screen = destination
                        },
                        onExport = { exportSchedule(currentData) },
                        onImport = ::requestImport,
                        onExportLogs = onExportLogs,
                        onSave = { persist(it) },
                        onMessage = ::announce
                    )
                }
            }
        }
        if (showImportPrompt) {
            AlertDialog(
                onDismissRequest = { showImportPrompt = false },
                title = { Text("Импорт резервной копии?", color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    Text(
                        "Выбери JSON-файл. Сначала мы его проверим; текущее расписание не изменится без отдельного подтверждения.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showImportPrompt = false; onImport() }) {
                        Text("Выбрать файл", color = MaterialTheme.colorScheme.primary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showImportPrompt = false }) {
                        Text("Отмена", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }
        pendingImport?.let { candidate ->
            AlertDialog(
                onDismissRequest = { pendingImport = null },
                title = { Text("Заменить сохранённое расписание?", color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    Text(
                        "Импорт заменит обычное расписание, изменения текущей недели и сохранённые пресеты. Это действие нельзя отменить.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingImport = null
                        persist(candidate)
                        announce("Резервная копия импортирована")
                    }) {
                        Text("Заменить", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingImport = null }) {
                        Text("Не импортировать", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 8.dp))
        if (!initialCheckComplete) {
            MandatoryUpdateGate(checking = true, onInstall = {}, onPermission = {}, onRetry = {})
        } else if (requiredUpdate != null) {
            MandatoryUpdateGate(
                checking = false,
                buildId = requiredUpdate!!.buildId,
                downloaded = updateDownloaded,
                working = updateWorking,
                error = updateError,
                canInstall = AppUpdater.canInstallPackages(context),
                onInstall = ::launchInstaller,
                onPermission = ::openInstallPermissionSafely,
                onRetry = { updateRetrySignal++ }
            )
        }
    }
}

@Composable
private fun MandatoryUpdateGate(
    checking: Boolean,
    buildId: String = "",
    downloaded: Boolean = false,
    working: Boolean = false,
    error: String? = null,
    canInstall: Boolean = false,
    onInstall: () -> Unit,
    onPermission: () -> Unit,
    onRetry: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
        ) {
            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(if (checking) "Проверка обновления" else "Нужно обновить приложение", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    if (checking) "Проверяем последний выпуск в GitHub. Это займёт несколько секунд."
                    else "Для продолжения установите обязательное обновление ${buildId.take(10)}. Версия приложения остаётся 1.0.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (checking || working) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (!checking && !downloaded) {
                    Text(error ?: "Загружаем APK из GitHub…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text("Повторить загрузку") }
                } else if (!checking && downloaded && !canInstall) {
                    Text("Разрешите этому приложению устанавливать обновления. Это системное разрешение Android.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onPermission, modifier = Modifier.fillMaxWidth()) { Text("Разрешить установку") }
                } else if (!checking && downloaded) {
                    if (!error.isNullOrBlank()) Text("Не удалось запустить установщик: $error", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    Text("APK загружен. Android покажет системное подтверждение установки.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onInstall, modifier = Modifier.fillMaxWidth()) { Text("Установить обновление") }
                }
            }
        }
    }
}

@Composable
private fun ScheduleLoadErrorScreen(message: String, onRetry: () -> Unit, onStartFresh: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        ) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Не удалось загрузить расписание", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onErrorContainer)
                Text(
                    "Сохранённые данные не удалены. Подробности: $message",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRetry, modifier = Modifier.weight(1f)) {
                        Text("Повторить", color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                    Button(onClick = onStartFresh, modifier = Modifier.weight(1f)) {
                        Text("Начать заново", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveHeroCard(data: ScheduleData) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val hero by remember(data) { derivedStateOf { computeHero(data, nowMillis) } }
    HeroCard(hero, nowMillis)
}

@Composable
private fun DayLessonSection(data: ScheduleData, day: Int, lessons: List<LessonAt>, onSettings: () -> Unit) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(day) {
        if (day == currentDayIndex()) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(15_000)
            }
        }
    }
    val currentHighlights by remember(data, day) { derivedStateOf { highlights(data, day, nowMillis) } }
    if (lessons.isEmpty()) {
        EmptyScheduleCard(onSettings)
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            lessons.forEachIndexed { position, item ->
                if (position > 0) {
                    val gap = item.slot.start - lessons[position - 1].slot.end
                    if (gap > 0) BreakDivider(gap)
                }
                LessonCard(
                    item = item,
                    isCurrent = currentHighlights.active == item.index,
                    isNext = currentHighlights.next == item.index,
                    isReplacement = data.overrides[day]?.containsKey(item.index) == true
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    data: ScheduleData,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onSettings: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onNavigate: (Screen) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        AppHeader(onSettings, onExport, onImport)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, top = 5.dp, end = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            item(key = "hero") { LiveHeroCard(data) }
            item(key = "week-strip") {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    SectionHeading("Твоя неделя", "Выбери день и проверь, что дальше")
                    DaySelector(selectedDay, onSelectDay)
                }
            }
            item(key = "day-content") {
                AnimatedContent(
                    targetState = selectedDay,
                    transitionSpec = {
                        (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { it / 5 } + fadeIn()) togetherWith
                            (slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { -it / 5 } + fadeOut())
                    },
                    label = "weekday-content-transition"
                ) { visibleDay ->
                    val dayLessons = scheduledLessons(data, visibleDay)
                    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(Timetable.dayLong[visibleDay], style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text("Уроки · ${dayLessons.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                                Text("${dayLessons.size}", modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onTertiaryContainer, fontWeight = FontWeight.Bold)
                            }
                        }
                        DayLessonSection(data, visibleDay, dayLessons, onSettings)
                    }
                }
            }
            item(key = "footer") {
                Text("Недельные изменения сбрасываются автоматически в понедельник.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 3.dp, vertical = 3.dp))
            }
        }
        AppNavigationBar(Screen.HOME, onNavigate = onNavigate)
    }
}

private enum class AppGlyph { TODAY, TUNE, GAMEPAD, AI_STARS, BACK, EXPORT, IMPORT, NEXT, CHEVRON_DOWN }

@Composable
private fun AppGlyphIcon(
    glyph: AppGlyph,
    modifier: Modifier = Modifier.size(26.dp),
    tint: Color = MaterialTheme.colorScheme.primary,
    cutout: Color = MaterialTheme.colorScheme.surfaceContainer
) {
    Canvas(modifier) {
        val scale = size.minDimension / 24f
        val strokeWidth = 2.1f * scale
        fun point(x: Float, y: Float) = Offset(x * scale, y * scale)
        fun path(points: List<Offset>) {
            if (points.size < 2) return
            val vector = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(vector, tint, style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(tint, point(x1, y1), point(x2, y2), strokeWidth, cap = StrokeCap.Round)
        }
        when (glyph) {
            AppGlyph.TODAY -> {
                drawRoundRect(tint, point(3.5f, 5f), Size(17f * scale, 16f * scale), CornerRadius(3.2f * scale), style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
                line(3.8f, 9.2f, 20.2f, 9.2f)
                line(8f, 3f, 8f, 7f)
                line(16f, 3f, 16f, 7f)
                listOf(8f to 13f, 12f to 13f, 16f to 13f, 8f to 17f, 12f to 17f).forEach { (x, y) ->
                    drawCircle(tint, 0.85f * scale, point(x, y))
                }
            }
            AppGlyph.TUNE -> {
                line(3.5f, 5f, 20.5f, 5f)
                line(3.5f, 12f, 20.5f, 12f)
                line(3.5f, 19f, 20.5f, 19f)
                listOf(9f to 5f, 15f to 12f, 7f to 19f).forEach { (x, y) ->
                    drawCircle(cutout, 2.5f * scale, point(x, y))
                    drawCircle(tint, 2.5f * scale, point(x, y), style = Stroke(strokeWidth, cap = StrokeCap.Round))
                }
            }
            AppGlyph.GAMEPAD -> {
                drawRoundRect(tint, point(3f, 7f), Size(18f * scale, 11f * scale), CornerRadius(4f * scale), style = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
                line(7.5f, 10f, 7.5f, 15f)
                line(5f, 12.5f, 10f, 12.5f)
                drawCircle(tint, 1.35f * scale, point(15.5f, 11f))
                drawCircle(tint, 1.35f * scale, point(18f, 14f))
            }
            AppGlyph.AI_STARS -> {
                fun sparkle(cx: Float, cy: Float, radius: Float) {
                    val narrow = radius * 0.24f
                    val star = Path().apply {
                        moveTo(cx, cy - radius)
                        lineTo(cx + narrow, cy - narrow)
                        lineTo(cx + radius, cy)
                        lineTo(cx + narrow, cy + narrow)
                        lineTo(cx, cy + radius)
                        lineTo(cx - narrow, cy + narrow)
                        lineTo(cx - radius, cy)
                        lineTo(cx - narrow, cy - narrow)
                        close()
                    }
                    drawPath(star, tint)
                }
                sparkle(10.5f * scale, 12.5f * scale, 6.4f * scale)
                sparkle(18.1f * scale, 5.3f * scale, 2.6f * scale)
                sparkle(5.4f * scale, 19.1f * scale, 1.8f * scale)
            }
            AppGlyph.BACK -> path(listOf(point(19f, 12f), point(5f, 12f), point(11f, 6f), point(5f, 12f), point(11f, 18f)))
            AppGlyph.EXPORT -> {
                path(listOf(point(5f, 15f), point(5f, 19f), point(19f, 19f), point(19f, 15f)))
                path(listOf(point(12f, 16f), point(12f, 4f), point(7.5f, 8.5f)))
                path(listOf(point(12f, 4f), point(16.5f, 8.5f)))
            }
            AppGlyph.IMPORT -> {
                path(listOf(point(5f, 15f), point(5f, 19f), point(19f, 19f), point(19f, 15f)))
                path(listOf(point(12f, 4f), point(12f, 16f), point(7.5f, 11.5f)))
                path(listOf(point(12f, 16f), point(16.5f, 11.5f)))
            }
            AppGlyph.NEXT -> path(listOf(point(4f, 12f), point(19f, 12f), point(13f, 6f), point(19f, 12f), point(13f, 18f)))
            AppGlyph.CHEVRON_DOWN -> path(listOf(point(6f, 9f), point(12f, 15f), point(18f, 9f)))
        }
    }
}

@Composable
private fun AppHeader(onSettings: () -> Unit, onExport: () -> Unit, onImport: () -> Unit) {
    val date = LocalDate.now().format(HeaderDateFormatter)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("ru")) else it.toString() }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 19.dp, topEnd = 12.dp, bottomEnd = 19.dp, bottomStart = 12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                AppGlyphIcon(AppGlyph.TODAY, modifier = Modifier.size(27.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer, cutout = MaterialTheme.colorScheme.primaryContainer)
            }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text("Расписание", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, letterSpacing = (-0.35).sp)
            Text(date, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        HeaderAction(AppGlyph.EXPORT, "Экспорт JSON", onExport)
        HeaderAction(AppGlyph.IMPORT, "Импорт JSON", onImport)
        HeaderAction(AppGlyph.TUNE, "Настройки", onSettings)
    }
}

@Composable
private fun HeaderAction(glyph: AppGlyph, description: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f)),
        modifier = Modifier.padding(horizontal = 2.dp).size(44.dp).semantics { contentDescription = description }
    ) {
        Box(contentAlignment = Alignment.Center) {
            AppGlyphIcon(glyph, modifier = Modifier.size(25.dp), tint = MaterialTheme.colorScheme.primary, cutout = MaterialTheme.colorScheme.surfaceContainerHigh)
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Surface(
            modifier = Modifier.size(width = 5.dp, height = 36.dp),
            shape = RoundedCornerShape(topStart = 5.dp, topEnd = 2.dp, bottomEnd = 5.dp, bottomStart = 2.dp),
            color = MaterialTheme.colorScheme.tertiary
        ) {}
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DaySelector(selectedDay: Int, onSelect: (Int) -> Unit) {
    val today = LocalDate.now()
    val current = currentDayIndex(today)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Timetable.dayShort.forEachIndexed { day, label ->
            val delta = if (current == 6) day + 1 else day - current
            val date = today.plusDays(delta.toLong())
            val isSelected = selectedDay == day
            val chipCorner by animateDpAsState(
                targetValue = if (isSelected) 21.dp else 15.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                label = "day-chip-corner-$day"
            )
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(day) },
                label = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, color = if (selectedDay == day) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface)
                        Text("%02d.%02d".format(Locale.US, date.dayOfMonth, date.monthValue), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                shape = RoundedCornerShape(topStart = chipCorner, topEnd = 12.dp, bottomEnd = chipCorner, bottomStart = 12.dp),
                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            )
        }
    }
}

@Composable
private fun HeroCard(state: HeroState, nowMillis: Long) {
    val scheme = MaterialTheme.colorScheme
    val todayLabel = remember(LocalDate.now()) { LocalDate.now().format(HeroDateFormatter) }
    val palette = paletteFor(state.mood, scheme)
    val isUrgent = state.mood == Mood.ALARM || state.mood == Mood.CRITICAL
    val container = palette.container
    val corner = if (isUrgent) 38.dp else 28.dp
    val shape = RoundedCornerShape(topStart = corner, topEnd = 22.dp, bottomEnd = corner, bottomStart = 22.dp)
    val infinite = rememberInfiniteTransition(label = "countdown-pulse")
    val pulse by infinite.animateFloat(
        1f,
        1.045f,
        infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val secondsLeft = remember(state.timer) {
        state.timer.split(':').takeIf { it.size == 2 }?.let { (minutes, seconds) ->
            (minutes.toIntOrNull() ?: 0) * 60 + (seconds.toIntOrNull() ?: 0)
        } ?: Int.MAX_VALUE
    }
    val shouldPulse = state.mood == Mood.FREEDOM || isUrgent
    val scale by animateFloatAsState(if (shouldPulse) pulse else 1f, spring(dampingRatio = 0.65f), label = "countdown-scale")
    val shake = if (state.mood == Mood.CRITICAL && secondsLeft in 1..30) (sin(nowMillis / 44.0) * 3.5).toFloat() else 0f
    var showElapsed by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(state.progress, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow), label = "lesson-progress")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = container,
        contentColor = palette.onContainer,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.24f)),
        shadowElevation = 3.dp
    ) {
        Box(Modifier.background(Brush.linearGradient(listOf(container, palette.accent.copy(alpha = 0.14f), container)))) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("СЕЙЧАС", style = MaterialTheme.typography.labelLarge, color = palette.onContainer.copy(alpha = 0.74f), letterSpacing = 1.4.sp)
                    Text(todayLabel, style = MaterialTheme.typography.labelMedium, color = palette.onContainer.copy(alpha = 0.72f))
                }
                Text(state.title, style = MaterialTheme.typography.headlineMedium, color = palette.onContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (state.detail.isNotBlank()) Text(state.detail, style = MaterialTheme.typography.titleMedium, color = palette.onContainer.copy(alpha = 0.86f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                state.current?.takeIf { state.mood != Mood.DONE }?.let { RoomBadge("ТВОЙ КАБИНЕТ", it.lesson.room.ifBlank { "-" }, palette) }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.timer, modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale, translationX = shake), style = MaterialTheme.typography.displayLarge, color = palette.accent, fontWeight = FontWeight.Black)
                    Text(state.timerCaption, style = MaterialTheme.typography.labelLarge, color = palette.onContainer.copy(alpha = 0.78f))
                    if (state.durationMinutes > 0) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp).clip(CircleShape)
                                .clickable { showElapsed = !showElapsed }
                                .padding(vertical = 4.dp)
                                .semantics { contentDescription = "Переключить подпись индикатора времени" },
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (showElapsed) "ПРОШЛО ${state.elapsedMinutes} МИН" else "ОСТАЛОСЬ ${ceil(state.durationMinutes * (1f - state.progress)).toInt()} МИН", style = MaterialTheme.typography.labelSmall, color = palette.onContainer.copy(alpha = 0.76f))
                            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = palette.onContainer)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = palette.accent,
                            trackColor = palette.onContainer.copy(alpha = 0.15f)
                        )
                    }
                }
                state.warning?.let { WarningBadge(it, palette) }
                NextCard(state, palette)
            }
        }
    }
}

@Composable
private fun RoomBadge(label: String, room: String, palette: HeroPalette) {
    Surface(color = palette.onContainer.copy(alpha = 0.09f), shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.18f))) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.onContainer.copy(alpha = 0.7f), letterSpacing = 0.7.sp)
            Text(room, style = MaterialTheme.typography.titleLarge, color = palette.onContainer, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun WarningBadge(text: String, palette: HeroPalette) {
    Surface(color = palette.accent.copy(alpha = 0.14f), contentColor = palette.accent, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f))) {
        Text(text, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge, color = palette.accent, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.45.sp)
    }
}

@Composable
private fun NextCard(state: HeroState, palette: HeroPalette) {
    val next = state.next
    Surface(color = palette.onContainer.copy(alpha = 0.075f), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, palette.onContainer.copy(alpha = 0.08f))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ДАЛЬШЕ", style = MaterialTheme.typography.labelSmall, color = palette.onContainer.copy(alpha = 0.68f), letterSpacing = 1.3.sp)
                Text(
                    when {
                        next != null -> "${next.index + 1} урок · ${next.lesson.subject}"
                        state.mood == Mood.SUNDAY -> "Понедельник"
                        else -> "Уроков больше нет"
                    },
                    modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleSmall, color = palette.onContainer,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (next != null) Text("Начало в ${next.slot.startText}", style = MaterialTheme.typography.bodySmall, color = palette.onContainer.copy(alpha = 0.72f))
            }
            AppGlyphIcon(AppGlyph.NEXT, modifier = Modifier.padding(horizontal = 8.dp).size(24.dp), tint = palette.accent, cutout = palette.container)
            Column(horizontalAlignment = Alignment.End) {
                Text("КАБИНЕТ", style = MaterialTheme.typography.labelSmall, color = palette.onContainer.copy(alpha = 0.68f))
                Text(next?.lesson?.room?.ifBlank { "-" } ?: if (state.mood == Mood.SUNDAY) "-" else "⌂", style = MaterialTheme.typography.titleLarge, color = palette.onContainer, fontWeight = FontWeight.Black, maxLines = 1)
            }
        }
    }
}

@Composable
private fun EmptyScheduleCard(onSettings: () -> Unit) {
    Card(
        onClick = onSettings,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 30.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(23.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Этот день пока свободен", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text("Нажми, чтобы заполнить расписание или применить пресет", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BreakDivider(minutes: Int) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = CircleShape) {
            Text("ПАУЗА · $minutes МИН", modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 0.35.sp)
        }
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun LessonCard(item: LessonAt, isCurrent: Boolean, isNext: Boolean, isReplacement: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val selected = isCurrent || isNext
    val background = when {
        isCurrent -> scheme.primaryContainer
        isNext -> scheme.secondaryContainer
        else -> scheme.surfaceContainerLow
    }
    val foreground = when {
        isCurrent -> scheme.onPrimaryContainer
        isNext -> scheme.onSecondaryContainer
        else -> scheme.onSurface
    }
    val accent = when {
        isCurrent -> scheme.primary
        isNext -> scheme.secondary
        else -> scheme.outline
    }
    val corner = if (selected) 26.dp else 18.dp
    val shape = RoundedCornerShape(topStart = corner, topEnd = 18.dp, bottomEnd = corner, bottomStart = 18.dp)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = background,
        contentColor = foreground,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, accent.copy(alpha = if (selected) 0.55f else 0.16f)),
        shadowElevation = if (isCurrent) 2.dp else 0.dp
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(15.dp), color = accent.copy(alpha = 0.14f), modifier = Modifier.size(43.dp)) {
                Box(contentAlignment = Alignment.Center) { Text("${item.index + 1}", style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Black) }
            }
            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                Text("${item.slot.startText} - ${item.slot.endText}", style = MaterialTheme.typography.labelMedium, color = foreground.copy(alpha = 0.68f))
                Text(item.lesson.subject, style = MaterialTheme.typography.titleSmall, color = foreground, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 5.dp)) {
                    if (isReplacement) SemanticTag("ЗАМЕНА", scheme.tertiaryContainer, scheme.onTertiaryContainer)
                    if (isCurrent) SemanticTag("СЕЙЧАС", scheme.primary, scheme.onPrimary)
                    if (isNext) SemanticTag("ДАЛЬШЕ", scheme.secondary, scheme.onSecondary)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("КАБИНЕТ", style = MaterialTheme.typography.labelSmall, color = foreground.copy(alpha = 0.62f))
                Text(item.lesson.room.ifBlank { "-" }, style = MaterialTheme.typography.titleLarge, color = foreground, fontWeight = FontWeight.Black, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SemanticTag(label: String, container: Color, onContainer: Color) {
    Surface(color = container, contentColor = onContainer, shape = CircleShape) {
        Text(label, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = onContainer, fontWeight = FontWeight.Bold, fontSize = 8.sp)
    }
}

@Composable
private fun NeuralNetworkScreen(
    modifier: Modifier = Modifier,
    developerMode: Boolean = false,
    chatState: NeuralPreviewState,
    onChatStateChange: (NeuralPreviewState) -> Unit,
    onDeveloperModeEnabled: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    if (developerMode) {
        NeuralChatPreview(modifier, chatState, onChatStateChange)
        return
    }

    val sparkleMotion = rememberInfiniteTransition(label = "neural-sparkle-motion")
    val pulse by sparkleMotion.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "neural-sparkle-pulse"
    )
    val tilt by sparkleMotion.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "neural-sparkle-tilt"
    )
    var unlockStep by remember { mutableIntStateOf(0) }
    var showDeveloperDialog by remember { mutableStateOf(false) }
    var developerCode by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf(false) }
    val description = buildAnnotatedString {
        pushStringAnnotation(tag = "unlock_local", annotation = "local")
        append("Локально")
        pop()
        append(" будет работать ")
        pushStringAnnotation(tag = "unlock_neural", annotation = "neural")
        append("нейросеть")
        pop()
        append(" - без интернета, для развлечений.")
    }

    Column(
        modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = colors.primaryContainer.copy(alpha = 0.58f),
            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.16f))
        ) {
            AppGlyphIcon(
                AppGlyph.AI_STARS,
                modifier = Modifier.padding(24.dp).size(72.dp).graphicsLayer { scaleX = pulse; scaleY = pulse; rotationZ = tilt },
                tint = colors.primary,
                cutout = colors.primaryContainer.copy(alpha = 0.58f)
            )
        }
        Text(
            "Нейросеть",
            modifier = Modifier.padding(top = 24.dp),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Пока в разработке",
            modifier = Modifier.padding(top = 10.dp),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.primary,
            fontWeight = FontWeight.ExtraBold
        )
        ClickableText(
            text = description,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            style = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            onClick = { offset ->
                when (description.getStringAnnotations("unlock_local", offset, offset).firstOrNull()?.item) {
                    "local" -> unlockStep = 1
                    else -> when (description.getStringAnnotations("unlock_neural", offset, offset).firstOrNull()?.item) {
                        "neural" -> {
                            if (unlockStep == 1) showDeveloperDialog = true
                            unlockStep = 0
                        }
                        else -> unlockStep = 0
                    }
                }
            }
        )
        Surface(
            modifier = Modifier.padding(top = 22.dp),
            shape = CircleShape,
            color = colors.tertiaryContainer
        ) {
            Text(
                "ОФЛАЙН · ДЛЯ РАЗВЛЕЧЕНИЙ",
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onTertiaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (showDeveloperDialog) {
        AlertDialog(
            onDismissRequest = { showDeveloperDialog = false; developerCode = ""; codeError = false },
            title = { Text("Режим разработчика") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Введите код, чтобы открыть предварительный экран чата.", color = colors.onSurfaceVariant)
                    OutlinedTextField(
                        value = developerCode,
                        onValueChange = { developerCode = it; codeError = false },
                        singleLine = true,
                        label = { Text("Код доступа") },
                        isError = codeError
                    )
                    if (codeError) Text("Код не подошёл", color = colors.error, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (developerCode.trim().equals("devmode", ignoreCase = true)) {
                        showDeveloperDialog = false
                        developerCode = ""
                        onDeveloperModeEnabled()
                    } else codeError = true
                }) { Text("Открыть") }
            },
            dismissButton = {
                TextButton(onClick = { showDeveloperDialog = false; developerCode = ""; codeError = false }) { Text("Отмена") }
            }
        )
    }
}

private data class NeuralPreviewMessage(val id: Long, val fromUser: Boolean, val text: String)
private data class NeuralPreviewChat(val id: Long, val title: String, val messages: List<NeuralPreviewMessage> = emptyList())
private data class NeuralPreviewState(val chats: List<NeuralPreviewChat>, val activeChatId: Long = 1L, val nextChatId: Long = 2L)
private data class NeuralChatAction(val chatId: Long, val delete: Boolean)

private fun generateMarkovReply(prompt: String, contextSeed: String): String {
    val corpus = """
        сегодня хороший день для маленьких идей иногда перемена помогает увидеть расписание по новому
        я думаю что вопрос открывает дверь за которой может сидеть кот и рассуждать о математике
        если спросить у облака дорогу оно ответит дождем и чашкой горячего чая
        новая привычка начинается с одного шага а большой план иногда любит короткий перерыв
        в коридоре тихо часы идут вперед и где то рядом уже прячется смешная история
        хороший вопрос может привести к неожиданному ответу и подарить повод улыбнуться
        иногда простая мысль становится началом интересного разговора о школе и друзьях
        перемена подходит для отдыха прогулки и новых историй про роботов и космос
        кот внимательно смотрит на задачу потом выбирает поспать и все равно находит решение
    """.trimIndent().lowercase().let { text ->
        Regex("[\\p{L}]+|[.!?]").findAll(text).map { it.value }.toList()
    }
    val transitions = mutableMapOf<Pair<String, String>, MutableList<String>>()
    corpus.windowed(3).forEach { window ->
        transitions.getOrPut(window[0] to window[1]) { mutableListOf() }.add(window[2])
    }
    val random = kotlin.random.Random("$prompt:$contextSeed".hashCode())
    val promptWords = Regex("[\\p{L}]+")
        .findAll("$contextSeed $prompt".lowercase())
        .map { it.value }
        .toSet()
    val keys = transitions.keys.filter { (first, second) ->
        first.firstOrNull()?.isLetter() == true && second.firstOrNull()?.isLetter() == true
    }
    val relatedKeys = keys.filter { (first, second) -> first in promptWords || second in promptWords }
    val start = (relatedKeys.ifEmpty { keys }).random(random)
    var (first, second) = start
    val result = mutableListOf(first, second)
    for (step in 0 until 30) {
        val next = transitions[first to second]?.random(random) ?: break
        result += next
        first = second
        second = next
    }
    val generated = result.joinToString(" ").replace(Regex("\\s+([.!?])"), "$1")
    return generated.replaceFirstChar { it.uppercaseChar() }
}

@Composable
private fun NeuralChatPreview(
    modifier: Modifier = Modifier,
    initialState: NeuralPreviewState,
    onStateChange: (NeuralPreviewState) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var state by remember { mutableStateOf(initialState) }
    var showChatList by remember { mutableStateOf(false) }
    var modelsExpanded by remember { mutableStateOf(false) }
    var selectedModel by remember { mutableStateOf("Марковская цепь") }
    var promptDraft by remember { mutableStateOf("") }
    var showNoModelsDialog by remember { mutableStateOf(false) }
    var openChatMenuId by remember { mutableStateOf<Long?>(null) }
    var chatAction by remember { mutableStateOf<NeuralChatAction?>(null) }
    var renameText by remember { mutableStateOf("") }

    val chats = state.chats
    val activeChat = chats.firstOrNull { it.id == state.activeChatId } ?: chats.first()

    fun commitState(updated: NeuralPreviewState) {
        state = updated
        onStateChange(updated)
    }

    fun createChat() {
        val chat = NeuralPreviewChat(state.nextChatId, "Новый чат")
        commitState(state.copy(chats = chats + chat, activeChatId = chat.id, nextChatId = state.nextChatId + 1L))
        showChatList = false
    }

    fun addMarkovExchange(prompt: String) {
        if (selectedModel != "Марковская цепь") {
            showNoModelsDialog = true
            return
        }
        val current = state
        val chat = current.chats.firstOrNull { it.id == current.activeChatId } ?: return
        val previousContext = chat.messages.takeLast(8).joinToString(" ") { it.text }
        val seed = "$prompt:$previousContext:${chat.messages.size}:${chat.id}"
        val messages = chat.messages + listOf(
            NeuralPreviewMessage(System.nanoTime(), true, prompt),
            NeuralPreviewMessage(System.nanoTime() + 1L, false, generateMarkovReply(prompt, seed))
        )
        val title = if (chat.messages.isEmpty() && chat.title == "Новый чат") prompt.take(28) else chat.title
        commitState(current.copy(chats = current.chats.map { if (it.id == chat.id) it.copy(title = title, messages = messages) else it }))
    }

    fun sendPrompt() {
        val prompt = promptDraft.trim()
        if (prompt.isEmpty()) return
        if (selectedModel != "Марковская цепь") {
            showNoModelsDialog = true
            return
        }
        addMarkovExchange(prompt)
        promptDraft = ""
    }

    Column(modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = { showChatList = !showChatList },
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceContainerHigh
            ) {
                Text(if (showChatList) "←" else "☰", Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            }
            Surface(shape = RoundedCornerShape(15.dp), color = colors.primaryContainer) {
                AppGlyphIcon(AppGlyph.AI_STARS, Modifier.padding(8.dp).size(24.dp), tint = colors.primary, cutout = colors.primaryContainer)
            }
            Column(Modifier.weight(1f)) {
                Text(if (showChatList) "Чаты" else "Нейросеть", style = MaterialTheme.typography.titleLarge, color = colors.onSurface, fontWeight = FontWeight.Bold)
                Text(if (showChatList) "${chats.size} в этом сеансе" else activeChat.title, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(
                shape = CircleShape,
                color = colors.secondaryContainer
            ) {
                Text("ALPHA", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = colors.onSecondaryContainer, fontWeight = FontWeight.Bold)
            }
            Surface(
                onClick = ::createChat,
                shape = CircleShape,
                color = colors.primaryContainer
            ) {
                Text("＋", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.titleMedium, color = colors.onPrimaryContainer, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider(modifier = Modifier.padding(top = 7.dp), color = colors.outlineVariant.copy(alpha = 0.5f))

        if (showChatList) {
            if (chats.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("История чатов пока пуста", color = colors.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(chats, key = { it.id }) { chat ->
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { commitState(state.copy(activeChatId = chat.id)); showChatList = false },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(18.dp),
                                color = if (chat.id == state.activeChatId) colors.secondaryContainer else colors.surfaceContainerLow,
                                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(chat.title, style = MaterialTheme.typography.titleSmall, color = if (chat.id == state.activeChatId) colors.onSecondaryContainer else colors.onSurface, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(chat.messages.lastOrNull()?.text ?: "Пока без сообщений", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Box {
                                TextButton(onClick = { openChatMenuId = chat.id }) {
                                    Text("⋮", style = MaterialTheme.typography.titleLarge, color = colors.onSurfaceVariant)
                                }
                                DropdownMenu(expanded = openChatMenuId == chat.id, onDismissRequest = { openChatMenuId = null }) {
                                    DropdownMenuItem(
                                        text = { Text("Переименовать") },
                                        onClick = { renameText = chat.title; chatAction = NeuralChatAction(chat.id, false); openChatMenuId = null }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Удалить чат", color = colors.error) },
                                        onClick = { chatAction = NeuralChatAction(chat.id, true); openChatMenuId = null }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (activeChat.messages.isEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().align(Alignment.Center).padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = CircleShape, color = colors.primaryContainer.copy(alpha = 0.72f)) {
                            AppGlyphIcon(AppGlyph.AI_STARS, Modifier.padding(15.dp).size(34.dp), tint = colors.primary, cutout = colors.primaryContainer)
                        }
                        Text("Чем займёмся?", style = MaterialTheme.typography.headlineSmall, color = colors.onSurface, fontWeight = FontWeight.Bold)
                        Text(
                            "Марковская цепь собирает ответы из переходов между словами. Напиши сообщение или выбери пример. Это простая статистическая модель, не большая языковая модель.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("Привет!", "Скажи шутку", "Случайная мысль").forEach { prompt ->
                                Surface(onClick = { addMarkovExchange(prompt) }, shape = CircleShape, color = colors.secondaryContainer) {
                                    Text(prompt, Modifier.padding(horizontal = 10.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = colors.onSecondaryContainer)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeChat.messages, key = { it.id }) { message ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    modifier = Modifier.widthIn(max = 310.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (message.fromUser) colors.primaryContainer else colors.surfaceContainerHigh
                                ) {
                                    Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        if (!message.fromUser) Text("МАРКОВСКАЯ ЦЕПЬ",  style = MaterialTheme.typography.labelSmall, color = colors.tertiary, fontWeight = FontWeight.Bold)
                                        Text(message.text, style = MaterialTheme.typography.bodyMedium, color = if (message.fromUser) colors.onPrimaryContainer else colors.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }


            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(25.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
                shadowElevation = 2.dp
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { modelsExpanded = true },
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceContainerLow,
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.45f))
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(selectedModel, style = MaterialTheme.typography.labelLarge, color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                                Text("⌄", style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant)
                            }
                        }
                        Text(if (selectedModel == "Ничего") "0 параметров" else "офлайн", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = modelsExpanded, onDismissRequest = { modelsExpanded = false }) {
                        Text("Модели", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("Марковская цепь", color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                                    Text("Локальная генерация по переходам слов", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                }
                            },
                            onClick = { selectedModel = "Марковская цепь"; modelsExpanded = false }
                        )
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text("Ничего", color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                                    Text("0 параметров", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                }
                            },
                            onClick = { selectedModel = "Ничего"; modelsExpanded = false }
                        )
                    }
                    if (selectedModel == "Марковская цепь") {
                        OutlinedTextField(
                            value = promptDraft,
                            onValueChange = { promptDraft = it.take(500) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Напиши сообщение...") },
                            trailingIcon = {
                                TextButton(onClick = ::sendPrompt, enabled = promptDraft.isNotBlank()) {
                                    Text("↑", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(17.dp)
                        )
                    } else {
                        Surface(
                            onClick = { showNoModelsDialog = true },
                            shape = RoundedCornerShape(17.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f))
                        ) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Спроси что-нибудь...", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                                Surface(shape = CircleShape, color = colors.primary.copy(alpha = 0.35f)) {
                                    Text("↑", Modifier.padding(horizontal = 11.dp, vertical = 5.dp), style = MaterialTheme.typography.titleMedium, color = colors.onPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Text("Марковская цепь работает офлайн", Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
        }
    }

    if (showNoModelsDialog) {
        AlertDialog(
            onDismissRequest = { showNoModelsDialog = false },
            title = { Text("Нет доступных моделей") },
            text = { Text("На устройстве пока нет установленной языковой модели. Когда локальные модели станут доступны, их можно будет выбрать в списке.", color = colors.onSurfaceVariant) },
            confirmButton = { TextButton(onClick = { showNoModelsDialog = false }) { Text("Понятно") } }
        )
    }

    chatAction?.let { action ->
        AlertDialog(
            onDismissRequest = { chatAction = null },
            title = { Text(if (action.delete) "Удалить чат?" else "Переименовать чат") },
            text = {
                if (action.delete) {
                    Text("Чат и его сообщения будут удалены из этого сеанса.", color = colors.onSurfaceVariant)
                } else {
                    OutlinedTextField(value = renameText, onValueChange = { renameText = it.take(48) }, singleLine = true, label = { Text("Название чата") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (action.delete) {
                        val remaining = state.chats.filterNot { it.id == action.chatId }
                        if (remaining.isEmpty()) {
                            val fresh = NeuralPreviewChat(state.nextChatId, "Новый чат")
                            commitState(state.copy(chats = listOf(fresh), activeChatId = fresh.id, nextChatId = state.nextChatId + 1L))
                        } else {
                            val activeId = if (state.activeChatId == action.chatId) remaining.first().id else state.activeChatId
                            commitState(state.copy(chats = remaining, activeChatId = activeId))
                        }
                    } else {
                        val title = renameText.trim().ifBlank { "Новый чат" }
                        commitState(state.copy(chats = state.chats.map { if (it.id == action.chatId) it.copy(title = title) else it }))
                    }
                    chatAction = null
                }) { Text(if (action.delete) "Удалить" else "Сохранить", color = if (action.delete) colors.error else colors.primary) }
            },
            dismissButton = { TextButton(onClick = { chatAction = null }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun AppNavigationBar(screen: Screen, developerMode: Boolean = false, onNavigate: (Screen) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val homeScale by animateFloatAsState(if (screen == Screen.HOME) 1.08f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "nav-home-scale")
    val gamesScale by animateFloatAsState(if (screen == Screen.GAMES) 1.08f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "nav-games-scale")
    val neuralScale by animateFloatAsState(if (screen == Screen.NEURAL) 1.08f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "nav-neural-scale")
    val settingsScale by animateFloatAsState(if (screen == Screen.SETTINGS) 1.08f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "nav-settings-scale")
    val navMotion = rememberInfiniteTransition(label = "neural-tab-motion")
    val starPulse by navMotion.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1250, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "neural-tab-star-pulse"
    )
    val soonGlow by navMotion.animateFloat(
        initialValue = 0.68f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "neural-tab-soon-glow"
    )
    NavigationBar(containerColor = colors.surfaceContainer, tonalElevation = 3.dp) {
        NavigationBarItem(
            selected = screen == Screen.HOME,
            onClick = { onNavigate(Screen.HOME) },
            icon = {
                AppGlyphIcon(
                    AppGlyph.TODAY,
                    modifier = Modifier.size(26.dp).graphicsLayer { scaleX = homeScale; scaleY = homeScale },
                    tint = if (screen == Screen.HOME) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    cutout = colors.secondaryContainer
                )
            },
            label = { Text("Сегодня", style = MaterialTheme.typography.labelMedium, color = if (screen == Screen.HOME) colors.onSurface else colors.onSurfaceVariant) },
            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(indicatorColor = colors.secondaryContainer)
        )
        NavigationBarItem(
            selected = screen == Screen.GAMES,
            onClick = { onNavigate(Screen.GAMES) },
            icon = {
                AppGlyphIcon(
                    AppGlyph.GAMEPAD,
                    modifier = Modifier.size(26.dp).graphicsLayer { scaleX = gamesScale; scaleY = gamesScale },
                    tint = if (screen == Screen.GAMES) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    cutout = colors.secondaryContainer
                )
            },
            label = { Text("Игры", style = MaterialTheme.typography.labelMedium, color = if (screen == Screen.GAMES) colors.onSurface else colors.onSurfaceVariant) },
            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(indicatorColor = colors.secondaryContainer)
        )
        NavigationBarItem(
            selected = screen == Screen.NEURAL,
            onClick = { onNavigate(Screen.NEURAL) },
            icon = {
                AppGlyphIcon(
                    AppGlyph.AI_STARS,
                    modifier = Modifier.size(26.dp).graphicsLayer { scaleX = starPulse * neuralScale; scaleY = starPulse * neuralScale },
                    tint = if (screen == Screen.NEURAL) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    cutout = colors.secondaryContainer
                )
            },
            label = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("Нейросеть", style = MaterialTheme.typography.labelSmall, color = if (screen == Screen.NEURAL) colors.onSurface else colors.onSurfaceVariant, maxLines = 1)
                    if (!developerMode) {
                        Surface(shape = CircleShape, color = if (screen == Screen.NEURAL) colors.tertiaryContainer else colors.surfaceContainerHigh, modifier = Modifier.graphicsLayer { alpha = soonGlow }) {
                            Text("СКОРО", modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp), fontSize = 7.sp, lineHeight = 8.sp, color = if (screen == Screen.NEURAL) colors.onTertiaryContainer else colors.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(indicatorColor = colors.secondaryContainer)
        )
        NavigationBarItem(
            selected = screen == Screen.SETTINGS,
            onClick = { onNavigate(Screen.SETTINGS) },
            icon = {
                AppGlyphIcon(
                    AppGlyph.TUNE,
                    modifier = Modifier.size(26.dp).graphicsLayer { scaleX = settingsScale; scaleY = settingsScale },
                    tint = if (screen == Screen.SETTINGS) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    cutout = colors.secondaryContainer
                )
            },
            label = { Text("Настроить", style = MaterialTheme.typography.labelMedium, color = if (screen == Screen.SETTINGS) colors.onSurface else colors.onSurfaceVariant) },
            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(indicatorColor = colors.secondaryContainer)
        )
    }
}

@Composable
private fun SettingsScreen(
    data: ScheduleData,
    initialDay: Int,
    onBack: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onExportLogs: () -> Unit,
    onSave: (ScheduleData) -> Unit,
    onMessage: (String) -> Unit
) {
    var day by remember { mutableIntStateOf(initialDay) }
    var draft by remember(day, data) { mutableStateOf(effectiveDay(data, day)) }
    var selectedPresetId by remember { mutableStateOf(Timetable.builtInPresets.first().id) }
    var presetMenuExpanded by remember { mutableStateOf(false) }
    var dialogMode by remember { mutableStateOf<EditorDialogMode?>(null) }
    var presetName by remember { mutableStateOf("") }
    var showLogViewer by remember { mutableStateOf(false) }
    var showClearLogPrompt by remember { mutableStateOf(false) }
    var logContent by remember { mutableStateOf("") }
    var logFilter by remember { mutableStateOf("") }
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val presets = remember(data.savedPresets) { Timetable.builtInPresets + data.savedPresets }
    val selectedPreset = presets.firstOrNull { it.id == selectedPresetId } ?: presets.first()
    val filteredLog = remember(logContent, logFilter) {
        if (logFilter.isBlank()) logContent
        else logContent.lineSequence().filter { it.contains(logFilter, ignoreCase = true) }.joinToString("\n")
            .ifBlank { "Нет строк по фильтру «$logFilter»." }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            HeaderAction(AppGlyph.BACK, "Назад", onBack)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text("Настройки", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text("Обычное расписание и замены", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HeaderAction(AppGlyph.EXPORT, "Экспорт JSON", onExport)
            HeaderAction(AppGlyph.IMPORT, "Импорт JSON", onImport)
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, top = 3.dp, end = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            item(key = "schedule-intro") {
                Card(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 18.dp, bottomEnd = 28.dp, bottomStart = 18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 15.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("ТВОЯ НЕДЕЛЯ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.35.sp, fontWeight = FontWeight.Bold)
                        Text("Заполни расписание", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Пустой предмет означает, что урока нет", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f))
                    }
                }
            }
            item(key = "day-picker") {
                DaySelector(day, onSelect = { day = it; draft = effectiveDay(data, it) })
            }
            item(key = "preset-panel") {
                PresetPanel(
                    presets = presets,
                    selectedPreset = selectedPreset,
                    expanded = presetMenuExpanded,
                    onExpand = { presetMenuExpanded = true },
                    onDismiss = { presetMenuExpanded = false },
                    onSelect = { selectedPresetId = it.id; presetMenuExpanded = false },
                    onApply = { dialogMode = EditorDialogMode.APPLY_PRESET },
                    onSave = { presetName = ""; dialogMode = EditorDialogMode.SAVE_PRESET },
                    onDelete = { dialogMode = EditorDialogMode.DELETE_PRESET },
                    canDelete = data.savedPresets.any { it.id == selectedPreset.id }
                )
            }
            item(key = "editing-day-label") {
                Surface(
                    shape = RoundedCornerShape(topStart = 23.dp, topEnd = 14.dp, bottomEnd = 23.dp, bottomStart = 14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f))
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondary) {
                            Text("${day + 1}", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondary, fontWeight = FontWeight.Black)
                        }
                        Column {
                            Text(Timetable.dayLong[day], style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text("Редактирование дня", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f))
                        }
                    }
                }
            }
            items(7, key = { "slot-$day-$it" }) { index ->
                LessonEditorRow(index = index, value = draft[index], onChange = { updated ->
                    draft = draft.toMutableList().also { it[index] = updated }
                })
            }
            item(key = "editor-help") {
                Text("Для разовой правки сохраняй только этот день на неделю. В понедельник замены очистятся сами.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item(key = "save-base") {
                Button(onClick = {
                    val rows = data.baseSchedule.toMutableList()
                    rows[day] = draft.map { it.normalized() }
                    val changes = data.overrides[day]?.toMutableMap() ?: mutableMapOf()
                    changes.entries.removeAll { (slot, value) -> (value ?: Lesson()) == rows[day][slot] }
                    val allChanges = data.overrides.toMutableMap()
                    if (changes.isEmpty()) allChanges.remove(day) else allChanges[day] = changes
                    onSave(data.copy(baseSchedule = rows, overrides = allChanges))
                    onMessage("Обычное расписание сохранено")
                }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 15.dp)) {
                    Text("Сохранить этот день постоянно", color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            item(key = "save-week") {
                OutlinedButton(onClick = {
                    val dayChanges = mutableMapOf<Int, Lesson?>()
                    for (slot in 0..6) {
                        val clean = draft[slot].normalized()
                        if (clean != data.baseSchedule[day][slot]) dayChanges[slot] = if (clean.subject.isBlank()) null else clean
                    }
                    val allChanges = data.overrides.toMutableMap()
                    if (dayChanges.isEmpty()) allChanges.remove(day) else allChanges[day] = dayChanges
                    onSave(data.copy(overrideWeekId = ScheduleCodec.currentWeekId(), overrides = allChanges))
                    onMessage("Изменения действуют только до конца этой недели")
                }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 14.dp)) {
                    Text("Сохранить только на эту неделю", color = MaterialTheme.colorScheme.primary)
                }
            }
            item(key = "reset-actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSave(data.copy(overrides = data.overrides - day)); draft = effectiveDay(data.copy(overrides = data.overrides - day), day); onMessage("Замены дня сброшены") }, modifier = Modifier.weight(1f)) {
                        Text("Сбросить день", color = MaterialTheme.colorScheme.error)
                    }
                    OutlinedButton(onClick = { dialogMode = EditorDialogMode.RESET_WEEK }, modifier = Modifier.weight(1f)) {
                        Text("Сбросить неделю", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            item(key = "diagnostic-logs") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeading("Диагностика", "Журнал событий и падений; расписание и резервные копии не записываются")
                    OutlinedButton(
                        onClick = { logContent = AppLogger.readRecent(context); showLogViewer = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Просмотреть журнал", color = MaterialTheme.colorScheme.primary) }
                    OutlinedButton(onClick = onExportLogs, modifier = Modifier.fillMaxWidth()) {
                        Text("Сохранить диагностический лог", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        AppNavigationBar(Screen.SETTINGS, onNavigate = onNavigate)
    }

    if (showLogViewer) {
        Dialog(onDismissRequest = { showLogViewer = false }) {
            Card(
                modifier = Modifier.fillMaxWidth().heightIn(max = 760.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Диагностический журнал", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text("Последние строки; полная версия доступна через экспорт.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = logFilter,
                        onValueChange = { logFilter = it.take(80) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Фильтр по тексту") },
                        singleLine = true
                    )
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 420.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                filteredLog,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { logContent = AppLogger.readRecent(context) }) { Text("Обновить") }
                        TextButton(onClick = { clipboardManager.setText(AnnotatedString(filteredLog)) }) { Text("Копировать") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = onExportLogs) { Text("Экспорт .txt") }
                        TextButton(onClick = { showClearLogPrompt = true }) { Text("Очистить журнал", color = MaterialTheme.colorScheme.error) }
                        TextButton(onClick = { showLogViewer = false }) { Text("Закрыть") }
                    }
                }
            }
        }
    }
    if (showClearLogPrompt) {
        AlertDialog(
            onDismissRequest = { showClearLogPrompt = false },
            title = { Text("Очистить диагностический журнал?", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("Будут удалены сохранённые события и предыдущий журнал. Расписание не затрагивается.", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    AppLogger.clear(context)
                    logContent = AppLogger.readRecent(context)
                    logFilter = ""
                    showClearLogPrompt = false
                }) { Text("Очистить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearLogPrompt = false }) { Text("Отмена") }
            }
        )
    }

    dialogMode?.let { mode ->
        when (mode) {
            EditorDialogMode.SAVE_PRESET -> AlertDialog(
                onDismissRequest = { dialogMode = null },
                title = { Text("Сохранить пресет", color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    OutlinedTextField(value = presetName, onValueChange = { presetName = it.take(50) }, label = { Text("Название", color = MaterialTheme.colorScheme.onSurfaceVariant) }, singleLine = true)
                },
                confirmButton = {
                    TextButton(enabled = presetName.isNotBlank(), onClick = {
                        val saved = SchedulePreset(UUID.randomUUID().toString(), presetName.trim(), data.baseSchedule)
                        onSave(data.copy(savedPresets = data.savedPresets + saved))
                        selectedPresetId = saved.id
                        dialogMode = null
                        onMessage("Пресет сохранён")
                    }) { Text("Сохранить", color = MaterialTheme.colorScheme.primary) }
                },
                dismissButton = { TextButton(onClick = { dialogMode = null }) { Text("Отмена", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            )
            EditorDialogMode.APPLY_PRESET -> AlertDialog(
                onDismissRequest = { dialogMode = null },
                title = { Text("Применить пресет?", color = MaterialTheme.colorScheme.onSurface) },
                text = { Text("Обычная неделя заменится на «${selectedPreset.name}», недельные изменения будут сброшены.", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                confirmButton = {
                    TextButton(onClick = {
                        onSave(data.copy(baseSchedule = selectedPreset.schedule, overrideWeekId = ScheduleCodec.currentWeekId(), overrides = emptyMap()))
                        dialogMode = null
                        onMessage("Пресет применён")
                    }) { Text("Применить", color = MaterialTheme.colorScheme.primary) }
                },
                dismissButton = { TextButton(onClick = { dialogMode = null }) { Text("Отмена", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            )
            EditorDialogMode.DELETE_PRESET -> AlertDialog(
                onDismissRequest = { dialogMode = null },
                title = { Text("Удалить пресет?", color = MaterialTheme.colorScheme.onSurface) },
                text = { Text("«${selectedPreset.name}» будет удалён.", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                confirmButton = {
                    TextButton(onClick = {
                        onSave(data.copy(savedPresets = data.savedPresets.filterNot { it.id == selectedPreset.id }))
                        selectedPresetId = Timetable.builtInPresets.first().id
                        dialogMode = null
                        onMessage("Пресет удалён")
                    }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { dialogMode = null }) { Text("Отмена", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            )
            EditorDialogMode.RESET_WEEK -> AlertDialog(
                onDismissRequest = { dialogMode = null },
                title = { Text("Сбросить замены недели?", color = MaterialTheme.colorScheme.onSurface) },
                text = { Text("Постоянное расписание останется без изменений.", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                confirmButton = {
                    TextButton(onClick = {
                        onSave(data.copy(overrideWeekId = ScheduleCodec.currentWeekId(), overrides = emptyMap()))
                        draft = effectiveDay(data.copy(overrides = emptyMap()), day)
                        dialogMode = null
                        onMessage("Все замены недели сброшены")
                    }) { Text("Сбросить", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { dialogMode = null }) { Text("Отмена", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            )
        }
    }
}

private enum class EditorDialogMode { SAVE_PRESET, APPLY_PRESET, DELETE_PRESET, RESET_WEEK }

@Composable
private fun PresetPanel(
    presets: List<SchedulePreset>,
    selectedPreset: SchedulePreset,
    expanded: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (SchedulePreset) -> Unit,
    onApply: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    canDelete: Boolean
) {
    Card(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 18.dp, bottomEnd = 28.dp, bottomStart = 18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("ПРЕСЕТЫ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer, letterSpacing = 1.4.sp)
            Box {
                FilledTonalButton(onClick = onExpand, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Text(selectedPreset.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                    AppGlyphIcon(AppGlyph.CHEVRON_DOWN, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary, cutout = MaterialTheme.colorScheme.surfaceContainerHigh)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                    presets.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(preset.name, color = MaterialTheme.colorScheme.onSurface) },
                            onClick = { onSelect(preset) }
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onApply, modifier = Modifier.weight(1f)) { Text("Применить", color = MaterialTheme.colorScheme.onPrimary) }
                OutlinedButton(onClick = onSave, modifier = Modifier.weight(1f)) { Text("Сохранить пресет", color = MaterialTheme.colorScheme.onTertiaryContainer) }
            }
            if (canDelete) TextButton(onClick = onDelete, modifier = Modifier.align(Alignment.End)) { Text("Удалить мой пресет", color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun LessonEditorRow(index: Int, value: Lesson, onChange: (Lesson) -> Unit) {
    Card(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 17.dp, bottomEnd = 24.dp, bottomStart = 17.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text("${index + 1}", modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                }
                Text("${Timetable.slots[index].startText} - ${Timetable.slots[index].endText}", modifier = Modifier.padding(start = 9.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(
                value = value.subject,
                onValueChange = { onChange(value.copy(subject = it.take(100))) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Предмет", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            OutlinedTextField(
                value = value.room,
                onValueChange = { onChange(value.copy(room = it.take(50))) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Кабинет", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

private fun Lesson.normalized(): Lesson = if (subject.isBlank()) Lesson() else copy(subject = subject.trim(), room = room.trim())
