package ru.smartschedule.app

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.sin

private val Ink = Color(0xFF0A0E19)
private val Violet = Color(0xFF7183F7)
private val Mint = Color(0xFF31C9A5)
private val Danger = Color(0xFFE44558)

@Composable
internal fun ScheduleTheme(content: @Composable () -> Unit) {
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val colors = if (dark) {
        darkColorScheme(
            primary = Color(0xFFADB8FF),
            onPrimary = Color(0xFF17205A),
            secondary = Color(0xFF69DFC0),
            background = Ink,
            surface = Color(0xFF141A29),
            surfaceVariant = Color(0xFF20283A),
            onSurface = Color(0xFFEAF0FF),
            onSurfaceVariant = Color(0xFFADB8CF),
            error = Color(0xFFFF7B83)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF485AB7),
            onPrimary = Color.White,
            secondary = Color(0xFF087F68),
            background = Color(0xFFF4F6FC),
            surface = Color.White,
            surfaceVariant = Color(0xFFE9EDF7),
            onSurface = Color(0xFF182038),
            onSurfaceVariant = Color(0xFF535F78),
            error = Color(0xFFB3263B)
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}

private enum class Mood { LESSON, FREEDOM, BREAK, ALARM, CRITICAL, BEFORE, DONE, OFF, SUNDAY }

private data class LessonAt(val index: Int, val lesson: Lesson, val slot: BellSlot)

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
    val durationMinutes: Int = 0,
    val isSunday: Boolean = false
)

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
    val lessons = effectiveDay(data, day)
    return lessons.mapIndexedNotNull { index, lesson ->
        if (lesson.subject.isBlank()) null else LessonAt(index, lesson, Timetable.slots[index])
    }
}

private fun computeHero(data: ScheduleData, nowMillis: Long): HeroState {
    val dateTime = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), ZoneId.systemDefault())
    val day = dateTime.dayOfWeek.value - 1
    if (day == 6) {
        val mondayFirst = data.baseSchedule.firstOrNull()?.mapIndexedNotNull { index, lesson ->
            if (lesson.subject.isBlank()) null else LessonAt(index, lesson, Timetable.slots[index])
        }?.firstOrNull()
        return HeroState(
            mood = Mood.SUNDAY,
            title = "Воскресенье ☀",
            detail = "Отдыхай — школьных звонков сегодня нет.",
            timer = "—",
            timerCaption = "хорошего отдыха",
            progress = 0f,
            next = mondayFirst,
            isSunday = true
        )
    }

    val minuteNow = dateTime.hour * 60.0 + dateTime.minute + dateTime.second / 60.0 + dateTime.nano / 60_000_000_000.0
    val lessons = scheduledLessons(data, day)
    val active = lessons.firstOrNull { minuteNow >= it.slot.start && minuteNow < it.slot.end }
    val previous = lessons.lastOrNull { it.slot.end <= minuteNow }
    val next = lessons.firstOrNull { it.slot.start > minuteNow }

    fun countdown(targetMinute: Int): String {
        val total = ceil((targetMinute - minuteNow) * 60.0).toInt().coerceAtLeast(0)
        return "%02d:%02d".format(Locale.US, total / 60, total % 60)
    }

    if (active != null) {
        val remaining = ceil((active.slot.end - minuteNow) * 60.0).toInt().coerceAtLeast(0)
        val mood = if (remaining <= 300) Mood.FREEDOM else Mood.LESSON
        val progress = ((minuteNow - active.slot.start) / (active.slot.end - active.slot.start)).toFloat().coerceIn(0f, 1f)
        val following = lessons.firstOrNull { it.slot.start > active.slot.start }
        return HeroState(
            mood = mood,
            title = "${active.index + 1} урок",
            detail = active.lesson.subject,
            timer = countdown(active.slot.end),
            timerCaption = when {
                remaining <= 60 -> "Последняя минута!"
                remaining <= 300 -> "Финишная прямая!"
                else -> "до конца урока"
            },
            progress = progress,
            current = active,
            next = following,
            warning = if (remaining <= 300) "ПОЧТИ СВОБОДА!" else null,
            elapsedMinutes = (minuteNow - active.slot.start).toInt(),
            durationMinutes = active.slot.end - active.slot.start
        )
    }

    if (next != null) {
        val isBreak = previous != null
        val remaining = ceil((next.slot.start - minuteNow) * 60.0).toInt().coerceAtLeast(0)
        val duration = if (isBreak) (next.slot.start - previous!!.slot.end).coerceAtLeast(1) else 0
        val elapsed = if (isBreak) (minuteNow - previous!!.slot.end).coerceAtLeast(0.0) else 0.0
        val mood = when {
            !isBreak -> Mood.BEFORE
            remaining <= 60 -> Mood.CRITICAL
            remaining <= 120 -> Mood.ALARM
            else -> Mood.BREAK
        }
        val warning = when (mood) {
            Mood.CRITICAL -> "ЗВОНОК СЕЙЧАС БУДЕТ!"
            Mood.ALARM -> "БЕГОМ В КАБИНЕТ ${next.lesson.room.ifBlank { "?" }}!"
            else -> null
        }
        return HeroState(
            mood = mood,
            title = if (isBreak) "Перемена" else "До первого урока",
            detail = if (isBreak) "Отдыхай · ${duration} мин перемена" else "Первый звонок в ${next.slot.startText}",
            timer = countdown(next.slot.start),
            timerCaption = when (mood) {
                Mood.CRITICAL -> "звонок сейчас будет!"
                Mood.ALARM -> "не опоздай на урок"
                else -> if (isBreak) "до конца перемены" else "до первого звонка"
            },
            progress = if (isBreak) (elapsed / duration).toFloat().coerceIn(0f, 1f) else 0f,
            current = null,
            next = next,
            warning = warning,
            elapsedMinutes = elapsed.toInt(),
            durationMinutes = duration
        )
    }

    return if (previous != null) {
        HeroState(Mood.DONE, "Домой! 🎉", "Уроков больше нет — отдыхай!", "—", "школьный день окончен", 1f, current = previous)
    } else {
        HeroState(Mood.OFF, "День без уроков", "Расписание на сегодня пустое.", "—", "", 0f)
    }
}

@Composable
internal fun ScheduleRoot(
    importedBackupJson: String?,
    onImportConsumed: () -> Unit,
    onExport: (String) -> Unit,
    onImport: () -> Unit
) {
    val context = LocalContext.current
    var data by remember { mutableStateOf(ScheduleCodec.load(context)) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedDay by remember { mutableIntStateOf(currentDayIndex().coerceIn(0, 5)) }
    var editorOpen by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun save(next: ScheduleData) {
        data = next
        ScheduleCodec.save(context, next)
    }
    fun notify(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            nowMillis = System.currentTimeMillis()
            val currentWeek = ScheduleCodec.currentWeekId()
            if (data.overrideWeekId != currentWeek) {
                save(data.copy(overrideWeekId = currentWeek, overrides = emptyMap()))
                snackbar.showSnackbar("Новая неделя — временные замены сброшены")
            }
        }
    }

    LaunchedEffect(importedBackupJson) {
        val payload = importedBackupJson ?: return@LaunchedEffect
        try {
            save(ScheduleCodec.decodeBackup(payload))
            snackbar.showSnackbar("Расписание и пресеты импортированы")
        } catch (error: Exception) {
            snackbar.showSnackbar(error.message ?: "Не удалось импортировать копию")
        } finally {
            onImportConsumed()
        }
    }

    BackHandler(enabled = editorOpen) { editorOpen = false }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()) {
        Column(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.TopCenter)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppHeader(
                onSettings = { selectedDay = currentDayIndex().coerceIn(0, 5); editorOpen = true },
                onExport = { onExport(ScheduleCodec.encode(data)) },
                onImport = onImport
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HeroCard(
                        state = computeHero(data, nowMillis),
                        nowMillis = nowMillis,
                        dark = androidx.compose.foundation.isSystemInDarkTheme()
                    )
                }
                item {
                    SectionTitle("Расписание на день", "Уроки и кабинеты · сетка 08:00–13:50")
                    DaySelector(selected = selectedDay, onSelect = { selectedDay = it })
                }
                item {
                    DayScheduleList(data = data, day = selectedDay, nowMillis = nowMillis)
                }
                item {
                    Text(
                        "Замены действуют до конца недели. Экспортируй JSON, чтобы перенести данные на другое устройство.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 8.dp))
    }

    if (editorOpen) {
        ScheduleEditorDialog(
            data = data,
            initialDay = selectedDay,
            onDismiss = { editorOpen = false },
            onSaveWeek = { day, edited ->
                val base = data.baseSchedule[day]
                val dayOverrides = mutableMapOf<Int, Lesson?>()
                for (slot in 0..6) {
                    val clean = edited[slot].normalized()
                    if (clean != base[slot]) dayOverrides[slot] = if (clean.subject.isBlank()) null else clean
                }
                val all = data.overrides.toMutableMap()
                if (dayOverrides.isEmpty()) all.remove(day) else all[day] = dayOverrides
                save(data.copy(overrideWeekId = ScheduleCodec.currentWeekId(), overrides = all))
                editorOpen = false
                notify("Изменения сохранены до конца недели")
            },
            onSaveBase = { day, edited ->
                val rows = data.baseSchedule.toMutableList()
                rows[day] = edited.map { it.normalized() }
                val all = data.overrides.toMutableMap()
                val changes = all[day]?.toMutableMap() ?: mutableMapOf()
                changes.entries.removeAll { (index, value) -> (value ?: Lesson()) == rows[day][index] }
                if (changes.isEmpty()) all.remove(day) else all[day] = changes
                save(data.copy(baseSchedule = rows, overrides = all))
                editorOpen = false
                notify("Постоянное расписание сохранено")
            },
            onResetDay = { day ->
                save(data.copy(overrides = data.overrides - day))
                editorOpen = false
                notify("Замены выбранного дня сброшены")
            },
            onResetWeek = {
                save(data.copy(overrideWeekId = ScheduleCodec.currentWeekId(), overrides = emptyMap()))
                editorOpen = false
                notify("Замены недели сброшены")
            },
            onApplyPreset = { preset ->
                save(data.copy(baseSchedule = preset.schedule, overrideWeekId = ScheduleCodec.currentWeekId(), overrides = emptyMap()))
                notify("Пресет применён")
            },
            onSavePreset = { name ->
                val preset = SchedulePreset(UUID.randomUUID().toString(), name, data.baseSchedule)
                save(data.copy(savedPresets = data.savedPresets + preset))
                notify("Пресет сохранён")
                preset.id
            },
            onDeletePreset = { id ->
                save(data.copy(savedPresets = data.savedPresets.filterNot { it.id == id }))
                notify("Пресет удалён")
            }
        )
    }
}

private fun Lesson.normalized(): Lesson = if (subject.isBlank()) Lesson() else copy(subject = subject.trim(), room = room.trim())

@Composable
private fun AppHeader(onSettings: () -> Unit, onExport: () -> Unit, onImport: () -> Unit) {
    val today = LocalDate.now()
    val dateText = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru")))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("ru")) else it.toString() }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(43.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Text("◷", color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.weight(1f).padding(start = 11.dp)) {
            Text("Умное расписание", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(dateText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        TopAction("↓", "Экспорт JSON", onExport)
        TopAction("↑", "Импорт JSON", onImport)
        TopAction("⚙", "Настроить", onSettings)
    }
}

@Composable
private fun TopAction(symbol: String, description: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
        Text(symbol, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DaySelector(selected: Int, onSelect: (Int) -> Unit) {
    val today = LocalDate.now()
    val current = currentDayIndex(today)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Timetable.dayShort.indices.forEach { day ->
            val delta = if (current == 6) day + 1 else day - current
            val date = today.plusDays(delta.toLong())
            val active = selected == day
            val isToday = day == current
            Surface(
                onClick = { onSelect(day) },
                shape = RoundedCornerShape(13.dp),
                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.width(52.dp)
            ) {
                Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Timetable.dayShort[day], fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                    Text("%02d.%02d".format(Locale.US, date.dayOfMonth, date.monthValue), fontSize = 9.sp,
                        color = if (isToday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun HeroCard(state: HeroState, nowMillis: Long, dark: Boolean) {
    val target = when (state.mood) {
        Mood.LESSON, Mood.BEFORE -> if (dark) Color(0xFF1B2344) else Color(0xFFE8ECFF)
        Mood.FREEDOM -> if (dark) Color(0xFF123C38) else Color(0xFFE0F7EF)
        Mood.BREAK -> if (dark) Color(0xFF12352F) else Color(0xFFE5F7EE)
        Mood.ALARM, Mood.CRITICAL -> if (dark) Color(0xFF3A1824) else Color(0xFFFFE6E8)
        Mood.DONE, Mood.SUNDAY -> if (dark) Color(0xFF1B2A31) else Color(0xFFE7F2F2)
        Mood.OFF -> MaterialTheme.colorScheme.surface
    }
    val background by animateColorAsState(target, tween(550, easing = FastOutSlowInEasing), label = "hero-color")
    val accent = when (state.mood) {
        Mood.FREEDOM, Mood.BREAK -> if (dark) Color(0xFF78E8C6) else Color(0xFF087F68)
        Mood.ALARM, Mood.CRITICAL -> if (dark) Color(0xFFFF8A94) else Color(0xFFB3263B)
        else -> MaterialTheme.colorScheme.primary
    }
    val transition = rememberInfiniteTransition(label = "hero-pulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val secondsLeft = state.timer.split(':').let { parts ->
        if (parts.size == 2) (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0) else Int.MAX_VALUE
    }
    val shouldPulse = state.mood == Mood.FREEDOM || state.mood == Mood.ALARM || state.mood == Mood.CRITICAL
    val pulseScale = if (shouldPulse) pulse else 1f
    val shake = if (state.mood == Mood.CRITICAL && secondsLeft in 1..30) (sin(nowMillis / 45.0) * 3.2).toFloat() else 0f
    Card(
        modifier = Modifier.fillMaxWidth().graphicsLayer(translationX = shake),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = background),
        border = BorderStroke(1.dp, accent.copy(alpha = if (state.mood == Mood.ALARM || state.mood == Mood.CRITICAL) 0.42f else 0.16f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ТВОЙ ДЕНЬ · LIVE", fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM", Locale("ru"))), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(state.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
            if (state.detail.isNotBlank()) {
                Text(state.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (state.current != null && state.mood != Mood.DONE) {
                RoomPill(label = "ТВОЙ КАБИНЕТ", room = state.current.lesson.room.ifBlank { "—" }, accent = accent)
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    state.timer,
                    modifier = Modifier.graphicsLayer(scaleX = pulseScale, scaleY = pulseScale),
                    fontSize = 57.sp,
                    lineHeight = 62.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-3).sp,
                    color = accent
                )
                Text(state.timerCaption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { state.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                )
            }
            state.warning?.let {
                Surface(color = accent.copy(alpha = 0.14f), contentColor = accent, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))) {
                    Text(it, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.3.sp)
                }
            }
            NextLessonCard(state, accent)
        }
    }
}

@Composable
private fun RoomPill(label: String, room: String, accent: Color) {
    Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, accent.copy(alpha = 0.18f))) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, fontSize = 9.sp, letterSpacing = 0.7.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(room, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun NextLessonCard(state: HeroState, accent: Color) {
    val next = state.next
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        shape = RoundedCornerShape(17.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ДАЛЬШЕ", fontSize = 9.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    when {
                        next != null -> "${next.index + 1} урок · ${next.lesson.subject}"
                        state.mood == Mood.SUNDAY -> "Понедельник"
                        else -> "Домой! Уроков больше нет"
                    },
                    modifier = Modifier.padding(top = 4.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (next != null) Text("Начало в ${next.slot.startText}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("→", fontSize = 20.sp, color = accent, modifier = Modifier.padding(horizontal = 7.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(if (next == null) "КАБИНЕТ" else "СЛЕДУЮЩИЙ КАБИНЕТ", fontSize = 8.sp, letterSpacing = 0.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    next?.lesson?.room?.ifBlank { "—" } ?: if (state.mood == Mood.SUNDAY) "—" else "⌂",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DayScheduleList(data: ScheduleData, day: Int, nowMillis: Long) {
    val lessons = scheduledLessons(data, day)
    if (lessons.isEmpty()) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(19.dp)) {
            Column(Modifier.fillMaxWidth().padding(23.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("На этот день уроков нет", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Добавь постоянное расписание в настройках или примени пресет.", modifier = Modifier.padding(top = 5.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        return
    }
    val today = currentDayIndex()
    val now = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), ZoneId.systemDefault())
    val minuteNow = now.hour * 60 + now.minute + now.second / 60f
    val active = if (day == today && today in 0..5) lessons.firstOrNull { minuteNow >= it.slot.start && minuteNow < it.slot.end } else null
    val next = if (day == today && today in 0..5 && active == null) lessons.firstOrNull { it.slot.start > minuteNow } else null
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        lessons.forEachIndexed { position, item ->
            if (position > 0) {
                val gap = item.slot.start - lessons[position - 1].slot.end
                if (gap > 0) BreakDivider(gap)
            }
            val isActive = active?.index == item.index
            val isNext = next?.index == item.index
            val replacement = data.overrides[day]?.containsKey(item.index) == true
            LessonCard(item, isActive, isNext, replacement)
        }
    }
}

@Composable
private fun BreakDivider(minutes: Int) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Text("Перемена $minutes мин", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
}

@Composable
private fun LessonCard(item: LessonAt, active: Boolean, next: Boolean, replacement: Boolean) {
    val borderColor = when {
        active -> MaterialTheme.colorScheme.primary
        next -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f)
    }
    val cardColor = when {
        active -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.64f)
        next -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.56f)
        else -> MaterialTheme.colorScheme.surface
    }
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, borderColor, RoundedCornerShape(17.dp)),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(11.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), modifier = Modifier.size(38.dp)) {
                Box(contentAlignment = Alignment.Center) { Text("${item.index + 1}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary) }
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text("${item.slot.startText} – ${item.slot.endText}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(item.lesson.subject, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 3.dp)) {
                    if (replacement) MiniTag("Замена", Color(0xFFFFC857))
                    if (active) MiniTag("СЕЙЧАС", MaterialTheme.colorScheme.primary)
                    if (next) MiniTag("ДАЛЬШЕ", MaterialTheme.colorScheme.secondary)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("КАБИНЕТ", fontSize = 8.sp, letterSpacing = 0.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(item.lesson.room.ifBlank { "—" }, fontSize = 18.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MiniTag(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.13f), shape = RoundedCornerShape(20.dp)) {
        Text(text, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, color = color)
    }
}

@Composable
private fun ScheduleEditorDialog(
    data: ScheduleData,
    initialDay: Int,
    onDismiss: () -> Unit,
    onSaveWeek: (Int, List<Lesson>) -> Unit,
    onSaveBase: (Int, List<Lesson>) -> Unit,
    onResetDay: (Int) -> Unit,
    onResetWeek: () -> Unit,
    onApplyPreset: (SchedulePreset) -> Unit,
    onSavePreset: (String) -> String,
    onDeletePreset: (String) -> Unit
) {
    var day by remember { mutableIntStateOf(initialDay) }
    var slots by remember(day, data) { mutableStateOf(effectiveDay(data, day)) }
    var selectedPresetId by remember { mutableStateOf(Timetable.builtInPresets.first().id) }
    var presetMenu by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<String?>(null) }
    var nameDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    val allPresets = Timetable.builtInPresets + data.savedPresets
    val selectedPreset = allPresets.firstOrNull { it.id == selectedPresetId } ?: allPresets.first()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).heightIn(max = 780.dp),
            shape = RoundedCornerShape(25.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Настроить расписание", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Пустой предмет отменяет урок", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onDismiss) { Text("Закрыть") }
                }

                Text("ПРЕСЕТЫ", fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box {
                    OutlinedButton(onClick = { presetMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedPreset.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("⌄")
                    }
                    androidx.compose.material3.DropdownMenu(expanded = presetMenu, onDismissRequest = { presetMenu = false }) {
                        allPresets.forEach { preset ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(preset.name + if (preset.id in data.savedPresets.map { it.id }) " · мой" else " · встроенный") },
                                onClick = { selectedPresetId = preset.id; presetMenu = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { pendingAction = "apply" }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) { Text("Применить", fontSize = 11.sp) }
                    OutlinedButton(onClick = { presetName = ""; nameDialog = true }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) { Text("Сохранить пресет", fontSize = 11.sp) }
                }
                if (selectedPreset.id in data.savedPresets.map { it.id }) {
                    TextButton(onClick = { pendingDeleteId = selectedPreset.id }, modifier = Modifier.align(Alignment.End)) { Text("Удалить выбранный пресет", color = MaterialTheme.colorScheme.error) }
                }
                Text("Применение заменит обычное расписание целиком и сбросит недельные замены.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider()

                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Timetable.dayShort.forEachIndexed { index, label ->
                        FilterChip(selected = day == index, onClick = { day = index; slots = effectiveDay(data, index) }, label = { Text(label) })
                    }
                }
                Text(Timetable.dayLong[day], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                for (index in 0..6) {
                    val slot = Timetable.slots[index]
                    val lesson = slots[index]
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)), shape = RoundedCornerShape(15.dp)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${index + 1} урок · ${slot.startText} – ${slot.endText}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = lesson.subject,
                                    onValueChange = { value -> slots = slots.toMutableList().also { it[index] = lesson.copy(subject = value.take(100)) } },
                                    modifier = Modifier.weight(0.69f),
                                    label = { Text("Предмет") },
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = lesson.room,
                                    onValueChange = { value -> slots = slots.toMutableList().also { it[index] = lesson.copy(room = value.take(50)) } },
                                    modifier = Modifier.weight(0.31f),
                                    label = { Text("Кабинет") },
                                    singleLine = true
                                )
                            }
                        }
                    }
                }
                Text("Сохраняй обычные дни постоянно, а разовую правку — только до конца текущей недели.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { onSaveBase(day, slots) }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить этот день постоянно") }
                OutlinedButton(onClick = { onSaveWeek(day, slots) }, modifier = Modifier.fillMaxWidth()) { Text("Сохранить только на эту неделю") }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onResetDay(day) }, modifier = Modifier.weight(1f)) { Text("Сбросить день", fontSize = 11.sp) }
                    OutlinedButton(onClick = { pendingAction = "resetWeek" }, modifier = Modifier.weight(1f)) { Text("Сбросить неделю", fontSize = 11.sp) }
                }
            }
        }
    }

    if (pendingAction != null) {
        val action = pendingAction
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text(if (action == "apply") "Применить пресет?" else "Сбросить замены недели?") },
            text = { Text(if (action == "apply") "Обычное расписание будет заменено на «${selectedPreset.name}», текущие недельные изменения будут сброшены." else "Все временные изменения этой недели будут удалены. Постоянное расписание останется.") },
            confirmButton = {
                TextButton(onClick = {
                    if (action == "apply") onApplyPreset(selectedPreset) else onResetWeek()
                    pendingAction = null
                }) { Text(if (action == "apply") "Применить" else "Сбросить") }
            },
            dismissButton = { TextButton(onClick = { pendingAction = null }) { Text("Отмена") } }
        )
    }

    if (nameDialog) {
        AlertDialog(
            onDismissRequest = { nameDialog = false },
            title = { Text("Новый пресет") },
            text = { OutlinedTextField(value = presetName, onValueChange = { presetName = it.take(50) }, label = { Text("Название") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (presetName.isNotBlank()) selectedPresetId = onSavePreset(presetName.trim())
                    nameDialog = false
                }, enabled = presetName.isNotBlank()) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { nameDialog = false }) { Text("Отмена") } }
        )
    }

    if (pendingDeleteId != null) {
        val deleteId = pendingDeleteId
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Удалить пресет?") },
            text = { Text("«${selectedPreset.name}» будет удалён.") },
            confirmButton = {
                TextButton(onClick = { deleteId?.let(onDeletePreset); pendingDeleteId = null; selectedPresetId = Timetable.builtInPresets.first().id }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteId = null }) { Text("Отмена") } }
        )
    }
}
